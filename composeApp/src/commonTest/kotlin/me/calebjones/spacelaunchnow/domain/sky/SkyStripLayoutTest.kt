package me.calebjones.spacelaunchnow.domain.sky

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone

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
        val l = SkyStrip.layout(open, open + 30 * min, open, longAgo)
        assertEquals(6 * hour, l.spanEndMs - l.spanStartMs)
        assertEquals((l.boxStart + l.boxEnd) / 2, 0.5f, 0.0001f)
    }

    @Test
    fun anEightyMinuteWindowAddsTwoAndAHalfHoursEitherSide() {
        val open = ms("2026-11-29T15:00:00Z")
        val l = SkyStrip.layout(open, open + 80 * min, open, longAgo)
        assertEquals(6 * hour + 20 * min, l.spanEndMs - l.spanStartMs)
    }

    @Test
    fun longWindowAddsTwoAndAHalfHoursEitherSide() {
        val open = ms("2026-11-29T15:00:00Z")
        val l = SkyStrip.layout(open, open + 4 * hour, open, longAgo)
        assertEquals(9 * hour, l.spanEndMs - l.spanStartMs)
        assertEquals(2.5f / 9f, l.boxStart, 0.0001f)
    }

    @Test
    fun timesMergeUnderAThirdAndSplitAbove() {
        val open = ms("2026-11-29T15:00:00Z")
        assertTrue(SkyStrip.layout(open, open + 80 * min, open, longAgo).timesMerged)
        assertFalse(SkyStrip.layout(open, open + 4 * hour, open, longAgo).timesMerged)
    }

    @Test
    fun t0TickOnlyWhenT0IsInsideTheWindowAndNotItsOpen() {
        val open = ms("2026-11-29T15:00:00Z")
        val close = open + 80 * min
        assertNull(SkyStrip.layout(open, close, open, longAgo).t0)
        assertNotNull(SkyStrip.layout(open, close, open + 30 * min, longAgo).t0)
        assertNull(SkyStrip.layout(open, close, close + hour, longAgo).t0)
        assertNull(SkyStrip.layout(open, open, open, longAgo).t0)
    }

    @Test
    fun anOpenWindowShowsNowAndTimeLeftInsteadOfT0() {
        val open = ms("2026-11-29T15:00:00Z")
        val l = SkyStrip.layout(open, open + 80 * min, open + 30 * min, open + 26 * min)
        assertNull(l.t0)
        assertNotNull(l.now)
        assertEquals(54 * min, l.msLeft)
    }

    @Test
    fun instantaneousWindowIsOneLine() {
        val t = ms("2026-11-30T03:00:00Z")
        val l = SkyStrip.layout(t, t, t, t)
        assertTrue(l.instantaneous)
        assertEquals(l.boxStart, l.boxEnd)
        assertNull(l.now)
    }

    @Test
    fun captionNamesASunsetInsideTheWindow() {
        val open = ms("2026-11-29T22:00:00Z")
        val caption = SkyStrip.sun(open, open + hour, open, lat, lon).caption
        assertIs<SkyCaption.Event>(caption)
        assertEquals(SunEventKind.SUNSET, caption.event.kind)
        assertEquals(EventPlace.INSIDE, caption.where)
    }

    @Test
    fun captionGivesTheLightAtT0WhenNoSunEventIsNear() {
        val day = SkyStrip.sun(ms("2026-11-29T15:00:00Z"), ms("2026-11-29T16:20:00Z"), null, lat, lon).caption
        assertEquals(SkyCaption.AtT0(SunPhase.DAYLIGHT, 31), day)
        val night = SkyStrip.sun(ms("2026-11-30T05:00:00Z"), ms("2026-11-30T05:00:00Z"), null, lat, lon).caption
        assertIs<SkyCaption.AtT0>(night)
        assertEquals(SunPhase.NIGHT, night.phase)
        assertTrue(night.elevationDeg < -18)
    }

    @Test
    fun aCloseBeforeTheOpenIsPutInOrder() {
        val open = ms("2026-11-29T15:00:00Z")
        val l = SkyStrip.layout(open + hour, open, null, longAgo)
        assertEquals(open, l.windowStartMs)
        assertEquals(hour, l.lengthMs)
        assertTrue(l.boxStart < l.boxEnd)
    }

    @Test
    fun sunMarksSitWhereTheSunCrossesTheHorizon() {
        val open = ms("2026-11-29T12:00:00Z")
        val marks = SkyStrip.sun(open, open + hour, open, lat, lon).sunMarks
        assertEquals(1, marks.size)
        assertTrue(marks[0] < SkyStrip.layout(open, open + hour, open, longAgo).boxStart)
    }

    @Test
    fun hourMarksFallOnWholeEvenHoursInsideTheStrip() {
        val open = ms("2026-11-29T15:00:00Z")
        val l = SkyStrip.layout(open, open + 80 * min, open, longAgo)
        val marks = SkyStrip.hourMarks(l.spanStartMs, l.spanEndMs, TimeZone.of("America/New_York"))
        // Span 7:20 AM to 1:40 PM Eastern: 8, 10 and 12, every 2 h.
        assertEquals(listOf("2026-11-29T13:00:00Z", "2026-11-29T15:00:00Z", "2026-11-29T17:00:00Z").map(::ms), marks.map { it.first })
        assertTrue(marks.all { it.second in 0.04f..0.96f })
    }

    @Test
    fun longStripsSpaceTheHoursWider() {
        val open = ms("2026-11-29T12:00:00Z")
        val l = SkyStrip.layout(open, open + 6 * hour, open, longAgo)
        val marks = SkyStrip.hourMarks(l.spanStartMs, l.spanEndMs, TimeZone.UTC)
        assertTrue(marks.zipWithNext().all { (a, b) -> b.first - a.first == 3 * hour })
    }

    @Test
    fun starsFadeInFromTwilightToNight() {
        assertEquals(0f, SkyStrip.nightness(10.0))
        assertEquals(0f, SkyStrip.nightness(-6.0))
        assertEquals(0.5f, SkyStrip.nightness(-12.0), 0.0001f)
        assertEquals(1f, SkyStrip.nightness(-40.0))
        val t = ms("2026-11-30T05:00:00Z")
        assertTrue(SkyStrip.sun(t, t, t, lat, lon).night.all { it == 1f })
    }
}
