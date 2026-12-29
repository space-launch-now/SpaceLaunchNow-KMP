package me.calebjones.spacelaunchnow.domain.stats

/**
 * The numbers behind a year's sentences, as in Tycho `components/stats/copy.ts` `yearFacts`.
 * The UI writes the words; this holds no text.
 */
data class YearFacts(
    val year: Int,
    val current: Boolean,
    val total: Int,
    val rank: Int,
    val of: Int,
    val previous: YearRow?,
    val countries: List<NamedCount>,
    /** Busiest month (1 to 12) and its count. */
    val month: Pair<Int, Int>?,
    /** Busiest day as a 0-based day of the year, and its count. */
    val day: Pair<Int, Int>?,
    /** Days with a launch; null when the daily counts are missing. */
    val activeDays: Int?
) {
    companion object {
        fun of(model: StatsModel, year: Int, days: List<Int>?): YearFacts {
            val summary = days?.let { StatsMath.daySummary(it) }
            return YearFacts(
                year = year,
                current = year == model.currentYear,
                total = model.row(year)?.total ?: 0,
                rank = StatsMath.rankOf(model.years, year),
                of = model.years.size,
                previous = model.row(year - 1),
                countries = model.countriesOf(year),
                month = StatsMath.busiestMonth(model.monthsOf(year).country.map { it.sum() }),
                day = summary?.busiestIndex?.let { it to summary.busiestCount },
                activeDays = summary?.active
            )
        }
    }
}

/**
 * The gap a year's delta line shows. The current year is set against last year on the same date
 * when [ahead] is known; otherwise against the whole previous year.
 */
data class YearDelta(val diff: Int, val againstYear: Int, val sameDate: Boolean, val wholeYear: Boolean) {
    companion object {
        fun of(row: YearRow, previous: YearRow?, current: Boolean, ahead: Int?): YearDelta? {
            previous ?: return null
            val sameDate = current && ahead != null
            val diff = if (sameDate) ahead!! else row.total - previous.total
            return YearDelta(diff, previous.year, sameDate, wholeYear = current && !sameDate)
        }
    }
}
