package me.calebjones.spacelaunchnow.ui.viewmodel

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import me.calebjones.spacelaunchnow.analytics.core.AnalyticsManager
import me.calebjones.spacelaunchnow.analytics.events.AnalyticsEvent
import me.calebjones.spacelaunchnow.data.model.FilterOption
import me.calebjones.spacelaunchnow.data.repository.FakeRocketRepository
import me.calebjones.spacelaunchnow.data.repository.RocketFilterRepository
import me.calebjones.spacelaunchnow.domain.model.VehicleConfig
import me.calebjones.spacelaunchnow.test.TestMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Unit tests for [RocketDetailViewModel], using [FakeRocketRepository].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RocketDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        TestMain.install(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        TestMain.reset()
    }

    @Test
    fun init_success_populatesRocketAndTracksRocketViewed() = runTest(dispatcher) {
        val rocket = sampleRocket(id = 42, name = "Falcon 9")
        val repository = FakeRocketRepository().apply {
            rocketDetailsDomainResult = Result.success(rocket)
        }
        val analytics = RecordingAnalytics()

        val viewModel = RocketDetailViewModel(repository, analytics, rocketId = 42)
        advanceUntilIdle()

        assertTrue(repository.getRocketDetailsDomainCalled)
        assertEquals(42, repository.lastId)
        assertEquals(rocket, viewModel.uiState.value.rocket)
        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.error)
        assertEquals(listOf<AnalyticsEvent>(AnalyticsEvent.RocketViewed(42)), analytics.events)
    }

    @Test
    fun init_failure_setsError() = runTest(dispatcher) {
        val repository = FakeRocketRepository().apply { shouldFail = true }
        val analytics = RecordingAnalytics()

        val viewModel = RocketDetailViewModel(repository, analytics, rocketId = 999)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.rocket)
        assertNotNull(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isLoading)
        assertTrue(analytics.events.isEmpty())
    }

    @Test
    fun retry_afterFailure_loadsRocketAndClearsError() = runTest(dispatcher) {
        val rocket = sampleRocket(id = 7, name = "Starship")
        val repository = FakeRocketRepository().apply {
            shouldFail = true
            rocketDetailsDomainResult = Result.success(rocket)
        }
        val analytics = RecordingAnalytics()
        val viewModel = RocketDetailViewModel(repository, analytics, rocketId = 7)
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.error)

        repository.shouldFail = false
        viewModel.retry()
        advanceUntilIdle()

        assertEquals(rocket, viewModel.uiState.value.rocket)
        assertNull(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(listOf<AnalyticsEvent>(AnalyticsEvent.RocketViewed(7)), analytics.events)
    }

    @Test
    fun openingDetail_makesNoListCalls() = runTest(dispatcher) {
        val repository = FakeRocketRepository().apply {
            rocketDetailsDomainResult = Result.success(sampleRocket(1, "One"))
        }

        RocketDetailViewModel(repository, RecordingAnalytics(), rocketId = 1)
        advanceUntilIdle()

        assertTrue(repository.getRocketDetailsDomainCalled)
        assertFalse(repository.getRocketsDomainCalled)
        assertEquals(0, repository.getRocketsDomainCallCount)
    }

    @Test
    fun detailState_isIndependentOfListError() = runTest(dispatcher) {
        val repository = FakeRocketRepository().apply {
            rocketDetailsDomainResult = Result.success(sampleRocket(5, "Five"))
        }
        val listViewModel = RocketViewModel(
            repository = repository,
            filterRepository = NoOpRocketFilterRepository(),
            analyticsManager = RecordingAnalytics()
        )
        // The list screen gets an error while the detail loads.
        repository.shouldFail = true
        advanceUntilIdle()
        assertNotNull(listViewModel.uiState.value.error)

        repository.shouldFail = false
        val detailViewModel = RocketDetailViewModel(repository, RecordingAnalytics(), rocketId = 5)
        advanceUntilIdle()

        assertEquals(5, detailViewModel.uiState.value.rocket?.id)
        assertNull(detailViewModel.uiState.value.error)
        // The list error is untouched by the detail load.
        assertNotNull(listViewModel.uiState.value.error)
    }

    // -- Helpers ----------------------------------------------------------

    private fun sampleRocket(id: Int, name: String): VehicleConfig = VehicleConfig(
        id = id,
        name = name,
        fullName = name,
        family = null,
        variant = null,
        imageUrl = null
    )

    private class RecordingAnalytics : AnalyticsManager {
        val events = mutableListOf<AnalyticsEvent>()
        override fun track(event: AnalyticsEvent) {
            events.add(event)
        }
        override fun trackScreenView(screenName: String, screenClass: String?) = Unit
        override fun setUserId(userId: String?) = Unit
        override fun setUserProperty(key: String, value: String) = Unit
        override suspend fun flush() = Unit
        override fun reset() = Unit
        override fun enableProvider(name: String, enabled: Boolean) = Unit
    }

    private class NoOpRocketFilterRepository : RocketFilterRepository {
        override suspend fun getPrograms(forceRefresh: Boolean): Result<List<FilterOption>> =
            Result.success(emptyList())

        override suspend fun getFamilies(forceRefresh: Boolean): Result<List<FilterOption>> =
            Result.success(emptyList())
    }
}
