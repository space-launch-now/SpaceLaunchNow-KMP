package me.calebjones.spacelaunchnow.domain.stats

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.math.ceil

/** Pure chart helpers, a port of Tycho `components/stats/model.ts`. */
object StatsMath {

    /** `12.5` for 1 of 8; 0 when the whole is 0. */
    fun percent(part: Int, whole: Int): Double = if (whole > 0) part * 100.0 / whole else 0.0

    /** The top of a chart scale: a round step above the tallest bar, so its label has room. */
    fun scaleMax(values: List<Int>, step: Int = 50): Int {
        val top = maxOf(0, values.maxOrNull() ?: 0)
        return maxOf(step, (ceil(top * 1.08 / step) * step).toInt())
    }

    /** Gridline values under [max], three at most. */
    fun gridSteps(max: Int): List<Int> {
        val step = when {
            max > 200 -> 100
            max > 100 -> 50
            else -> 25
        }
        return (step until max step step).toList()
    }

    /** 1 is the busiest year. Years with the same count share a rank. */
    fun rankOf(years: List<YearRow>, year: Int): Int {
        val total = years.firstOrNull { it.year == year }?.total ?: 0
        return 1 + years.count { it.total > total }
    }

    /** The year with the most launches; the first of them on a tie. */
    fun busiest(years: List<YearRow>): YearRow? = years.fold(null as YearRow?) { best, y -> if (best == null || y.total > best.total) y else best }

    /** The Cold War peak: the busiest year to 1991. */
    fun coldWarPeak(years: List<YearRow>): YearRow? = busiest(years.filter { it.year <= 1991 })

    fun inRange(years: List<YearRow>, range: StatsRange): List<YearRow> = when (range) {
        StatsRange.ALL -> years
        StatsRange.SINCE_2000 -> years.filter { it.year >= 2000 }
        StatsRange.LAST_10 -> years.takeLast(10)
    }

    /** The step between labelled years when [count] years are in view. */
    fun tickEvery(count: Int): Int = when {
        count > 40 -> 10
        count > 12 -> 5
        else -> 1
    }

    /** Years labelled under the bars: every 10th of many, every 5th of some, each of a few. */
    fun yearTicks(years: List<YearRow>): List<Pair<Int, Int>> {
        val every = tickEvery(years.size)
        return years.mapIndexedNotNull { index, y -> if (y.year % every == 0) y.year to index else null }
    }

    data class DaySummary(val active: Int, val days: Int, val busiestIndex: Int?, val busiestCount: Int)

    fun daySummary(days: List<Int>): DaySummary {
        val top = maxOf(0, days.maxOrNull() ?: 0)
        return DaySummary(days.count { it > 0 }, days.size, if (top > 0) days.indexOf(top) else null, top)
    }

    /** The date of a 0-based day of [year]. */
    fun dateOf(year: Int, index: Int): LocalDate = LocalDate(year, 1, 1).plus(DatePeriod(days = index))

    fun daysInYear(year: Int): Int = if ((year % 4 == 0 && year % 100 != 0) || year % 400 == 0) 366 else 365

    /** The busiest month of 12 totals (1 to 12) with its count, or null when nothing flew. */
    fun busiestMonth(totals: List<Int>): Pair<Int, Int>? {
        val top = maxOf(0, totals.maxOrNull() ?: 0)
        return if (top > 0) (totals.indexOf(top) + 1) to top else null
    }
}

/** The span of years the hub chart shows. */
enum class StatsRange { ALL, SINCE_2000, LAST_10 }

/** How the hub chart stacks each bar. */
enum class StatsGrouping { COUNTRY, PROVIDER }
