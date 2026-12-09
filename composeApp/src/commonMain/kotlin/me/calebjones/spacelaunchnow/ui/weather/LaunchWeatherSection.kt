package me.calebjones.spacelaunchnow.ui.weather

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import me.calebjones.spacelaunchnow.LocalUseUtc
import me.calebjones.spacelaunchnow.analytics.core.AnalyticsManager
import me.calebjones.spacelaunchnow.analytics.events.AnalyticsEvent
import me.calebjones.spacelaunchnow.data.model.MeasurementSystem
import me.calebjones.spacelaunchnow.data.model.UnitPreference
import me.calebjones.spacelaunchnow.data.repository.LaunchWeatherRepository
import me.calebjones.spacelaunchnow.data.storage.AppPreferences
import me.calebjones.spacelaunchnow.domain.model.Launch
import me.calebjones.spacelaunchnow.domain.model.LaunchWeather
import me.calebjones.spacelaunchnow.platform.AppEnvironmentInfo
import org.koin.compose.koinInject

/**
 * The weather line of one launch and its details sheet (Tasks#1691). It reads the public Terminus
 * weather route once per launch and draws nothing while there is no reading: a launch with
 * `"weather": null`, a server without the route (404) and a failed call all leave the card as it
 * was, with no placeholder and no error.
 *
 * @param onNavigateToPaywall opens the paywall for the Get Premium button of the locked sheet.
 */
@Composable
fun LaunchWeatherSection(
    launch: Launch,
    onNavigateToPaywall: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val repository = koinInject<LaunchWeatherRepository>()
    val weather by produceState<LaunchWeather?>(initialValue = null, launch.id) {
        value = repository.getLaunchWeather(launch.id)
    }
    val reading = weather ?: return

    val preferences = koinInject<AppPreferences>()
    val deviceCountry = koinInject<AppEnvironmentInfo>().country
    val units by preferences.unitsFlow.collectAsState(initial = UnitPreference.DEVICE)
    val system = units.resolve(deviceCountry)
    val analytics = koinInject<AnalyticsManager>()
    val scope = rememberCoroutineScope()
    val useUtc = LocalUseUtc.current
    var showSheet by remember(launch.id) { mutableStateOf(false) }

    LaunchWeatherLine(
        weather = reading,
        system = system,
        onClick = {
            analytics.track(AnalyticsEvent.WeatherDetailsAction(ACTION_SHEET_OPENED))
            showSheet = true
        },
        modifier = modifier
    )

    if (showSheet) {
        val actions = remember(analytics, onNavigateToPaywall) {
            WeatherDetailsActions(
                onLockedViewed = { analytics.track(AnalyticsEvent.WeatherDetailsAction(ACTION_LOCKED_VIEWED)) },
                onGetPremium = {
                    analytics.track(AnalyticsEvent.WeatherDetailsAction(ACTION_GET_PREMIUM_TAPPED))
                    showSheet = false
                    onNavigateToPaywall?.invoke()
                },
                onWatchAd = { analytics.track(AnalyticsEvent.WeatherDetailsAction(ACTION_WATCH_AD_TAPPED)) }
            )
        }
        val padZone = remember(launch.pad?.location?.timezoneName) { padTimeZone(launch.pad?.location?.timezoneName) }
        val subtitle = (listOfNotNull(launch.pad?.name?.takeIf { it.isNotBlank() }) + (launch.net?.let { sheetWhenText(it, useUtc, padZone) } ?: emptyList()))
            .joinToString(" · ").ifBlank { null }
        CompositionLocalProvider(LocalPadTimeZone provides padZone) {
            LaunchWeatherSheet(
                weather = reading,
                subtitle = subtitle,
                system = system,
                onSystemChange = { chosen ->
                    scope.launch {
                        preferences.updateUnits(
                            if (chosen == MeasurementSystem.METRIC) UnitPreference.METRIC else UnitPreference.IMPERIAL
                        )
                    }
                },
                onDismiss = { showSheet = false },
                badge = { WeatherPremiumBadge() },
                source = {
                    WeatherDetailsGate(
                        locked = { WeatherSourceText(reading, showAge = false) },
                        content = { WeatherSourceText(reading, showAge = true) }
                    )
                },
                details = {
                    WeatherDetailsGate(
                        locked = { WeatherDetailsLocked(reading, system, actions) },
                        content = { WeatherDetailsUnlocked(reading, system, actions) }
                    )
                }
            )
        }
    }
}

internal const val ACTION_SHEET_OPENED = "sheet_opened"
internal const val ACTION_LOCKED_VIEWED = "locked_viewed"
internal const val ACTION_GET_PREMIUM_TAPPED = "get_premium_tapped"
internal const val ACTION_WATCH_AD_TAPPED = "watch_ad_tapped"
