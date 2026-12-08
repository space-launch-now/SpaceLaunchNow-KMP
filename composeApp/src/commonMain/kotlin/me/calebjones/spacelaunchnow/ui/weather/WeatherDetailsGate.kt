package me.calebjones.spacelaunchnow.ui.weather

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import me.calebjones.spacelaunchnow.data.model.MeasurementSystem
import me.calebjones.spacelaunchnow.data.model.PremiumFeature
import me.calebjones.spacelaunchnow.data.repository.SubscriptionRepository
import me.calebjones.spacelaunchnow.data.storage.TemporaryPremiumAccess
import me.calebjones.spacelaunchnow.domain.model.LaunchWeather
import me.calebjones.spacelaunchnow.ui.subscription.PremiumBadge
import me.calebjones.spacelaunchnow.ui.subscription.PremiumFeatureGate
import me.calebjones.spacelaunchnow.ui.subscription.TemporaryPremiumCard
import me.calebjones.spacelaunchnow.ui.theme.SpaceLaunchNowPreviewTheme
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.koinInject
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.weather_unlock_ad_description
import spacelaunchnow_kmp.composeapp.generated.resources.weather_unlock_body
import spacelaunchnow_kmp.composeapp.generated.resources.weather_unlock_get_premium
import spacelaunchnow_kmp.composeapp.generated.resources.weather_unlock_title

/** What the weather sheet logs and where it sends a free user. */
class WeatherDetailsActions(
    val onLockedViewed: () -> Unit = {},
    val onGetPremium: () -> Unit = {},
    val onWatchAd: () -> Unit = {}
)

/**
 * The one Premium gate of the launch weather (Tasks#1691): [PremiumFeature.WEATHER_DETAILS].
 * Premium, Lifetime and a 24 h unlock see [content]; Free and Legacy see [locked]. The gate is in
 * the UI only: the Terminus route stays public. To put the whole weather line behind it, wrap
 * the line in this gate.
 */
@Composable
fun WeatherDetailsGate(
    locked: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    PremiumFeatureGate(
        feature = PremiumFeature.WEATHER_DETAILS,
        paywallContent = { _, _ -> locked() },
        content = content
    )
}

/** What a user with access sees: a Premium chip or the 24 h bar, then the details. */
@Composable
fun WeatherDetailsUnlocked(
    weather: LaunchWeather,
    system: MeasurementSystem,
    actions: WeatherDetailsActions,
    modifier: Modifier = Modifier
) {
    val subscriptionRepository = koinInject<SubscriptionRepository>()
    val subscription by subscriptionRepository.state.collectAsState()
    val hasPaidAccess = subscription.hasFeature(PremiumFeature.WEATHER_DETAILS)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (hasPaidAccess) {
            PremiumBadge()
        } else {
            // A 24 h unlock: the bar shows the time left and Extend.
            TemporaryPremiumCard(
                temporaryPremiumAccess = koinInject<TemporaryPremiumAccess>(),
                source = WEATHER_DETAILS_SOURCE,
                features = listOf(PremiumFeature.WEATHER_DETAILS),
                description = stringResource(Res.string.weather_unlock_ad_description),
                icon = Icons.Default.LockClock,
                onWatchAdClick = actions.onWatchAd,
                modifier = Modifier.padding(horizontal = 0.dp)
            )
        }
        WeatherDetailsBody(weather, system, showAge = true)
    }
}

/**
 * What a free user sees: the real values, blurred, behind the unlock card. A screen reader skips
 * the blurred block. The card offers Get Premium and the 24 h rewarded unlock.
 */
@Composable
fun WeatherDetailsLocked(
    weather: LaunchWeather,
    system: MeasurementSystem,
    actions: WeatherDetailsActions,
    modifier: Modifier = Modifier,
    unlockOffer: @Composable () -> Unit = {
        TemporaryPremiumCard(
            temporaryPremiumAccess = koinInject<TemporaryPremiumAccess>(),
            source = WEATHER_DETAILS_SOURCE,
            features = listOf(PremiumFeature.WEATHER_DETAILS),
            description = stringResource(Res.string.weather_unlock_ad_description),
            icon = Icons.Default.LockClock,
            onWatchAdClick = actions.onWatchAd
        )
    }
) {
    LaunchedEffect(Unit) { actions.onLockedViewed() }
    Box(modifier = modifier.fillMaxWidth()) {
        WeatherDetailsBody(
            weather = weather,
            system = system,
            showAge = false,
            modifier = Modifier
                .blur(6.dp)
                .alpha(0.55f)
                .clearAndSetSemantics { }
        )
        Card(
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 4.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                Text(
                    text = stringResource(Res.string.weather_unlock_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(Res.string.weather_unlock_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(onClick = actions.onGetPremium, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(Res.string.weather_unlock_get_premium), modifier = Modifier.padding(start = 8.dp))
                }
                unlockOffer()
            }
        }
    }
}

/** The `source` of the rewarded-ad events and of the `weather_details` paywall funnel. */
internal const val WEATHER_DETAILS_SOURCE = "weather_details"

@Composable
private fun LockedPreviewOffer() {
    Text(stringResource(Res.string.weather_unlock_ad_description), style = MaterialTheme.typography.bodyMedium)
}

@Preview
@Composable
private fun WeatherDetailsLockedPreviewLight() {
    SpaceLaunchNowPreviewTheme {
        Surface { WeatherDetailsLocked(previewWeather(), MeasurementSystem.METRIC, WeatherDetailsActions(), unlockOffer = { LockedPreviewOffer() }) }
    }
}

@Preview
@Composable
private fun WeatherDetailsLockedPreviewDark() {
    SpaceLaunchNowPreviewTheme(isDark = true) {
        Surface { WeatherDetailsLocked(previewWeather(), MeasurementSystem.IMPERIAL, WeatherDetailsActions(), unlockOffer = { LockedPreviewOffer() }) }
    }
}
