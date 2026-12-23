package me.calebjones.spacelaunchnow.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import me.calebjones.spacelaunchnow.data.model.NotificationLocation
import me.calebjones.spacelaunchnow.data.model.NotificationState
import me.calebjones.spacelaunchnow.data.model.NotificationTopic
import me.calebjones.spacelaunchnow.data.notifications.PushMessaging
import me.calebjones.spacelaunchnow.data.notifications.v6.TopicSubscriptionStore
import me.calebjones.spacelaunchnow.data.storage.NotificationStateStorage
import me.calebjones.spacelaunchnow.database.SpaceLaunchDatabase
import okio.Path.Companion.toPath
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Tasks#2268: users report that location and agency filters "change back". A setter that runs
 * before initialize() has loaded the persisted state must build on what is on disk, never on
 * the in-memory DEFAULT, or it writes DEFAULT over the user's filters.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class NotificationFilterPersistenceTest {

    private val floridaOnly = NotificationState(
        subscribedAgencies = setOf("121"),
        subscribedLocations = setOf(NotificationLocation.FLORIDA.id.toString()),
    )

    private suspend fun TestScope.seeded(): Pair<NotificationRepositoryImpl, NotificationStateStorage> {
        val dir = Files.createTempDirectory("notif-filter-test")
        val storage = NotificationStateStorage(
            PreferenceDataStoreFactory.createWithPath(
                produceFile = { dir.resolve("test.preferences_pb").toString().toPath() },
            ),
        )
        storage.saveState(floridaOnly).getOrThrow()
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        SpaceLaunchDatabase.Schema.create(driver)
        val repo = NotificationRepositoryImpl(
            pushMessaging = PushMessaging(),
            storage = storage,
            topicSubscriptionStore = TopicSubscriptionStore(SpaceLaunchDatabase(driver)),
            repositoryScope = backgroundScope,
            workDispatcher = StandardTestDispatcher(testScheduler),
            platformName = null,
        )
        return repo to storage
    }

    @Test
    fun setterBeforeInitializeKeepsPersistedFilters() = runTest {
        val (repo, storage) = seeded()

        repo.setTopicEnabled(NotificationTopic.ONE_HOUR, true)

        val saved = storage.getState()
        assertEquals(floridaOnly.subscribedAgencies, saved.subscribedAgencies)
        assertEquals(floridaOnly.subscribedLocations, saved.subscribedLocations)
        assertEquals(true, saved.isTopicEnabled(NotificationTopic.ONE_HOUR))
        assertEquals(floridaOnly.subscribedLocations, repo.state.value.subscribedLocations)
    }

    @Test
    fun locationToggleBeforeInitializeKeepsTheOtherPersistedFilters() = runTest {
        val (repo, storage) = seeded()

        repo.setLocationEnabled(NotificationLocation.TEXAS, true)

        val saved = storage.getState()
        assertEquals(setOf("121"), saved.subscribedAgencies)
        assertEquals(
            setOf(NotificationLocation.FLORIDA.id.toString(), NotificationLocation.TEXAS.id.toString()),
            saved.subscribedLocations,
        )
    }
}
