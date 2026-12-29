package me.calebjones.spacelaunchnow.domain.weather

import me.calebjones.spacelaunchnow.data.model.MeasurementSystem

/**
 * The forecast at liftoff that Terminus puts in the `wx_*` keys of a pre-launch push (Tasks#1810), in SI units.
 * Every field is optional: a key that is missing or not a number is `null`.
 */
data class PushWeather(
    val weatherCode: Int?,
    val temperatureC: Double?,
    val windSpeedMs: Double?,
    val precipProbabilityPct: Double?,
    val cloudCoverPct: Double?
) {
    companion object {
        private const val PREFIX = "wx_"

        /** `null` when the payload has no `wx_*` key or none of them can be shown, so the notification stays as it is. */
        fun fromMap(data: Map<String, String>): PushWeather? {
            if (data.keys.none { it.startsWith(PREFIX) }) return null
            fun number(key: String): Double? = data[key]?.trim()?.toDoubleOrNull()?.takeIf { it.isFinite() }
            val weather = PushWeather(
                weatherCode = number("wx_code")?.toInt(),
                temperatureC = number("wx_temp_c"),
                windSpeedMs = number("wx_wind_ms"),
                precipProbabilityPct = number("wx_rain_pct"),
                cloudCoverPct = number("wx_cloud_pct")
            )
            val hasContent = WeatherSky.fromCode(weather.weatherCode) != null || weather.temperatureC != null ||
                weather.windSpeedMs != null || WeatherUnits.extraFact(weather.precipProbabilityPct, weather.cloudCoverPct) != null
            return weather.takeIf { hasContent }
        }
    }
}

/** The words of the notification weather line. The app reads them from string resources, so they follow the device language. */
interface WeatherNotificationLabels {
    suspend fun sky(sky: WeatherSky): String
    suspend fun temperature(whole: Int, system: MeasurementSystem): String
    suspend fun wind(speed: Int, system: MeasurementSystem): String
    suspend fun rain(percent: Int): String
    suspend fun clouds(percent: Int): String

    /** Two parts of the line joined with a dot. */
    suspend fun join(first: String, second: String): String

    /** The whole line: "Forecast at liftoff: <parts>". */
    suspend fun line(parts: String): String
}

/** The pre-launch notification types that carry the weather line, as the payload `notification_type` in lower case. */
object WeatherNotificationLine {
    private val PRE_LAUNCH_TYPES = setOf("twentyfourhour", "onehour", "tenminutes", "oneminute")

    fun isPreLaunchType(notificationType: String): Boolean = notificationType.lowercase() in PRE_LAUNCH_TYPES

    /**
     * The one weather line: sky words, temperature, wind, then rain at 30% or more, else cloud. Thunderstorm is the sky
     * for codes 95 to 99. A part with no value is left out; `null` when nothing is left.
     */
    suspend fun build(weather: PushWeather, system: MeasurementSystem, labels: WeatherNotificationLabels): String? {
        val extra = when (val fact = extraFact(weather)) {
            is WeatherExtraFact.RainChance -> labels.rain(fact.percent)
            is WeatherExtraFact.CloudCover -> labels.clouds(fact.percent)
            null -> null
        }
        val sky = WeatherSky.fromCode(weather.weatherCode)?.let { labels.sky(it) }
        val parts = listOfNotNull(sky, temperature(weather, system, labels), wind(weather, system, labels), extra)
        return join(parts, labels)?.let { labels.line(it) }
    }

    /**
     * The short caption under the photo of an Android launch push, where the system shows one line only (Tasks#2330):
     * a sky symbol with the sky words, temperature, wind, then rain at 30% or more. No label and no cloud cover.
     * `null` when nothing is left.
     */
    suspend fun caption(weather: PushWeather, system: MeasurementSystem, labels: WeatherNotificationLabels): String? {
        val sky = WeatherSky.fromCode(weather.weatherCode)?.let { "${it.symbol} ${labels.sky(it)}" }
        val rain = (extraFact(weather) as? WeatherExtraFact.RainChance)?.let { labels.rain(it.percent) }
        val parts = listOfNotNull(sky, temperature(weather, system, labels), wind(weather, system, labels), rain)
        return join(parts, labels)
    }

    private fun extraFact(weather: PushWeather) =
        WeatherUnits.extraFact(weather.precipProbabilityPct, weather.cloudCoverPct)

    private suspend fun temperature(weather: PushWeather, system: MeasurementSystem, labels: WeatherNotificationLabels) =
        weather.temperatureC?.let { labels.temperature(WeatherUnits.temperature(it, system), system) }

    private suspend fun wind(weather: PushWeather, system: MeasurementSystem, labels: WeatherNotificationLabels) =
        weather.windSpeedMs?.let { labels.wind(WeatherUnits.speed(it, system), system) }

    private suspend fun join(parts: List<String>, labels: WeatherNotificationLabels): String? {
        if (parts.isEmpty()) return null
        var joined = parts.first()
        for (next in parts.drop(1)) joined = labels.join(joined, next)
        return joined
    }
}

/** The symbol before the sky words in the notification caption. Not translated. */
val WeatherSky.symbol: String
    get() = when (this) {
        WeatherSky.CLEAR -> "☀️"
        WeatherSky.MOSTLY_CLEAR -> "🌤️"
        WeatherSky.PARTLY_CLOUDY -> "⛅"
        WeatherSky.OVERCAST -> "☁️"
        WeatherSky.FOG -> "🌫️"
        WeatherSky.DRIZZLE, WeatherSky.SHOWERS -> "🌦️"
        WeatherSky.RAIN -> "🌧️"
        WeatherSky.SNOW -> "🌨️"
        WeatherSky.THUNDERSTORM -> "⛈️"
    }

/**
 * The weather of one pre-launch push. [line] goes in the text and the history; [caption] is the one line under the
 * launch photo, or [line] when the caption has nothing to show.
 */
data class NotificationWeatherText(val line: String, val caption: String)
