package me.calebjones.spacelaunchnow.widgets

import me.calebjones.spacelaunchnow.data.model.NotificationLocation
import me.calebjones.spacelaunchnow.data.model.NotificationState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the app hands the iOS widget (Tasks#2326): the same ids the home list and Android widget use. */
class WidgetFilterSnapshotTest {

    @Test
    fun followAllLaunchesSendsNoFilter() {
        val state = NotificationState(
            followAllLaunches = true,
            subscribedAgencies = setOf("121"),
            subscribedLocations = setOf("12")
        )

        val snapshot = WidgetFilterSnapshot.from(state)

        assertTrue(snapshot.agencyIds.isEmpty())
        assertTrue(snapshot.locationIds.isEmpty())
    }

    @Test
    fun agenciesPassThroughAsIntegers() {
        val state = NotificationState(
            followAllLaunches = false,
            subscribedAgencies = setOf("121"),
            subscribedLocations = emptySet()
        )

        val snapshot = WidgetFilterSnapshot.from(state)

        assertEquals(listOf(121), snapshot.agencyIds)
        assertTrue(snapshot.locationIds.isEmpty())
    }

    @Test
    fun locationsAreExpandedToTheirGroupedIds() {
        val grouped = NotificationLocation.getAll().first { it.getAllIds().size > 1 }
        val state = NotificationState(
            followAllLaunches = false,
            subscribedAgencies = emptySet(),
            subscribedLocations = setOf(grouped.id.toString())
        )

        val snapshot = WidgetFilterSnapshot.from(state)

        assertEquals(grouped.getAllIds().distinct(), snapshot.locationIds)
    }

    @Test
    fun hideTbdFollowsTheSetting() {
        assertTrue(WidgetFilterSnapshot.from(NotificationState(hideTbdLaunches = true)).hideTbd)
        assertEquals(false, WidgetFilterSnapshot.from(NotificationState(hideTbdLaunches = false)).hideTbd)
    }

    @Test
    fun keysMatchTheSwiftReader() {
        // iosApp/LaunchWidget/TerminusLaunchClient.swift repeats these three names.
        assertEquals("widget_filter_agency_ids", WidgetFilterSnapshot.Keys.AGENCY_IDS)
        assertEquals("widget_filter_location_ids", WidgetFilterSnapshot.Keys.LOCATION_IDS)
        assertEquals("widget_filter_hide_tbd", WidgetFilterSnapshot.Keys.HIDE_TBD)
    }
}
