package me.calebjones.spacelaunchnow.ui.weather

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import kotlinx.datetime.toLocalDateTime
import me.calebjones.spacelaunchnow.data.model.MeasurementSystem
import me.calebjones.spacelaunchnow.domain.model.LaunchWeather
import me.calebjones.spacelaunchnow.domain.model.WeatherState
import me.calebjones.spacelaunchnow.domain.weather.CompassPoint
import me.calebjones.spacelaunchnow.domain.weather.WeatherExtraFact
import me.calebjones.spacelaunchnow.domain.weather.WeatherSky
import me.calebjones.spacelaunchnow.domain.weather.WeatherUnits
import me.calebjones.spacelaunchnow.util.DateTimeUtil
import me.calebjones.spacelaunchnow.util.formatLocalDate
import me.calebjones.spacelaunchnow.util.formatLocalTime
import me.calebjones.spacelaunchnow.util.timeZoneAbbreviation
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.weather_compass_e
import spacelaunchnow_kmp.composeapp.generated.resources.weather_compass_ene
import spacelaunchnow_kmp.composeapp.generated.resources.weather_compass_ese
import spacelaunchnow_kmp.composeapp.generated.resources.weather_compass_n
import spacelaunchnow_kmp.composeapp.generated.resources.weather_compass_ne
import spacelaunchnow_kmp.composeapp.generated.resources.weather_compass_nne
import spacelaunchnow_kmp.composeapp.generated.resources.weather_compass_nnw
import spacelaunchnow_kmp.composeapp.generated.resources.weather_compass_nw
import spacelaunchnow_kmp.composeapp.generated.resources.weather_compass_s
import spacelaunchnow_kmp.composeapp.generated.resources.weather_compass_se
import spacelaunchnow_kmp.composeapp.generated.resources.weather_compass_sse
import spacelaunchnow_kmp.composeapp.generated.resources.weather_compass_ssw
import spacelaunchnow_kmp.composeapp.generated.resources.weather_compass_sw
import spacelaunchnow_kmp.composeapp.generated.resources.weather_compass_w
import spacelaunchnow_kmp.composeapp.generated.resources.weather_compass_wnw
import spacelaunchnow_kmp.composeapp.generated.resources.weather_compass_wsw
import spacelaunchnow_kmp.composeapp.generated.resources.weather_fact_cloud_cover
import spacelaunchnow_kmp.composeapp.generated.resources.weather_fact_rain_chance
import spacelaunchnow_kmp.composeapp.generated.resources.weather_join_facts
import spacelaunchnow_kmp.composeapp.generated.resources.weather_line_a11y
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_date_time
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_time_at_pad
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sheet_time_zone
import spacelaunchnow_kmp.composeapp.generated.resources.weather_line_a11y_no_fact
import spacelaunchnow_kmp.composeapp.generated.resources.weather_line_a11y_short
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sky_and_temperature
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sky_clear
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sky_drizzle
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sky_fog
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sky_mostly_clear
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sky_overcast
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sky_partly_cloudy
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sky_rain
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sky_showers
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sky_snow
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sky_thunderstorm
import spacelaunchnow_kmp.composeapp.generated.resources.weather_sky_with_overcast
import spacelaunchnow_kmp.composeapp.generated.resources.weather_state_forecast
import spacelaunchnow_kmp.composeapp.generated.resources.weather_state_liftoff
import spacelaunchnow_kmp.composeapp.generated.resources.weather_state_now
import spacelaunchnow_kmp.composeapp.generated.resources.weather_temperature_c
import spacelaunchnow_kmp.composeapp.generated.resources.weather_temperature_f
import spacelaunchnow_kmp.composeapp.generated.resources.weather_temperature_short
import spacelaunchnow_kmp.composeapp.generated.resources.weather_unit_kmh
import spacelaunchnow_kmp.composeapp.generated.resources.weather_unit_mph
import spacelaunchnow_kmp.composeapp.generated.resources.weather_wind_no_gusts
import spacelaunchnow_kmp.composeapp.generated.resources.weather_wind_plain
import spacelaunchnow_kmp.composeapp.generated.resources.weather_wind_with_gusts
import spacelaunchnow_kmp.composeapp.generated.resources.weather_wind_with_gusts_no_direction

internal fun WeatherState.labelRes(): StringResource = when (this) {
    WeatherState.FORECAST -> Res.string.weather_state_forecast
    WeatherState.NOW -> Res.string.weather_state_now
    WeatherState.LIFTOFF -> Res.string.weather_state_liftoff
}

internal fun WeatherSky.labelRes(): StringResource = when (this) {
    WeatherSky.CLEAR -> Res.string.weather_sky_clear
    WeatherSky.MOSTLY_CLEAR -> Res.string.weather_sky_mostly_clear
    WeatherSky.PARTLY_CLOUDY -> Res.string.weather_sky_partly_cloudy
    WeatherSky.OVERCAST -> Res.string.weather_sky_overcast
    WeatherSky.FOG -> Res.string.weather_sky_fog
    WeatherSky.DRIZZLE -> Res.string.weather_sky_drizzle
    WeatherSky.RAIN -> Res.string.weather_sky_rain
    WeatherSky.SNOW -> Res.string.weather_sky_snow
    WeatherSky.SHOWERS -> Res.string.weather_sky_showers
    WeatherSky.THUNDERSTORM -> Res.string.weather_sky_thunderstorm
}

/** The sky words of the sheet: "Drizzle, overcast" when it rains or snows from a covered sky. */
@Composable
internal fun skySummaryText(sky: WeatherSky, cloudCoverPct: Double?): String {
    val words = stringResource(sky.labelRes())
    return if (WeatherUnits.addsOvercast(sky, cloudCoverPct)) stringResource(Res.string.weather_sky_with_overcast, words) else words
}

/** [text] with its last [part] in [style], such as the unit of "8 km/h" in a smaller size. */
internal fun withPartStyled(text: String, part: String, style: SpanStyle): AnnotatedString = buildAnnotatedString {
    append(text)
    val start = text.lastIndexOf(part)
    if (part.isNotEmpty() && start >= 0) addStyle(style, start, start + part.length)
}

// A platform may put a no-break space (U+00A0) or a narrow one (U+202F) before AM and PM.
private val WholeHour12 = Regex("^(\\d{1,2}):00([ \u00A0\u202F]?[AaPp][Mm])$")

/** "1 PM" for a whole hour of a 12 hour clock; every other clock text stays as it is ("13:00", "1:30 PM"). */
internal fun shortHour(clock: String): String =
    WholeHour12.find(clock)?.let { it.groupValues[1] + it.groupValues[2] } ?: clock

/**
 * The label of an hour card: on the clock at the pad when [padZone] is known, else on the user's clock. The row title
 * names the clock, so the card leaves any UTC suffix out.
 */
internal fun hourLabel(time: Instant, useUtc: Boolean, padZone: TimeZone? = null): String = shortHour(
    if (padZone != null) formatLocalTime(time.toLocalDateTime(padZone)) else DateTimeUtil.formatLaunchTime(time, useUtc).removeSuffix(" UTC")
)

/**
 * The time part of the sheet subtitle: "December 10, 2026, 9:00 AM EST" on the user's clock, then "6:00 AM at the pad"
 * when the pad's clock reads a different time.
 */
@Composable
internal fun sheetWhenText(net: Instant, useUtc: Boolean, padZone: TimeZone?): List<String> {
    val shown = if (useUtc) TimeZone.UTC else TimeZone.currentSystemDefault()
    val local = net.toLocalDateTime(shown)
    val zone = if (useUtc) "UTC" else timeZoneAbbreviation(shown.id, net.toEpochMilliseconds())
    val yours = stringResource(
        Res.string.weather_sheet_date_time,
        formatLocalDate(local),
        stringResource(Res.string.weather_sheet_time_zone, formatLocalTime(local), zone)
    )
    val atPad = padZone?.takeIf { it.offsetAt(net) != shown.offsetAt(net) }
        ?.let { stringResource(Res.string.weather_sheet_time_at_pad, formatLocalTime(net.toLocalDateTime(it))) }
    return listOfNotNull(yours, atPad)
}

/** The pad's time zone from its IANA name, or null when it is missing or unknown on this device. */
internal fun padTimeZone(name: String?): TimeZone? =
    name?.takeIf { it.isNotBlank() }?.let { runCatching { TimeZone.of(it) }.getOrNull() }

internal fun CompassPoint.labelRes(): StringResource = when (this) {
    CompassPoint.N -> Res.string.weather_compass_n
    CompassPoint.NNE -> Res.string.weather_compass_nne
    CompassPoint.NE -> Res.string.weather_compass_ne
    CompassPoint.ENE -> Res.string.weather_compass_ene
    CompassPoint.E -> Res.string.weather_compass_e
    CompassPoint.ESE -> Res.string.weather_compass_ese
    CompassPoint.SE -> Res.string.weather_compass_se
    CompassPoint.SSE -> Res.string.weather_compass_sse
    CompassPoint.S -> Res.string.weather_compass_s
    CompassPoint.SSW -> Res.string.weather_compass_ssw
    CompassPoint.SW -> Res.string.weather_compass_sw
    CompassPoint.WSW -> Res.string.weather_compass_wsw
    CompassPoint.W -> Res.string.weather_compass_w
    CompassPoint.WNW -> Res.string.weather_compass_wnw
    CompassPoint.NW -> Res.string.weather_compass_nw
    CompassPoint.NNW -> Res.string.weather_compass_nnw
}

/** A percent with its sign, such as "92%". The sign is the same in every language the app ships. */
internal fun percentText(value: Int): String = "$value%"

internal fun percentText(value: Double): String = percentText(WeatherUnits.percent(value))

/** The amber of "Thunderstorm": the light theme needs a darker amber to read on a pale band. */
@Composable
internal fun thunderstormColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFFFFB74D) else Color(0xFFB26A00)

@Composable
internal fun temperatureText(celsius: Double, system: MeasurementSystem): String {
    val whole = WeatherUnits.temperature(celsius, system)
    return stringResource(
        if (system == MeasurementSystem.METRIC) Res.string.weather_temperature_c else Res.string.weather_temperature_f,
        whole
    )
}

@Composable
internal fun temperatureShortText(celsius: Double, system: MeasurementSystem): String =
    stringResource(Res.string.weather_temperature_short, WeatherUnits.temperature(celsius, system))

@Composable
internal fun speedUnitText(system: MeasurementSystem): String = stringResource(
    if (system == MeasurementSystem.METRIC) Res.string.weather_unit_kmh else Res.string.weather_unit_mph
)

/** "8 km/h ENE, gusts 20", with whatever parts exist; `null` with no wind speed. */
@Composable
internal fun windText(weather: LaunchWeather, system: MeasurementSystem): String? {
    val speed = weather.windSpeedMs?.let { WeatherUnits.speed(it, system) } ?: return null
    val unit = speedUnitText(system)
    val gust = weather.windGustMs?.let { WeatherUnits.speed(it, system) }
    val from = weather.windDirectionDeg?.let { stringResource(WeatherUnits.compass(it).labelRes()) }
    return when {
        gust != null && from != null -> stringResource(Res.string.weather_wind_with_gusts, speed, unit, from, gust)
        gust != null -> stringResource(Res.string.weather_wind_with_gusts_no_direction, speed, unit, gust)
        from != null -> stringResource(Res.string.weather_wind_no_gusts, speed, unit, from)
        else -> stringResource(Res.string.weather_wind_plain, speed, unit)
    }
}

@Composable
internal fun extraFactText(fact: WeatherExtraFact): String = when (fact) {
    is WeatherExtraFact.RainChance -> stringResource(Res.string.weather_fact_rain_chance, percentText(fact.percent))
    is WeatherExtraFact.CloudCover -> stringResource(Res.string.weather_fact_cloud_cover, percentText(fact.percent))
}

/** Every text of the weather line, read once. */
internal class WeatherLineText(
    val stateLabel: String,
    val sky: WeatherSky?,
    val skyWords: String?,
    val skyAndTemperature: String?,
    val windAndFact: String?,
    val spoken: String
)

@Composable
internal fun rememberWeatherLineText(weather: LaunchWeather, system: MeasurementSystem): WeatherLineText {
    val stateLabel = stringResource(weather.state.labelRes())
    val sky = WeatherSky.fromCode(weather.weatherCode)
    val skyWords = sky?.let { stringResource(it.labelRes()) }
    val temperature = weather.temperatureC?.let { temperatureText(it, system) }
    val skyAndTemperature = when {
        skyWords != null && temperature != null -> stringResource(Res.string.weather_sky_and_temperature, skyWords, temperature)
        else -> skyWords ?: temperature
    }
    val wind = windText(weather, system)
    val fact = WeatherUnits.extraFact(weather)?.let { extraFactText(it) }
    val windAndFact = when {
        wind != null && fact != null -> stringResource(Res.string.weather_join_facts, wind, fact)
        else -> wind ?: fact
    }
    val spoken = if (skyWords != null && temperature != null && wind != null) {
        if (fact != null) {
            stringResource(Res.string.weather_line_a11y, stateLabel, skyWords, temperature, wind, fact)
        } else {
            stringResource(Res.string.weather_line_a11y_no_fact, stateLabel, skyWords, temperature, wind)
        }
    } else {
        stringResource(
            Res.string.weather_line_a11y_short,
            stateLabel,
            listOfNotNull(skyAndTemperature, windAndFact).joinToString(". ")
        )
    }
    return WeatherLineText(stateLabel, sky, skyWords, skyAndTemperature, windAndFact, spoken)
}
