package me.calebjones.spacelaunchnow.domain.stats

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A port of Tycho `tests/stats.model.test.ts` (Tasks#1966) for the KMP statistics (Tasks#2318). */
class StatsModelTest {
    private val model = StatsModel(StatsFixture.stats(), 2026)

    @Test
    fun countsBaikonurAsRussiaKourouAsFranceAndDropsUnknownSites() {
        assertEquals("RU", StatsCountries.countryOf("KZ"))
        assertEquals("FR", StatsCountries.countryOf("GF"))
        assertEquals(listOf(null, null, null), listOf(StatsCountries.countryOf("??"), StatsCountries.countryOf("XX"), StatsCountries.countryOf(null)))
        assertEquals(listOf(1, 2, 3, 4, 5), listOf("US", "KZ", "CN", "GF", "??").map { StatsCountries.toneOf(it) })
    }

    @Test
    fun sumsEachYearAndKeepsUnknownSitesInRestOfWorld() {
        assertEquals(12, model.row(2025)?.total)
        assertEquals(listOf(6, 1, 3, 1, 1), model.row(2025)?.country)
        assertEquals(listOf(4, 0, 2, 0, 1), model.row(2026)?.country)
        assertEquals(model.years.sumOf { it.total }, model.total)
        assertEquals(12, model.row(2025)!!.provider.sum())
    }

    @Test
    fun neverListsAnUnknownSiteAsACountry() {
        assertEquals(listOf("US", "CN", "RU", "FR"), model.countriesOf(2025).map { (it.label as CountLabel.Country).code })
        assertEquals(2, model.countriesOf(2026).size)
        assertEquals(1, model.unknownCountry(2026))
    }

    @Test
    fun namesTheFourBiggestProvidersAndFoldsTheOthers() {
        assertEquals(
            listOf(SeriesLabel.Provider("SpaceX"), SeriesLabel.Provider("CASC"), SeriesLabel.Provider("Rocket Lab"), SeriesLabel.Provider("Roscosmos"), SeriesLabel.EveryoneElse),
            model.providerSeries.map { it.label }
        )
        assertEquals(listOf(5, 3, 1, 1, 2), model.row(2025)?.provider)
        assertEquals(1, model.providersOf(2025).other)
        assertEquals(ProvidersOfYear(emptyList(), 9), model.providersOf(1967))
    }

    @Test
    fun readsTheMonthsIntoBothGroupings() {
        val months = model.monthsOf(2025)
        assertEquals(listOf(1, 0, 1, 0, 0), months.country[0])
        assertEquals(listOf(5, 1, 2, 1, 1), months.country[11])
        assertEquals(listOf(4, 2, 1, 1, 2), months.provider[11])
        assertEquals(model.row(2025)!!.total, months.country.sumOf { it.sum() })
        assertEquals(0, model.monthsOf(1999).country.sumOf { it.sum() })
    }

    @Test
    fun givesAYearTheSnapshotDoesNotHoldZeroLaunchesAndNoPace() {
        val newYear = StatsModel(StatsFixture.stats(), 2027)
        assertEquals(0, newYear.row(2027)?.total)
        assertNull(newYear.pace())
        assertTrue(newYear.complete)
    }

    @Test
    fun isIncompleteWhenAPastYearIsEmpty() {
        val rows = (1957..2026).associateWith { if (it == 1990) emptyMap() else mapOf("US" to 1) }
        assertFalse(StatsModel(StatsFixture.stats(byYearCountry = rows), 2026).complete)
    }

    @Test
    fun comparesThePaceOnTheSameDate() {
        val pace = model.pace()!!
        assertEquals(7, pace.total)
        assertEquals(6, pace.sameDate)
        assertEquals(1, pace.ahead)
        assertEquals(12, pace.previousTotal)
    }

    @Test
    fun worksOutTheSuccessRateFromFullSuccesses() {
        val row = model.outcomes().first { it.year == 1967 }
        assertEquals(OutcomeRow(1967, 7, 1, 1, 7 * 100.0 / 9), row)
    }

    @Test
    fun ranksAndFindsTheRecords() {
        assertEquals(1, StatsMath.rankOf(model.years, 2025))
        assertEquals(2, StatsMath.rankOf(model.years, 1967))
        assertEquals(2025, StatsMath.busiest(model.years)?.year)
        assertEquals(1967, StatsMath.coldWarPeak(model.years)?.year)
    }

    @Test
    fun measuresTheChangeOnTheYearBefore() {
        val last = model.row(2025)!!
        val now = model.row(2026)!!
        assertEquals(YearDelta(11, 2024, sameDate = false, wholeYear = false), YearDelta.of(last, model.row(2024), false, null))
        assertNull(YearDelta.of(last, null, false, null))
        assertEquals(YearDelta(-14, 2025, sameDate = true, wholeYear = false), YearDelta.of(now, last, true, -14))
        assertEquals(YearDelta(-5, 2025, sameDate = false, wholeYear = true), YearDelta.of(now, last, true, null))
    }

    @Test
    fun scalesAndLabelsTheYears() {
        assertEquals(350, StatsMath.scaleMax(listOf(324)))
        assertEquals(50, StatsMath.scaleMax(emptyList()))
        assertEquals(listOf(100, 200, 300), StatsMath.gridSteps(350))
        assertEquals(2000, StatsMath.inRange(model.years, StatsRange.SINCE_2000).first().year)
        assertEquals((2017..2026).toList(), StatsMath.inRange(model.years, StatsRange.LAST_10).map { it.year })
        assertEquals(listOf(1960, 1970, 1980, 1990, 2000, 2010, 2020), StatsMath.yearTicks(model.years).map { it.first })
    }

    @Test
    fun readsTheDays() {
        assertEquals(StatsMath.DaySummary(active = 2, days = 365, busiestIndex = 57, busiestCount = 3), StatsMath.daySummary(StatsFixture.days()))
        assertEquals(LocalDate(2025, 2, 27), StatsMath.dateOf(2025, 57))
        assertEquals(LocalDate(2024, 2, 29), StatsMath.dateOf(2024, 59))
        assertEquals(listOf(366, 365), listOf(StatsMath.daysInYear(2024), StatsMath.daysInYear(2025)))
        assertNull(StatsMath.daySummary(emptyList()).busiestIndex)
    }

    @Test
    fun gathersTheYearFacts() {
        val facts = YearFacts.of(model, 2025, StatsFixture.days())
        assertEquals(12, facts.total)
        assertEquals(1, facts.rank)
        assertEquals(70, facts.of)
        assertEquals(12 to 10, facts.month)
        assertEquals(57 to 3, facts.day)
        assertEquals(2, facts.activeDays)
        assertTrue(YearFacts.of(model, 2026, null).current)
    }
}
