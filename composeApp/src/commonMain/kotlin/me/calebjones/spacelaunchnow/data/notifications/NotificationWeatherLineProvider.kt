package me.calebjones.spacelaunchnow.data.notifications

import kotlinx.coroutines.flow.first
import me.calebjones.spacelaunchnow.data.model.MeasurementSystem
import me.calebjones.spacelaunchnow.data.model.PremiumFeature
import me.calebjones.spacelaunchnow.data.repository.SubscriptionRepository
import me.calebjones.spacelaunchnow.data.storage.AppPreferences
import me.calebjones.spacelaunchnow.domain.weather.NotificationWeatherText
import me.calebjones.spacelaunchnow.domain.weather.PushWeather
import me.calebjones.spacelaunchnow.domain.weather.WeatherNotificationLabels
import me.calebjones.spacelaunchnow.domain.weather.WeatherNotificationLine
import me.calebjones.spacelaunchnow.platform.AppEnvironmentInfo
import me.calebjones.spacelaunchnow.util.logging.logger
import me.calebjones.spacelaunchnow.util.rethrowIfCancellation

/**
 * The weather line of a pre-launch notification (Tasks#1811), or `null` when the notification stays as it is.
 *
 * The line shows only for the 24 hour, 1 hour, 10 minute and 1 minute notices, when the payload has `wx_*` keys, the
 * user has [PremiumFeature.WEATHER_DETAILS] (Premium, Lifetime or the 24 h ad unlock) and "Include weather" is on.
 * The check runs on the device when the push arrives. A failure never blocks the notification.
 */
class NotificationWeatherLineProvider(
    private val includeWeather: suspend () -> Boolean,
    private val hasWeatherDetails: suspend () -> Boolean,
    private val measurementSystem: suspend () -> MeasurementSystem,
    private val labels: suspend () -> WeatherNotificationLabels
) {
    private val log = logger()

    suspend fun weatherFor(notificationType: String, data: Map<String, String>): NotificationWeatherText? {
        if (!WeatherNotificationLine.isPreLaunchType(notificationType)) return null
        val weather = PushWeather.fromMap(data) ?: return null
        return try {
            if (!includeWeather() || !hasWeatherDetails()) return null
            val system = measurementSystem()
            val labels = labels()
            val line = WeatherNotificationLine.build(weather, system, labels) ?: return null
            NotificationWeatherText(line, WeatherNotificationLine.caption(weather, system, labels) ?: line)
        } catch (e: Exception) {
            e.rethrowIfCancellation()
            log.w(e) { "Weather line skipped: ${e.message}" }
            null
        }
    }

    companion object {
        fun create(
            appPreferences: AppPreferences,
            subscriptionRepository: SubscriptionRepository,
            environmentInfo: AppEnvironmentInfo
        ) = NotificationWeatherLineProvider(
            includeWeather = { appPreferences.includeWeatherInNotificationsFlow.first() },
            hasWeatherDetails = { subscriptionRepository.hasFeature(PremiumFeature.WEATHER_DETAILS) },
            measurementSystem = { appPreferences.unitsFlow.first().resolve(environmentInfo.country) },
            labels = { ResourceWeatherNotificationLabels }
        )
    }
}
