package me.calebjones.spacelaunchnow.ui.viewmodel

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.initializer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import me.calebjones.spacelaunchnow.data.storage.AppPreferences
import me.calebjones.spacelaunchnow.test.TestMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A store whose write suspends first, like a real DataStore that hands the write to its own
 * scope. A cancelled caller then loses the write unless the write runs in `NonCancellable`.
 */
private class SuspendingPreferencesDataStore(
    private val inner: DataStore<Preferences> = InMemoryPreferencesDataStore()
) : DataStore<Preferences> by inner {
    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        delay(WRITE_DELAY_MS)
        return inner.updateData(transform)
    }

    companion object {
        const val WRITE_DELAY_MS = 10L
    }
}

private fun runBlockingRead(flow: Flow<Boolean>): Boolean = runBlocking { flow.first() }

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingPaywallViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()

    @BeforeTest
    fun setup() {
        TestMain.install(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        store.clear()
        TestMain.reset()
    }

    private fun createViewModel(preferences: AppPreferences): OnboardingPaywallViewModel =
        ViewModelProvider.create(
            store,
            viewModelFactory { initializer { OnboardingPaywallViewModel(preferences) } }
        )[OnboardingPaywallViewModel::class]

    @Test
    fun `completeOnboarding saves both flags before it calls onSaved`() = runTest(testDispatcher) {
        val preferences = AppPreferences(InMemoryPreferencesDataStore())
        val viewModel = createViewModel(preferences)
        var completedWhenSaved: Boolean? = null
        var shownWhenSaved: Boolean? = null

        viewModel.completeOnboarding(onSaved = {
            completedWhenSaved = runBlockingRead(preferences.onboardingCompletedFlow)
            shownWhenSaved = runBlockingRead(preferences.onboardingPaywallV1ShownFlow)
        })
        advanceUntilIdle()

        assertEquals(true, completedWhenSaved)
        assertEquals(true, shownWhenSaved)
        assertNull(preferences.getOnboardingPaywallDismissedAtMs())
    }

    @Test
    fun `completeOnboarding with a dismissal time stores it for the win-back clock`() =
        runTest(testDispatcher) {
            val preferences = AppPreferences(InMemoryPreferencesDataStore())
            val viewModel = createViewModel(preferences)

            viewModel.completeOnboarding(dismissedAtMs = 1_234L)
            advanceUntilIdle()

            assertEquals(1_234L, preferences.getOnboardingPaywallDismissedAtMs())
            assertTrue(preferences.onboardingCompletedFlow.first())
        }

    @Test
    fun `flags are saved even when the screen leaves at once`() = runTest(testDispatcher) {
        val dataStore = SuspendingPreferencesDataStore()
        val preferences = AppPreferences(dataStore)
        val viewModel = createViewModel(preferences)
        var navigated = false

        viewModel.completeOnboarding(onSaved = { navigated = true })
        // The write has started and waits on the store. The screen now leaves: leaving
        // clears the view model and cancels its scope before the write is done.
        testDispatcher.scheduler.runCurrent()
        assertFalse(preferences.onboardingCompletedFlow.first())
        store.clear()
        advanceUntilIdle()

        assertTrue(preferences.onboardingCompletedFlow.first(), "completed flag lost")
        assertTrue(preferences.onboardingPaywallV1ShownFlow.first(), "paywall-shown flag lost")
        assertTrue(navigated)
    }
}
