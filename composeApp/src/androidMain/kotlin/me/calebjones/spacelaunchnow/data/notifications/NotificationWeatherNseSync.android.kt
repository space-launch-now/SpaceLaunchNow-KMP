package me.calebjones.spacelaunchnow.data.notifications

/** Android has no extension process: the notification worker reads the weather settings itself. */
actual fun syncWeatherSettingsToNSE(settings: WeatherNseSettings) = Unit
