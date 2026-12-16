package me.calebjones.spacelaunchnow.ui.ads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cocoapods.Google_Mobile_Ads_SDK.GADRequest
import cocoapods.Google_Mobile_Ads_SDK.GADRewardedAd
import kotlinx.cinterop.ExperimentalForeignApi
import me.calebjones.spacelaunchnow.LocalContextFactory
import me.calebjones.spacelaunchnow.data.model.PremiumFeature
import me.calebjones.spacelaunchnow.getPlatform
import me.calebjones.spacelaunchnow.ui.subscription.rememberHasFeature
import me.calebjones.spacelaunchnow.util.logging.SpaceLogger
import org.koin.compose.koinInject
import platform.UIKit.UIViewController

private val log by lazy { SpaceLogger.getLogger("RewardedAdHandler") }

/**
 * iOS implementation of RewardedAdHandler. It loads through the Google Mobile Ads SDK directly:
 * basic-ads keeps its ad object private, so it cannot give the AdMob response id or the paid event
 * that RevenueCat needs for revenue.
 *
 * Loads the rewarded ad **on demand** when [shouldShow] becomes true, mirroring the
 * on-demand InterstitialAdHandler pattern. The old preloaded-CompositionLocal path was
 * never provided after preloading was removed, which left this handler permanently
 * early-returning and the "Watch Ad for 24h Premium Access" flow dead (spec 018 US2).
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun RewardedAdHandler(
    shouldShow: Boolean,
    onRewardEarned: ((rewardAmount: Int, rewardType: String) -> Unit)?,
    onAdShown: (() -> Unit)?,
    onAdFailed: ((String) -> Unit)?,
    onAdDismissed: (() -> Unit)?
) {
    if (!shouldShow) return

    val contextFactory = LocalContextFactory.current
    val hasAdFree by rememberHasFeature(PremiumFeature.AD_FREE)

    val subscriptionRepo =
        koinInject<me.calebjones.spacelaunchnow.data.repository.SubscriptionRepository>()
    val subscriptionState by subscriptionRepo.state.collectAsStateWithLifecycle()

    // A silent return leaves the card spinning until its 30 s timeout. Name the reason so the
    // card stops and rewarded_ad_failed says why. Loading is the only transient case: wait for it.
    val blockedReason = when {
        hasAdFree -> "ad_free"
        !getPlatform().type.isMobile -> "not_mobile"
        contextFactory == null -> "no_context"
        else -> null
    }
    if (blockedReason != null) {
        LaunchedEffect(blockedReason) {
            log.w { "⚠️ RewardedAd: Not showing ad: $blockedReason" }
            onAdFailed?.invoke(blockedReason)
        }
        return
    }
    if (subscriptionState.isLoading) {
        log.d { "⏳ RewardedAd: Waiting for subscription state" }
        return
    }

    // Terminal-outcome guards: rememberRewardedAd auto-reloads after DISMISSED/FAILING,
    // so without these the ad would re-show (or callbacks would re-fire) in a loop.
    var rewardGranted by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }

    // ON-DEMAND LOAD: only requested once the user has tapped "Watch Ad".
    val revenueCatEvents = remember { FullScreenAdEvents(AdType.REWARDED) }
    var rewardedAd by remember { mutableStateOf<GADRewardedAd?>(null) }
    // The ad holds its delegate weakly, so this keeps it alive for as long as the handler shows.
    val delegate = remember {
        FullScreenAdDelegate(
            events = revenueCatEvents,
            onShown = {
                AdTelemetry.impression("rewarded")
                onAdShown?.invoke()
            },
            onDismissed = {
                log.d { "RewardedAd: Ad dismissed" }
                if (!finished) {
                    finished = true
                    // Reward callbacks can arrive before dismissal; only report an
                    // unrewarded dismissal if no reward was granted.
                    if (!rewardGranted) onAdDismissed?.invoke()
                }
            },
            onFailedToShow = { message, code ->
                AdTelemetry.failed("rewarded", message, code)
                log.w { "RewardedAd: Failed to show: $message" }
                if (!finished) {
                    finished = true
                    onAdFailed?.invoke(message ?: "Failed to show")
                }
            },
        )
    }

    LaunchedEffect(Unit) {
        GADRewardedAd.loadWithAdUnitID(
            GlobalAdManager.getPlatformAdUnitId(AdType.REWARDED),
            GADRequest(),
        ) { ad, error ->
            if (ad == null) {
                val message = error?.localizedDescription
                AdTelemetry.failed("rewarded", message, error?.code?.toInt())
                revenueCatEvents.failedToLoad(error?.code?.toInt())
                log.w { "RewardedAd: Failed to load: $message" }
                if (!finished) {
                    finished = true
                    onAdFailed?.invoke(message ?: "Failed to load")
                }
                return@loadWithAdUnitID
            }
            log.d { "RewardedAd: Ad loaded and ready to show" }
            AdTelemetry.loaded("rewarded")
            revenueCatEvents.loaded(ad.responseInfo)
            ad.fullScreenContentDelegate = delegate
            ad.paidEventHandler = { value -> if (value != null) revenueCatEvents.paid(value) }
            rewardedAd = ad
        }
    }

    // Runs once per loaded ad, so the ad is shown once.
    LaunchedEffect(rewardedAd) {
        val ad = rewardedAd ?: return@LaunchedEffect
        if (finished) return@LaunchedEffect
        // The root view controller can be missing in the first moments of launch.
        val root = contextFactory?.getActivity() as? UIViewController
        if (root == null) {
            finished = true
            onAdFailed?.invoke("no_context")
            return@LaunchedEffect
        }
        ad.presentFromRootViewController(root) {
            if (!rewardGranted) {
                log.d { "RewardedAd: User earned reward" }
                rewardGranted = true
                onRewardEarned?.invoke(1, "reward")
            }
        }
    }
}
