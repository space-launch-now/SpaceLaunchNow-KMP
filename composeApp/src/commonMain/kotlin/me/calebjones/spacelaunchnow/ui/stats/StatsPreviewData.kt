package me.calebjones.spacelaunchnow.ui.stats

import me.calebjones.spacelaunchnow.domain.model.stats.FirstAttempt
import me.calebjones.spacelaunchnow.domain.model.stats.LaunchStats
import me.calebjones.spacelaunchnow.domain.model.stats.MonthCounts
import me.calebjones.spacelaunchnow.domain.model.stats.StatsPace
import me.calebjones.spacelaunchnow.domain.model.stats.StatsProvider
import me.calebjones.spacelaunchnow.domain.model.stats.YearOutcome
import me.calebjones.spacelaunchnow.domain.stats.StatsModel

/** A made-up snapshot for previews only: a shape like the real history, not its numbers. */
internal object StatsPreviewData {
    private const val LAST = 2026

    private fun countries(year: Int): Map<String, Int> {
        val t = year - 1957
        val us = when {
            year < 1970 -> 20 + t * 4
            year < 2015 -> 25
            else -> 25 + (year - 2015) * 14
        }
        val ru = when {
            year < 1990 -> 10 + minOf(t, 20) * 4
            else -> maxOf(17, 60 - (year - 1990) * 2)
        }
        val cn = if (year < 1975) 0 else minOf(95, (year - 1975) * 2)
        return mapOf("US" to us, "RU" to ru, "CN" to cn, "GF" to if (year > 1980) 8 else 0, "JP" to if (year > 1970) 3 else 0)
    }

    private val years = 1957..LAST

    val stats = LaunchStats(
        asOf = "2026-12-20T12:00:00Z",
        byYearCountry = years.associateWith { countries(it) },
        providers = listOf(StatsProvider(121, "SpaceX"), StatsProvider(88, "CASC"), StatsProvider(147, "Rocket Lab"), StatsProvider(63, "Roscosmos")),
        byYearProvider = years.associateWith { y ->
            val c = countries(y)
            mapOf("121" to if (y > 2010) c.getValue("US") - 15 else 0, "88" to c.getValue("CN"), "63" to c.getValue("RU"), "other" to 23)
        },
        outcomes = years.map { YearOutcome(it, countries(it).values.sum() - 3, 2, 1) },
        months = mapOf(LAST to (1..12).map { m -> MonthCounts(m, mapOf("US" to 10 + m % 4, "CN" to 7 + m % 3, "RU" to 1), mapOf("121" to 9, "88" to 7, "other" to 3)) }),
        pace = StatsPace(LAST, LAST - 1, (1..354).map { it * 288 / 354 }, (1..365).map { it * 324 / 365 }),
        firstAttempt = FirstAttempt("1957-10-04", "sputnik-1")
    )

    val model = StatsModel(stats, LAST)

    val days: List<Int> = List(354) { i -> listOf(0, 1, 0, 2, 1, 0, 3, 1)[i % 8] }
}
