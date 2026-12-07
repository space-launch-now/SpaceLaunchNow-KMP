package me.calebjones.spacelaunchnow.ui.ads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.lexilabs.basic.ads.AdState
import app.lexilabs.basic.ads.DependsOnGoogleMobileAds
import app.lexilabs.basic.ads.composable.InterstitialAd
import app.lexilabs.basic.ads.composable.rememberInterstitialAd
import org.koin.compose.koinInject

/**
 * iOS host for the interstitial. It loads when a detail screen opens the gate and
 * shows only at the break after the last detail screen closes (see [InterstitialBreakController]).
 */
@OptIn(DependsOnGoogleMobileAds::class)
@Composable
actual fun InterstitialAdHost() {
    val breaks: InterstitialBreakController = koinInject()
    val phase by breaks.phase.collectAsStateWithLifecycle()
    if (phase == InterstitialPhase.Idle) return

    // On-demand load: only now that the gate has opened.
    val revenueCatEvents = remember { FullScreenAdEvents(AdType.INTERSTITIAL) }
    val interstitialAd by rememberInterstitialAd(
        adUnitId = GlobalAdManager.getPlatformAdUnitId(AdType.INTERSTITIAL)
    )

    val status = when (interstitialAd.state) {
        AdState.READY -> HostAdStatus.Ready
        AdState.SHOWING -> HostAdStatus.Showing
        AdState.DISMISSED, AdState.SHOWN, AdState.FAILING -> HostAdStatus.Ended
        else -> HostAdStatus.Loading
    }
    val action = rememberHostAction(phase, status)

    LaunchedEffect(status) {
        when (status) {
            HostAdStatus.Ready -> {
                AdTelemetry.loaded("interstitial")
                revenueCatEvents.loaded()
            }
            HostAdStatus.Showing -> {
                AdTelemetry.impression("interstitial")
                revenueCatEvents.displayed()
            }
            else -> Unit
        }
        if (interstitialAd.state == AdState.FAILING) {
            AdTelemetry.failed("interstitial", null)
            revenueCatEvents.failedToLoad(null)
        }
    }
    if (action == HostAction.Present) {
        InterstitialAd(loadedAd = interstitialAd, onClick = { revenueCatEvents.opened() })
    }
}
