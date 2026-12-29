package me.calebjones.spacelaunchnow.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import me.calebjones.spacelaunchnow.domain.stats.CountLabel
import me.calebjones.spacelaunchnow.domain.stats.NamedCount
import me.calebjones.spacelaunchnow.domain.stats.StatsGrouping
import me.calebjones.spacelaunchnow.domain.stats.StatsMath
import me.calebjones.spacelaunchnow.domain.stats.StatsModel
import me.calebjones.spacelaunchnow.domain.model.stats.YearDays
import me.calebjones.spacelaunchnow.domain.stats.StatsRange
import me.calebjones.spacelaunchnow.domain.stats.YearDelta
import me.calebjones.spacelaunchnow.ui.theme.SpaceLaunchNowPreviewTheme
import me.calebjones.spacelaunchnow.ui.viewmodel.LaunchStatsViewModel
import me.calebjones.spacelaunchnow.util.formatLocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel
import spacelaunchnow_kmp.composeapp.generated.resources.*
import kotlin.time.Instant

/** Most a stats screen grows on a wide window, so lines stay readable. */
internal val STATS_MAX_WIDTH = 960.dp

/** "Dec 22, 2026" in the user's locale for an ISO date or time, or null when it is no date. */
internal fun statsDateText(iso: String?): String? {
    iso ?: return null
    val date = runCatching { Instant.parse(iso).toLocalDateTime(TimeZone.UTC) }.getOrNull()
        ?: runCatching { LocalDateTime(LocalDate.parse(iso.take(10)), LocalTime(0, 0)) }.getOrNull()
        ?: return null
    return formatLocalDate(date)
}

/** The launch statistics hub (Tasks#2318), a port of the Tycho `/stats/` page. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaunchStatsScreen(
    onBack: () -> Unit,
    onOpenYear: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LaunchStatsViewModel = koinViewModel()
) {
    val state by viewModel.model.collectAsStateWithLifecycle()
    val days by viewModel.days.collectAsStateWithLifecycle()
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.stats_screen_title), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.common_back))
                    }
                }
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading && state.isUserInitiated,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            val model = state.data
            when {
                model != null -> StatsHubContent(model, state.isStale, days, viewModel::showYear, onOpenYear)
                state.error != null -> StatsError(onRetry = viewModel::refresh)
                else -> StatsLoading()
            }
        }
    }
}

@Composable
internal fun StatsLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
internal fun StatsError(onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(stringResource(Res.string.stats_error), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        Button(onClick = onRetry, modifier = Modifier.padding(top = 16.dp)) { Text(stringResource(Res.string.common_retry)) }
    }
}

@Composable
internal fun StatsStaleNote(modifier: Modifier = Modifier) {
    Text(
        stringResource(Res.string.stats_stale),
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** A centered column, as wide as [STATS_MAX_WIDTH] at most, that scrolls. */
@Composable
internal fun StatsPage(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = STATS_MAX_WIDTH).fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp)) {
            content()
        }
    }
}

@Composable
private fun StatsHubContent(
    model: StatsModel,
    stale: Boolean,
    days: YearDays?,
    onShowYear: (Int) -> Unit,
    onOpenYear: (Int) -> Unit
) {
    var range by rememberSaveable { mutableStateOf(StatsRange.ALL) }
    var grouping by rememberSaveable { mutableStateOf(StatsGrouping.COUNTRY) }
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    StatsPage {
        if (stale) StatsStaleNote(Modifier.padding(bottom = 12.dp))
        HubHeader(model)
        ChipRow(range, { range = it }, grouping, { grouping = it }, Modifier.padding(top = 20.dp))
        val series = if (grouping == StatsGrouping.COUNTRY) COUNTRY_SERIES else model.providerSeries
        StatsLegend(series.stable(), Modifier.padding(top = 16.dp))
        YearBarsChart(
            years = model.years.stable(),
            range = range,
            seriesKey = grouping,
            values = { if (grouping == StatsGrouping.COUNTRY) it.country else it.provider },
            tones = series.map { it.tone }.stable(),
            selected = selected,
            onSelect = { selected = it },
            description = stringResource(Res.string.stats_chart_years_description),
            modifier = Modifier.padding(top = 16.dp)
        )
        val shown = selected ?: model.currentYear
        LaunchedEffect(shown) { onShowYear(shown) }
        YearHeatmapRow(
            year = shown,
            days = days?.takeIf { it.year == shown }?.counts.orEmpty().stable(),
            crewed = days?.takeIf { it.year == shown }?.crewed.orEmpty().sorted().stable(),
            onOpenYear = onOpenYear,
            modifier = Modifier.padding(top = 16.dp)
        )
        SelectedYearPanel(model, shown, grouping, Modifier.padding(top = 16.dp))
        ThisYearSection(model, onOpenYear, Modifier.padding(top = 40.dp))
        SuccessSection(model, Modifier.padding(top = 36.dp))
        CountryTable(model, Modifier.padding(top = 36.dp))
        RecordsSection(model, onOpenYear, Modifier.padding(top = 36.dp))
        StatsCredit(Modifier.padding(top = 40.dp))
    }
}

@Composable
private fun HubHeader(model: StatsModel) {
    val asOf = statsDateText(model.stats.asOf)
    StatsEyebrow(if (asOf != null) stringResource(Res.string.stats_eyebrow_data_to, asOf) else stringResource(Res.string.stats_eyebrow))
    Text(
        stringResource(Res.string.stats_hub_title),
        modifier = Modifier.padding(top = 8.dp),
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.ExtraBold
    )
    val top = StatsMath.busiest(model.years)
    val peak = StatsMath.coldWarPeak(model.years)
    val passed = peak?.let { p -> model.years.firstOrNull { it.year > 1991 && it.total > p.total } }
    val history = when {
        top != null && peak != null && passed != null ->
            " " + stringResource(Res.string.stats_hub_lede_peak, peak.total, peak.year, passed.year, top.year, top.total)
        top != null -> " " + stringResource(Res.string.stats_hub_lede_busiest, top.year, top.total)
        else -> ""
    }
    Text(
        stringResource(Res.string.stats_hub_lede_total, fmt(model.total)) + history + " " + stringResource(Res.string.stats_hub_lede_tap),
        modifier = Modifier.padding(top = 12.dp),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun ChipRow(
    range: StatsRange,
    onRange: (StatsRange) -> Unit,
    grouping: StatsGrouping,
    onGrouping: (StatsGrouping) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            StatsRange.ALL to Res.string.stats_range_all,
            StatsRange.SINCE_2000 to Res.string.stats_range_2000,
            StatsRange.LAST_10 to Res.string.stats_range_10
        ).forEach { (r, label) ->
            FilterChip(selected = range == r, onClick = { onRange(r) }, label = { Text(stringResource(label)) })
        }
        Spacer(Modifier.padding(horizontal = 4.dp))
        listOf(
            StatsGrouping.COUNTRY to Res.string.stats_grouping_country,
            StatsGrouping.PROVIDER to Res.string.stats_grouping_provider
        ).forEach { (g, label) ->
            FilterChip(selected = grouping == g, onClick = { onGrouping(g) }, label = { Text(stringResource(label)) })
        }
    }
}

/** The picked year's total, its change, and its counts per series. */
@Composable
private fun SelectedYearPanel(model: StatsModel, year: Int, grouping: StatsGrouping, modifier: Modifier = Modifier) {
    val row = model.row(year) ?: return
    val current = year == model.currentYear
    val delta = YearDelta.of(row, model.row(year - 1), current, if (current) model.pace()?.ahead else null)
    val series = if (grouping == StatsGrouping.COUNTRY) COUNTRY_SERIES else model.providerSeries
    val values = if (grouping == StatsGrouping.COUNTRY) row.country else row.provider
    val palette = statsPalette()
    StatsCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(Res.string.stats_year_count, year, launchesText(row.total)), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (delta != null) {
                        Text(
                            deltaText(delta),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (delta.diff > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            series.forEachIndexed { i, s ->
                val n = values.getOrElse(i) { 0 }
                if (n > 0) {
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.padding(end = 8.dp).size(10.dp).background(palette.tone(s.tone), RoundedCornerShape(2.dp)))
                        Text(seriesName(s.label), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text(fmt(n), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ThisYearSection(model: StatsModel, onOpenYear: (Int) -> Unit, modifier: Modifier = Modifier) {
    val year = model.currentYear
    val previousYear = year - 1
    val row = model.row(year) ?: return
    val before = model.row(previousYear)
    val pace = model.pace()
    val us = row.country[0]
    val china = row.country[2]
    val chinaGap = china - (before?.country?.get(2) ?: 0)
    val nowCountries = model.countryTable(year).count { it.year > 0 }
    Column(modifier) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        StatsEyebrow(stringResource(Res.string.stats_this_year), Modifier.padding(top = 24.dp))
        Text(stringResource(Res.string.stats_year_so_far, year), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        val attemptsLabel = when {
            pace == null -> stringResource(Res.string.stats_tile_attempts)
            pace.ahead > 0 -> stringResource(Res.string.stats_tile_attempts_ahead, fmt(pace.ahead), previousYear)
            pace.ahead < 0 -> stringResource(Res.string.stats_tile_attempts_behind, fmt(-pace.ahead), previousYear)
            else -> stringResource(Res.string.stats_tile_attempts_level, previousYear)
        }
        val chinaLabel = when {
            chinaGap > 0 -> stringResource(Res.string.stats_tile_china_more, fmt(chinaGap), previousYear)
            chinaGap < 0 -> stringResource(Res.string.stats_tile_china_short, fmt(-chinaGap), previousYear)
            else -> stringResource(Res.string.stats_tile_china_level, previousYear)
        }
        val usLabel = stringResource(Res.string.stats_tile_us, percentInt(us, row.total))
        val countriesLabel = pluralStringResource(Res.plurals.stats_tile_countries, nowCountries)
        StatTiles(
            modifier = Modifier.padding(top = 20.dp),
            tiles = listOf<@Composable (Modifier) -> Unit>(
                { m -> StatTile(fmt(row.total), attemptsLabel, m.clickable { onOpenYear(year) }) },
                { m -> StatTile(fmt(us), usLabel, m) },
                { m -> StatTile(fmt(china), chinaLabel, m) },
                { m -> StatTile(fmt(nowCountries), countriesLabel, m) }
            ).stable()
        )
        BoxWithConstraints(Modifier.padding(top = 32.dp)) {
            val wide = maxWidth >= 720.dp
            val paceBlock: @Composable (Modifier) -> Unit = { m ->
                if (pace != null) {
                    Column(m) {
                        StatsSectionTitle(stringResource(Res.string.stats_pace_title, previousYear), stringResource(Res.string.stats_pace_subtitle))
                        PaceChart(
                            pace,
                            stringResource(Res.string.stats_pace_description, year, launchesText(pace.total), previousYear, launchesText(pace.sameDate), launchesText(pace.previousTotal)),
                            Modifier.padding(top = 12.dp)
                        )
                        PaceLegend(year, pace.total, pace.previousTotal, Modifier.padding(top = 8.dp))
                    }
                }
            }
            val whoBlock: @Composable (Modifier) -> Unit = { m -> WhoLaunched(model, year, m) }
            if (wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    paceBlock(Modifier.weight(1.9f))
                    whoBlock(Modifier.weight(1f))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
                    paceBlock(Modifier)
                    whoBlock(Modifier)
                }
            }
        }
    }
}

@Composable
private fun WhoLaunched(model: StatsModel, year: Int, modifier: Modifier = Modifier) {
    val providers = model.providersOf(year).named.take(8)
    Column(modifier) {
        StatsSectionTitle(stringResource(Res.string.stats_who_title), stringResource(Res.string.stats_who_subtitle, year))
        if (providers.isEmpty()) {
            Text(stringResource(Res.string.stats_who_none), Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            RankedBars(
                providers.map { NamedCount(CountLabel.Provider(it.name), it.count, 1) }.stable(),
                Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun SuccessSection(model: StatsModel, modifier: Modifier = Modifier) {
    val outcomes = model.outcomes()
    Column(modifier) {
        StatsSectionTitle(stringResource(Res.string.stats_success_title), stringResource(Res.string.stats_success_subtitle))
        if (outcomes.isNotEmpty()) {
            SuccessRateChart(
                outcomes.stable(),
                stringResource(Res.string.stats_success_description, outcomes.first().year, outcomes.last().year),
                Modifier.padding(top = 12.dp)
            )
        }
    }
}

@Composable
private fun CountryTable(model: StatsModel, modifier: Modifier = Modifier) {
    val year = model.currentYear
    val rows = model.countryTable(year)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier) {
        StatsSectionTitle(stringResource(Res.string.stats_by_country))
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp)) {
            Text(stringResource(Res.string.stats_column_country), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = muted)
            Text(year.toString(), Modifier.widthIn(min = 56.dp), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
            Text((year - 1).toString(), Modifier.widthIn(min = 56.dp), style = MaterialTheme.typography.labelMedium, color = muted, textAlign = TextAlign.End)
            Text(stringResource(Res.string.stats_column_since), Modifier.widthIn(min = 80.dp), style = MaterialTheme.typography.labelMedium, color = muted, textAlign = TextAlign.End)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        rows.forEach { c ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text(countryName(c.code), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Text(fmt(c.year), Modifier.widthIn(min = 56.dp), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, textAlign = TextAlign.End)
                Text(fmt(c.previous), Modifier.widthIn(min = 56.dp), style = MaterialTheme.typography.bodyMedium, color = muted, textAlign = TextAlign.End)
                Text(fmt(c.all), Modifier.widthIn(min = 80.dp), style = MaterialTheme.typography.bodyMedium, color = muted, textAlign = TextAlign.End)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun RecordsSection(model: StatsModel, onOpenYear: (Int) -> Unit, modifier: Modifier = Modifier) {
    val top = StatsMath.busiest(model.years)
    val peak = StatsMath.coldWarPeak(model.years)
    val first = model.stats.firstAttempt
    val countries = model.countryTable(model.currentYear).size
    Column(modifier) {
        StatsSectionTitle(stringResource(Res.string.stats_records))
        val cards = buildList<@Composable (Modifier) -> Unit> {
            if (first != null) {
                val firstYear = first.date.take(4).toIntOrNull()
                val date = statsDateText(first.date) ?: first.date
                val value = if (first.date == "1957-10-04") stringResource(Res.string.stats_record_first_sputnik, date) else date
                add { m -> RecordCard(stringResource(Res.string.stats_record_first), value, firstYear, onOpenYear, m) }
            }
            if (top != null) add { m -> RecordCard(stringResource(Res.string.stats_record_busiest), stringResource(Res.string.stats_record_year_value, top.year, fmt(top.total)), top.year, onOpenYear, m) }
            if (peak != null) add { m -> RecordCard(stringResource(Res.string.stats_record_peak), stringResource(Res.string.stats_record_year_value, peak.year, fmt(peak.total)), peak.year, onOpenYear, m) }
            add { m -> RecordCard(stringResource(Res.string.stats_record_all), stringResource(Res.string.stats_record_all_value, fmt(model.total), countries), null, onOpenYear, m) }
        }
        EqualCardGrid(cards.stable(), Modifier.padding(top = 12.dp))
    }
}

/** Two columns of cards, every card the width of a column and the height of the tallest card. */
@Composable
private fun EqualCardGrid(cards: StatsList<@Composable (Modifier) -> Unit>, modifier: Modifier = Modifier) {
    Layout(content = { cards.items.forEach { it(Modifier) } }, modifier = modifier.fillMaxWidth()) { measurables, constraints ->
        val gap = 12.dp.roundToPx()
        val width = constraints.maxWidth
        val column = (width - gap) / 2
        val height = measurables.maxOfOrNull { it.maxIntrinsicHeight(column) } ?: 0
        val placeables = measurables.map { it.measure(Constraints.fixed(column, height)) }
        val rows = (placeables.size + 1) / 2
        layout(width, (rows * height + (rows - 1).coerceAtLeast(0) * gap)) {
            placeables.forEachIndexed { i, p -> p.place((i % 2) * (column + gap), (i / 2) * (height + gap)) }
        }
    }
}

@Composable
private fun RecordCard(label: String, value: String, year: Int?, onOpenYear: (Int) -> Unit, modifier: Modifier = Modifier) {
    StatsCard(modifier) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            if (year != null) OpenYearButton(year, onOpenYear, Modifier.padding(top = 16.dp).fillMaxWidth())
        }
    }
}

/** The year's day heatmap with the button that opens the year: side by side when wide, the button under it when narrow. */
@Composable
private fun YearHeatmapRow(
    year: Int,
    days: StatsList<Int>,
    crewed: StatsList<Int>,
    onOpenYear: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val description = stringResource(Res.string.stats_launch_days_description, year)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        if (maxWidth >= 600.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                YearHeatmap(year, days, crewed, description, Modifier.weight(1f))
                OpenYearButton(year, onOpenYear, Modifier.width(200.dp))
            }
        } else {
            Column {
                YearHeatmap(year, days, crewed, description)
                OpenYearButton(year, onOpenYear, Modifier.padding(top = 16.dp).fillMaxWidth())
            }
        }
    }
}

/** The day heatmap with the crewed key under it when the year has a crewed launch. */
@Composable
private fun YearHeatmap(year: Int, days: StatsList<Int>, crewed: StatsList<Int>, description: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        DayHeatmap(year, days, null, description, crewed = crewed)
        HeatKey(showCrewed = crewed.items.isNotEmpty(), modifier = Modifier.padding(top = 8.dp))
    }
}

/** The full-width button that opens a year's page. */
@Composable
private fun OpenYearButton(year: Int, onOpenYear: (Int) -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(onClick = { onOpenYear(year) }, modifier = modifier, contentPadding = ButtonDefaults.ButtonWithIconContentPadding) {
        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Text(stringResource(Res.string.stats_open_year, year), Modifier.padding(start = ButtonDefaults.IconSpacing))
    }
}

@Preview
@Composable
private fun StatsHubPreview() {
    SpaceLaunchNowPreviewTheme {
        StatsHubContent(StatsPreviewData.model, stale = false, days = YearDays(2026, StatsPreviewData.days), onShowYear = {}, onOpenYear = {})
    }
}

@Preview
@Composable
private fun StatsHubDarkPreview() {
    SpaceLaunchNowPreviewTheme(isDark = true) {
        StatsHubContent(StatsPreviewData.model, stale = true, days = null, onShowYear = {}, onOpenYear = {})
    }
}
