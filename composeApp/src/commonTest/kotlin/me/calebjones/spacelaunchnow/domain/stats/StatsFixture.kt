package me.calebjones.spacelaunchnow.domain.stats

import me.calebjones.spacelaunchnow.domain.model.stats.FirstAttempt
import me.calebjones.spacelaunchnow.domain.model.stats.LaunchStats
import me.calebjones.spacelaunchnow.domain.model.stats.MonthCounts
import me.calebjones.spacelaunchnow.domain.model.stats.StatsPace
import me.calebjones.spacelaunchnow.domain.model.stats.StatsProvider
import me.calebjones.spacelaunchnow.domain.model.stats.YearOutcome

/**
 * A small snapshot, the same as Tycho `tests/helpers/stats-fixture.ts`: one US launch in every year
 * from 1957 to 2024, with real shapes in the years the tests read. 1967 is the Cold War peak (9),
 * 2025 the busiest year (12), 2026 is under way (7).
 */
internal object StatsFixture {
    private class Year(val countries: Map<String, Int>, val counts: Map<String, Int>, val outcome: Triple<Int, Int, Int>)

    private val SPECIAL = mapOf(
        1957 to Year(mapOf("KZ" to 2, "US" to 1), mapOf("other" to 3), Triple(2, 1, 0)),
        1967 to Year(mapOf("KZ" to 3, "RU" to 3, "US" to 3), mapOf("other" to 9), Triple(7, 1, 1)),
        2025 to Year(
            mapOf("US" to 6, "CN" to 3, "KZ" to 1, "GF" to 1, "??" to 1),
            mapOf("121" to 5, "88" to 3, "147" to 1, "63" to 1, "115" to 1, "other" to 1),
            Triple(11, 1, 0)
        ),
        2026 to Year(mapOf("US" to 4, "CN" to 2, "XX" to 1), mapOf("121" to 4, "88" to 2, "other" to 1), Triple(7, 0, 0))
    )
    private val PLAIN = Year(mapOf("US" to 1), mapOf("other" to 1), Triple(1, 0, 0))

    fun stats(byYearCountry: Map<Int, Map<String, Int>>? = null): LaunchStats {
        val years = 1957..2026
        fun of(year: Int) = SPECIAL[year] ?: PLAIN
        return LaunchStats(
            asOf = "2026-12-22T19:05:57Z",
            byYearCountry = byYearCountry ?: years.associateWith { of(it).countries },
            providers = listOf(
                StatsProvider(121, "SpaceX"),
                StatsProvider(88, "China Aerospace Science and Technology Corporation"),
                StatsProvider(147, "Rocket Lab"),
                StatsProvider(63, "Russian Federal Space Agency (ROSCOSMOS)"),
                StatsProvider(115, "Arianespace")
            ),
            byYearProvider = years.associateWith { of(it).counts },
            outcomes = years.map { YearOutcome(it, of(it).outcome.first, of(it).outcome.second, of(it).outcome.third) },
            months = mapOf(
                2025 to listOf(
                    MonthCounts(1, mapOf("US" to 1, "CN" to 1), mapOf("121" to 1, "88" to 1)),
                    MonthCounts(
                        12,
                        mapOf("US" to 5, "CN" to 2, "KZ" to 1, "GF" to 1, "??" to 1),
                        mapOf("121" to 4, "88" to 2, "147" to 1, "63" to 1, "115" to 1, "other" to 1)
                    )
                )
            ),
            pace = StatsPace(2026, 2025, listOf(1, 3, 7), listOf(2, 5, 6, 12)),
            firstAttempt = FirstAttempt("1957-10-04", "sputnik-1")
        )
    }

    /** Days of 2025: two launches on 1 January, three on 27 February. */
    fun days(length: Int = 365): List<Int> = List(length) { i -> if (i == 0) 2 else if (i == 57) 3 else 0 }
}
