package me.calebjones.spacelaunchnow.data.notifications

import me.calebjones.spacelaunchnow.data.model.MeasurementSystem
import me.calebjones.spacelaunchnow.domain.weather.WeatherNotificationLabels
import me.calebjones.spacelaunchnow.domain.weather.WeatherSky
import org.jetbrains.compose.resources.getString
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.weather_join_facts
import spacelaunchnow_kmp.composeapp.generated.resources.weather_notification_clouds
import spacelaunchnow_kmp.composeapp.generated.resources.weather_notification_line
import spacelaunchnow_kmp.composeapp.generated.resources.weather_notification_rain
import spacelaunchnow_kmp.composeapp.generated.resources.weather_notification_wind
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
import spacelaunchnow_kmp.composeapp.generated.resources.weather_temperature_c
import spacelaunchnow_kmp.composeapp.generated.resources.weather_temperature_f
import spacelaunchnow_kmp.composeapp.generated.resources.weather_unit_kmh
import spacelaunchnow_kmp.composeapp.generated.resources.weather_unit_mph

/** The notification weather words from the app's string resources (the device language). */
internal object ResourceWeatherNotificationLabels : WeatherNotificationLabels {
    override suspend fun sky(sky: WeatherSky): String = getString(
        when (sky) {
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
    )

    override suspend fun temperature(whole: Int, system: MeasurementSystem): String = getString(
        if (system == MeasurementSystem.METRIC) Res.string.weather_temperature_c else Res.string.weather_temperature_f,
        whole
    )

    override suspend fun wind(speed: Int, system: MeasurementSystem): String = getString(
        Res.string.weather_notification_wind,
        speed,
        getString(if (system == MeasurementSystem.METRIC) Res.string.weather_unit_kmh else Res.string.weather_unit_mph)
    )

    override suspend fun rain(percent: Int): String = getString(Res.string.weather_notification_rain, "$percent%")

    override suspend fun clouds(percent: Int): String = getString(Res.string.weather_notification_clouds, "$percent%")

    override suspend fun join(first: String, second: String): String = getString(Res.string.weather_join_facts, first, second)

    override suspend fun line(parts: String): String = getString(Res.string.weather_notification_line, parts)
}
