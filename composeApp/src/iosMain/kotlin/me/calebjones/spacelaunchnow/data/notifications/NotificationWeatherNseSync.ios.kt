package me.calebjones.spacelaunchnow.data.notifications

import platform.Foundation.NSUserDefaults

private const val APP_GROUP = "group.me.spacelaunchnow.spacelaunchnow"

actual val WEATHER_NSE_SYNC_SUPPORTED: Boolean = true

/**
 * Writes the weather line settings to the app group the Notification Service Extension reads
 * (`NSEFilterPreferences.swift`, `NSEWeatherLine.swift`):
 *   nse_weather_include  - Bool, "Include weather" is on
 *   nse_weather_premium  - Bool, the user has weather details (Premium, Lifetime or the 24 h unlock)
 *   nse_weather_imperial - Bool, the Units setting resolves to imperial
 * A missing key reads as off in the extension, so the notification stays as it is.
 */
actual fun syncWeatherSettingsToNSE(settings: WeatherNseSettings) {
    val defaults = NSUserDefaults(suiteName = APP_GROUP) ?: return
    defaults.setBool(settings.include, forKey = "nse_weather_include")
    defaults.setBool(settings.hasWeatherDetails, forKey = "nse_weather_premium")
    defaults.setBool(settings.imperial, forKey = "nse_weather_imperial")
    defaults.synchronize()
}
