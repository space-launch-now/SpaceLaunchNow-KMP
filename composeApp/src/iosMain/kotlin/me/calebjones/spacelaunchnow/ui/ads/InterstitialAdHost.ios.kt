package me.calebjones.spacelaunchnow.ui.ads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cocoapods.Google_Mobile_Ads_SDK.GADInterstitialAd
import cocoapods.Google_Mobile_Ads_SDK.GADRequest
import kotlinx.cinterop.ExperimentalForeignApi
import me.calebjones.spacelaunchnow.LocalContextFactory
import org.koin.compose.koinInject
import platform.UIKit.UIViewController

/**
 * iOS host for the interstitial. It loads when a detail screen opens the gate and
 * shows only at the break after the last detail screen closes (see [InterstitialBreakController]).
 *
 * The ad loads through the Google Mobile Ads SDK directly: basic-ads keeps its ad object private,
 * so it cannot give the AdMob response id or the paid event that RevenueCat needs for revenue.
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun InterstitialAdHost() {
    val breaks: InterstitialBreakController = koinInject()
    val phase by breaks.phase.collectAsStateWithLifecycle()
    if (phase == InterstitialPhase.Idle) return

    val contextFactory = LocalContextFactory.current
    val revenueCatEvents = remember { FullScreenAdEvents(AdType.INTERSTITIAL) }
    var interstitialAd by remember { mutableStateOf<GADInterstitialAd?>(null) }
    var status by remember { mutableStateOf(HostAdStatus.Loading) }
    // The ad holds its delegate weakly, so this keeps it alive for as long as the host shows.
    val delegate = remember {
        FullScreenAdDelegate(
            events = revenueCatEvents,
            onShown = {
                AdTelemetry.impression("interstitial")
                status = HostAdStatus.Showing
            },
            onDismissed = { status = HostAdStatus.Ended },
            onFailedToShow = { message, code ->
                AdTelemetry.failed("interstitial", message, code)
                status = HostAdStatus.Ended
            },
        )
    }

    // On-demand load: only now that the gate has opened.
    LaunchedEffect(Unit) {
        GADInterstitialAd.loadWithAdUnitID(
            GlobalAdManager.getPlatformAdUnitId(AdType.INTERSTITIAL),
            GADRequest(),
        ) { ad, error ->
            if (ad == null) {
                AdTelemetry.failed("interstitial", error?.localizedDescription, error?.code?.toInt())
                revenueCatEvents.failedToLoad(error?.code?.toInt())
                status = HostAdStatus.Ended
                return@loadWithAdUnitID
            }
            AdTelemetry.loaded("interstitial")
            revenueCatEvents.loaded(ad.responseInfo)
            ad.fullScreenContentDelegate = delegate
            ad.paidEventHandler = { value -> if (value != null) revenueCatEvents.paid(value) }
            interstitialAd = ad
            status = HostAdStatus.Ready
        }
    }

    val action = rememberHostAction(phase, status)
    LaunchedEffect(action) {
        if (action != HostAction.Present) return@LaunchedEffect
        // The root view controller can be missing in the first moments of launch.
        val root = contextFactory?.getActivity() as? UIViewController
        if (root == null) {
            AdTelemetry.failed("interstitial", "no root view controller", null)
            status = HostAdStatus.Ended
        } else {
            interstitialAd?.presentFromRootViewController(root)
        }
    }
}
