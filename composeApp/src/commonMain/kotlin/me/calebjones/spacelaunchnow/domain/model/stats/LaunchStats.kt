package me.calebjones.spacelaunchnow.domain.model.stats

/**
 * The launch statistics snapshot from Terminus, decoded. Every count is of orbital launch attempts
 * with a final result. Country keys are launch-site ISO 3166 alpha-2 codes (`??` and `XX`: unknown);
 * provider keys are agency ids as strings, plus `other`.
 */
data class LaunchStats(
    /** ISO 8601 time of the snapshot, or null. */
    val asOf: String?,
    val byYearCountry: Map<Int, Map<String, Int>>,
    val providers: List<StatsProvider>,
    val byYearProvider: Map<Int, Map<String, Int>>,
    val outcomes: List<YearOutcome>,
    val months: Map<Int, List<MonthCounts>>,
    val pace: StatsPace?,
    val firstAttempt: FirstAttempt?
)

data class StatsProvider(val id: Int, val name: String)

data class YearOutcome(val year: Int, val success: Int, val failure: Int, val partialFailure: Int)

/** One month (1 to 12) of a year: counts by country code and by provider key. */
data class MonthCounts(
    val month: Int,
    val countries: Map<String, Int>,
    val providers: Map<String, Int>
)

/** Cumulative launches by day of year: [current] ends at the snapshot day, [previous] holds all of [previousYear]. */
data class StatsPace(
    val year: Int,
    val previousYear: Int,
    val current: List<Int>,
    val previous: List<Int>
)

/** The first launch attempt: ISO date (`1957-10-04`) and the launch slug, if known. */
data class FirstAttempt(val date: String, val slug: String?)

/**
 * Launches per day of one year, 1 January first, up to the day the data reaches. [crewed] holds the
 * days (0 is 1 January) with a crewed launch.
 */
data class YearDays(val year: Int, val counts: List<Int>, val crewed: Set<Int> = emptySet())
