package me.calebjones.spacelaunchnow.ui.ads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.lexilabs.basic.ads.AdState
import app.lexilabs.basic.ads.DependsOnGoogleMobileAds
import app.lexilabs.basic.ads.composable.InterstitialAd
import app.lexilabs.basic.ads.composable.rememberInterstitialAd
import me.calebjones.spacelaunchnow.data.model.PremiumFeature
import me.calebjones.spacelaunchnow.data.repository.SubscriptionRepository
import me.calebjones.spacelaunchnow.ui.subscription.rememberHasFeature
import me.calebjones.spacelaunchnow.util.logging.SpaceLogger
import org.koin.compose.koinInject

private val log by lazy { SpaceLogger.getLogger("InterstitialAdHost") }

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

    val hasAdFree by rememberHasFeature(PremiumFeature.AD_FREE)
    val subscriptionState by koinInject<SubscriptionRepository>().state.collectAsStateWithLifecycle()

    // On-demand load: only now that the gate has opened.
    val interstitialAd by rememberInterstitialAd(
        adUnitId = GlobalAdManager.getPlatformAdUnitId(AdType.INTERSTITIAL)
    )

    val status = when (interstitialAd.state) {
        AdState.READY -> HostAdStatus.Ready
        AdState.SHOWING -> HostAdStatus.Showing
        AdState.DISMISSED, AdState.SHOWN, AdState.FAILING -> HostAdStatus.Ended
        else -> HostAdStatus.Loading
    }
    // Re-checked at display time, so users who upgraded mid-session see no ad.
    val eligible = !hasAdFree && !subscriptionState.isLoading && !subscriptionState.isSubscribed
    val action = hostAction(phase, status, eligible)

    LaunchedEffect(status) {
        when (status) {
            HostAdStatus.Ready -> AdTelemetry.loaded("interstitial")
            HostAdStatus.Showing -> AdTelemetry.impression("interstitial")
            else -> Unit
        }
        if (interstitialAd.state == AdState.FAILING) AdTelemetry.failed("interstitial", null)
    }
    LaunchedEffect(action) {
        if (action == HostAction.Finish) {
            log.d { "Interstitial done or dropped: phase=$phase, ad=${interstitialAd.state}" }
            breaks.finish()
        }
    }
    if (action == HostAction.Present) {
        log.d { "Showing interstitial at the break after a detail screen" }
        InterstitialAd(loadedAd = interstitialAd)
    }
}
