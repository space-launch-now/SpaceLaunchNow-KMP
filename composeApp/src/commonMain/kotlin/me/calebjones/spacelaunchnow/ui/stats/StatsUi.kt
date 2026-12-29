package me.calebjones.spacelaunchnow.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import com.materialkolor.ktx.harmonizeWithPrimary
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.calebjones.spacelaunchnow.domain.stats.CountLabel
import me.calebjones.spacelaunchnow.domain.stats.CountryGroup
import me.calebjones.spacelaunchnow.domain.stats.NamedCount
import me.calebjones.spacelaunchnow.domain.stats.Series
import me.calebjones.spacelaunchnow.domain.stats.SeriesLabel
import me.calebjones.spacelaunchnow.domain.stats.StatsMath
import me.calebjones.spacelaunchnow.domain.stats.YearDelta
import me.calebjones.spacelaunchnow.ui.theme.SpaceLaunchNowPreviewTheme
import me.calebjones.spacelaunchnow.util.NumberFormatUtil
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import spacelaunchnow_kmp.composeapp.generated.resources.*

/** A read-only list that Compose can treat as stable: the stats screens never change a list after they build it. */
@Immutable
data class StatsList<T>(val items: List<T>)

fun <T> List<T>.stable(): StatsList<T> = StatsList(this)

/** The five chart colours, taken from the app theme so they follow the user's colour choice. */
@Immutable
data class StatsPalette(val tones: List<Color>, val previousLine: Color) {
    /** The colour of chart tone 1 to 5. */
    fun tone(tone: Int): Color = tones[(tone - 1).coerceIn(0, tones.lastIndex)]
}

// Tones 2 to 5 of the Tycho Stats design, Night and Day. Tone 1 is the theme's primary colour.
private val NightAccents = listOf(Color(0xFFE76624), Color(0xFF00A888), Color(0xFFD28E05), Color(0xFFE24D8B))
private val DayAccents = listOf(Color(0xFFF47230), Color(0xFF00B894), Color(0xFFF2A600), Color(0xFFEE7FAC))

/**
 * The chart palette for the current theme. Tone 1 is the primary colour. The other tones keep
 * their own hues, so the series stay apart, but are shifted toward the primary colour to match it.
 */
@Composable
fun statsPalette(): StatsPalette {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) {
        val accents = if (scheme.surface.luminance() < 0.5f) NightAccents else DayAccents
        StatsPalette(
            tones = listOf(scheme.primary) + accents.map { scheme.harmonizeWithPrimary(it) },
            previousLine = scheme.outline
        )
    }
}

/** A filled card in the style of the app's other cards (see ExploreCard). */
@Composable
fun StatsCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface
    )
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.medium, colors = colors) { content() }
    } else {
        Card(modifier = modifier, shape = MaterialTheme.shapes.medium, colors = colors) { content() }
    }
}

fun fmt(n: Int): String = NumberFormatUtil.formatNumber(n)

private val MONTHS = listOf(
    Res.string.stats_month_1, Res.string.stats_month_2, Res.string.stats_month_3, Res.string.stats_month_4,
    Res.string.stats_month_5, Res.string.stats_month_6, Res.string.stats_month_7, Res.string.stats_month_8,
    Res.string.stats_month_9, Res.string.stats_month_10, Res.string.stats_month_11, Res.string.stats_month_12
)

@Composable
fun monthName(month: Int): String = stringResource(MONTHS[(month - 1).coerceIn(0, 11)])

/** The twelve month names, January first, for charts that label every month. */
@Composable
fun monthNames(): List<String> = MONTHS.map { stringResource(it) }

private val COUNTRY_NAMES: Map<String, StringResource> = mapOf(
    "US" to Res.string.stats_country_us, "RU" to Res.string.stats_country_ru, "CN" to Res.string.stats_country_cn,
    "FR" to Res.string.stats_country_fr, "JP" to Res.string.stats_country_jp, "IN" to Res.string.stats_country_in,
    "NZ" to Res.string.stats_country_nz, "IR" to Res.string.stats_country_ir, "IL" to Res.string.stats_country_il,
    "IT" to Res.string.stats_country_it, "KP" to Res.string.stats_country_kp, "KR" to Res.string.stats_country_kr,
    "AU" to Res.string.stats_country_au, "MH" to Res.string.stats_country_mh, "BR" to Res.string.stats_country_br,
    "NO" to Res.string.stats_country_no, "GB" to Res.string.stats_country_gb, "DE" to Res.string.stats_country_de,
    "ES" to Res.string.stats_country_es, "SE" to Res.string.stats_country_se
)

/** The name of a country code; with a [year] to 1991, Russia is the Soviet Union. An unnamed code shows as itself. */
@Composable
fun countryName(code: String, year: Int? = null): String {
    if (code == "RU" && year != null && year <= 1991) return stringResource(Res.string.stats_country_su)
    return COUNTRY_NAMES[code]?.let { stringResource(it) } ?: code
}

@Composable
fun seriesName(label: SeriesLabel): String = when (label) {
    is SeriesLabel.Country -> stringResource(
        when (label.group) {
            CountryGroup.UNITED_STATES -> Res.string.stats_series_united_states
            CountryGroup.RUSSIA_USSR -> Res.string.stats_series_russia_ussr
            CountryGroup.CHINA -> Res.string.stats_series_china
            CountryGroup.EUROPE -> Res.string.stats_series_europe
            CountryGroup.REST_OF_WORLD -> Res.string.stats_series_rest_of_world
        }
    )
    is SeriesLabel.Provider -> label.name
    SeriesLabel.EveryoneElse -> stringResource(Res.string.stats_series_everyone_else)
}

@Composable
fun countLabel(label: CountLabel): String = when (label) {
    is CountLabel.Country -> countryName(label.code, label.year)
    is CountLabel.Provider -> label.name
    CountLabel.EveryoneElse -> stringResource(Res.string.stats_series_everyone_else)
    CountLabel.UnknownSite -> stringResource(Res.string.stats_unknown_site)
}

/** The five country series, bottom of the stack first. */
val COUNTRY_SERIES: List<Series> = CountryGroup.entries.map { Series(SeriesLabel.Country(it), it.tone) }

@Composable
fun launchesText(n: Int): String = pluralStringResource(Res.plurals.stats_launches, n, fmt(n))

/** "▲ 11 on 2024", "▼ 14 on 2025, same date", "Level with all of 2025". */
@Composable
fun deltaText(delta: YearDelta): String {
    val n = fmt(kotlin.math.abs(delta.diff))
    return when {
        delta.sameDate -> when {
            delta.diff > 0 -> stringResource(Res.string.stats_delta_up_same_date, n, delta.againstYear)
            delta.diff < 0 -> stringResource(Res.string.stats_delta_down_same_date, n, delta.againstYear)
            else -> stringResource(Res.string.stats_delta_level_same_date, delta.againstYear)
        }
        delta.wholeYear -> when {
            delta.diff > 0 -> stringResource(Res.string.stats_delta_up_all, n, delta.againstYear)
            delta.diff < 0 -> stringResource(Res.string.stats_delta_down_all, n, delta.againstYear)
            else -> stringResource(Res.string.stats_delta_level_all, delta.againstYear)
        }
        else -> when {
            delta.diff > 0 -> stringResource(Res.string.stats_delta_up, n, delta.againstYear)
            delta.diff < 0 -> stringResource(Res.string.stats_delta_down, n, delta.againstYear)
            else -> stringResource(Res.string.stats_delta_level, delta.againstYear)
        }
    }
}

@Composable
fun StatsEyebrow(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.4.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** A section title with an optional line under it. */
@Composable
fun StatsSectionTitle(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (subtitle != null) {
            Text(
                subtitle,
                modifier = Modifier.padding(top = 2.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** A big number with a line under it, as the design's tiles. [up] tints the value for a gain. */
@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier, up: Boolean = false) {
    Column(modifier) {
        HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.onSurface)
        Text(
            value,
            modifier = Modifier.padding(top = 10.dp),
            fontSize = 40.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Light,
            color = if (up) statsPalette().tone(3) else MaterialTheme.colorScheme.onSurface
        )
        Text(
            label,
            modifier = Modifier.padding(top = 6.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Tiles two to a row on a phone, four on a wide screen. */
@Composable
fun StatTiles(tiles: StatsList<@Composable (Modifier) -> Unit>, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val perRow = if (maxWidth >= 720.dp) 4 else 2
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            tiles.items.chunked(perRow).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    row.forEach { tile -> tile(Modifier.weight(1f)) }
                    repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** Named rows with a bar to scale and the count. */
@Composable
fun RankedBars(rows: StatsList<NamedCount>, modifier: Modifier = Modifier) {
    val palette = statsPalette()
    val top = maxOf(1, rows.items.maxOfOrNull { it.count } ?: 1)
    Column(modifier) {
        rows.items.forEach { row ->
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        countLabel(row.label),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(fmt(row.count), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
                Box(
                    Modifier.padding(top = 4.dp)
                        .fillMaxWidth(fraction = (row.count.toFloat() / top).coerceIn(0.01f, 1f))
                        .height(6.dp)
                        .background(palette.tone(row.tone), RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/** The swatches of a stacked chart. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsLegend(series: StatsList<Series>, modifier: Modifier = Modifier) {
    val palette = statsPalette()
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        series.items.forEach { s ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).background(palette.tone(s.tone), RoundedCornerShape(3.dp)))
                Spacer(Modifier.width(8.dp))
                Text(seriesName(s.label), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun StatsCredit(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            stringResource(Res.string.stats_credit),
            modifier = Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Percent of [part] in [whole], rounded. */
fun percentInt(part: Int, whole: Int): Int = kotlin.math.round(StatsMath.percent(part, whole)).toInt()

@Preview
@Composable
private fun StatTilesPreview() {
    SpaceLaunchNowPreviewTheme {
        StatTiles(listOf<@Composable (Modifier) -> Unit>({ StatTile("288", "launches, 12 behind 2025", it) }, { StatTile("145", "from the United States", it, up = true) }).stable())
    }
}

@Preview
@Composable
private fun StatTilesDarkPreview() {
    SpaceLaunchNowPreviewTheme(isDark = true) {
        StatTiles(listOf<@Composable (Modifier) -> Unit>({ StatTile("288", "launches, 12 behind 2025", it) }, { StatTile("145", "from the United States", it, up = true) }).stable())
    }
}

@Preview
@Composable
private fun RankedBarsPreview() {
    SpaceLaunchNowPreviewTheme {
        Column {
            StatsLegend(COUNTRY_SERIES.stable())
            RankedBars(StatsPreviewData.model.countriesOf(2025).stable())
        }
    }
}

@Preview
@Composable
private fun RankedBarsDarkPreview() {
    SpaceLaunchNowPreviewTheme(isDark = true) {
        Column {
            StatsLegend(COUNTRY_SERIES.stable())
            RankedBars(StatsPreviewData.model.countriesOf(2025).stable())
        }
    }
}
