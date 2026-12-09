package me.calebjones.spacelaunchnow.ui.subscription

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimePeriod
import me.calebjones.spacelaunchnow.analytics.core.AnalyticsManager
import me.calebjones.spacelaunchnow.analytics.events.AnalyticsEvent
import me.calebjones.spacelaunchnow.data.model.PremiumFeature
import me.calebjones.spacelaunchnow.data.storage.TemporaryAccessStatus
import me.calebjones.spacelaunchnow.data.storage.TemporaryPremiumAccess
import me.calebjones.spacelaunchnow.ui.ads.RewardedAdHandler
import me.calebjones.spacelaunchnow.util.logging.SpaceLogger
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.temp_premium_time_hours
import spacelaunchnow_kmp.composeapp.generated.resources.temp_premium_time_hours_minutes
import spacelaunchnow_kmp.composeapp.generated.resources.temp_premium_time_minutes
import spacelaunchnow_kmp.composeapp.generated.resources.temp_premium_time_none
import spacelaunchnow_kmp.composeapp.generated.resources.temp_premium_time_under_minute

/** What a rewarded 24 h offer shows, and the one action it has. */
class RewardedPremiumOfferState(
    /** A 24 h unlock runs now, so [requestAd] extends it. */
    val hasAccess: Boolean,
    val timeRemaining: DateTimePeriod?,
    val isLoadingAd: Boolean,
    val requestAd: () -> Unit
)

/**
 * The logic of the rewarded-ad unlock with no look of its own: it reads the access of [features],
 * loads and shows the ad, grants 24 h and logs each step with [source]. [content] draws the offer.
 */
@Composable
fun RewardedPremiumOffer(
    temporaryPremiumAccess: TemporaryPremiumAccess,
    source: String,
    features: List<PremiumFeature>,
    content: @Composable (RewardedPremiumOfferState) -> Unit
) {
    var temporaryAccess by remember {
        mutableStateOf<Map<PremiumFeature, TemporaryAccessStatus?>>(
            emptyMap()
        )
    }
    var showRewardedAd by remember { mutableStateOf(false) }
    var adShowing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val log = SpaceLogger.getLogger("RewardedPremiumOffer")
    val analyticsManager = koinInject<AnalyticsManager>()
    var wasExtensionAtClick by remember { mutableStateOf(false) }

    // Give up if the on-demand ad hasn't resolved within 30s so the button
    // doesn't spin forever (covers SDK hangs that never reach FAILING).
    LaunchedEffect(showRewardedAd) {
        if (showRewardedAd) {
            delay(30_000)
            if (showRewardedAd && !adShowing) {
                log.w { "Rewarded ad load timed out" }
                analyticsManager.track(
                    AnalyticsEvent.RewardedAdFailed(source = source, error = "timeout")
                )
                showRewardedAd = false
            }
        }
    }

    // Check temporary access status for all features
    LaunchedEffect(features) {
        val accessMap = features.associateWith { feature ->
            temporaryPremiumAccess.getTemporaryAccessInfo(feature)
        }
        temporaryAccess = accessMap
    }

    // Update every minute to refresh time remaining
    LaunchedEffect(temporaryAccess) {
        if (temporaryAccess.values.any { it != null }) {
            while (true) {
                delay(60_000) // Update every minute
                val accessMap = features.associateWith { feature ->
                    temporaryPremiumAccess.getTemporaryAccessInfo(feature)
                }
                temporaryAccess = accessMap
            }
        }
    }

    // Check if user has any temporary access
    val hasAnyAccess = temporaryAccess.values.any { it != null }
    val earliestExpiration = temporaryAccess.values.filterNotNull().minByOrNull { accessInfo ->
        accessInfo.expiresAt ?: kotlinx.datetime.Instant.DISTANT_FUTURE
    }

    content(
        RewardedPremiumOfferState(
            hasAccess = hasAnyAccess,
            timeRemaining = earliestExpiration?.timeRemaining,
            isLoadingAd = showRewardedAd,
            requestAd = {
                wasExtensionAtClick = hasAnyAccess
                analyticsManager.track(
                    AnalyticsEvent.RewardedAdRequested(source = source, isExtension = hasAnyAccess)
                )
                showRewardedAd = true
            }
        )
    )

    // Handle rewarded ad
    if (showRewardedAd) {
        RewardedAdHandler(
            shouldShow = true,
            onRewardEarned = { rewardAmount, rewardType ->
                coroutineScope.launch {
                    val isExtensionSnapshot = wasExtensionAtClick
                    features.forEach { feature ->
                        temporaryPremiumAccess.grantTemporaryAccess(feature)
                        analyticsManager.track(
                            AnalyticsEvent.TemporaryAccessGranted(
                                feature = feature.name,
                                source = source,
                                isExtension = isExtensionSnapshot
                            )
                        )
                    }
                    val accessMap = features.associateWith { feature ->
                        temporaryPremiumAccess.getTemporaryAccessInfo(feature)
                    }
                    temporaryAccess = accessMap
                }
                adShowing = false
                showRewardedAd = false
            },
            onAdShown = {
                adShowing = true
                analyticsManager.track(AnalyticsEvent.RewardedAdShown(source = source))
                coroutineScope.launch {
                    temporaryPremiumAccess.incrementAdsShownTotal()
                }
                log.i { "✅ Rewarded ad shown for temporary premium access" }
            },
            onAdFailed = { error ->
                analyticsManager.track(
                    AnalyticsEvent.RewardedAdFailed(source = source, error = error)
                )
                log.e { "❌ Failed to show rewarded ad: $error" }
                adShowing = false
                showRewardedAd = false
            },
            onAdDismissed = {
                log.i { "Rewarded ad dismissed before reward" }
                adShowing = false
                showRewardedAd = false
            }
        )
    }
}

/**
 * Formats time remaining in a user-friendly format.
 * Examples: "23h 45m", "2h 15m", "45m", "5m"
 */
@Composable
internal fun formatTimeRemaining(period: DateTimePeriod?): String {
    if (period == null) return stringResource(Res.string.temp_premium_time_none)

    val hours = period.hours
    val minutes = period.minutes

    return when {
        hours > 0 && minutes > 0 -> stringResource(Res.string.temp_premium_time_hours_minutes, hours, minutes)
        hours > 0 -> stringResource(Res.string.temp_premium_time_hours, hours)
        minutes > 0 -> stringResource(Res.string.temp_premium_time_minutes, minutes)
        else -> stringResource(Res.string.temp_premium_time_under_minute)
    }
}
