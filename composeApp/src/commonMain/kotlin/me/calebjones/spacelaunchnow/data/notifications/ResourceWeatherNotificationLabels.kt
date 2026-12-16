package me.calebjones.spacelaunchnow.data.notifications

import me.calebjones.spacelaunchnow.data.model.MeasurementSystem
import me.calebjones.spacelaunchnow.domain.weather.WeatherNotificationLabels
import me.calebjones.spacelaunchnow.domain.weather.WeatherSky
import me.calebjones.spacelaunchnow.ui.weather.labelRes
import org.jetbrains.compose.resources.getString
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.weather_join_facts
import spacelaunchnow_kmp.composeapp.generated.resources.weather_notification_clouds
import spacelaunchnow_kmp.composeapp.generated.resources.weather_notification_line
import spacelaunchnow_kmp.composeapp.generated.resources.weather_notification_rain
import spacelaunchnow_kmp.composeapp.generated.resources.weather_notification_wind
import spacelaunchnow_kmp.composeapp.generated.resources.weather_temperature_c
import spacelaunchnow_kmp.composeapp.generated.resources.weather_temperature_f
import spacelaunchnow_kmp.composeapp.generated.resources.weather_unit_kmh
import spacelaunchnow_kmp.composeapp.generated.resources.weather_unit_mph

/** The notification weather words from the app's string resources (the device language). */
internal object ResourceWeatherNotificationLabels : WeatherNotificationLabels {
    override suspend fun sky(sky: WeatherSky): String = getString(sky.labelRes())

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
