package me.calebjones.spacelaunchnow.domain.sky

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.Instant

/**
 * Reference times from the website's sun tests (Tycho `tests/lib/sun.test.ts`): NOAA General Solar Position values to the
 * minute, local clock at the pad. The tolerance is 2 minutes, as there.
 */
class SunTest {
    private class Site(val name: String, val lat: Double, val lon: Double, val day: String, val utcOffsetHours: Int, val sunrise: Int, val sunset: Int)

    private val sites = listOf(
        Site("Cape Canaveral", 28.5623, -80.5774, "2026-11-29", -5, 6 * 60 + 56, 17 * 60 + 25),
        Site("Vandenberg", 34.632, -120.611, "2026-11-06", -8, 6 * 60 + 27, 17 * 60 + 4),
        Site("Jiuquan", 40.96, 100.298, "2026-11-25", 8, 8 * 60 + 17, 17 * 60 + 53),
    )

    @Test
    fun sunriseAndSunsetMatchNoaaWithinTwoMinutes() {
        for (site in sites) {
            val dayStart = Instant.parse("${site.day}T00:00:00Z").toEpochMilliseconds() - site.utcOffsetHours * 3_600_000L
            val events = Sun.events(dayStart, dayStart + 86_400_000L, site.lat, site.lon)
            val rise = events.first { it.kind == SunEventKind.SUNRISE }
            val set = events.first { it.kind == SunEventKind.SUNSET }
            assertTrue(abs((rise.epochMs - dayStart) / 60_000.0 - site.sunrise) <= 2, "${site.name} sunrise")
            assertTrue(abs((set.epochMs - dayStart) / 60_000.0 - site.sunset) <= 2, "${site.name} sunset")
        }
    }

    @Test
    fun elevationMatchesTheBoards() {
        // Vandenberg 4:46 PM PST on 6 Nov is about +2.6 degrees; Cape Canaveral 10:49 AM EST on 29 Nov is +36.
        assertTrue(abs(Sun.elevation(Instant.parse("2026-11-07T00:46:00Z").toEpochMilliseconds(), 34.632, -120.611) - 2.6) < 0.3)
        assertEquals(36, Sun.wholeDegrees(Sun.elevation(Instant.parse("2026-11-29T15:49:00Z").toEpochMilliseconds(), 28.5623, -80.5774)))
    }

    @Test
    fun polarDayAndNightHaveNoEvents() {
        val june = Instant.parse("2026-06-21T00:00:00Z").toEpochMilliseconds()
        val dec = Instant.parse("2026-12-21T00:00:00Z").toEpochMilliseconds()
        assertEquals(emptyList(), Sun.events(june, june + 86_400_000L, 80.0, 0.0))
        assertEquals(emptyList(), Sun.events(dec, dec + 86_400_000L, 80.0, 0.0))
    }

    @Test
    fun phaseThresholdsFollowTheWebsite() {
        assertEquals(SunPhase.DAYLIGHT, Sun.phase(6.0))
        assertEquals(SunPhase.LOW_SUN, Sun.phase(0.0))
        assertEquals(SunPhase.CIVIL_TWILIGHT, Sun.phase(-3.0))
        assertEquals(SunPhase.NAUTICAL_TWILIGHT, Sun.phase(-9.0))
        assertEquals(SunPhase.ASTRONOMICAL_TWILIGHT, Sun.phase(-15.0))
        assertEquals(SunPhase.NIGHT, Sun.phase(-30.0))
    }

    @Test
    fun skyRampMatchesTheBoardStops() {
        assertEquals(0x669fda, SkyRamp.rgb(39.0))
        assertEquals(0x070b18, SkyRamp.rgb(-18.0))
        assertEquals(0x5193d8, SkyRamp.rgb(89.0))
    }
}
