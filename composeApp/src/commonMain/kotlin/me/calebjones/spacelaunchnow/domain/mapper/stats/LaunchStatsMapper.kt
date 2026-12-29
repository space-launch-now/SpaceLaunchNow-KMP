package me.calebjones.spacelaunchnow.domain.mapper.stats

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import me.calebjones.spacelaunchnow.api.stats.LaunchStatsDto
import me.calebjones.spacelaunchnow.api.stats.LaunchStatsYearDto
import me.calebjones.spacelaunchnow.domain.model.stats.FirstAttempt
import me.calebjones.spacelaunchnow.domain.model.stats.LaunchStats
import me.calebjones.spacelaunchnow.domain.model.stats.MonthCounts
import me.calebjones.spacelaunchnow.domain.model.stats.StatsPace
import me.calebjones.spacelaunchnow.domain.model.stats.StatsProvider
import me.calebjones.spacelaunchnow.domain.model.stats.YearDays
import me.calebjones.spacelaunchnow.domain.model.stats.YearOutcome

/**
 * True when the snapshot can be drawn. A `failed: true` body, or one without its tables, is an
 * outage: the caller then keeps its last good copy.
 */
internal fun LaunchStatsDto.isUsable(): Boolean =
    !failed && !byYearCountry?.rows.isNullOrEmpty() && byYearProvider != null &&
        byYearOutcome != null && byYearMonth != null && pace != null

internal fun LaunchStatsDto.toDomain(): LaunchStats {
    val monthDto = byYearMonth
    val countryLegend = monthDto?.countries.orEmpty()
    val providerLegend = monthDto?.providers.orEmpty().map { it.keyText() }
    return LaunchStats(
        asOf = asOf,
        byYearCountry = byYearCountry?.rows.orEmpty().associate { it.year to it.countries },
        providers = byYearProvider?.providers.orEmpty().map { StatsProvider(it.id, it.name) },
        byYearProvider = byYearProvider?.rows.orEmpty().associate { it.year to it.counts },
        outcomes = byYearOutcome?.rows.orEmpty().map { YearOutcome(it.year, it.success, it.failure, it.partialFailure) },
        months = monthDto?.rows?.let { decodeMonths(it, countryLegend, providerLegend) }.orEmpty(),
        pace = pace?.let { StatsPace(it.year, it.previousYear ?: (it.year - 1), it.current, it.previous) },
        firstAttempt = records?.firstAttempt?.let { FirstAttempt(it.date, it.slug) }
    )
}

/** Days up to the snapshot date; a day after `as_of` is not counted yet. */
internal fun LaunchStatsYearDto.toDomain(year: Int): YearDays {
    val last = asOf?.take(10)
    val days = days.orEmpty().filter { last == null || it.date <= last }.map { it.count }
    return YearDays(year, days)
}

private fun JsonElement.keyText(): String = (this as? JsonPrimitive)?.content ?: toString()

private fun JsonElement.intAt(index: Int): Int? = ((this as? JsonArray)?.getOrNull(index) as? JsonPrimitive)?.intOrNull

/** `[[year, [[month, [i, n, ...], [i, n, ...]], ...]], ...]` to months by year. Malformed parts are skipped. */
private fun decodeMonths(rows: JsonArray, countries: List<String>, providers: List<String>): Map<Int, List<MonthCounts>> =
    rows.mapNotNull { row ->
        val year = row.intAt(0) ?: return@mapNotNull null
        val months = ((row as JsonArray).getOrNull(1) as? JsonArray).orEmpty().mapNotNull { m ->
            val month = m.intAt(0) ?: return@mapNotNull null
            val parts = m as JsonArray
            MonthCounts(
                month = month,
                countries = pairs(parts.getOrNull(1), countries),
                providers = pairs(parts.getOrNull(2), providers)
            )
        }
        year to months
    }.toMap()

private fun pairs(element: JsonElement?, legend: List<String>): Map<String, Int> {
    val flat = (element as? JsonArray)?.mapNotNull { runCatching { it.jsonPrimitive.intOrNull }.getOrNull() } ?: return emptyMap()
    val out = LinkedHashMap<String, Int>()
    var i = 0
    while (i + 1 < flat.size) {
        val key = legend.getOrNull(flat[i])
        if (key != null) out[key] = (out[key] ?: 0) + flat[i + 1]
        i += 2
    }
    return out
}
