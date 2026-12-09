package me.calebjones.spacelaunchnow.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.datetime.Instant

/** Where a [LaunchWeather] reading sits in time: the forecast, the pad now, or the record at liftoff. */
enum class WeatherState { FORECAST, NOW, LIFTOFF }

/** `MODEL` is a forecast or a live reading; `ARCHIVE` is the record kept after liftoff. */
enum class WeatherSource { MODEL, ARCHIVE }

/**
 * One reading of the weather at a launch pad, as Terminus serves it (all values in SI: degrees
 * Celsius, metres per second, percent). The app converts to the display unit; see [WeatherUnits].
 * `null` on a value means the provider gave none.
 */
@Immutable
data class LaunchWeather(
    val state: WeatherState,
    val validTime: Instant,
    val fetchedAt: Instant,
    val isDay: Boolean,
    val temperatureC: Double?,
    val windSpeedMs: Double?,
    val windGustMs: Double?,
    val windDirectionDeg: Double?,
    val cloudCoverPct: Double?,
    val cloudLowPct: Double?,
    val cloudMidPct: Double?,
    val cloudHighPct: Double?,
    val precipProbabilityPct: Double?,
    val weatherCode: Int?,
    val source: WeatherSource,
    val creditText: String,
    val creditUrl: String?,
    val hourly: List<WeatherHour>
)

/** One hour of a forecast. T-0 is the [LaunchWeather.validTime]. */
@Immutable
data class WeatherHour(
    val validTime: Instant,
    val isDay: Boolean,
    val temperatureC: Double?,
    val precipProbabilityPct: Double?,
    val weatherCode: Int?
)
