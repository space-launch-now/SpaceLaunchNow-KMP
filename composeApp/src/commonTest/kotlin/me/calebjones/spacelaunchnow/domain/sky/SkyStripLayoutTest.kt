package me.calebjones.spacelaunchnow.domain.sky

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.Instant

class SkyStripLayoutTest {
    private val min = 60_000L
    private val hour = 60 * min
    private fun ms(iso: String) = Instant.parse(iso).toEpochMilliseconds()

    // Cape Canaveral; 29 Nov 2026 sunrise 6:56 AM EST (11:56Z), sunset 5:25 PM EST (22:25Z).
    private val lat = 28.5623
    private val lon = -80.5774
    private val longAgo = ms("2020-01-01T00:00:00Z")

    @Test
    fun shortWindowSpansSixHoursCentredOnTheWindow() {
        val open = ms("2026-11-29T15:00:00Z")
        val l = SkyStrip.layout(open, open + 30 * min, open, longAgo, lat, lon)
        assertEquals(6 * hour, l.spanEndMs - l.spanStartMs)
        assertEquals((l.boxStart + l.boxEnd) / 2, 0.5f, 0.0001f)
    }

    @Test
    fun anEightyMinuteWindowAddsTwoAndAHalfHoursEitherSide() {
        val open = ms("2026-11-29T15:00:00Z")
        val l = SkyStrip.layout(open, open + 80 * min, open, longAgo, lat, lon)
        assertEquals(6 * hour + 20 * min, l.spanEndMs - l.spanStartMs)
    }

    @Test
    fun longWindowAddsTwoAndAHalfHoursEitherSide() {
        val open = ms("2026-11-29T15:00:00Z")
        val l = SkyStrip.layout(open, open + 4 * hour, open, longAgo, lat, lon)
        assertEquals(9 * hour, l.spanEndMs - l.spanStartMs)
        assertEquals(2.5f / 9f, l.boxStart, 0.0001f)
    }

    @Test
    fun timesMergeUnderAThirdAndSplitAbove() {
        val open = ms("2026-11-29T15:00:00Z")
        assertTrue(SkyStrip.layout(open, open + 80 * min, open, longAgo, lat, lon).timesMerged)
        assertFalse(SkyStrip.layout(open, open + 4 * hour, open, longAgo, lat, lon).timesMerged)
    }

    @Test
    fun t0TickOnlyWhenT0IsInsideTheWindowAndNotItsOpen() {
        val open = ms("2026-11-29T15:00:00Z")
        val close = open + 80 * min
        assertNull(SkyStrip.layout(open, close, open, longAgo, lat, lon).t0)
        assertNotNull(SkyStrip.layout(open, close, open + 30 * min, longAgo, lat, lon).t0)
        assertNull(SkyStrip.layout(open, close, close + hour, longAgo, lat, lon).t0)
        assertNull(SkyStrip.layout(open, open, open, longAgo, lat, lon).t0)
    }

    @Test
    fun anOpenWindowShowsNowAndTimeLeftInsteadOfT0() {
        val open = ms("2026-11-29T15:00:00Z")
        val l = SkyStrip.layout(open, open + 80 * min, open + 30 * min, open + 26 * min, lat, lon)
        assertNull(l.t0)
        assertNotNull(l.now)
        assertEquals(54 * min, l.msLeft)
    }

    @Test
    fun instantaneousWindowIsOneLine() {
        val t = ms("2026-11-30T03:00:00Z")
        val l = SkyStrip.layout(t, t, t, t, lat, lon)
        assertTrue(l.instantaneous)
        assertEquals(l.boxStart, l.boxEnd)
        assertNull(l.now)
    }

    @Test
    fun captionNamesASunsetInsideTheWindow() {
        val open = ms("2026-11-29T22:00:00Z")
        val caption = SkyStrip.layout(open, open + hour, open, longAgo, lat, lon).caption
        assertIs<SkyCaption.Event>(caption)
        assertEquals(SunEventKind.SUNSET, caption.event.kind)
        assertEquals(EventPlace.INSIDE, caption.where)
    }

    @Test
    fun captionGivesTheLightAtT0WhenNoSunEventIsNear() {
        val day = SkyStrip.layout(ms("2026-11-29T15:00:00Z"), ms("2026-11-29T16:20:00Z"), null, longAgo, lat, lon).caption
        assertEquals(SkyCaption.AtT0(SunPhase.DAYLIGHT, 31), day)
        val night = SkyStrip.layout(ms("2026-11-30T05:00:00Z"), ms("2026-11-30T05:00:00Z"), null, longAgo, lat, lon).caption
        assertIs<SkyCaption.AtT0>(night)
        assertEquals(SunPhase.NIGHT, night.phase)
        assertTrue(night.elevationDeg < -18)
    }

    @Test
    fun noCoordinatesMeansNoSky() {
        val open = ms("2026-11-29T15:00:00Z")
        val l = SkyStrip.layout(open, open + hour, open, longAgo, null, null)
        assertTrue(l.sky.isEmpty())
        assertTrue(l.sunMarks.isEmpty())
        assertNull(l.caption)
    }

    @Test
    fun sunMarksSitWhereTheSunCrossesTheHorizon() {
        val open = ms("2026-11-29T12:00:00Z")
        val l = SkyStrip.layout(open, open + hour, open, longAgo, lat, lon)
        assertEquals(1, l.sunMarks.size)
        assertTrue(l.sunMarks[0] < l.boxStart)
    }
}
