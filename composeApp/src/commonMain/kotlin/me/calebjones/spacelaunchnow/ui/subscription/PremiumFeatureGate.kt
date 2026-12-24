package me.calebjones.spacelaunchnow.ui.subscription

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import me.calebjones.spacelaunchnow.data.model.PremiumFeature
import me.calebjones.spacelaunchnow.data.repository.SubscriptionRepository
import me.calebjones.spacelaunchnow.ui.testing.TestTags
import org.koin.compose.koinInject
import org.jetbrains.compose.resources.stringResource
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.common_ad_free_experience
import spacelaunchnow_kmp.composeapp.generated.resources.common_calendar_sync
import spacelaunchnow_kmp.composeapp.generated.resources.common_premium
import spacelaunchnow_kmp.composeapp.generated.resources.common_premium_feature
import spacelaunchnow_kmp.composeapp.generated.resources.common_upgrade_to_premium
import spacelaunchnow_kmp.composeapp.generated.resources.common_wear_os
import spacelaunchnow_kmp.composeapp.generated.resources.premium_feature_description_ad_free
import spacelaunchnow_kmp.composeapp.generated.resources.premium_feature_description_advanced_widgets
import spacelaunchnow_kmp.composeapp.generated.resources.premium_feature_description_cal_sync
import spacelaunchnow_kmp.composeapp.generated.resources.premium_feature_description_custom_themes
import spacelaunchnow_kmp.composeapp.generated.resources.premium_feature_description_notification_customization
import spacelaunchnow_kmp.composeapp.generated.resources.premium_feature_description_wear_os
import spacelaunchnow_kmp.composeapp.generated.resources.premium_feature_description_weather_details
import spacelaunchnow_kmp.composeapp.generated.resources.premium_feature_description_widgets_customization
import spacelaunchnow_kmp.composeapp.generated.resources.premium_feature_title_advanced_widgets
import spacelaunchnow_kmp.composeapp.generated.resources.premium_feature_title_custom_themes
import spacelaunchnow_kmp.composeapp.generated.resources.premium_feature_title_notification_customization
import spacelaunchnow_kmp.composeapp.generated.resources.premium_feature_title_weather_details
import spacelaunchnow_kmp.composeapp.generated.resources.premium_feature_title_widgets_customization

/**
 * Wrapper composable that gates content behind a premium feature
 *
 * Access is a subscription that includes the feature, or a 24 h rewarded unlock of it
 * ([rememberHasFeature]).
 *
 * Usage:
 * ```kotlin
 * PremiumFeatureGate(feature = PremiumFeature.ADVANCED_FILTERS) {
 *     // This content only shows if user has premium subscription
 *     AdvancedFiltersUI()
 * }
 * ```
 *
 * @param feature The premium feature required
 * @param verifyOnAccess If true, verifies with platform before showing content
 * @param paywallContent Custom paywall content (optional)
 * @param content The premium content to show when user has access
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PremiumFeatureGate(
    feature: PremiumFeature,
    verifyOnAccess: Boolean = false,
    modifier: Modifier = Modifier,
    paywallContent: @Composable (PremiumFeature, () -> Unit) -> Unit = { feat, onUpgrade ->
        DefaultPaywallCard(feature = feat, onUpgrade = onUpgrade)
    },
    content: @Composable () -> Unit
) {
    val subscriptionRepo = koinInject<SubscriptionRepository>()
    val scope = rememberCoroutineScope()

    var hasAccessVerified by remember { mutableStateOf(false) }
    var isVerifying by remember { mutableStateOf(false) }

    // Use cached state for instant feedback. A 24 h rewarded unlock counts too: it is the
    // same access the rest of the app reads through rememberHasFeature.
    val hasCachedAccess by rememberHasFeature(feature)

    Box(modifier = modifier) {
        when {
            // User has cached access
            hasCachedAccess && !verifyOnAccess -> {
                content()
            }

            // Verifying access
            isVerifying -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingIndicator()
                }
            }

            // Access verified
            hasAccessVerified -> {
                content()
            }

            // Show paywall
            else -> {
                paywallContent(feature) {
                    // On upgrade requested
                    scope.launch {
                        if (verifyOnAccess) {
                            isVerifying = true
                            val result = subscriptionRepo.verifySubscription(forceRefresh = true)
                            isVerifying = false

                            if (result.isSuccess && result.getOrNull()
                                    ?.hasFeature(feature) == true
                            ) {
                                hasAccessVerified = true
                            }
                        }
                    }
                }
            }
        }
    }

    // Verify on first composition if requested
    LaunchedEffect(feature, verifyOnAccess) {
        if (verifyOnAccess && hasCachedAccess) {
            isVerifying = true
            val result = subscriptionRepo.verifySubscription(forceRefresh = true)
            isVerifying = false

            hasAccessVerified = result.isSuccess && result.getOrNull()?.hasFeature(feature) == true
        }
    }
}

/**
 * Default paywall card shown when user doesn't have access
 */
@Composable
private fun DefaultPaywallCard(
    feature: PremiumFeature,
    onUpgrade: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .testTag(TestTags.PAYWALL_GATE_CARD),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                Icons.Default.Lock,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Text(
                text = stringResource(Res.string.common_premium_feature),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = feature.getDescription(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onUpgrade,
                modifier = Modifier.fillMaxWidth().testTag(TestTags.PAYWALL_GATE_UPGRADE_BUTTON)
            ) {
                Icon(Icons.Default.Star, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.common_upgrade_to_premium))
            }
        }
    }
}

@Composable
fun PremiumPromptCard(
    title: String,
    description: String,
    icon: ImageVector,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier,
    onPaywallViewed: () -> Unit = {}
) {
    LaunchedEffect(Unit) {
        onPaywallViewed()
    }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        modifier = modifier.padding(16.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 8.dp,
            pressedElevation = 10.dp,
            hoveredElevation = 12.dp,
            focusedElevation = 16.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.onPrimary
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
        }
        Button(
            onClick = onUpgradeClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
                .testTag(TestTags.PAYWALL_PROMPT_UPGRADE_BUTTON)
        ) {
            Text(stringResource(Res.string.common_upgrade_to_premium))
        }
    }
}

/**
 * Button that shows premium badge and handles verification
 *
 * Usage:
 * ```kotlin
 * PremiumFeatureButton(
 *     feature = PremiumFeature.ADVANCED_FILTERS,
 *     onClick = { showAdvancedFilters() }
 * ) {
 *     Text(advancedFiltersLabel)
 * }
 * ```
 */
@Composable
fun PremiumFeatureButton(
    feature: PremiumFeature,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    verifyBeforeAccess: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val subscriptionRepo = koinInject<SubscriptionRepository>()
    val subscriptionState by subscriptionRepo.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var isVerifying by remember { mutableStateOf(false) }
    val hasFeature = subscriptionState.hasFeature(feature)

    Button(
        onClick = {
            if (hasFeature) {
                if (verifyBeforeAccess) {
                    scope.launch {
                        isVerifying = true
                        val result = subscriptionRepo.verifySubscription(forceRefresh = true)
                        isVerifying = false

                        if (result.isSuccess && result.getOrNull()?.hasFeature(feature) == true) {
                            onClick()
                        } else {
                            // Show error or paywall
                        }
                    }
                } else {
                    onClick()
                }
            } else {
                // Show paywall or subscription screen
            }
        },
        modifier = modifier,
        enabled = enabled && !isVerifying
    ) {
        if (isVerifying) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary
            )
            Spacer(Modifier.width(8.dp))
        }

        if (!hasFeature) {
            Icon(
                Icons.Default.Lock,
                contentDescription = stringResource(Res.string.common_premium),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(4.dp))
        }

        content()
    }
}

/**
 * Badge to show premium status
 */
@Composable
fun PremiumBadge(
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = MaterialTheme.shapes.small
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                Icons.Default.Star,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = stringResource(Res.string.common_premium),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1
            )
        }
    }
}

/**
 * Helper to check if user has premium subscription
 */
@Composable
fun rememberIsPremium(): State<Boolean> {
    val subscriptionRepo = koinInject<SubscriptionRepository>()
    val subscriptionState by subscriptionRepo.state.collectAsStateWithLifecycle()
    return remember(subscriptionState) {
        derivedStateOf {
            subscriptionState.isSubscribed
        }
    }
}

/**
 * Helper to check if user has a specific feature
 * Checks BOTH subscription state AND temporary access from rewarded ads
 */
@Composable
fun rememberHasFeature(feature: PremiumFeature): State<Boolean> {
    val subscriptionRepo = koinInject<SubscriptionRepository>()
    val subscriptionState by subscriptionRepo.state.collectAsStateWithLifecycle()
    val temporaryAccess =
        koinInject<me.calebjones.spacelaunchnow.data.storage.TemporaryPremiumAccess>()

    // Observe the access change trigger to recompose when temporary access changes
    val accessChangeTrigger by temporaryAccess.accessChangeTrigger.collectAsStateWithLifecycle()

    // Calculate initial value from current subscription state to avoid showing ads on cold start
    val initialHasAccess = remember(subscriptionState, feature) {
        subscriptionState.hasFeature(feature)
    }

    // Create a state that combines both subscription and temporary access
    // Include accessChangeTrigger in the key to trigger recomposition when it changes
    val hasAccess =
        produceState(initialValue = initialHasAccess, subscriptionState, feature, accessChangeTrigger) {
            // Check subscription state
            val hasSubscription = subscriptionState.hasFeature(feature)

            // Check temporary access
            val hasTemporary = temporaryAccess.hasTemporaryAccess(feature)

            value = hasSubscription || hasTemporary
        }

    return hasAccess
}

// Extension: Get user-friendly description for features
@Composable
fun PremiumFeature.getDescription(): String {
    return when (this) {
        PremiumFeature.AD_FREE -> stringResource(Res.string.premium_feature_description_ad_free)
        PremiumFeature.CUSTOM_THEMES -> stringResource(Res.string.premium_feature_description_custom_themes)
        PremiumFeature.ADVANCED_WIDGETS -> stringResource(Res.string.premium_feature_description_advanced_widgets)
        PremiumFeature.WIDGETS_CUSTOMIZATION -> stringResource(Res.string.premium_feature_description_widgets_customization)
        PremiumFeature.CAL_SYNC -> stringResource(Res.string.premium_feature_description_cal_sync)
        PremiumFeature.NOTIFICATION_CUSTOMIZATION -> stringResource(Res.string.premium_feature_description_notification_customization)
        PremiumFeature.WEAR_OS -> stringResource(Res.string.premium_feature_description_wear_os)
        PremiumFeature.WEATHER_DETAILS -> stringResource(Res.string.premium_feature_description_weather_details)
    }
}

// Extension: Get user-friendly description for features
@Composable
fun PremiumFeature.getTitle(): String {
    return when (this) {
        PremiumFeature.AD_FREE -> stringResource(Res.string.common_ad_free_experience)
        PremiumFeature.CUSTOM_THEMES -> stringResource(Res.string.premium_feature_title_custom_themes)
        PremiumFeature.ADVANCED_WIDGETS -> stringResource(Res.string.premium_feature_title_advanced_widgets)
        PremiumFeature.WIDGETS_CUSTOMIZATION -> stringResource(Res.string.premium_feature_title_widgets_customization)
        PremiumFeature.CAL_SYNC -> stringResource(Res.string.common_calendar_sync)
        PremiumFeature.NOTIFICATION_CUSTOMIZATION -> stringResource(Res.string.premium_feature_title_notification_customization)
        PremiumFeature.WEAR_OS -> stringResource(Res.string.common_wear_os)
        PremiumFeature.WEATHER_DETAILS -> stringResource(Res.string.premium_feature_title_weather_details)
    }
}
