package me.calebjones.spacelaunchnow.domain.sky

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/** What the caption under the strip says (option E1, Tasks#1821). */
sealed interface SkyCaption {
    /** The light at T-0: "Daylight at T-0 · sun 21° up", "Night · sun 52° below". */
    data class AtT0(val phase: SunPhase, val elevationDeg: Int) : SkyCaption

    /** A sunrise or sunset inside the window, or within an hour of it. */
    data class Event(val event: SunEvent, val where: EventPlace) : SkyCaption
}

enum class EventPlace { INSIDE, BEFORE, AFTER }

/**
 * Where everything sits on the sky strip, as fractions of its width (0 = left edge, 1 = right edge). Pure, so tested.
 * The window is put in order here: a close before the open (bad data) is swapped, so nothing reads backwards.
 *
 * @property t0 the T-0 tick, only when T-0 is inside the window and is not its open
 * @property now the live tick, only while the window is open; it replaces T-0
 * @property timesMerged the open and close times read as one range centred under the box
 */
data class SkyStripLayout(
    val windowStartMs: Long,
    val windowEndMs: Long,
    val spanStartMs: Long,
    val spanEndMs: Long,
    val boxStart: Float,
    val boxEnd: Float,
    val instantaneous: Boolean,
    val t0: Float?,
    val now: Float?,
    val timesMerged: Boolean,
    /** Milliseconds left in the open window, or null when it is not open. */
    val msLeft: Long?,
) {
    val lengthMs: Long get() = windowEndMs - windowStartMs
}

/**
 * The sun on the strip, apart from the layout because it changes only with the window and the pad, not each minute.
 *
 * @property sky the sky colours across the strip, left to right, as 0xRRGGBB
 * @property sunMarks sunrise and sunset inside the span, as fractions: the dashed lines
 * @property night how dark the sky is at each sky sample, 0 (sun 6° below or higher) to 1 (18° below): the stars' strength
 */
data class SkyStripSun(val sky: List<Int>, val sunMarks: List<Float>, val caption: SkyCaption, val night: List<Float>)

object SkyStrip {
    const val PAD_MS = 150 * 60_000L
    const val MIN_SPAN_MS = 6 * 60 * 60_000L
    const val SKY_SAMPLES = 61
    private const val MINUTE_MS = 60_000L
    private const val EVENT_NEAR_MINUTES = 60
    private const val HOUR_MS = 60 * MINUTE_MS
    private const val EDGE = 0.04f

    /** The window plus 2.5 h either side, and at least 6 h, centred on the window: start and end of the strip. */
    private fun span(start: Long, end: Long): Pair<Long, Long> {
        val length = end - start
        val span = maxOf(length + 2 * PAD_MS, MIN_SPAN_MS)
        val spanStart = start + length / 2 - span / 2
        return spanStart to spanStart + span
    }

    private fun fraction(ms: Long, spanStart: Long, spanEnd: Long) =
        ((ms - spanStart).toDouble() / (spanEnd - spanStart)).toFloat().coerceIn(0f, 1f)

    /** @param netMs T-0; when it is outside the window it is not drawn */
    fun layout(windowStartMs: Long, windowEndMs: Long, netMs: Long?, nowMs: Long): SkyStripLayout {
        val start = minOf(windowStartMs, windowEndMs)
        val end = maxOf(windowStartMs, windowEndMs)
        val length = end - start
        val (spanStart, spanEnd) = span(start, end)
        fun at(ms: Long) = fraction(ms, spanStart, spanEnd)

        val instantaneous = length < MINUTE_MS
        val isOpen = !instantaneous && nowMs in start until end
        val t0 = netMs?.takeIf { !isOpen && !instantaneous && it - start >= MINUTE_MS && it <= end }?.let(::at)
        val boxStart = at(start)
        val boxEnd = at(end)

        return SkyStripLayout(
            windowStartMs = start,
            windowEndMs = end,
            spanStartMs = spanStart,
            spanEndMs = spanEnd,
            boxStart = boxStart,
            boxEnd = boxEnd,
            instantaneous = instantaneous,
            t0 = t0,
            now = if (isOpen) at(nowMs) else null,
            // Under a third of the strip, two labels would collide: one range, centred.
            timesMerged = boxEnd - boxStart < 1f / 3f,
            msLeft = if (isOpen) end - nowMs else null,
        )
    }

    /** The sky, the sun marks and the caption for a window at a pad. */
    fun sun(windowStartMs: Long, windowEndMs: Long, netMs: Long?, lat: Double, lon: Double): SkyStripSun {
        val start = minOf(windowStartMs, windowEndMs)
        val end = maxOf(windowStartMs, windowEndMs)
        val (spanStart, spanEnd) = span(start, end)
        val elevations = (0 until SKY_SAMPLES).map { i -> Sun.elevation(spanStart + (spanEnd - spanStart) * i / (SKY_SAMPLES - 1), lat, lon) }
        val events = Sun.events(spanStart, spanEnd, lat, lon)
        return SkyStripSun(
            sky = elevations.map(SkyRamp::rgb),
            sunMarks = events.map { fraction(it.epochMs, spanStart, spanEnd) },
            caption = caption(start, end, netMs ?: start, events, lat, lon),
            night = elevations.map(::nightness),
        )
    }

    /**
     * Whole hours of the clock in [zone] for the hour labels under the strip: every 2 h on a strip up to 10 h, every 3 h up
     * to 16 h, else every 6 h. Labels too close to either end are left out, so none is cut off.
     *
     * @return the epoch milliseconds of each hour with its place on the strip
     */
    fun hourMarks(spanStartMs: Long, spanEndMs: Long, zone: TimeZone): List<Pair<Long, Float>> {
        val span = spanEndMs - spanStartMs
        val step = when {
            span <= 10 * HOUR_MS -> 2
            span <= 16 * HOUR_MS -> 3
            else -> 6
        }
        val start = Instant.fromEpochMilliseconds(spanStartMs).toLocalDateTime(zone)
        var hour = LocalDateTime(start.year, start.month, start.dayOfMonth, start.hour, 0).toInstant(zone)
        val out = mutableListOf<Pair<Long, Float>>()
        while (hour.toEpochMilliseconds() <= spanEndMs) {
            val ms = hour.toEpochMilliseconds()
            val f = fraction(ms, spanStartMs, spanEndMs)
            if (hour.toLocalDateTime(zone).hour % step == 0 && f in EDGE..(1 - EDGE)) out += ms to f
            hour = hour.plus(1, DateTimeUnit.HOUR)
        }
        return out
    }

    /** 0 with the sun 6° below the horizon or higher, rising to 1 at 18° below (astronomical night). */
    fun nightness(elevationDeg: Double): Float = ((-6 - elevationDeg) / 12).toFloat().coerceIn(0f, 1f)

    /** A sunrise or sunset is said only when it matters: inside the window or within an hour of it. */
    private fun caption(start: Long, end: Long, t0: Long, events: List<SunEvent>, lat: Double, lon: Double): SkyCaption {
        val near = events
            .filter { it.epochMs >= start - EVENT_NEAR_MINUTES * MINUTE_MS && it.epochMs <= end + EVENT_NEAR_MINUTES * MINUTE_MS }
            .minByOrNull { if (it.epochMs in start..end) 0L else minOf(kotlin.math.abs(it.epochMs - start), kotlin.math.abs(it.epochMs - end)) }
        if (near != null) {
            val where = when {
                near.epochMs < start -> EventPlace.BEFORE
                near.epochMs > end -> EventPlace.AFTER
                else -> EventPlace.INSIDE
            }
            return SkyCaption.Event(near, where)
        }
        val elevation = Sun.elevation(t0, lat, lon)
        return SkyCaption.AtT0(Sun.phase(elevation), Sun.wholeDegrees(elevation))
    }
}
