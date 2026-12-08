package me.calebjones.spacelaunchnow.ui.subscription

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimePeriod
import me.calebjones.spacelaunchnow.data.model.PremiumFeature
import me.calebjones.spacelaunchnow.data.storage.TemporaryAccessStatus
import me.calebjones.spacelaunchnow.data.storage.TemporaryPremiumAccess
import me.calebjones.spacelaunchnow.analytics.core.AnalyticsManager
import me.calebjones.spacelaunchnow.analytics.events.AnalyticsEvent
import me.calebjones.spacelaunchnow.ui.ads.RewardedAdHandler
import me.calebjones.spacelaunchnow.util.logging.SpaceLogger
import org.koin.compose.koinInject
import org.jetbrains.compose.resources.stringResource
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.common_24h_premium_access
import spacelaunchnow_kmp.composeapp.generated.resources.temp_premium_default_description
import spacelaunchnow_kmp.composeapp.generated.resources.temp_premium_extend_button
import spacelaunchnow_kmp.composeapp.generated.resources.temp_premium_loading_ad
import spacelaunchnow_kmp.composeapp.generated.resources.temp_premium_time_hours
import spacelaunchnow_kmp.composeapp.generated.resources.temp_premium_time_hours_minutes
import spacelaunchnow_kmp.composeapp.generated.resources.temp_premium_time_minutes
import spacelaunchnow_kmp.composeapp.generated.resources.temp_premium_time_none
import spacelaunchnow_kmp.composeapp.generated.resources.temp_premium_time_remaining
import spacelaunchnow_kmp.composeapp.generated.resources.temp_premium_time_under_minute
import spacelaunchnow_kmp.composeapp.generated.resources.temp_premium_watch_ad_button

/**
 * Card component for temporary premium access via rewarded ads.
 * Shows current temporary access status and provides option to watch ad for 24h premium access.
 */
@Composable
fun TemporaryPremiumCard(
    temporaryPremiumAccess: TemporaryPremiumAccess,
    source: String,
    features: List<PremiumFeature> = listOf(
        PremiumFeature.CUSTOM_THEMES,
        PremiumFeature.ADVANCED_WIDGETS,
        PremiumFeature.WIDGETS_CUSTOMIZATION
    ),
    title: String = stringResource(Res.string.common_24h_premium_access),
    description: String = stringResource(Res.string.temp_premium_default_description),
    icon: ImageVector,
    hasPermanentPremium: Boolean = false,
    /** Runs on a tap of the Watch Ad or Extend button, before the ad loads. */
    onWatchAdClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var temporaryAccess by remember {
        mutableStateOf<Map<PremiumFeature, TemporaryAccessStatus?>>(
            emptyMap()
        )
    }
    var showRewardedAd by remember { mutableStateOf(false) }
    var adShowing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val log = SpaceLogger.getLogger("TemporaryPremiumCard")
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

    // Don't show the card if user has permanent premium and no temporary access
    if (hasPermanentPremium && !hasAnyAccess) {
        return
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),  // Add external padding to match PremiumPromptCard
        colors = CardDefaults.cardColors(
            containerColor = if (hasAnyAccess)
                MaterialTheme.colorScheme.tertiaryContainer
            else
                MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 8.dp,
            pressedElevation = 10.dp,
            hoveredElevation = 12.dp,
            focusedElevation = 16.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = if (hasAnyAccess)
                        MaterialTheme.colorScheme.onTertiaryContainer
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (hasAnyAccess)
                            MaterialTheme.colorScheme.onTertiaryContainer
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (hasAnyAccess)
                            MaterialTheme.colorScheme.onTertiaryContainer
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Show current status and actions
            if (hasAnyAccess) {
                // User has temporary access - show time remaining
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = stringResource(
                            Res.string.temp_premium_time_remaining,
                            formatTimeRemaining(earliestExpiration?.timeRemaining)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        wasExtensionAtClick = true
                        onWatchAdClick?.invoke()
                        analyticsManager.track(
                            AnalyticsEvent.RewardedAdRequested(
                                source = source,
                                isExtension = true
                            )
                        )
                        showRewardedAd = true
                    },
                    enabled = !showRewardedAd,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (showRewardedAd) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(Res.string.temp_premium_loading_ad))
                    } else {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            stringResource(Res.string.temp_premium_extend_button),
                            color = MaterialTheme.colorScheme.onTertiaryFixedVariant
                        )
                    }
                }
            } else {
                // User doesn't have temporary access - show option to get it
                Button(
                    onClick = {
                        wasExtensionAtClick = false
                        onWatchAdClick?.invoke()
                        analyticsManager.track(
                            AnalyticsEvent.RewardedAdRequested(
                                source = source,
                                isExtension = false
                            )
                        )
                        showRewardedAd = true
                    },
                    enabled = !showRewardedAd,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (showRewardedAd) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(Res.string.temp_premium_loading_ad))
                    } else {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(Res.string.temp_premium_watch_ad_button))
                    }
                }
            }
        }
    }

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
private fun formatTimeRemaining(period: DateTimePeriod?): String {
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