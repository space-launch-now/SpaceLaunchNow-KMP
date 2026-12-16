package me.calebjones.spacelaunchnow.data.notifications

import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import me.calebjones.spacelaunchnow.data.model.PremiumFeature
import me.calebjones.spacelaunchnow.data.model.MeasurementSystem
import me.calebjones.spacelaunchnow.data.repository.SubscriptionRepository
import me.calebjones.spacelaunchnow.data.storage.AppPreferences
import me.calebjones.spacelaunchnow.data.storage.TemporaryPremiumAccess
import me.calebjones.spacelaunchnow.platform.AppEnvironmentInfo
import me.calebjones.spacelaunchnow.util.logging.logger
import me.calebjones.spacelaunchnow.util.rethrowIfCancellation

/** What the iOS Notification Service Extension needs to decide on the weather line, resolved in the app. */
data class WeatherNseSettings(val include: Boolean, val hasWeatherDetails: Boolean, val imperial: Boolean)

/**
 * Keeps the iOS Notification Service Extension in step with "Include weather", the Units setting and the
 * Premium state (Tasks#1811). The extension runs in its own process, so the app writes these to the shared app group.
 * On Android and desktop the write is a no-op: the worker reads the same settings itself.
 * [run] collects until its scope ends.
 */
class NotificationWeatherNseSync(
    private val appPreferences: AppPreferences,
    private val subscriptionRepository: SubscriptionRepository,
    private val temporaryPremiumAccess: TemporaryPremiumAccess,
    private val environmentInfo: AppEnvironmentInfo
) {
    private val log = logger()

    suspend fun run() {
        if (!WEATHER_NSE_SYNC_SUPPORTED) return
        combine(
            appPreferences.includeWeatherInNotificationsFlow,
            appPreferences.unitsFlow,
            subscriptionRepository.state,
            temporaryPremiumAccess.accessChangeTrigger
        ) { include, units, _, _ ->
            WeatherNseSettings(
                include = include,
                hasWeatherDetails = subscriptionRepository.hasFeature(PremiumFeature.WEATHER_DETAILS),
                imperial = units.resolve(environmentInfo.country) == MeasurementSystem.IMPERIAL
            )
        }.distinctUntilChanged().collect { settings ->
            try {
                syncWeatherSettingsToNSE(settings)
            } catch (e: Exception) {
                e.rethrowIfCancellation()
                log.w(e) { "Could not write the weather settings for the notification extension: ${e.message}" }
            }
        }
    }
}

/** True where a notification extension reads the settings (iOS); the app skips the sync elsewhere. */
expect val WEATHER_NSE_SYNC_SUPPORTED: Boolean

/** iOS writes the settings to the app group UserDefaults the extension reads; Android and desktop do nothing. */
expect fun syncWeatherSettingsToNSE(settings: WeatherNseSettings)
