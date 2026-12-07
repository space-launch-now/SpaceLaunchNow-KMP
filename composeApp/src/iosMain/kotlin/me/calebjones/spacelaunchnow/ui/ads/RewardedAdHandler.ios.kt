package me.calebjones.spacelaunchnow.ui.ads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.lexilabs.basic.ads.AdState
import app.lexilabs.basic.ads.DependsOnGoogleMobileAds
import app.lexilabs.basic.ads.composable.RewardedAd
import app.lexilabs.basic.ads.composable.rememberRewardedAd
import me.calebjones.spacelaunchnow.LocalContextFactory
import me.calebjones.spacelaunchnow.data.model.PremiumFeature
import me.calebjones.spacelaunchnow.getPlatform
import me.calebjones.spacelaunchnow.ui.subscription.rememberHasFeature
import me.calebjones.spacelaunchnow.util.logging.SpaceLogger
import org.koin.compose.koinInject

private val log by lazy { SpaceLogger.getLogger("RewardedAdHandler") }

/**
 * iOS implementation of RewardedAdHandler using BasicAds library.
 *
 * Loads the rewarded ad **on demand** when [shouldShow] becomes true, mirroring the
 * on-demand InterstitialAdHandler pattern. The old preloaded-CompositionLocal path was
 * never provided after preloading was removed, which left this handler permanently
 * early-returning and the "Watch Ad for 24h Premium Access" flow dead (spec 018 US2).
 */
@OptIn(DependsOnGoogleMobileAds::class)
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

    // 🚀 ON-DEMAND LOAD: only requested once the user has tapped "Watch Ad".
    val revenueCatEvents = remember { FullScreenAdEvents(AdType.REWARDED) }
    val rewardedAd by rememberRewardedAd(
        adUnitId = GlobalAdManager.getPlatformAdUnitId(AdType.REWARDED),
        onFailure = { e ->
            AdTelemetry.failed("rewarded", e)
            revenueCatEvents.failedToLoad(e.message)
            log.w { "❌ RewardedAd: Failed to load: ${e.message}" }
            if (!finished) {
                finished = true
                onAdFailed?.invoke(e.message ?: "Failed to load")
            }
        }
    )

    LaunchedEffect(rewardedAd.state) {
        when (rewardedAd.state) {
            AdState.READY -> {
                log.d { "🎯 RewardedAd: Ad loaded and ready to show" }
                AdTelemetry.loaded("rewarded")
                revenueCatEvents.loaded()
            }
            AdState.LOADING -> log.d { "⏳ RewardedAd: Ad is loading..." }
            AdState.FAILING -> {
                log.w { "❌ RewardedAd: Ad failed to load" }
                if (!finished) {
                    finished = true
                    onAdFailed?.invoke("Failed to load")
                }
            }
            else -> log.v { "🔄 RewardedAd: State: ${rewardedAd.state}" }
        }
    }

    if (!finished && rewardedAd.state == AdState.READY) {
        RewardedAd(
            loadedAd = rewardedAd,
            onRewardEarned = {
                if (!rewardGranted) {
                    log.d { "🎉 RewardedAd: User earned reward" }
                    rewardGranted = true
                    onRewardEarned?.invoke(1, "reward")
                }
            },
            onShown = {
                AdTelemetry.impression("rewarded")
                revenueCatEvents.displayed()
                onAdShown?.invoke()
            },
            onClick = { revenueCatEvents.opened() },
            onDismissed = {
                log.d { "🎯 RewardedAd: Ad dismissed" }
                if (!finished) {
                    finished = true
                    // Reward callbacks can arrive before dismissal; only report an
                    // unrewarded dismissal if no reward was granted.
                    if (!rewardGranted) onAdDismissed?.invoke()
                }
            },
            onFailure = { e ->
                AdTelemetry.failed("rewarded", e)
                log.w { "❌ RewardedAd: Failed to show: ${e.message}" }
                if (!finished) {
                    finished = true
                    onAdFailed?.invoke(e.message ?: "Failed to show")
                }
            }
        )
    }
}
