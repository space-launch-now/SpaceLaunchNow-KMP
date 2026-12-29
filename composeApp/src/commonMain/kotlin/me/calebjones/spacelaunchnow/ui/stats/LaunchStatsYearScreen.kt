package me.calebjones.spacelaunchnow.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import me.calebjones.spacelaunchnow.domain.model.Launch
import me.calebjones.spacelaunchnow.domain.stats.CountLabel
import me.calebjones.spacelaunchnow.domain.stats.FIRST_STATS_YEAR
import me.calebjones.spacelaunchnow.domain.stats.NamedCount
import me.calebjones.spacelaunchnow.domain.stats.StatsMath
import me.calebjones.spacelaunchnow.domain.stats.StatsModel
import me.calebjones.spacelaunchnow.domain.stats.YearFacts
import me.calebjones.spacelaunchnow.ui.schedule.components.ScheduleLaunchView
import me.calebjones.spacelaunchnow.ui.theme.SpaceLaunchNowPreviewTheme
import me.calebjones.spacelaunchnow.ui.viewmodel.LaunchStatsYearViewModel
import me.calebjones.spacelaunchnow.ui.viewmodel.YearLaunchesState
import me.calebjones.spacelaunchnow.util.formatLocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel
import spacelaunchnow_kmp.composeapp.generated.resources.*

/** Years in the strip under the top bar. */
private const val STRIP = 11

/** One year of launch statistics (Tasks#2318), a port of the Tycho `/stats/<year>/` page. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaunchStatsYearScreen(
    year: Int,
    onBack: () -> Unit,
    onOpenLaunch: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LaunchStatsYearViewModel = koinViewModel()
) {
    LaunchedEffect(year) { viewModel.load(year) }
    val shownYear by viewModel.year.collectAsStateWithLifecycle()
    val state by viewModel.model.collectAsStateWithLifecycle()
    val days by viewModel.days.collectAsStateWithLifecycle()
    val crewed by viewModel.crewed.collectAsStateWithLifecycle()
    val launches by viewModel.launches.collectAsStateWithLifecycle()
    val current = shownYear ?: year
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.stats_year_title, current), fontWeight = FontWeight.Bold) },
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
            isRefreshing = state.isLoading && state.data != null,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            val model = state.data
            when {
                model != null && model.row(current) != null -> StatsYearContent(
                    model = model,
                    year = current,
                    days = days?.stable(),
                    crewed = crewed.sorted().stable(),
                    launches = launches,
                    stale = state.isStale,
                    onYear = { viewModel.load(it) },
                    onAllYears = onBack,
                    onMonth = viewModel::selectMonth,
                    onMore = viewModel::loadMore,
                    onOpenLaunch = onOpenLaunch
                )
                state.error != null -> StatsError(onRetry = viewModel::refresh)
                model != null -> StatsError(onRetry = onBack)
                else -> StatsLoading()
            }
        }
    }
}

@Composable
private fun StatsYearContent(
    model: StatsModel,
    year: Int,
    days: StatsList<Int>?,
    crewed: StatsList<Int>,
    launches: YearLaunchesState,
    stale: Boolean,
    onYear: (Int) -> Unit,
    onAllYears: () -> Unit,
    onMonth: (Int?) -> Unit,
    onMore: () -> Unit,
    onOpenLaunch: (String) -> Unit
) {
    val facts = YearFacts.of(model, year, days?.items)
    val months = model.monthsOf(year).country
    val selectedMonth = launches.month
    StatsPage {
        YearStrip(model, year, onYear, onAllYears)
        if (stale) StatsStaleNote(Modifier.padding(top = 12.dp))
        YearHeader(model, facts, Modifier.padding(top = 20.dp))
        YearTiles(facts, Modifier.padding(top = 24.dp))
        YearBreakdown(model, year, Modifier.padding(top = 32.dp))

        StatsSectionTitle(stringResource(Res.string.stats_by_month), stringResource(Res.string.stats_by_month_hint), Modifier.padding(top = 36.dp))
        StatsLegend(COUNTRY_SERIES.stable(), Modifier.padding(top = 12.dp))
        MonthBarsChart(
            months = months.stable(),
            tones = COUNTRY_SERIES.map { it.tone }.stable(),
            selected = selectedMonth,
            onSelect = { m -> onMonth(if (m == selectedMonth) null else m) },
            description = stringResource(Res.string.stats_by_month_description, year),
            modifier = Modifier.padding(top = 12.dp)
        )
        if (days != null && days.items.isNotEmpty()) {
            StatsSectionTitle(stringResource(Res.string.stats_launch_days), modifier = Modifier.padding(top = 28.dp))
            DayHeatmap(
                year = year,
                days = days,
                selected = selectedMonth,
                description = stringResource(Res.string.stats_launch_days_description, year),
                modifier = Modifier.padding(top = 12.dp),
                crewed = crewed
            )
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                HeatKey()
                if (crewed.items.isNotEmpty()) CrewedKey(Modifier.padding(start = 16.dp))
            }
        }

        YearLaunchList(year, launches, onMonth, onMore, onOpenLaunch, Modifier.padding(top = 36.dp))
        YearNeighbours(model, year, onYear, onAllYears, Modifier.padding(top = 32.dp))
        StatsCredit(Modifier.padding(top = 32.dp))
    }
}

@Composable
private fun YearStrip(model: StatsModel, year: Int, onYear: (Int) -> Unit, onAllYears: () -> Unit) {
    val start = maxOf(FIRST_STATS_YEAR, minOf(model.currentYear - STRIP + 1, year - 5))
    val strip = (start until start + STRIP).filter { it <= model.currentYear }
    val listState = rememberLazyListState()
    LaunchedEffect(year) { listState.animateScrollToItem(maxOf(0, strip.indexOf(year))) }
    LazyRow(state = listState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { FilterChip(selected = false, onClick = onAllYears, label = { Text(stringResource(Res.string.stats_all_years)) }) }
        items(strip, key = { it }) { y ->
            FilterChip(selected = y == year, onClick = { onYear(y) }, label = { Text(y.toString()) })
        }
    }
}

@Composable
private fun YearHeader(model: StatsModel, facts: YearFacts, modifier: Modifier = Modifier) {
    val eyebrow = when {
        facts.current -> statsDateText(model.stats.asOf)?.let { stringResource(Res.string.stats_eyebrow_data_to, it) } ?: stringResource(Res.string.stats_eyebrow)
        facts.rank == 1 -> stringResource(Res.string.stats_year_eyebrow_busiest)
        facts.previous == null -> stringResource(Res.string.stats_year_eyebrow_first)
        else -> stringResource(Res.string.stats_year_eyebrow_rank, facts.rank, facts.of)
    }
    Column(modifier) {
        StatsEyebrow(eyebrow)
        Text(
            stringResource(Res.string.stats_year_title, facts.year),
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            yearLede(facts),
            modifier = Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** The year's sentences, written from its numbers (Tycho `yearLede`, in short sentences that translate). */
@Composable
private fun yearLede(facts: YearFacts): String {
    val parts = mutableListOf<String>()
    val total = fmt(facts.total)
    parts += if (facts.current) {
        pluralStringResource(Res.plurals.stats_year_lede_has, facts.total, total, facts.year)
    } else {
        pluralStringResource(Res.plurals.stats_year_lede_had, facts.total, total, facts.year)
    }
    if (facts.total == 0) return parts.joinToString(" ")
    val previous = facts.previous
    if (previous == null) {
        parts += stringResource(Res.string.stats_year_lede_first)
    } else {
        if (facts.rank == 1 && !facts.current) parts += stringResource(Res.string.stats_year_lede_record)
        val diff = facts.total - previous.total
        val n = fmt(kotlin.math.abs(diff))
        parts += when {
            facts.current && diff > 0 -> stringResource(Res.string.stats_year_lede_more_all, n, previous.year)
            facts.current && diff < 0 -> stringResource(Res.string.stats_year_lede_fewer_all, n, previous.year)
            facts.current -> stringResource(Res.string.stats_year_lede_level_all, previous.year)
            diff > 0 -> stringResource(Res.string.stats_year_lede_more, n, previous.year)
            diff < 0 -> stringResource(Res.string.stats_year_lede_fewer, n, previous.year)
            else -> stringResource(Res.string.stats_year_lede_level, previous.year)
        }
    }
    facts.countries.firstOrNull()?.let { first ->
        parts += stringResource(Res.string.stats_year_lede_country, countLabel(first.label), first.count)
        if (facts.countries.size > 1) {
            parts += pluralStringResource(Res.plurals.stats_year_lede_countries, facts.countries.size, facts.countries.size)
        }
    }
    // One launch a month, or one a day, is no record worth a sentence.
    facts.month?.takeIf { it.second > 1 }?.let { (month, count) ->
        parts += stringResource(Res.string.stats_year_lede_month, monthName(month), count)
        facts.day?.takeIf { it.second > 1 }?.let { (index, n) ->
            val date = StatsMath.dateOf(facts.year, index)
            parts += stringResource(Res.string.stats_year_lede_day, formatLocalDate(LocalDateTime(date, LocalTime(0, 0))), n)
        }
    }
    return parts.joinToString(" ")
}

@Composable
private fun YearTiles(facts: YearFacts, modifier: Modifier = Modifier) {
    val previous = facts.previous
    val diff = previous?.let { facts.total - it.total } ?: 0
    val attempts = stringResource(if (facts.current) Res.string.stats_tile_attempts_so_far else Res.string.stats_tile_attempts)
    val rankValue = stringResource(Res.string.stats_tile_rank_value, facts.rank)
    val rankLabel = stringResource(Res.string.stats_tile_rank, facts.of)
    val deltaValue = "${if (diff > 0) "+" else if (diff < 0) "−" else ""}${fmt(kotlin.math.abs(diff))}"
    val deltaLabel = previous?.let {
        stringResource(if (facts.current) Res.string.stats_tile_delta_all else Res.string.stats_tile_delta, it.year, fmt(it.total))
    }
    val firstValue = stringResource(Res.string.stats_tile_first_value)
    val firstLabel = stringResource(Res.string.stats_tile_first)
    val lastLabel = if (facts.activeDays != null) {
        stringResource(Res.string.stats_tile_active_days)
    } else {
        pluralStringResource(Res.plurals.stats_tile_countries, facts.countries.size)
    }
    StatTiles(
        modifier = modifier,
        tiles = listOf<@Composable (Modifier) -> Unit>(
            { m -> StatTile(fmt(facts.total), attempts, m) },
            { m -> StatTile(rankValue, rankLabel, m) },
            { m -> if (deltaLabel != null) StatTile(deltaValue, deltaLabel, m, up = diff > 0) else StatTile(firstValue, firstLabel, m) },
            { m -> StatTile(fmt(facts.activeDays ?: facts.countries.size), lastLabel, m) }
        ).stable()
    )
}

@Composable
private fun YearBreakdown(model: StatsModel, year: Int, modifier: Modifier = Modifier) {
    val unknown = model.unknownCountry(year)
    val countryRows = model.countriesOf(year) + if (unknown > 0) listOf(NamedCount(CountLabel.UnknownSite, unknown, 5)) else emptyList()
    val providers = model.providersOf(year)
    val providerRows = if (providers.named.isEmpty()) {
        emptyList()
    } else {
        providers.named.map { NamedCount(CountLabel.Provider(it.name), it.count, 1) } +
            if (providers.other > 0) listOf(NamedCount(CountLabel.EveryoneElse, providers.other, 5)) else emptyList()
    }
    val countryBlock: @Composable (Modifier) -> Unit = { m ->
        Column(m) {
            StatsSectionTitle(stringResource(Res.string.stats_by_country))
            RankedBars(countryRows.stable(), Modifier.padding(top = 8.dp))
        }
    }
    val providerBlock: @Composable (Modifier) -> Unit = { m ->
        Column(m) {
            StatsSectionTitle(stringResource(Res.string.stats_by_provider))
            if (providerRows.isEmpty()) {
                Text(
                    stringResource(Res.string.stats_year_providers_none, year),
                    Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                RankedBars(providerRows.stable(), Modifier.padding(top = 8.dp))
            }
        }
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        if (maxWidth >= 720.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                countryBlock(Modifier.weight(1f))
                providerBlock(Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
                countryBlock(Modifier)
                providerBlock(Modifier)
            }
        }
    }
}

@Composable
private fun HeatKey(modifier: Modifier = Modifier) {
    val palette = statsPalette()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(Res.string.stats_heat_none), style = MaterialTheme.typography.labelSmall, color = muted)
        listOf(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), palette.tone(1).copy(alpha = 0.45f), palette.tone(1).copy(alpha = 0.75f), palette.tone(1)).forEach {
            Box(Modifier.size(12.dp).background(it, RoundedCornerShape(2.dp)))
        }
        Text(stringResource(Res.string.stats_heat_many), style = MaterialTheme.typography.labelSmall, color = muted)
    }
}

@Composable
private fun YearLaunchList(
    year: Int,
    state: YearLaunchesState,
    onMonth: (Int?) -> Unit,
    onMore: () -> Unit,
    onOpenLaunch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val monthNames = monthNames()
    Column(modifier) {
        val title = state.month?.let { stringResource(Res.string.stats_month_launches, monthNames[it - 1], year) }
            ?: stringResource(Res.string.stats_year_launches, year)
        Row(verticalAlignment = Alignment.Bottom) {
            StatsSectionTitle(title, modifier = Modifier.weight(1f))
            if (!state.isLoading || state.launches.isNotEmpty()) {
                Text(launchesText(state.count), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        LazyRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { FilterChip(selected = state.month == null, onClick = { onMonth(null) }, label = { Text(stringResource(Res.string.stats_all_months)) }) }
            items((1..12).toList(), key = { it }) { m ->
                FilterChip(selected = state.month == m, onClick = { onMonth(m) }, label = { Text(monthNames[m - 1].take(3)) })
            }
        }
        Column(Modifier.padding(top = 8.dp)) {
            state.launches.forEach { launch ->
                LaunchRow(launch, onOpenLaunch)
            }
        }
        when {
            state.isLoading -> Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.error != null -> Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(Res.string.stats_list_error), color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { onMonth(state.month) }) { Text(stringResource(Res.string.common_retry)) }
            }
            state.launches.isEmpty() -> Text(
                stringResource(Res.string.stats_list_empty),
                Modifier.fillMaxWidth().padding(16.dp),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            state.hasMore -> OutlinedButton(onClick = onMore, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text(stringResource(Res.string.stats_show_more))
            }
        }
    }
}

@Composable
private fun LaunchRow(launch: Launch, onOpenLaunch: (String) -> Unit) {
    ScheduleLaunchView(launch = launch, onClick = { onOpenLaunch(launch.id) })
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun YearNeighbours(model: StatsModel, year: Int, onYear: (Int) -> Unit, onAllYears: () -> Unit, modifier: Modifier = Modifier) {
    val previous = model.row(year - 1)
    val next = model.row(year + 1)
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (previous != null) {
            YearCard("← " + stringResource(Res.string.stats_previous_year), stringResource(Res.string.stats_year_count, previous.year, launchesText(previous.total)), Modifier.weight(1f).fillMaxHeight()) { onYear(previous.year) }
        } else {
            Spacer(Modifier.weight(1f))
        }
        YearCard(stringResource(Res.string.stats_all_years), stringResource(Res.string.stats_years_span), Modifier.weight(1f).fillMaxHeight(), onClick = onAllYears)
        if (next != null) {
            YearCard(stringResource(Res.string.stats_next_year) + " →", stringResource(Res.string.stats_year_count, next.year, launchesText(next.total)), Modifier.weight(1f).fillMaxHeight()) { onYear(next.year) }
        } else {
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun YearCard(kicker: String, title: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    StatsCard(modifier, onClick = onClick) {
        Column(Modifier.padding(12.dp)) {
            Text(kicker, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Preview
@Composable
private fun StatsYearPreview() {
    SpaceLaunchNowPreviewTheme {
        StatsYearContent(StatsPreviewData.model, 2026, StatsPreviewData.days.stable(), listOf(40, 120).stable(), YearLaunchesState(count = 0), false, {}, {}, {}, {}, {})
    }
}

@Preview
@Composable
private fun StatsYearDarkPreview() {
    SpaceLaunchNowPreviewTheme(isDark = true) {
        StatsYearContent(StatsPreviewData.model, 1967, null, StatsList(emptyList()), YearLaunchesState(month = 3, count = 0), true, {}, {}, {}, {}, {})
    }
}
