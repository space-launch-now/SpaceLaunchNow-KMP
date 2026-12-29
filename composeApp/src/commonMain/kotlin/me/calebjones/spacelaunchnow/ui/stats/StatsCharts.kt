package me.calebjones.spacelaunchnow.ui.stats

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.datetime.DayOfWeek
import kotlin.math.roundToInt
import kotlinx.datetime.LocalDate
import me.calebjones.spacelaunchnow.domain.stats.OutcomeRow
import me.calebjones.spacelaunchnow.domain.stats.PaceSummary
import me.calebjones.spacelaunchnow.domain.stats.StatsMath
import me.calebjones.spacelaunchnow.domain.stats.StatsRange
import me.calebjones.spacelaunchnow.domain.stats.YearRow
import me.calebjones.spacelaunchnow.ui.theme.SpaceLaunchNowPreviewTheme
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.stats_year_count

private val AXIS_GUTTER = 30.dp
private val AXIS_FOOT = 20.dp
private const val ZOOM_MILLIS = 450
private const val HEATMAP_SWEEP_MILLIS = 900
private const val SWAP_MILLIS = 700
private const val MONTH_GROW_MILLIS = 650
private const val MONTH_DIM_MILLIS = 200

// How many months the soft front of the month bar growth covers.
private const val MONTH_WAVE_WIDTH = 4f

// How many bars the soft front of the series swap covers.
private const val SWAP_WAVE_WIDTH = 12f

// How many week columns the soft front of the heatmap sweep covers.
private const val HEATMAP_SWEEP_WIDTH = 6f

private fun axisStyle(color: Color) = TextStyle(fontSize = 11.sp, color = color)

private fun DrawScope.label(measurer: TextMeasurer, text: String, x: Float, y: Float, style: TextStyle, alignEnd: Boolean = false, center: Boolean = false) {
    val layout = measurer.measure(text, style)
    val left = when {
        alignEnd -> x - layout.size.width
        center -> x - layout.size.width / 2f
        else -> x
    }
    drawText(layout, topLeft = Offset(left, y - layout.size.height / 2f))
}

/**
 * Launches per year, each bar stacked by [values] (bottom of the stack first). A tap picks a year.
 * The [selected] bar keeps its colour; the others fade while one is picked.
 */
@Composable
fun YearBarsChart(
    years: StatsList<YearRow>,
    values: (YearRow) -> List<Int>,
    tones: StatsList<Int>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    range: StatsRange = StatsRange.ALL,
    seriesKey: Any = Unit
) {
    val palette = statsPalette()
    val measurer = rememberTextMeasurer()
    // A new [seriesKey] (country or provider) swaps the series: each bar fills with the new
    // segments from the bottom up, in a wave from left to right. A year's total is the same in both.
    // The stacks are read once per key: a values lambda can read state, so calling it later would
    // answer with the new series and the old bars would vanish from the swap.
    val stacks = remember(years, seriesKey) { years.items.map(values) }
    val series = BarSeries(seriesKey, stacks, tones)
    val latest by rememberUpdatedState(series)
    val committed = remember { mutableStateOf(series) }
    val previous = remember { mutableStateOf<BarSeries?>(null) }
    val swap = remember { Animatable(1f) }
    LaunchedEffect(seriesKey) {
        val from = committed.value
        if (from.key == seriesKey) {
            committed.value = latest
            return@LaunchedEffect
        }
        swap.snapTo(0f)
        previous.value = from
        committed.value = latest
        swap.animateTo(1f, tween(SWAP_MILLIS, easing = FastOutSlowInEasing))
        previous.value = null
    }
    val grid = MaterialTheme.colorScheme.outlineVariant
    val axis = MaterialTheme.colorScheme.outline
    val style = axisStyle(MaterialTheme.colorScheme.onSurfaceVariant)
    // The chart always holds every year. A range is a run of the latest years, so changing the
    // range moves the first year in view and the scale, and both animate: the chart zooms.
    val inView = remember(years, range) { StatsMath.inRange(years.items, range) }
    val firstTarget = (years.items.size - inView.size).toFloat()
    val first by animateFloatAsState(firstTarget, tween(ZOOM_MILLIS, easing = FastOutSlowInEasing))
    val maxTarget = remember(inView) { StatsMath.scaleMax(inView.map { it.total }).toFloat() }
    val max by animateFloatAsState(maxTarget, tween(ZOOM_MILLIS, easing = FastOutSlowInEasing))
    val every = StatsMath.tickEvery(inView.size)
    val select by rememberUpdatedState(onSelect)
    val firstNow by rememberUpdatedState(first)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(260.dp)
            .semantics { contentDescription = description }
            .pointerInput(years) {
                detectTapGestures { offset ->
                    val left = AXIS_GUTTER.toPx()
                    val slot = (size.width - left) / (years.items.size - firstNow)
                    val index = (firstNow + (offset.x - left) / slot).toInt()
                    if (offset.x >= left) years.items.getOrNull(index)?.let { select(it.year) }
                }
            }
    ) {
        val left = AXIS_GUTTER.toPx()
        val bottom = size.height - AXIS_FOOT.toPx()
        val plotH = bottom
        val slot = (size.width - left) / (years.items.size - first)
        val gap = if (slot > 6.dp.toPx()) 1.dp.toPx() else 0.5f
        StatsMath.gridSteps(max.toInt()).forEach { v ->
            val y = bottom - plotH * v / max
            drawLine(grid, Offset(left, y), Offset(size.width, y), 1.dp.toPx())
            label(measurer, v.toString(), left - 6.dp.toPx(), y, style, alignEnd = true)
        }
        // In the frame between the key change and the effect that starts the swap, the last series
        // still shows, so the new one does not flash in before the wave.
        val waiting = previous.value == null && committed.value.key != seriesKey
        val from = previous.value ?: committed.value.takeIf { waiting }
        val inViewCount = years.items.size - first
        val front = (if (waiting) 0f else swap.value) * (inViewCount + SWAP_WAVE_WIDTH)
        clipRect(left = left, top = 0f, right = size.width, bottom = bottom) {
            years.items.forEachIndexed { i, row ->
                val x = left + (i - first) * slot
                if (x + slot < left) return@forEachIndexed
                val alpha = if (selected == null || selected == row.year) 1f else 0.35f
                val bar = BarPlace(x, slot - gap, bottom, plotH, max, alpha)
                if (from == null) {
                    drawStack(i, series, palette, bar)
                } else {
                    // The share of this bar already filled with the new series, from the bottom.
                    val filled = ((front - (i - first)) / SWAP_WAVE_WIDTH).coerceIn(0f, 1f)
                    val line = bottom - plotH * row.total / max * filled
                    clipRect(left = x, top = 0f, right = x + slot, bottom = line) { drawStack(i, from, palette, bar) }
                    clipRect(left = x, top = line, right = x + slot, bottom = bottom) { drawStack(i, series, palette, bar) }
                }
            }
        }
        drawLine(axis, Offset(left, bottom), Offset(size.width, bottom), 1.dp.toPx())
        years.items.forEachIndexed { i, row ->
            val x = left + (i - first) * slot + slot / 2
            if (row.year % every == 0 && x >= left && x <= size.width) {
                label(measurer, row.year.toString(), x, bottom + AXIS_FOOT.toPx() / 2, style, center = true)
            }
        }
    }
}

/** The series a year bar is stacked from: [key] names it, so a new key animates the swap. */
private class BarSeries(val key: Any, val stacks: List<List<Int>>, val tones: StatsList<Int>)

/** Where one year bar is drawn and how strong. */
private class BarPlace(val x: Float, val width: Float, val bottom: Float, val height: Float, val max: Float, val alpha: Float)

private fun DrawScope.drawStack(index: Int, series: BarSeries, palette: StatsPalette, bar: BarPlace) {
    var top = bar.bottom
    series.stacks.getOrElse(index) { emptyList() }.forEachIndexed { s, n ->
        if (n > 0) {
            val h = bar.height * n / bar.max
            val tone = series.tones.items.getOrElse(s) { 1 }
            drawRect(palette.tone(tone).copy(alpha = bar.alpha), Offset(bar.x, top - h), Size(bar.width, h))
            top -= h
        }
    }
}

/** A line of a cumulative count, x by day of year over [days] days. */
private fun DrawScope.paceLine(values: List<Int>, days: Int, max: Int, left: Float, bottom: Float, color: Color, width: Float, dashed: Boolean) {
    if (values.isEmpty()) return
    val w = size.width - left - 40.dp.toPx()
    val path = Path()
    values.forEachIndexed { i, v ->
        val x = left + w * i / (days - 1).coerceAtLeast(1)
        val y = bottom - bottom * v / max
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(
        path, color,
        style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) else null)
    )
}

/** This year's launches day by day against last year's (dashed). */
@Composable
fun PaceChart(pace: PaceSummary, description: String, modifier: Modifier = Modifier) {
    val monthInitials = monthNames().map { it.take(3) }
    val palette = statsPalette()
    val measurer = rememberTextMeasurer()
    val grid = MaterialTheme.colorScheme.outlineVariant
    val style = axisStyle(MaterialTheme.colorScheme.onSurfaceVariant)
    val max = remember(pace) { StatsMath.scaleMax(listOf(pace.total, pace.previousTotal)) }
    Canvas(modifier.fillMaxWidth().aspectRatio(2.2f).semantics { contentDescription = description }) {
        val left = 0f
        val bottom = size.height - AXIS_FOOT.toPx()
        val days = maxOf(pace.previous.size, 365)
        StatsMath.gridSteps(max).forEach { v ->
            val y = bottom - bottom * v / max
            drawLine(grid, Offset(left, y), Offset(size.width - 40.dp.toPx(), y), 1.dp.toPx())
            label(measurer, v.toString(), size.width - 36.dp.toPx(), y, style)
        }
        paceLine(pace.previous, days, max, left, bottom, palette.previousLine, 2.dp.toPx(), dashed = true)
        paceLine(pace.current, days, max, left, bottom, palette.tone(1), 3.dp.toPx(), dashed = false)
        val w = size.width - left - 40.dp.toPx()
        val endX = left + w * (pace.current.size - 1) / (days - 1)
        val endY = bottom - bottom * pace.total / max
        drawCircle(palette.tone(1), 5.dp.toPx(), Offset(endX, endY))
        listOf(0, 6, 11).forEach { m ->
            label(measurer, monthInitials[m], left + w * m / 11f, bottom + AXIS_FOOT.toPx() / 2, style, center = m == 6, alignEnd = m == 11)
        }
    }
}

/** The key of [PaceChart]: this year solid, last year dashed, each with its count. */
@Composable
fun PaceLegend(year: Int, total: Int, previousTotal: Int, modifier: Modifier = Modifier) {
    val palette = statsPalette()
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
        PaceKey(palette.tone(1), dashed = false, text = stringResource(Res.string.stats_year_count, year, fmt(total)), strong = true)
        PaceKey(palette.previousLine, dashed = true, text = stringResource(Res.string.stats_year_count, year - 1, fmt(previousTotal)), strong = false)
    }
}

@Composable
private fun PaceKey(color: Color, dashed: Boolean, text: String, strong: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.size(width = 20.dp, height = 8.dp)) {
            drawLine(
                color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 3.dp.toPx(),
                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(6f, 4f)) else null
            )
        }
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Normal,
            color = if (strong) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Success rate per year, 0 to 100 %. */
@Composable
fun SuccessRateChart(rows: StatsList<OutcomeRow>, description: String, modifier: Modifier = Modifier) {
    val outcomes = rows.items
    val palette = statsPalette()
    val measurer = rememberTextMeasurer()
    val grid = MaterialTheme.colorScheme.outlineVariant
    val style = axisStyle(MaterialTheme.colorScheme.onSurfaceVariant)
    Canvas(modifier.fillMaxWidth().height(180.dp).semantics { contentDescription = description }) {
        if (outcomes.size < 2) return@Canvas
        val left = AXIS_GUTTER.toPx()
        val bottom = size.height - AXIS_FOOT.toPx()
        listOf(0, 25, 50, 75, 100).forEach { v ->
            val y = bottom - bottom * v / 100f
            drawLine(grid, Offset(left, y), Offset(size.width, y), 1.dp.toPx())
            label(measurer, "$v%", left - 6.dp.toPx(), y, style, alignEnd = true)
        }
        val first = outcomes.first().year
        val span = (outcomes.last().year - first).coerceAtLeast(1)
        val w = size.width - left
        val path = Path()
        outcomes.forEachIndexed { i, o ->
            val x = left + w * (o.year - first) / span
            val y = bottom - bottom * o.rate.toFloat() / 100f
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, palette.tone(3), style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
        val step = if (span > 40) 20 else if (span > 12) 5 else 1
        outcomes.filter { (it.year - first) % step == 0 || it == outcomes.last() }.distinctBy { it.year }.forEach { o ->
            if (o != outcomes.last() && outcomes.last().year - o.year < step / 2) return@forEach
            val x = left + w * (o.year - first) / span
            label(measurer, o.year.toString(), x, bottom + AXIS_FOOT.toPx() / 2, style, center = o != outcomes.last(), alignEnd = o == outcomes.last())
        }
    }
}

/** A year's launches per month, stacked by country. A tap picks a month; the others fade. */
@Composable
fun MonthBarsChart(
    months: StatsList<List<Int>>,
    tones: StatsList<Int>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    description: String,
    modifier: Modifier = Modifier
) {
    val palette = statsPalette()
    val measurer = rememberTextMeasurer()
    val grid = MaterialTheme.colorScheme.outlineVariant
    val style = axisStyle(MaterialTheme.colorScheme.onSurfaceVariant)
    val count = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
    val monthLabels = monthNames().map { it.take(1) }
    val target = months.items
    val totals = remember(months) { target.map { it.sum() } }
    val max = remember(totals) { StatsMath.scaleMax(totals, step = 10) }
    val select by rememberUpdatedState(onSelect)
    // New counts (a first show, or another year) grow each bar from its old height, January first.
    val committed = remember { mutableStateOf<List<List<Int>>?>(null) }
    val start = remember { mutableStateOf<List<List<Int>>>(emptyList()) }
    val grow = remember { Animatable(0f) }
    var seen by remember { mutableStateOf(false) }
    LaunchedEffect(target, seen) {
        if (!seen) return@LaunchedEffect
        grow.snapTo(0f)
        start.value = committed.value.orEmpty()
        committed.value = target
        grow.animateTo(1f, tween(MONTH_GROW_MILLIS, easing = FastOutSlowInEasing))
    }
    // A picked month dims the others; the dimming fades rather than jumps.
    val alphas = List(12) { i ->
        animateFloatAsState(if (selected == null || selected == i + 1) 1f else 0.3f, tween(MONTH_DIM_MILLIS)).value
    }
    Canvas(
        modifier.fillMaxWidth().height(200.dp)
            .onFirstSeen(seen) { seen = true }
            .semantics { contentDescription = description }
            .pointerInput(months) {
                detectTapGestures { offset -> select(((offset.x / (size.width / 12f)).toInt().coerceIn(0, 11)) + 1) }
            }
    ) {
        // Before the effect starts the growth, the counts that showed last still show: no flash.
        val waiting = committed.value != target
        val from = if (waiting) committed.value.orEmpty() else start.value
        val progress = if (waiting) 0f else grow.value
        val fromMax = if (from.isEmpty()) max.toFloat() else StatsMath.scaleMax(from.map { it.sum() }, step = 10).toFloat()
        val scale = fromMax + (max - fromMax) * progress
        val front = progress * (12 + MONTH_WAVE_WIDTH)
        val bottom = size.height - AXIS_FOOT.toPx()
        val top = 14.dp.toPx()
        val plotH = bottom - top
        val slot = size.width / 12f
        val barW = slot * 0.7f
        drawLine(grid, Offset(0f, bottom), Offset(size.width, bottom), 1.dp.toPx())
        target.forEachIndexed { i, values ->
            val t = ((front - i) / MONTH_WAVE_WIDTH).coerceIn(0f, 1f)
            val old = from.getOrNull(i).orEmpty()
            var y = bottom
            var total = 0f
            val x = i * slot + (slot - barW) / 2
            for (seg in 0 until maxOf(values.size, old.size)) {
                val a = old.getOrElse(seg) { 0 }.toFloat()
                val n = a + (values.getOrElse(seg) { 0 } - a) * t
                total += n
                if (n > 0f) {
                    val h = plotH * n / scale
                    val tone = tones.items.getOrElse(seg) { 1 }
                    drawRect(palette.tone(tone).copy(alpha = alphas[i]), Offset(x, y - h), Size(barW, h))
                    y -= h
                }
            }
            val shownTotal = total.roundToInt()
            if (shownTotal > 0) label(measurer, shownTotal.toString(), x + barW / 2, y - 8.dp.toPx(), count, center = true)
            label(measurer, monthLabels[i], x + barW / 2, bottom + AXIS_FOOT.toPx() / 2, style, center = true)
        }
    }
}

/**
 * Every day of [year] as a square, a column per week (Monday first), shaded by its launches.
 * Days of a month other than [selected] fade while one is picked.
 */
@Composable
fun DayHeatmap(
    year: Int,
    days: StatsList<Int>,
    selected: Int?,
    description: String,
    modifier: Modifier = Modifier,
    crewed: StatsList<Int> = StatsList(emptyList())
) {
    val palette = statsPalette()
    val gold = crewedGold()
    val crewedDays = remember(crewed) { crewed.items.toSet() }
    // A faint tint of the text colour, so empty days show on the page and on a card alike.
    val empty = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val lead = remember(year) { LocalDate(year, 1, 1).dayOfWeek.ordinal - DayOfWeek.MONDAY.ordinal }
    val dayCount = remember(year) { StatsMath.daysInYear(year) }
    val columns = (dayCount + lead + 6) / 7
    // The empty grid shows at once; the launch days then sweep in from January to December.
    val reveal = remember { Animatable(0f) }
    var seen by remember { mutableStateOf(false) }
    LaunchedEffect(year, days, seen) {
        reveal.snapTo(0f)
        if (seen && days.items.isNotEmpty()) reveal.animateTo(1f, tween(HEATMAP_SWEEP_MILLIS, easing = FastOutSlowInEasing))
    }
    Column(modifier) {
        Canvas(
            Modifier.fillMaxWidth().aspectRatio(columns / 7f)
                .onFirstSeen(seen) { seen = true }
                .semantics { contentDescription = description }
        ) {
            val step = size.width / columns
            val cell = step * 0.82f
            val radius = CornerRadius(cell * 0.2f)
            val front = reveal.value * (columns + HEATMAP_SWEEP_WIDTH)
            for (index in 0 until dayCount) {
                val col = (index + lead) / 7
                val row = (index + lead) % 7
                val month = StatsMath.dateOf(year, index).month.ordinal + 1
                val dim = selected != null && selected != month
                drawRoundRect(if (dim) empty.copy(alpha = empty.alpha * 0.4f) else empty, Offset(col * step, row * step), Size(cell, cell), radius)
                val n = days.items.getOrElse(index) { 0 }
                if (n <= 0) continue
                val shown = ((front - col) / HEATMAP_SWEEP_WIDTH).coerceIn(0f, 1f)
                if (shown <= 0f) continue
                val strength = when (n) {
                    1 -> 0.45f
                    2 -> 0.75f
                    else -> 1f
                }
                val fill = if (index in crewedDays) gold else palette.tone(1).copy(alpha = strength)
                val color = fill.copy(alpha = fill.alpha * shown * if (dim) 0.25f else 1f)
                val size = cell * (0.5f + 0.5f * shown)
                val inset = (cell - size) / 2
                drawRoundRect(color, Offset(col * step + inset, row * step + inset), Size(size, size), CornerRadius(size * 0.2f))
            }
        }
    }
}

@Preview
@Composable
private fun StatsChartsPreview() {
    SpaceLaunchNowPreviewTheme {
        ChartsPreviewBody()
    }
}

@Preview
@Composable
private fun StatsChartsDarkPreview() {
    SpaceLaunchNowPreviewTheme(isDark = true) {
        ChartsPreviewBody()
    }
}

@Composable
private fun ChartsPreviewBody() {
    val model = StatsPreviewData.model
    Column(Modifier.padding(16.dp)) {
        YearBarsChart(model.years.stable(), { it.country }, COUNTRY_SERIES.map { it.tone }.stable(), 2026, {}, "")
        PaceChart(model.pace()!!, "")
        PaceLegend(2026, model.pace()!!.total, model.pace()!!.previousTotal)
        SuccessRateChart(model.outcomes().stable(), "")
        MonthBarsChart(model.monthsOf(2026).country.stable(), COUNTRY_SERIES.map { it.tone }.stable(), 3, {}, "")
        DayHeatmap(2026, StatsPreviewData.days.stable(), null, "")
    }
}
