package me.calebjones.spacelaunchnow.ui.weather

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import me.calebjones.spacelaunchnow.LocalUseUtc
import me.calebjones.spacelaunchnow.data.model.MeasurementSystem
import me.calebjones.spacelaunchnow.domain.model.Launch
import me.calebjones.spacelaunchnow.domain.model.LaunchWeather
import me.calebjones.spacelaunchnow.ui.viewmodel.LaunchWeatherViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The weather line of one launch and its details sheet (Tasks#1691). It reads the public Terminus
 * weather route once per launch and draws nothing while there is no reading: a launch with
 * `"weather": null`, a server without the route (404) and a failed call all leave the card as it
 * was, with no placeholder and no error.
 *
 * The reading, the unit system and the analytics events come from [LaunchWeatherViewModel];
 * [LaunchWeatherSectionContent] draws them.
 *
 * @param onNavigateToPaywall opens the paywall for the Get Premium button of the locked sheet.
 */
@Composable
fun LaunchWeatherSection(
    launch: Launch,
    onNavigateToPaywall: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val viewModel = koinViewModel<LaunchWeatherViewModel>(key = launch.id) { parametersOf(launch.id) }
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val system by viewModel.system.collectAsStateWithLifecycle(initialValue = viewModel.initialSystem)
    LaunchWeatherSectionContent(
        launch = launch,
        weather = weather,
        system = system,
        onSheetOpened = viewModel::onSheetOpened,
        onLockedViewed = viewModel::onLockedViewed,
        onGetPremiumTapped = viewModel::onGetPremiumTapped,
        onWatchAdTapped = viewModel::onWatchAdTapped,
        onSystemChange = viewModel::onSystemChange,
        onNavigateToPaywall = onNavigateToPaywall,
        modifier = modifier
    )
}

/** The stateless weather line and sheet: draws nothing while [weather] is null. */
@Composable
fun LaunchWeatherSectionContent(
    launch: Launch,
    weather: LaunchWeather?,
    system: MeasurementSystem,
    onSheetOpened: () -> Unit,
    onLockedViewed: () -> Unit,
    onGetPremiumTapped: () -> Unit,
    onWatchAdTapped: () -> Unit,
    onSystemChange: (MeasurementSystem) -> Unit,
    onNavigateToPaywall: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val reading = weather ?: return

    val useUtc = LocalUseUtc.current
    var showSheet by remember(launch.id) { mutableStateOf(false) }

    LaunchWeatherLine(
        weather = reading,
        system = system,
        onClick = {
            onSheetOpened()
            showSheet = true
        },
        modifier = modifier
    )

    if (showSheet) {
        val actions = remember(onLockedViewed, onGetPremiumTapped, onWatchAdTapped, onNavigateToPaywall) {
            WeatherDetailsActions(
                onLockedViewed = onLockedViewed,
                onGetPremium = {
                    onGetPremiumTapped()
                    showSheet = false
                    onNavigateToPaywall?.invoke()
                },
                onWatchAd = onWatchAdTapped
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
                onSystemChange = onSystemChange,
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
