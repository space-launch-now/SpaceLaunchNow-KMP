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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.datetime.DateTimePeriod
import me.calebjones.spacelaunchnow.data.model.PremiumFeature
import me.calebjones.spacelaunchnow.data.storage.TemporaryPremiumAccess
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
    modifier: Modifier = Modifier
) {
    RewardedPremiumOffer(temporaryPremiumAccess, source, features) { offer ->
        // Don't show the card if user has permanent premium and no temporary access
        if (!hasPermanentPremium || offer.hasAccess) {
            TemporaryPremiumCardContent(offer, title, description, icon, modifier)
        }
    }
}

@Composable
private fun TemporaryPremiumCardContent(
    offer: RewardedPremiumOfferState,
    title: String,
    description: String,
    icon: ImageVector,
    modifier: Modifier
) {
    val hasAnyAccess = offer.hasAccess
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
                            formatTimeRemaining(offer.timeRemaining)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = offer.requestAd,
                    enabled = !offer.isLoadingAd,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (offer.isLoadingAd) {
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
                    onClick = offer.requestAd,
                    enabled = !offer.isLoadingAd,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (offer.isLoadingAd) {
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