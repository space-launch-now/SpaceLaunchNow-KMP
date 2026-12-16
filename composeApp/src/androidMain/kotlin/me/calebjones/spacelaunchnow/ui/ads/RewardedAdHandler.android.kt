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
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import me.calebjones.spacelaunchnow.LocalContextFactory
import me.calebjones.spacelaunchnow.data.model.PremiumFeature
import me.calebjones.spacelaunchnow.getPlatform
import me.calebjones.spacelaunchnow.ui.subscription.rememberHasFeature
import me.calebjones.spacelaunchnow.util.logging.SpaceLogger
import org.koin.compose.koinInject

private val log by lazy { SpaceLogger.getLogger("RewardedAdHandler") }

/**
 * Android implementation of RewardedAdHandler. It loads through the Google Mobile Ads SDK directly:
 * basic-ads keeps its ad object private, so it cannot give the AdMob response id or the paid event
 * that RevenueCat needs for revenue.
 *
 * Loads the rewarded ad **on demand** when [shouldShow] becomes true, mirroring the
 * on-demand InterstitialAdHandler pattern. The old preloaded-CompositionLocal path was
 * never provided after preloading was removed, which left this handler permanently
 * early-returning and the "Watch Ad for 24h Premium Access" flow dead (spec 018 US2).
 */
@Composable
actual fun RewardedAdHandler(
    shouldShow: Boolean,
    onRewardEarned: ((rewardAmount: Int, rewardType: String) -> Unit)?,
    onAdShown: (() -> Unit)?,
    onAdFailed: ((String) -> Unit)?,
    onAdDismissed: (() -> Unit)?
) {
    if (!shouldShow) return

    val activity = LocalContextFactory.current?.getActivity() as? Activity
    val hasAdFree by rememberHasFeature(PremiumFeature.AD_FREE)

    val subscriptionRepo =
        koinInject<me.calebjones.spacelaunchnow.data.repository.SubscriptionRepository>()
    val subscriptionState by subscriptionRepo.state.collectAsStateWithLifecycle()

    // A silent return leaves the card spinning until its 30 s timeout. Name the reason so the
    // card stops and rewarded_ad_failed says why. Loading is the only transient case: wait for it.
    val blockedReason = when {
        hasAdFree -> "ad_free"
        !getPlatform().type.isMobile -> "not_mobile"
        activity == null -> "no_context"
        else -> null
    }
    if (blockedReason != null) {
        LaunchedEffect(blockedReason) {
            log.w { "Not showing rewarded ad: $blockedReason" }
            onAdFailed?.invoke(blockedReason)
        }
        return
    }
    if (subscriptionState.isLoading) {
        log.d { "Rewarded ad waiting for subscription state" }
        return
    }

    // Terminal-outcome guards: rememberRewardedAd auto-reloads after DISMISSED/FAILING,
    // so without these the ad would re-show (or callbacks would re-fire) in a loop.
    var rewardGranted by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }

    // ON-DEMAND LOAD: only requested once the user has tapped "Watch Ad".
    val revenueCatEvents = remember { FullScreenAdEvents(AdType.REWARDED) }
    var rewardedAd by remember { mutableStateOf<RewardedAd?>(null) }

    LaunchedEffect(Unit) {
        RewardedAd.load(
            activity ?: return@LaunchedEffect,
            GlobalAdManager.getPlatformAdUnitId(AdType.REWARDED),
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    log.d { "Rewarded ad loaded and ready to show" }
                    AdTelemetry.loaded("rewarded")
                    revenueCatEvents.loaded(ad.responseInfo)
                    ad.onPaidEventListener = revenueCatEvents.paidListener()
                    ad.fullScreenContentCallback = revenueCatEvents.contentCallback(
                        onShown = {
                            AdTelemetry.impression("rewarded")
                            onAdShown?.invoke()
                        },
                        onDismissed = {
                            log.d { "Rewarded ad dismissed" }
                            if (!finished) {
                                finished = true
                                // Reward callbacks can arrive before dismissal; only report an
                                // unrewarded dismissal if no reward was granted.
                                if (!rewardGranted) onAdDismissed?.invoke()
                            }
                        },
                        onFailedToShow = { e ->
                            AdTelemetry.failed("rewarded", e.message, e.code)
                            log.e { "Rewarded ad failed to show: ${e.message}" }
                            if (!finished) {
                                finished = true
                                onAdFailed?.invoke(e.message)
                            }
                        },
                    )
                    rewardedAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    AdTelemetry.failed("rewarded", error.message, error.code)
                    revenueCatEvents.failedToLoad(error.code)
                    log.e { "Rewarded ad failed to load: ${error.message}" }
                    if (!finished) {
                        finished = true
                        onAdFailed?.invoke(error.message)
                    }
                }
            },
        )
    }

    // Runs once per loaded ad, so the ad is shown once.
    LaunchedEffect(rewardedAd) {
        val ad = rewardedAd ?: return@LaunchedEffect
        if (finished) return@LaunchedEffect
        ad.show(activity ?: return@LaunchedEffect) {
            if (!rewardGranted) {
                log.d { "User earned reward" }
                rewardGranted = true
                onRewardEarned?.invoke(1, "reward")
            }
        }
    }
}
