package me.calebjones.spacelaunchnow.ui.compose

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import kotlinx.datetime.toLocalDateTime
import me.calebjones.spacelaunchnow.LocalUseUtc
import me.calebjones.spacelaunchnow.domain.sky.EventPlace
import me.calebjones.spacelaunchnow.domain.sky.SkyCaption
import me.calebjones.spacelaunchnow.domain.sky.SkyStrip
import me.calebjones.spacelaunchnow.domain.sky.SkyStripLayout
import me.calebjones.spacelaunchnow.domain.sky.SkyStripSun
import me.calebjones.spacelaunchnow.domain.sky.SunEventKind
import me.calebjones.spacelaunchnow.domain.sky.SunPhase
import me.calebjones.spacelaunchnow.util.DateTimeUtil
import me.calebjones.spacelaunchnow.util.formatLocalTime
import me.calebjones.spacelaunchnow.util.timeZoneAbbreviation
import me.calebjones.spacelaunchnow.ui.weather.padTimeZone
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.app_compose_launch_window_instantaneous
import spacelaunchnow_kmp.composeapp.generated.resources.app_compose_launch_window_title
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_a11y
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_a11y_at
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_a11y_pad_time
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_a11y_hours
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_a11y_hours_minutes
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_a11y_minutes
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_a11y_range
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_caption_below
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_caption_night
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_caption_up
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_event_after
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_event_before
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_event_inside
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_length_hours
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_length_hours_minutes
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_length_minutes
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_not_announced
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_phase_astronomical
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_phase_civil
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_phase_daylight
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_phase_low_sun
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_phase_nautical
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_phase_night
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_range
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_sunrise
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_sunset
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_t0
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_title_pad_time
import spacelaunchnow_kmp.composeapp.generated.resources.launch_window_time_left
import kotlin.math.ceil
import kotlin.random.Random
import kotlin.time.Clock

/*
 * The launch window as a sky strip, option E1 (Tasks#1821; KMP Mockups, "E, tidied: four rows, nothing floating").
 * Four rows on one left edge: the header, the sky strip, the open and close times, and one caption. The strip keeps the
 * website's sky colours in both themes; every text follows the app theme.
 */

// Illustration colours from the board, the same in both themes, like the sky itself.
private val SunMark = Color(0xB3FFECC8)
private val Outline = Color(0x73030916)
private val DotSun = Color(0xFFF6C25C)
private val DotDusk = Color(0xFF5E436A)
private val DotMoon = Color(0xFFC9D4FF)

private val StripHeight = 28.dp
private val TickOverhang = 7.dp
private val BoxOverhang = 4.dp

/**
 * @param net T-0. A tick marks it only when it falls inside the window and is not the open.
 * @param latitude the pad's latitude; without it the strip is plain and there is no caption
 * @param padTimeZone the pad's IANA zone. The strip shows the sky at the pad, so every time on it is on the pad's clock;
 *   the header names that clock when it differs from the user's. Without it, the times are on the user's clock.
 */
@Composable
fun LaunchWindowSkyStrip(
    windowStart: Instant,
    windowEnd: Instant,
    net: Instant?,
    latitude: Double?,
    longitude: Double?,
    padTimeZone: String?,
    modifier: Modifier = Modifier
) {
    val now by produceState(Clock.System.now().toEpochMilliseconds()) {
        while (true) {
            delay(30_000)
            value = Clock.System.now().toEpochMilliseconds()
        }
    }
    // The live tick needs a new layout each minute; the sun maths changes only with the window and the pad.
    val minute = now / 60_000
    val layout = remember(windowStart, windowEnd, net, minute) {
        SkyStrip.layout(windowStart.toEpochMilliseconds(), windowEnd.toEpochMilliseconds(), net?.toEpochMilliseconds(), now)
    }
    val sun = remember(windowStart, windowEnd, net, latitude, longitude) {
        if (latitude == null || longitude == null) null
        else SkyStrip.sun(windowStart.toEpochMilliseconds(), windowEnd.toEpochMilliseconds(), net?.toEpochMilliseconds(), latitude, longitude)
    }
    val useUtc = LocalUseUtc.current
    val userZone = if (useUtc) TimeZone.UTC else TimeZone.currentSystemDefault()
    val padZone = remember(padTimeZone) { padTimeZone(padTimeZone) }
    // The strip's clock: the pad's when it is known, else the user's.
    val clock = padZone ?: userZone
    val timeOf: (Long) -> String = { ms ->
        if (padZone != null) formatLocalTime(Instant.fromEpochMilliseconds(ms).toLocalDateTime(padZone))
        else DateTimeUtil.formatLaunchTime(Instant.fromEpochMilliseconds(ms), useUtc)
    }
    // Named only when the pad's clock reads differently from the user's.
    val padClockName = padZone
        ?.takeIf { it.offsetAt(windowStart) != userZone.offsetAt(windowStart) }
        ?.let { timeZoneAbbreviation(it.id, layout.windowStartMs) }
    // From the layout, which puts the window in order.
    val open = timeOf(layout.windowStartMs)
    val close = timeOf(layout.windowEndMs)
    val caption = sun?.let { captionText(it.caption, timeOf) }
    val spokenTimes = if (layout.instantaneous) stringResource(Res.string.launch_window_a11y_at, open) else stringResource(Res.string.launch_window_a11y_range, open, close)
    val spoken = stringResource(
        Res.string.launch_window_a11y,
        padClockName?.let { stringResource(Res.string.launch_window_a11y_pad_time, spokenTimes, it) } ?: spokenTimes,
        if (layout.instantaneous) stringResource(Res.string.app_compose_launch_window_instantaneous).lowercase() else spokenLength(layout.lengthMs),
        caption?.text ?: ""
    ).trim()

    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val ink = MaterialTheme.colorScheme.onSurface
    Column(modifier = modifier.clearAndSetSemantics { contentDescription = spoken }) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = padClockName?.let { stringResource(Res.string.launch_window_title_pad_time, stringResource(Res.string.app_compose_launch_window_title), it) }
                    ?: stringResource(Res.string.app_compose_launch_window_title),
                style = HeaderStyle,
                color = muted,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = when {
                    layout.msLeft != null -> stringResource(Res.string.launch_window_time_left, lengthText(layout.msLeft))
                    layout.instantaneous -> stringResource(Res.string.app_compose_launch_window_instantaneous)
                    else -> lengthText(layout.lengthMs)
                },
                style = HeaderStyle,
                color = ink
            )
        }
        SkyCanvas(layout, sun, Modifier.padding(top = 10.dp - TickOverhang).fillMaxWidth().height(StripHeight + TickOverhang * 2))
        val timesStyle = TimesStyle.copy(color = ink)
        val hours = remember(layout.spanStartMs, layout.spanEndMs, clock) { SkyStrip.hourMarks(layout.spanStartMs, layout.spanEndMs, clock) }
        val hourStyle = HourStyle.copy(color = muted)
        PinnedRow(Modifier.padding(top = 8.dp - TickOverhang)) {
            // The hour labels give the strip a scale; the window times win where they meet.
            hours.forEach { (ms, f) -> Pinned(hourLabel(timeOf(ms)), f, Anchor.CENTER, hourStyle, optional = true) }
            when {
                layout.instantaneous -> Pinned(open, layout.boxStart, Anchor.CENTER, timesStyle)
                layout.timesMerged -> Pinned(stringResource(Res.string.launch_window_range, open, close), (layout.boxStart + layout.boxEnd) / 2, Anchor.CENTER, timesStyle)
                else -> {
                    Pinned(open, layout.boxStart, Anchor.START, timesStyle)
                    Pinned(close, layout.boxEnd, Anchor.END, timesStyle)
                }
            }
        }
        layout.t0?.let { t0 ->
            PinnedRow {
                Pinned(stringResource(Res.string.launch_window_t0, timeOf(net!!.toEpochMilliseconds())), t0, Anchor.CENTER, timesStyle.copy(color = MaterialTheme.colorScheme.primary))
            }
        }
        caption?.let { (text, dot) ->
            Row(modifier = Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CaptionDot(dot)
                Text(text, style = CaptionStyle, color = muted)
            }
        }
    }
}

/** The quiet line in place of the strip when the launch date is set but the window is not (option B6). */
@Composable
fun LaunchWindowNotAnnounced(modifier: Modifier = Modifier) {
    Text(stringResource(Res.string.launch_window_not_announced), style = CaptionStyle.copy(fontSize = 13.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
}

private val HeaderStyle = TextStyle(fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
private val TimesStyle = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
private val CaptionStyle = TextStyle(fontSize = 12.sp, lineHeight = 16.sp)
private val HourStyle = TextStyle(fontSize = 11.sp, lineHeight = 16.sp)

// A whole hour of a 12 hour clock, "8:00 AM", "8:00 a. m.", with a space, a no-break space (U+00A0) or a narrow one
// (U+202F) before the marker: the hour and the first letter of the marker.
private val WholeHour12 = Regex("""^(\d{1,2}):00[ \u00A0\u202F]?([AaPp])\.?[ \u00A0\u202F]?[Mm]\.?$""")

/** "8a", "12p" from a clock time on a 12 hour clock, as the website's sky strip; a 24 hour clock keeps "14:00". */
internal fun hourLabel(clockTime: String): String {
    val clock = clockTime.removeSuffix(" UTC")
    return WholeHour12.find(clock)?.let { it.groupValues[1] + it.groupValues[2].lowercase() } ?: clock
}

@Composable
private fun SkyCanvas(layout: SkyStripLayout, sun: SkyStripSun?, modifier: Modifier) {
    val plain = MaterialTheme.colorScheme.surfaceVariant
    Canvas(modifier) {
        val top = TickOverhang.toPx()
        val h = StripHeight.toPx()
        val w = size.width
        val radius = CornerRadius(8.dp.toPx())
        val strip = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, top, w, top + h, radius)) }
        clipPath(strip) {
            if (sun == null) {
                drawRect(plain, Offset(0f, top), Size(w, h))
            } else {
                val stops = sun.sky.mapIndexed { i, rgb -> i.toFloat() / (sun.sky.size - 1) to Color(0xFF000000 or rgb.toLong()) }
                drawRect(Brush.horizontalGradient(*stops.toTypedArray()), Offset(0f, top), Size(w, h))
                drawStars(sun.night, top, h)
            }
            val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))
            sun?.sunMarks?.forEach { f ->
                drawLine(SunMark, Offset(f * w, top), Offset(f * w, top + h), strokeWidth = 1.dp.toPx(), pathEffect = dash)
            }
        }
        val boxTop = top - BoxOverhang.toPx()
        val boxBottom = top + h + BoxOverhang.toPx()
        // A window too short to hold a box (a minute or two in a 6 h strip) draws as the one line.
        val tooNarrow = (layout.boxEnd - layout.boxStart) * w < 4 * 2.dp.toPx()
        if (layout.instantaneous || tooNarrow) {
            drawLine(Color.White, Offset((layout.boxStart + layout.boxEnd) / 2 * w, boxTop), Offset((layout.boxStart + layout.boxEnd) / 2 * w, boxBottom), strokeWidth = 3.dp.toPx())
        } else {
            drawWindowBox(layout.boxStart * w, layout.boxEnd * w, boxTop, boxBottom)
        }
        (layout.now ?: layout.t0)?.let { f ->
            drawLine(Color.White, Offset(f * w, 0f), Offset(f * w, size.height), strokeWidth = 2.dp.toPx())
        }
    }
}

/**
 * Faint stars where the sky is dark: fixed places from a fixed seed, so they do not move when the window does, and each
 * one only as bright as the night at its place ([night] is 0 to 1 across the strip).
 */
private fun DrawScope.drawStars(night: List<Float>, top: Float, h: Float) {
    if (night.none { it > 0f }) return
    val w = size.width
    val random = Random(STAR_SEED)
    val count = (w / 7.dp.toPx()).toInt()
    repeat(count) {
        val f = random.nextFloat()
        val y = top + h * (0.12f + 0.76f * random.nextFloat())
        val radius = (0.4f + 0.4f * random.nextFloat()).dp.toPx()
        val brightness = 0.12f + 0.23f * random.nextFloat()
        val at = f * (night.size - 1)
        val i = at.toInt().coerceAtMost(night.size - 2)
        val dark = night[i] + (night[i + 1] - night[i]) * (at - i)
        if (dark > 0f) drawCircle(Color.White.copy(alpha = brightness * dark), radius, Offset(f * w, y))
    }
}

private const val STAR_SEED = 1821

/** The window: a white outlined box with a faint white fill and a thin dark edge, so it reads on day blue and night navy. */
private fun DrawScope.drawWindowBox(left: Float, right: Float, top: Float, bottom: Float) {
    val stroke = 2.dp.toPx()
    val radius = CornerRadius(7.dp.toPx())
    val half = stroke / 2
    val boxSize = Size(right - left - stroke, bottom - top - stroke)
    val origin = Offset(left + half, top + half)
    drawRoundRect(Color.White.copy(alpha = 0.10f), origin, boxSize, radius)
    drawRoundRect(Outline, Offset(left - half, top - half), Size(right - left + stroke, bottom - top + stroke), CornerRadius(radius.x + half), style = Stroke(1.dp.toPx()))
    drawRoundRect(Color.White, origin, boxSize, radius, style = Stroke(stroke))
}

private enum class Anchor { START, CENTER, END }

/** An [optional] label is left out where it would touch another label or the row's edge. */
private class PinnedLabel(val text: String, val fraction: Float, val anchor: Anchor, val style: TextStyle, val optional: Boolean)

private class PinnedScope {
    val labels = mutableListOf<PinnedLabel>()

    @Suppress("FunctionName")
    fun Pinned(text: String, fraction: Float, anchor: Anchor, style: TextStyle, optional: Boolean = false) {
        labels += PinnedLabel(text, fraction, anchor, style, optional)
    }
}

/** One row of labels pinned to points on the strip, each kept inside the row. */
@Composable
private fun PinnedRow(modifier: Modifier = Modifier, build: @Composable PinnedScope.() -> Unit) {
    val scope = PinnedScope().apply { build() }
    Layout(
        content = { scope.labels.forEach { Text(it.text, style = it.style, maxLines = 1) } },
        modifier = modifier.fillMaxWidth()
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0)) }
        val height = placeables.maxOfOrNull { it.height } ?: 0
        fun x(i: Int): Int {
            val label = scope.labels[i]
            val p = placeables[i]
            val at = label.fraction * width
            return when (label.anchor) {
                Anchor.START -> at
                Anchor.CENTER -> at - p.width / 2f
                Anchor.END -> at - p.width
            }.toInt()
        }
        val gap = 8.dp.roundToPx()
        val required = scope.labels.indices.filter { !scope.labels[it].optional }
            .map { it to x(it).coerceIn(0, (width - placeables[it].width).coerceAtLeast(0)) }
        val placed = required.map { (i, left) -> left to left + placeables[i].width }.toMutableList()
        val optional = scope.labels.indices.filter { scope.labels[it].optional }.mapNotNull { i ->
            val left = x(i)
            val right = left + placeables[i].width
            val fits = left >= 0 && right <= width && placed.none { (a, b) -> left < b + gap && right > a - gap }
            if (fits) placed += left to right
            if (fits) i to left else null
        }
        layout(width, height) {
            (required + optional).forEach { (i, left) -> placeables[i].place(left, 0) }
        }
    }
}

private enum class Dot { SUN, TWILIGHT, MOON }

@Composable
private fun CaptionDot(dot: Dot) {
    Canvas(Modifier.size(8.dp)) {
        when (dot) {
            Dot.SUN -> drawCircle(DotSun)
            Dot.MOON -> drawCircle(DotMoon)
            Dot.TWILIGHT -> {
                drawCircle(DotDusk)
                drawArc(DotSun, startAngle = 90f, sweepAngle = 180f, useCenter = true)
            }
        }
    }
}

private data class Caption(val text: AnnotatedString, val dot: Dot)

/** The caption, with its first fact in the text colour and weight: "**Daylight** at T-0 · sun 21° up". */
@Composable
private fun captionText(caption: SkyCaption, timeOf: (Long) -> String): Caption {
    val ink = SpanStyle(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
    return when (caption) {
        is SkyCaption.AtT0 -> {
            val word = stringResource(caption.phase.label())
            val text = when {
                caption.phase == SunPhase.NIGHT -> stringResource(Res.string.launch_window_caption_night, word, -caption.elevationDeg)
                caption.elevationDeg >= 0 -> stringResource(Res.string.launch_window_caption_up, word, caption.elevationDeg)
                else -> stringResource(Res.string.launch_window_caption_below, word, -caption.elevationDeg)
            }
            val dot = when (caption.phase) {
                SunPhase.DAYLIGHT, SunPhase.LOW_SUN -> Dot.SUN
                SunPhase.NIGHT -> Dot.MOON
                else -> Dot.TWILIGHT
            }
            Caption(emphasise(text, word, ink), dot)
        }
        is SkyCaption.Event -> {
            val time = timeOf(caption.event.epochMs)
            val event = stringResource(if (caption.event.kind == SunEventKind.SUNRISE) Res.string.launch_window_sunrise else Res.string.launch_window_sunset, time)
            val text = stringResource(
                when (caption.where) {
                    EventPlace.INSIDE -> Res.string.launch_window_event_inside
                    EventPlace.BEFORE -> Res.string.launch_window_event_before
                    EventPlace.AFTER -> Res.string.launch_window_event_after
                },
                event
            )
            Caption(emphasise(text, event, ink), Dot.TWILIGHT)
        }
    }
}

private fun emphasise(text: String, part: String, style: SpanStyle) = buildAnnotatedString {
    append(text)
    val start = text.indexOf(part)
    if (start >= 0) addStyle(style, start, start + part.length)
}

private fun SunPhase.label(): StringResource = when (this) {
    SunPhase.DAYLIGHT -> Res.string.launch_window_phase_daylight
    SunPhase.LOW_SUN -> Res.string.launch_window_phase_low_sun
    SunPhase.CIVIL_TWILIGHT -> Res.string.launch_window_phase_civil
    SunPhase.NAUTICAL_TWILIGHT -> Res.string.launch_window_phase_nautical
    SunPhase.ASTRONOMICAL_TWILIGHT -> Res.string.launch_window_phase_astronomical
    SunPhase.NIGHT -> Res.string.launch_window_phase_night
}

/** Whole hours and minutes, the minutes rounded up so an open window never reads "0 min left". */
private fun hoursAndMinutes(ms: Long): Pair<Int, Int> {
    val total = ceil(ms.coerceAtLeast(0) / 60_000.0).toInt()
    return total / 60 to total % 60
}

/** "1 h 20 min", "2 h", "45 min". */
@Composable
private fun lengthText(ms: Long): String {
    val (h, m) = hoursAndMinutes(ms)
    return when {
        h > 0 && m > 0 -> stringResource(Res.string.launch_window_length_hours_minutes, h, m)
        h > 0 -> stringResource(Res.string.launch_window_length_hours, h)
        else -> stringResource(Res.string.launch_window_length_minutes, m)
    }
}

/** "1 hour 20 minutes", for a screen reader. */
@Composable
private fun spokenLength(ms: Long): String {
    val (h, m) = hoursAndMinutes(ms)
    val hours = pluralStringResource(Res.plurals.launch_window_a11y_hours, h, h)
    val minutes = pluralStringResource(Res.plurals.launch_window_a11y_minutes, m, m)
    return when {
        h > 0 && m > 0 -> stringResource(Res.string.launch_window_a11y_hours_minutes, hours, minutes)
        h > 0 -> hours
        else -> minutes
    }
}
