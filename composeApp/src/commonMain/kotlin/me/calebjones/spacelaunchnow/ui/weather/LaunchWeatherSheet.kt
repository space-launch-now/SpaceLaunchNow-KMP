package me.calebjones.spacelaunchnow.ui.weather

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.calebjones.spacelaunchnow.LocalUseUtc
import me.calebjones.spacelaunchnow.data.model.MeasurementSystem
import me.calebjones.spacelaunchnow.domain.model.LaunchWeather
import me.calebjones.spacelaunchnow.domain.model.WeatherHour
import me.calebjones.spacelaunchnow.domain.model.WeatherSource
import me.calebjones.spacelaunchnow.domain.weather.WeatherSky
import me.calebjones.spacelaunchnow.domain.weather.WeatherUnits
import me.calebjones.spacelaunchnow.ui.ads.AdCoveringModalBottomSheet
import me.calebjones.spacelaunchnow.ui.theme.SpaceLaunchNowPreviewTheme
import me.calebjones.spacelaunchnow.util.DateTimeUtil
import me.calebjones.spacelaunchnow.util.openUriSafely
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_cloud_high
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_cloud_low
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_cloud_mid
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_credit_a11y
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_gusts
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_hourly_title
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_hourly_title_pad
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_hourly_title_utc
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_rain_chance
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_rain_short
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_source_archive
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_source_archive_updated
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_speed
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_t0
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_updated
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_unit_celsius
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_unit_fahrenheit
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_units_a11y
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_wind
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_wind_from
import kotlin.math.abs
import kotlinx.datetime.TimeZone

/**
 * The details sheet of the launch weather (Tasks#1691). The free part is the state, the sky, the
 * temperature, the unit switch and the credit. [details] is the Premium part (six facts and the hour
 * cards), [badge] sits under the title, and [source] is the footer text beside the credit. The
 * caller passes the Premium parts through the one gate, [WeatherDetailsGate].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaunchWeatherSheet(
    weather: LaunchWeather,
    subtitle: String?,
    system: MeasurementSystem,
    onSystemChange: (MeasurementSystem) -> Unit,
    onDismiss: () -> Unit,
    badge: @Composable () -> Unit,
    source: @Composable () -> Unit,
    details: @Composable ColumnScope.() -> Unit
) {
    AdCoveringModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        LaunchWeatherSheetContent(weather, subtitle, system, onSystemChange, badge, source, details)
    }
}

/** The body of the sheet, apart from the modal container so it can be previewed and tested. */
@Composable
fun LaunchWeatherSheetContent(
    weather: LaunchWeather,
    subtitle: String?,
    system: MeasurementSystem,
    onSystemChange: (MeasurementSystem) -> Unit,
    badge: @Composable () -> Unit = {},
    source: @Composable () -> Unit = { WeatherSourceText(weather, showAge = true) },
    details: @Composable ColumnScope.() -> Unit
) {
    val sky = WeatherSky.fromCode(weather.weatherCode)
    val skyColor = if (sky == WeatherSky.THUNDERSTORM) thunderstormColor() else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(weather.state.labelRes()),
                    style = MaterialTheme.typography.titleLarge
                )
                subtitle?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                badge()
            }
            UnitSwitch(system, onSystemChange)
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            WeatherSkyIcon(sky, weather.isDay, Modifier.size(64.dp))
            Column {
                weather.temperatureC?.let {
                    Text(
                        text = temperatureShortText(it, system),
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 52.sp, lineHeight = 56.sp, letterSpacing = 0.sp),
                        fontWeight = FontWeight.Light
                    )
                }
                sky?.let {
                    Text(text = skySummaryText(it, weather.cloudCoverPct), style = MaterialTheme.typography.bodyLarge, color = skyColor)
                }
            }
        }

        details()

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f)) { source() }
            CreditLink(weather)
        }
    }
}

@Composable
private fun UnitSwitch(system: MeasurementSystem, onSystemChange: (MeasurementSystem) -> Unit) {
    val groupLabel = stringResource(Res.string.weather_sheet_units_a11y)
    SingleChoiceSegmentedButtonRow(modifier = Modifier.semantics { contentDescription = groupLabel }) {
        SegmentedButton(
            selected = system == MeasurementSystem.METRIC,
            onClick = { onSystemChange(MeasurementSystem.METRIC) },
            icon = {},
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
        ) { Text(stringResource(Res.string.weather_sheet_unit_celsius)) }
        SegmentedButton(
            selected = system == MeasurementSystem.IMPERIAL,
            onClick = { onSystemChange(MeasurementSystem.IMPERIAL) },
            icon = {},
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
        ) { Text(stringResource(Res.string.weather_sheet_unit_fahrenheit)) }
    }
}

/** "Weather: Open-Meteo" with its link. Required by the licence, so it shows to every user. */
@Composable
private fun CreditLink(weather: LaunchWeather) {
    val uriHandler = LocalUriHandler.current
    val url = weather.creditUrl
    val spoken = stringResource(Res.string.weather_sheet_credit_a11y, weather.creditText)
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .then(
                if (url != null) {
                    Modifier
                        .clickable(role = Role.Button) { uriHandler.openUriSafely(url) }
                        .semantics { contentDescription = spoken }
                } else {
                    Modifier
                }
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = weather.creditText,
            style = MaterialTheme.typography.labelMedium,
            color = if (url != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (url != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

/**
 * The Premium part of the sheet: the six facts and the hour cards. The locked view draws this same
 * block, blurred, so a free user sees what Premium gives.
 */
@Composable
fun WeatherDetailsBody(
    weather: LaunchWeather,
    system: MeasurementSystem,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        WeatherFacts(weather, system)
        WeatherHours(weather, system)
    }
}

private class Fact(val label: String, val value: AnnotatedString, val windFromDegrees: Double? = null)

@Composable
private fun WeatherFacts(weather: LaunchWeather, system: MeasurementSystem) {
    val facts = buildList {
        weather.windSpeedMs?.let { speed ->
            val label = weather.windDirectionDeg
                ?.let { stringResource(Res.string.weather_sheet_wind_from, stringResource(WeatherUnits.compass(it).labelRes())) }
                ?: stringResource(Res.string.weather_sheet_wind)
            add(Fact(label, speedText(speed, system), weather.windDirectionDeg))
        }
        weather.windGustMs?.let { add(Fact(stringResource(Res.string.weather_sheet_gusts), speedText(it, system))) }
        weather.precipProbabilityPct?.let { add(percentFact(Res.string.weather_sheet_rain_chance, it)) }
        weather.cloudLowPct?.let { add(percentFact(Res.string.weather_sheet_cloud_low, it)) }
        weather.cloudMidPct?.let { add(percentFact(Res.string.weather_sheet_cloud_mid, it)) }
        weather.cloudHighPct?.let { add(percentFact(Res.string.weather_sheet_cloud_high, it)) }
    }
    // Three narrow tiles do not hold large text.
    val columns = if (LocalDensity.current.fontScale > 1.3f) 2 else 3
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        facts.chunked(columns).forEach { row ->
            Row(modifier = Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { FactTile(it, Modifier.weight(1f).fillMaxHeight()) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** "8 km/h" with the unit small and muted. */
@Composable
private fun speedText(metresPerSecond: Double, system: MeasurementSystem): AnnotatedString {
    val unit = speedUnitText(system)
    return withPartStyled(
        text = stringResource(Res.string.weather_sheet_speed, WeatherUnits.speed(metresPerSecond, system), unit),
        part = unit,
        style = SpanStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, color = MaterialTheme.colorScheme.onSurfaceVariant)
    )
}

@Composable
private fun percentFact(label: StringResource, percent: Double) =
    Fact(stringResource(label), AnnotatedString(percentText(percent)))

@Composable
private fun FactTile(fact: Fact, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = weatherTileColor()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(fact.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                fact.windFromDegrees?.let { WindArrow(it, Modifier.size(14.dp)) }
                Text(fact.value, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** The launch pad's time zone, for the hour cards; null when the launch does not name one. */
internal val LocalPadTimeZone = staticCompositionLocalOf<TimeZone?> { null }

@Composable
private fun WeatherHours(weather: LaunchWeather, system: MeasurementSystem) {
    if (weather.hourly.isEmpty()) return
    val useUtc = LocalUseUtc.current
    val padZone = LocalPadTimeZone.current
    // T-0 is the hour nearest the reading's own time, when it is within half an hour.
    val t0Index = weather.hourly.indices.minByOrNull { abs(weather.hourly[it].validTime.toEpochMilliseconds() - weather.validTime.toEpochMilliseconds()) }
        ?.takeIf { abs(weather.hourly[it].validTime.toEpochMilliseconds() - weather.validTime.toEpochMilliseconds()) <= 30 * 60_000L }
    val title = when {
        padZone != null -> Res.string.weather_sheet_hourly_title_pad
        useUtc -> Res.string.weather_sheet_hourly_title_utc
        else -> Res.string.weather_sheet_hourly_title
    }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(title), style = MaterialTheme.typography.labelMedium, color = muted, modifier = Modifier.weight(1f))
            Text(stringResource(Res.string.weather_sheet_rain_short), style = MaterialTheme.typography.labelMedium, color = muted)
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            weather.hourly.forEachIndexed { index, hour ->
                HourCard(hour, isT0 = index == t0Index, system = system, useUtc = useUtc, padZone = padZone)
            }
        }
    }
}

@Composable
private fun HourCard(hour: WeatherHour, isT0: Boolean, system: MeasurementSystem, useUtc: Boolean, padZone: TimeZone?) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isT0) scheme.primaryContainer else weatherTileColor(),
        contentColor = if (isT0) scheme.onPrimaryContainer else scheme.onSurface
    ) {
        Column(
            modifier = Modifier.widthIn(min = 52.dp).padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isT0) stringResource(Res.string.weather_sheet_t0) else hourLabel(hour.validTime, useUtc, padZone),
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.sp),
                maxLines = 1
            )
            WeatherSkyIcon(
                sky = WeatherSky.fromCode(hour.weatherCode),
                isDay = hour.isDay,
                modifier = Modifier.padding(vertical = 2.dp).size(28.dp),
                // The T-0 card is a strong blue in both themes, where the colour icons read best.
                onStrongColor = isT0
            )
            hour.temperatureC?.let { Text(temperatureShortText(it, system), style = MaterialTheme.typography.titleSmall) }
            hour.precipProbabilityPct?.let {
                Text(
                    text = percentText(it),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Normal,
                    color = if (isT0) scheme.onPrimaryContainer else scheme.primary
                )
            }
        }
    }
}

/** The app's tile colour, as `InfoTile` uses it, for the fact tiles and the hour cards. */
@Composable
private fun weatherTileColor() = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)

/**
 * The footer beside the credit. A forecast shows only its age, and only with [showAge] (Premium).
 * A record kept after liftoff names itself, with the time it was taken under [showAge].
 */
@Composable
internal fun WeatherSourceText(weather: LaunchWeather, showAge: Boolean) {
    val useUtc = LocalUseUtc.current
    val text = if (showAge) {
        val time = DateTimeUtil.formatLaunchTime(weather.fetchedAt, useUtc)
        when (weather.source) {
            WeatherSource.MODEL -> stringResource(Res.string.weather_sheet_updated, time)
            WeatherSource.ARCHIVE -> stringResource(Res.string.weather_sheet_source_archive_updated, time)
        }
    } else {
        when (weather.source) {
            WeatherSource.MODEL -> return
            WeatherSource.ARCHIVE -> stringResource(Res.string.weather_sheet_source_archive)
        }
    }
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Preview
@Composable
private fun LaunchWeatherSheetPreviewLight() {
    SpaceLaunchNowPreviewTheme {
        Surface {
            LaunchWeatherSheetContent(previewWeather(), "Wenchang · Commercial LC-2", MeasurementSystem.METRIC, {}) {
                WeatherDetailsBody(previewWeather(), MeasurementSystem.METRIC)
            }
        }
    }
}

@Preview
@Composable
private fun LaunchWeatherSheetPreviewDark() {
    SpaceLaunchNowPreviewTheme(isDark = true) {
        Surface {
            LaunchWeatherSheetContent(previewWeather(code = 95), "Cape Canaveral · SLC-40", MeasurementSystem.IMPERIAL, {}) {
                WeatherDetailsBody(previewWeather(code = 95), MeasurementSystem.IMPERIAL)
            }
        }
    }
}
