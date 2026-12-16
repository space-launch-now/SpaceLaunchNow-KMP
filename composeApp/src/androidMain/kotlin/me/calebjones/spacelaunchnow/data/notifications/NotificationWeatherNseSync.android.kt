package me.calebjones.spacelaunchnow.data.notifications

/** Android has no extension process: the notification worker reads the weather settings itself. */
actual val WEATHER_NSE_SYNC_SUPPORTED: Boolean = false

actual fun syncWeatherSettingsToNSE(settings: WeatherNseSettings) = Unit
