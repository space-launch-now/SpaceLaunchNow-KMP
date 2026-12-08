package me.calebjones.spacelaunchnow.ui.weather

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ArrowUpward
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_close_a11y
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_cloud_high
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_cloud_low
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_cloud_mid
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_credit_a11y
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_gusts
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_hourly_title
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_rain_chance
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_rain_short
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_source_archive
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_source_archive_updated
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_source_model
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_source_model_updated
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_speed
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_t0
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_unit_celsius
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_unit_fahrenheit
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_units_a11y
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_wind
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_wind_from
import kotlin.math.abs

/**
 * The details sheet of the launch weather (Tasks#1691). The free part is the state, the sky, the
 * temperature, the unit switch and the credit. [details] is the Premium part (six facts, the hour
 * cards, the age of the reading); the caller passes it through the one gate, [WeatherDetailsGate].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaunchWeatherSheet(
    weather: LaunchWeather,
    subtitle: String?,
    system: MeasurementSystem,
    onSystemChange: (MeasurementSystem) -> Unit,
    onDismiss: () -> Unit,
    details: @Composable ColumnScope.() -> Unit
) {
    AdCoveringModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        LaunchWeatherSheetContent(weather, subtitle, system, onSystemChange, details)
    }
}

/** The body of the sheet, apart from the modal container so it can be previewed and tested. */
@Composable
fun LaunchWeatherSheetContent(
    weather: LaunchWeather,
    subtitle: String?,
    system: MeasurementSystem,
    onSystemChange: (MeasurementSystem) -> Unit,
    details: @Composable ColumnScope.() -> Unit
) {
    val sky = WeatherSky.fromCode(weather.weatherCode)
    val skyColor = if (sky == WeatherSky.THUNDERSTORM) thunderstormColor() else MaterialTheme.colorScheme.onSurface
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(weather.state.labelRes()),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                subtitle?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            UnitSwitch(system, onSystemChange)
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                imageVector = sky?.icon(weather.isDay) ?: UnknownSkyIcon,
                contentDescription = null,
                tint = skyColor,
                modifier = Modifier.size(40.dp)
            )
            weather.temperatureC?.let {
                Text(
                    text = temperatureShortText(it, system),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold
                )
            }
            sky?.let {
                Text(
                    text = stringResource(it.labelRes()),
                    style = MaterialTheme.typography.titleMedium,
                    color = skyColor
                )
            }
        }

        details()

        CreditLink(weather)
    }
}

@Composable
private fun UnitSwitch(system: MeasurementSystem, onSystemChange: (MeasurementSystem) -> Unit) {
    val groupLabel = stringResource(Res.string.weather_sheet_units_a11y)
    SingleChoiceSegmentedButtonRow(modifier = Modifier.semantics { contentDescription = groupLabel }) {
        SegmentedButton(
            selected = system == MeasurementSystem.METRIC,
            onClick = { onSystemChange(MeasurementSystem.METRIC) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
        ) { Text(stringResource(Res.string.weather_sheet_unit_celsius)) }
        SegmentedButton(
            selected = system == MeasurementSystem.IMPERIAL,
            onClick = { onSystemChange(MeasurementSystem.IMPERIAL) },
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
 * The Premium part of the sheet: the six facts, the hour cards and the footer with the age of the
 * reading. The locked view draws this same block, blurred, so a free user sees what Premium gives.
 */
@Composable
fun WeatherDetailsBody(
    weather: LaunchWeather,
    system: MeasurementSystem,
    showAge: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        WeatherFacts(weather, system)
        WeatherHours(weather, system)
        WeatherSourceFooter(weather, showAge)
    }
}

private class Fact(val label: String, val value: String, val windFromDegrees: Double? = null)

@Composable
private fun WeatherFacts(weather: LaunchWeather, system: MeasurementSystem) {
    val unit = speedUnitText(system)
    val facts = buildList {
        weather.windSpeedMs?.let { speed ->
            val label = weather.windDirectionDeg
                ?.let { stringResource(Res.string.weather_sheet_wind_from, stringResource(WeatherUnits.compass(it).labelRes())) }
                ?: stringResource(Res.string.weather_sheet_wind)
            add(Fact(label, stringResource(Res.string.weather_sheet_speed, WeatherUnits.speed(speed, system), unit), weather.windDirectionDeg))
        }
        weather.windGustMs?.let {
            add(Fact(stringResource(Res.string.weather_sheet_gusts), stringResource(Res.string.weather_sheet_speed, WeatherUnits.speed(it, system), unit)))
        }
        weather.precipProbabilityPct?.let {
            add(Fact(stringResource(Res.string.weather_sheet_rain_chance), "${WeatherUnits.percent(it)}%"))
        }
        weather.cloudLowPct?.let { add(Fact(stringResource(Res.string.weather_sheet_cloud_low), "${WeatherUnits.percent(it)}%")) }
        weather.cloudMidPct?.let { add(Fact(stringResource(Res.string.weather_sheet_cloud_mid), "${WeatherUnits.percent(it)}%")) }
        weather.cloudHighPct?.let { add(Fact(stringResource(Res.string.weather_sheet_cloud_high), "${WeatherUnits.percent(it)}%")) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        facts.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { FactTile(it, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun FactTile(fact: Fact, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(fact.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                fact.windFromDegrees?.let {
                    Icon(
                        Icons.Filled.ArrowUpward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp).rotate(WeatherUnits.arrowRotation(it))
                    )
                }
                Text(fact.value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun WeatherHours(weather: LaunchWeather, system: MeasurementSystem) {
    if (weather.hourly.isEmpty()) return
    val useUtc = LocalUseUtc.current
    // T-0 is the hour nearest the reading's own time, when it is within half an hour.
    val t0Index = weather.hourly.indices.minByOrNull { abs(weather.hourly[it].validTime.toEpochMilliseconds() - weather.validTime.toEpochMilliseconds()) }
        ?.takeIf { abs(weather.hourly[it].validTime.toEpochMilliseconds() - weather.validTime.toEpochMilliseconds()) <= 30 * 60_000L }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.weather_sheet_hourly_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(stringResource(Res.string.weather_sheet_rain_short), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            weather.hourly.forEachIndexed { index, hour ->
                HourCard(hour, isT0 = index == t0Index, system = system, useUtc = useUtc)
            }
        }
    }
}

@Composable
private fun HourCard(hour: WeatherHour, isT0: Boolean, system: MeasurementSystem, useUtc: Boolean) {
    val sky = WeatherSky.fromCode(hour.weatherCode)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isT0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
        contentColor = if (isT0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Column(
            modifier = Modifier.width(72.dp).padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (isT0) stringResource(Res.string.weather_sheet_t0) else DateTimeUtil.formatLaunchTime(hour.validTime, useUtc),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isT0) FontWeight.Bold else FontWeight.Normal
            )
            Icon(
                imageVector = sky?.icon(hour.isDay) ?: UnknownSkyIcon,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            hour.temperatureC?.let { Text(temperatureShortText(it, system), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
            hour.precipProbabilityPct?.let { Text("${WeatherUnits.percent(it)}%", style = MaterialTheme.typography.labelSmall) }
        }
    }
}

@Composable
private fun WeatherSourceFooter(weather: LaunchWeather, showAge: Boolean) {
    val useUtc = LocalUseUtc.current
    val text = if (showAge) {
        val time = DateTimeUtil.formatLaunchTime(weather.fetchedAt, useUtc)
        when (weather.source) {
            WeatherSource.MODEL -> stringResource(Res.string.weather_sheet_source_model_updated, time)
            WeatherSource.ARCHIVE -> stringResource(Res.string.weather_sheet_source_archive_updated, time)
        }
    } else {
        when (weather.source) {
            WeatherSource.MODEL -> stringResource(Res.string.weather_sheet_source_model)
            WeatherSource.ARCHIVE -> stringResource(Res.string.weather_sheet_source_archive)
        }
    }
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Preview
@Composable
private fun LaunchWeatherSheetPreviewLight() {
    SpaceLaunchNowPreviewTheme {
        Surface {
            LaunchWeatherSheetContent(previewWeather(), "Wenchang · Commercial LC-2", MeasurementSystem.METRIC, {}) {
                WeatherDetailsBody(previewWeather(), MeasurementSystem.METRIC, showAge = true)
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
                WeatherDetailsBody(previewWeather(code = 95), MeasurementSystem.IMPERIAL, showAge = true)
            }
        }
    }
}
