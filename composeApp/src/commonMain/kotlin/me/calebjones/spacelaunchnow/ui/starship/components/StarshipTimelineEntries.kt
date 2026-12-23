package me.calebjones.spacelaunchnow.ui.starship.components

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import me.calebjones.spacelaunchnow.domain.model.Launch

/** Launch rows the tablet timeline shows before the "Show more" button. */
internal const val TABLET_TIMELINE_INITIAL_ROWS = 10

/**
 * One row of the history timeline: a year divider or a launch.
 * The phone path turns each entry into one lazy item; the tablet path draws them in a Column.
 */
internal sealed interface TimelineEntry {
    val key: String

    data class YearHeader(val year: Int, val isFirst: Boolean) : TimelineEntry {
        override val key: String = "starship-year-$year"
    }

    /** [isLast] is true only for the final launch of the whole history, which has no line below it. */
    data class LaunchRow(val launch: Launch, val isLast: Boolean) : TimelineEntry {
        override val key: String = "starship-launch-${launch.id}"
    }
}

/**
 * Groups [launches] by UTC year, in list order, into year headers and launch rows.
 *
 * [maxLaunchRows] caps the number of launch rows. A year header appears only when at least
 * one of its rows is shown. [TimelineEntry.LaunchRow.isLast] reflects the full list, so a
 * capped list still draws its line down to the "Show more" button.
 */
internal fun buildTimelineEntries(
    launches: List<Launch>,
    maxLaunchRows: Int = Int.MAX_VALUE
): List<TimelineEntry> {
    val byYear = launches.groupBy { launch ->
        launch.net?.toLocalDateTime(TimeZone.UTC)?.year ?: 0
    }
    val entries = mutableListOf<TimelineEntry>()
    var rows = 0
    byYear.entries.forEachIndexed { yearIndex, (year, yearLaunches) ->
        if (rows >= maxLaunchRows) return@forEachIndexed
        entries += TimelineEntry.YearHeader(year = year, isFirst = yearIndex == 0)
        val isLastYear = yearIndex == byYear.size - 1
        for ((index, launch) in yearLaunches.withIndex()) {
            if (rows >= maxLaunchRows) break
            entries += TimelineEntry.LaunchRow(
                launch = launch,
                isLast = isLastYear && index == yearLaunches.size - 1
            )
            rows++
        }
    }
    return entries
}
