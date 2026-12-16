package me.calebjones.spacelaunchnow.data.notifications

/** Desktop has no push extension. */
actual val WEATHER_NSE_SYNC_SUPPORTED: Boolean = false

actual fun syncWeatherSettingsToNSE(settings: WeatherNseSettings) = Unit
