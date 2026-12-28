package me.calebjones.spacelaunchnow.domain.stats

import me.calebjones.spacelaunchnow.domain.model.stats.LaunchStats

const val FIRST_STATS_YEAR = 1957

/** One year: its total and the counts of the five country groups and of the provider groups. */
data class YearRow(
    val year: Int,
    val total: Int,
    val country: List<Int>,
    val provider: List<Int>
)

/** One year's months (12 rows, January first) in both groupings. */
data class YearMonths(
    val country: List<List<Int>>,
    val provider: List<List<Int>>
)

/** A series of a stacked chart. */
sealed interface SeriesLabel {
    data class Country(val group: CountryGroup) : SeriesLabel
    data class Provider(val name: String) : SeriesLabel
    data object EveryoneElse : SeriesLabel
}

data class Series(val label: SeriesLabel, val tone: Int)

/** What a row of a ranked list names. A [Country] with a [year] to 1991 shows Russia as the Soviet Union. */
sealed interface CountLabel {
    data class Country(val code: String, val year: Int? = null) : CountLabel
    data class Provider(val name: String) : CountLabel
    data object EveryoneElse : CountLabel
    data object UnknownSite : CountLabel
}

data class NamedCount(val label: CountLabel, val count: Int, val tone: Int)

/** A row of the by-country table: launches in the year, the year before, and since 1957. */
data class CountryRow(val code: String, val year: Int, val previous: Int, val all: Int)

data class ProviderCount(val name: String, val count: Int)

data class ProvidersOfYear(val named: List<ProviderCount>, val other: Int)

/** Outcomes of a year with a launch; [rate] is the share that reached orbit in full, 0 to 100. */
data class OutcomeRow(val year: Int, val success: Int, val partial: Int, val failure: Int, val rate: Double)

/** This year's cumulative count against last year's. [ahead] is the gap on the same date. */
data class PaceSummary(
    val current: List<Int>,
    val previous: List<Int>,
    val sameDate: Int,
    val ahead: Int,
    val total: Int,
    val previousTotal: Int
)

/**
 * Maps the statistics snapshot to what the screens draw. Pure, a port of Tycho
 * `components/stats/build.ts`. [currentYear] closes the list: a year the snapshot does not hold
 * yet (New Year's Day) has zero launches.
 */
class StatsModel(val stats: LaunchStats, val currentYear: Int) {

    val providerSeries: List<Series>
    private val topProviders: List<String>
    val years: List<YearRow>

    init {
        fun allTime(id: String) = stats.byYearProvider.values.sumOf { it[id] ?: 0 }
        val ranked = stats.providers
            .map { Triple(it.id.toString(), providerName(it.id, it.name), allTime(it.id.toString())) }
            .sortedByDescending { it.third }
        val top = ranked.take(TOP_PROVIDERS)
        topProviders = top.map { it.first }
        providerSeries = top.mapIndexed { i, p -> Series(SeriesLabel.Provider(p.second), i + 1) } +
            Series(SeriesLabel.EveryoneElse, 5)
        years = (FIRST_STATS_YEAR..currentYear).map { year ->
            val country = MutableList(5) { 0 }
            for ((code, n) in stats.byYearCountry[year].orEmpty()) country[StatsCountries.groupOf(code).ordinal] += n
            val provider = MutableList(providerSeries.size) { 0 }
            for ((id, n) in stats.byYearProvider[year].orEmpty()) provider[providerGroup(id)] += n
            YearRow(year, country.sum(), country, provider)
        }
    }

    private fun providerGroup(id: String): Int = topProviders.indexOf(id).let { if (it < 0) topProviders.size else it }

    val total: Int get() = years.sumOf { it.total }

    fun row(year: Int): YearRow? = years.getOrNull(year - FIRST_STATS_YEAR)

    /** True when every past year has a launch. A partial snapshot (staging) shows as such. */
    val complete: Boolean get() = years.all { it.total > 0 || it.year == currentYear }

    /** The countries that launched in a year, busiest first. */
    fun countriesOf(year: Int): List<NamedCount> =
        StatsCountries.fold(stats.byYearCountry[year].orEmpty()).entries
            .sortedByDescending { it.value }
            .map { NamedCount(CountLabel.Country(it.key, year), it.value, StatsCountries.toneOf(it.key)) }

    /** Launches whose site has no known country. */
    fun unknownCountry(year: Int): Int =
        stats.byYearCountry[year].orEmpty().entries.sumOf { (code, n) -> if (StatsCountries.countryOf(code) == null) n else 0 }

    /** Every country that has launched, ordered by [year], then by all time. */
    fun countryTable(year: Int): List<CountryRow> {
        val now = StatsCountries.fold(stats.byYearCountry[year].orEmpty())
        val before = StatsCountries.fold(stats.byYearCountry[year - 1].orEmpty())
        val all = LinkedHashMap<String, Int>()
        for (counts in stats.byYearCountry.values) {
            for ((code, n) in StatsCountries.fold(counts)) all[code] = (all[code] ?: 0) + n
        }
        return all.map { (code, n) -> CountryRow(code, now[code] ?: 0, before[code] ?: 0, n) }
            .sortedWith(compareByDescending<CountryRow> { it.year }.thenByDescending { it.all })
    }

    /** The named providers of a year, busiest first, and the launches of everyone else. */
    fun providersOf(year: Int): ProvidersOfYear {
        val counts = stats.byYearProvider[year].orEmpty()
        val named = stats.providers
            .map { ProviderCount(providerName(it.id, it.name), counts[it.id.toString()] ?: 0) }
            .filter { it.count > 0 }
            .sortedByDescending { it.count }
        return ProvidersOfYear(named, maxOf(0, counts.values.sum() - named.sumOf { it.count }))
    }

    fun monthsOf(year: Int): YearMonths {
        val country = List(12) { MutableList(5) { 0 } }
        val provider = List(12) { MutableList(providerSeries.size) { 0 } }
        for (m in stats.months[year].orEmpty()) {
            val c = country.getOrNull(m.month - 1) ?: continue
            val p = provider[m.month - 1]
            for ((code, n) in m.countries) c[StatsCountries.groupOf(code).ordinal] += n
            for ((id, n) in m.providers) p[providerGroup(id)] += n
        }
        return YearMonths(country, provider)
    }

    fun outcomes(): List<OutcomeRow> = stats.outcomes
        .mapNotNull { r ->
            val attempts = r.success + r.partialFailure + r.failure
            if (attempts > 0) OutcomeRow(r.year, r.success, r.partialFailure, r.failure, r.success * 100.0 / attempts) else null
        }
        .sortedBy { it.year }

    /** Null when the snapshot still holds the year before. */
    fun pace(): PaceSummary? {
        val p = stats.pace ?: return null
        if (p.year != currentYear || p.current.isEmpty() || p.previous.isEmpty()) return null
        val total = p.current.last()
        val sameDate = p.previous[minOf(p.current.size, p.previous.size) - 1]
        return PaceSummary(p.current, p.previous, sameDate, total - sameDate, total, p.previous.last())
    }

    companion object {
        const val TOP_PROVIDERS = 4

        /** Provider names as the charts write them; the API sends some in full. */
        private val PROVIDER_SHORT = mapOf(88 to "CASC", 63 to "Roscosmos", 31 to "ISRO")

        fun providerName(id: Int, name: String): String = PROVIDER_SHORT[id] ?: name
    }
}
