package me.calebjones.spacelaunchnow.ui.ads

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import me.calebjones.spacelaunchnow.LocalContextFactory
import org.koin.compose.koinInject

/**
 * Android host for the interstitial. It loads when a detail screen opens the gate and
 * shows only at the break after the last detail screen closes (see [InterstitialBreakController]).
 *
 * The ad loads through the Google Mobile Ads SDK directly: basic-ads keeps its ad object private,
 * so it cannot give the AdMob response id or the paid event that RevenueCat needs for revenue.
 */
@Composable
actual fun InterstitialAdHost() {
    val breaks: InterstitialBreakController = koinInject()
    val phase by breaks.phase.collectAsStateWithLifecycle()
    if (phase == InterstitialPhase.Idle) return

    val activity = LocalContextFactory.current?.getActivity() as? Activity
    val revenueCatEvents = remember { FullScreenAdEvents(AdType.INTERSTITIAL) }
    var interstitialAd by remember { mutableStateOf<InterstitialAd?>(null) }
    var status by remember { mutableStateOf(HostAdStatus.Loading) }

    // On-demand load: only now that the gate has opened.
    LaunchedEffect(activity) {
        if (activity == null) {
            status = HostAdStatus.Ended
            return@LaunchedEffect
        }
        InterstitialAd.load(
            activity,
            GlobalAdManager.getPlatformAdUnitId(AdType.INTERSTITIAL),
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    AdTelemetry.loaded("interstitial")
                    revenueCatEvents.loaded(ad.responseInfo)
                    ad.onPaidEventListener = revenueCatEvents.paidListener()
                    ad.fullScreenContentCallback = revenueCatEvents.contentCallback(
                        onShown = {
                            AdTelemetry.impression("interstitial")
                            status = HostAdStatus.Showing
                        },
                        onDismissed = { status = HostAdStatus.Ended },
                        onFailedToShow = {
                            AdTelemetry.failed("interstitial", it.message, it.code)
                            status = HostAdStatus.Ended
                        },
                    )
                    interstitialAd = ad
                    status = HostAdStatus.Ready
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    AdTelemetry.failed("interstitial", error.message, error.code)
                    revenueCatEvents.failedToLoad(error.code)
                    status = HostAdStatus.Ended
                }
            },
        )
    }

    val action = rememberHostAction(phase, status)
    LaunchedEffect(action) {
        if (action == HostAction.Present) interstitialAd?.show(activity ?: return@LaunchedEffect)
    }
}
