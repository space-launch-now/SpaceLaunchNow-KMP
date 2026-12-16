package me.calebjones.spacelaunchnow.domain.weather

import me.calebjones.spacelaunchnow.data.model.MeasurementSystem
import me.calebjones.spacelaunchnow.domain.model.LaunchWeather
import kotlin.math.roundToInt

/** The sky words of a weather line, from the WMO `weather_code` the API sends. */
enum class WeatherSky {
    CLEAR,
    MOSTLY_CLEAR,
    PARTLY_CLOUDY,
    OVERCAST,
    FOG,
    DRIZZLE,
    RAIN,
    SNOW,
    SHOWERS,
    THUNDERSTORM;

    companion object {
        /** `null` when the provider gave no code or a code the app does not know. */
        fun fromCode(code: Int?): WeatherSky? = when (code) {
            0 -> CLEAR
            1 -> MOSTLY_CLEAR
            2 -> PARTLY_CLOUDY
            3 -> OVERCAST
            45, 48 -> FOG
            in 51..57 -> DRIZZLE
            in 61..67 -> RAIN
            in 71..77, 85, 86 -> SNOW
            in 80..82 -> SHOWERS
            in 95..99 -> THUNDERSTORM
            else -> null
        }
    }
}

/** The 16 compass points, clockwise from north. */
enum class CompassPoint { N, NNE, NE, ENE, E, ESE, SE, SSE, S, SSW, SW, WSW, W, WNW, NW, NNW }

/** The one more fact the weather line carries after the wind. */
sealed interface WeatherExtraFact {
    /** Chance of rain, shown from [RAIN_THRESHOLD_PCT] up. */
    data class RainChance(val percent: Int) : WeatherExtraFact

    data class CloudCover(val percent: Int) : WeatherExtraFact
}

/** Conversions from the SI values the API sends, and the rules of the weather line. Pure, so unit tested. */
object WeatherUnits {
    const val RAIN_THRESHOLD_PCT = 30
    private const val OVERCAST_PCT = 88.0
    private val FALLING = setOf(WeatherSky.DRIZZLE, WeatherSky.RAIN, WeatherSky.SHOWERS, WeatherSky.SNOW)
    private const val MS_TO_KMH = 3.6
    private const val MS_TO_MPH = 2.2369362920544

    /** Whole degrees in the unit of [system]. */
    fun temperature(celsius: Double, system: MeasurementSystem): Int = when (system) {
        MeasurementSystem.METRIC -> celsius
        MeasurementSystem.IMPERIAL -> celsius * 9.0 / 5.0 + 32.0
    }.roundToInt()

    /** Whole km/h or mph. */
    fun speed(metresPerSecond: Double, system: MeasurementSystem): Int = when (system) {
        MeasurementSystem.METRIC -> metresPerSecond * MS_TO_KMH
        MeasurementSystem.IMPERIAL -> metresPerSecond * MS_TO_MPH
    }.roundToInt()

    fun percent(value: Double): Int = value.roundToInt().coerceIn(0, 100)

    /** The point the wind comes FROM, for a meteorological direction in degrees (0 = from the north). */
    fun compass(degrees: Double): CompassPoint {
        val normalized = ((degrees % 360.0) + 360.0) % 360.0
        return CompassPoint.entries[((normalized / 22.5).roundToInt()) % 16]
    }

    /** Clockwise degrees to turn an up arrow so it points where the wind blows TO. */
    fun arrowRotation(windFromDegrees: Double): Float = (((windFromDegrees + 180.0) % 360.0 + 360.0) % 360.0).toFloat()

    /** Rain or snow under a sky at least seven eighths covered, which is "overcast". */
    fun addsOvercast(sky: WeatherSky, cloudCoverPct: Double?): Boolean =
        sky in FALLING && cloudCoverPct != null && cloudCoverPct >= OVERCAST_PCT

    /** Rain chance when it is [RAIN_THRESHOLD_PCT] or more, else cloud cover, else nothing. */
    fun extraFact(weather: LaunchWeather): WeatherExtraFact? =
        extraFact(weather.precipProbabilityPct, weather.cloudCoverPct)

    fun extraFact(precipProbabilityPct: Double?, cloudCoverPct: Double?): WeatherExtraFact? {
        precipProbabilityPct?.let { rain ->
            if (percent(rain) >= RAIN_THRESHOLD_PCT) return WeatherExtraFact.RainChance(percent(rain))
        }
        return cloudCoverPct?.let { WeatherExtraFact.CloudCover(percent(it)) }
    }
}
