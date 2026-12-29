package me.calebjones.spacelaunchnow.data.repository

import me.calebjones.spacelaunchnow.data.model.DataResult
import me.calebjones.spacelaunchnow.domain.model.Launch
import me.calebjones.spacelaunchnow.domain.model.PaginatedResult
import me.calebjones.spacelaunchnow.domain.model.stats.LaunchStats
import me.calebjones.spacelaunchnow.domain.model.stats.YearDays

/**
 * Launch statistics from Terminus (Tasks#2318, a port of the Tycho `/stats/` pages). Each read is
 * stale-while-revalidate: a fresh cache entry, else the network, else the last good copy.
 */
interface LaunchStatsRepository {
    /** The all-years snapshot. An outage with no saved copy is a failure. */
    suspend fun getLaunchStats(forceRefresh: Boolean = false): Result<DataResult<LaunchStats>>

    /**
     * Launches per day of [year]. The current year before the snapshot holds it (the first hours
     * of January) answers with no days.
     */
    suspend fun getYearDays(year: Int, forceRefresh: Boolean = false): Result<DataResult<YearDays>>

    /** The days of [year] (0 is 1 January, UTC) with a crewed orbital launch attempt. */
    suspend fun getYearCrewedDays(year: Int, forceRefresh: Boolean = false): Result<Set<Int>>

    /**
     * One page of the orbital launch attempts of [year] (or of one [month], 1 to 12), oldest first.
     * The filter is the one the statistics count, so the count agrees with the charts.
     */
    suspend fun getYearLaunches(
        year: Int,
        month: Int?,
        offset: Int,
        limit: Int,
        forceRefresh: Boolean = false
    ): Result<PaginatedResult<Launch>>
}
