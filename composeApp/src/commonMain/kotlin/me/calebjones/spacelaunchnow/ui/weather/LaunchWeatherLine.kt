package me.calebjones.spacelaunchnow.ui.weather

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.calebjones.spacelaunchnow.data.model.MeasurementSystem
import me.calebjones.spacelaunchnow.domain.model.LaunchWeather
import me.calebjones.spacelaunchnow.domain.model.WeatherSource
import me.calebjones.spacelaunchnow.domain.model.WeatherState
import me.calebjones.spacelaunchnow.domain.weather.WeatherSky
import me.calebjones.spacelaunchnow.ui.theme.SpaceLaunchNowPreviewTheme
import kotlinx.datetime.Instant
import org.jetbrains.compose.ui.tooling.preview.Preview

/**
 * The weather line of the launch overview card (Tasks#1691): the sky icon, then the state, the sky
 * and temperature, the wind with an arrow, and one more fact. A hairline sits above it, inside the date band.
 * The whole line is one button that opens the details sheet; a screen reader reads one label.
 * It never shows a lock or a badge, and it never shows the Launch Library GO %.
 */
@Composable
fun LaunchWeatherLine(
    weather: LaunchWeather,
    system: MeasurementSystem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val text = rememberWeatherLineText(weather, system)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .clearAndSetSemantics { contentDescription = text.spoken }
                .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WeatherSkyIcon(text.sky, weather.isDay, Modifier.size(36.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = text.stateLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.66.sp),
                    color = muted
                )
                text.skyAndTemperature?.let {
                    Text(
                        text = stormInAmber(it, text),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                text.windAndFact?.let { windAndFact ->
                    CompositionLocalProvider(LocalContentColor provides muted) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            weather.windDirectionDeg?.let { WindArrow(it, Modifier.padding(top = 2.dp).size(13.dp)) }
                            Text(
                                text = windAndFact,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp, letterSpacing = 0.sp)
                            )
                        }
                    }
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = muted, modifier = Modifier.size(20.dp))
        }
    }
}

/** Only the word "Thunderstorm" is amber; the temperature beside it keeps the text colour. */
@Composable
private fun stormInAmber(skyAndTemperature: String, text: WeatherLineText): AnnotatedString =
    if (text.sky == WeatherSky.THUNDERSTORM && text.skyWords != null) {
        withPartStyled(skyAndTemperature, text.skyWords, SpanStyle(color = thunderstormColor()))
    } else {
        AnnotatedString(skyAndTemperature)
    }

internal fun previewWeather(
    state: WeatherState = WeatherState.FORECAST,
    code: Int? = 51,
    isDay: Boolean = true,
    temperatureC: Double? = 26.0,
    precip: Double? = 92.0,
    cloud: Double? = 98.0
): LaunchWeather {
    val t0 = Instant.fromEpochMilliseconds(1_765_378_800_000L) // 2025-12-10T15:00:00Z
    return LaunchWeather(
        state = state,
        validTime = t0,
        fetchedAt = Instant.fromEpochMilliseconds(t0.toEpochMilliseconds() - 11 * 3_600_000L),
        isDay = isDay,
        temperatureC = temperatureC,
        windSpeedMs = 2.2,
        windGustMs = 5.5,
        windDirectionDeg = 67.0,
        cloudCoverPct = cloud,
        cloudLowPct = 98.0,
        cloudMidPct = 20.0,
        cloudHighPct = 80.0,
        precipProbabilityPct = precip,
        weatherCode = code,
        source = if (state == WeatherState.LIFTOFF) WeatherSource.ARCHIVE else WeatherSource.MODEL,
        creditText = "Weather: Open-Meteo",
        creditUrl = "https://open-meteo.com/",
        hourly = (-2..4).map { h ->
            me.calebjones.spacelaunchnow.domain.model.WeatherHour(
                validTime = Instant.fromEpochMilliseconds(t0.toEpochMilliseconds() + h * 3_600_000L),
                isDay = isDay,
                temperatureC = (temperatureC ?: 20.0) + h * 0.3,
                precipProbabilityPct = (precip ?: 10.0) + h,
                weatherCode = code
            )
        }
    )
}

@Preview
@Composable
private fun LaunchWeatherLinePreviewLight() {
    SpaceLaunchNowPreviewTheme {
        LaunchWeatherLine(previewWeather(), MeasurementSystem.METRIC, onClick = {})
    }
}

@Preview
@Composable
private fun LaunchWeatherLinePreviewDark() {
    SpaceLaunchNowPreviewTheme(isDark = true) {
        LaunchWeatherLine(previewWeather(WeatherState.NOW, code = 0, isDay = false, precip = 0.0, cloud = 0.0), MeasurementSystem.IMPERIAL, onClick = {})
    }
}
