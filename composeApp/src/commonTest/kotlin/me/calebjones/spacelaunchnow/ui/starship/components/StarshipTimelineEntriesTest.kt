package me.calebjones.spacelaunchnow.ui.starship.components

import kotlinx.datetime.Instant
import me.calebjones.spacelaunchnow.domain.model.Launch
import me.calebjones.spacelaunchnow.ui.preview.PreviewData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StarshipTimelineEntriesTest {

    private fun launch(id: String, net: String?): Launch =
        PreviewData.domainLaunchSpaceX.copy(id = id, net = net?.let { Instant.parse(it) })

    private val history = listOf(
        launch("a", "2025-03-01T00:00:00Z"),
        launch("b", "2025-01-01T00:00:00Z"),
        launch("c", "2024-06-01T00:00:00Z"),
        launch("d", null)
    )

    @Test
    fun emptyListHasNoEntries() {
        assertEquals(emptyList(), buildTimelineEntries(emptyList()))
    }

    @Test
    fun groupsByYearWithStableKeys() {
        val keys = buildTimelineEntries(history).map { it.key }
        assertEquals(
            listOf(
                "starship-year-2025", "starship-launch-a", "starship-launch-b",
                "starship-year-2024", "starship-launch-c",
                "starship-year-0", "starship-launch-d"
            ),
            keys
        )
    }

    @Test
    fun onlyFirstYearIsFirstAndOnlyFinalLaunchIsLast() {
        val entries = buildTimelineEntries(history)
        val headers = entries.filterIsInstance<TimelineEntry.YearHeader>()
        assertEquals(listOf(true, false, false), headers.map { it.isFirst })
        val rows = entries.filterIsInstance<TimelineEntry.LaunchRow>()
        assertEquals(listOf(false, false, false, true), rows.map { it.isLast })
    }

    @Test
    fun capLimitsRowsAndDropsEmptyYears() {
        val entries = buildTimelineEntries(history, maxLaunchRows = 2)
        assertEquals(
            listOf("starship-year-2025", "starship-launch-a", "starship-launch-b"),
            entries.map { it.key }
        )
        // Capped list still draws its line down to the "Show more" button.
        assertTrue(entries.filterIsInstance<TimelineEntry.LaunchRow>().none { it.isLast })
    }

    @Test
    fun capInsideAYearKeepsThatYearHeader() {
        val entries = buildTimelineEntries(history, maxLaunchRows = 3)
        assertEquals(
            listOf(
                "starship-year-2025", "starship-launch-a", "starship-launch-b",
                "starship-year-2024", "starship-launch-c"
            ),
            entries.map { it.key }
        )
    }

    @Test
    fun capLargerThanListChangesNothing() {
        assertEquals(buildTimelineEntries(history), buildTimelineEntries(history, maxLaunchRows = 50))
    }
}
