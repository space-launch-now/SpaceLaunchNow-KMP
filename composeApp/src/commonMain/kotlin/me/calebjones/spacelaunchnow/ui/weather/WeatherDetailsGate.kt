package me.calebjones.spacelaunchnow.ui.weather

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.calebjones.spacelaunchnow.analytics.events.PaywallSource
import me.calebjones.spacelaunchnow.data.model.MeasurementSystem
import me.calebjones.spacelaunchnow.data.model.PremiumFeature
import me.calebjones.spacelaunchnow.data.repository.SubscriptionRepository
import me.calebjones.spacelaunchnow.data.storage.TemporaryPremiumAccess
import me.calebjones.spacelaunchnow.domain.model.LaunchWeather
import me.calebjones.spacelaunchnow.ui.subscription.PremiumFeatureGate
import me.calebjones.spacelaunchnow.ui.subscription.RewardedPremiumOffer
import me.calebjones.spacelaunchnow.ui.subscription.RewardedPremiumOfferState
import me.calebjones.spacelaunchnow.ui.subscription.formatTimeRemaining
import me.calebjones.spacelaunchnow.ui.theme.SpaceLaunchNowPreviewTheme
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.koinInject
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.common_premium
import spacelaunchnow_kmp.composeapp.generated.resources.temp_premium_loading_ad
import spacelaunchnow_kmp.composeapp.generated.resources.temp_premium_watch_ad_button
import spacelaunchnow_kmp.composeapp.generated.resources.weather_unlock_body
import spacelaunchnow_kmp.composeapp.generated.resources.weather_unlock_extend
import spacelaunchnow_kmp.composeapp.generated.resources.weather_unlock_get_premium
import spacelaunchnow_kmp.composeapp.generated.resources.weather_unlock_time_left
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

/** A small "Premium" chip under the sheet title, for a user whose plan has the details. */
@Composable
fun WeatherPremiumBadge() {
    if (!hasPaidWeatherDetails()) return
    val color = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .padding(top = 8.dp)
            .border(1.dp, color.copy(alpha = 0.5f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(Icons.Default.Star, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
        Text(stringResource(Res.string.common_premium), style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
private fun hasPaidWeatherDetails(): Boolean {
    val subscription by koinInject<SubscriptionRepository>().state.collectAsStateWithLifecycle()
    return subscription.hasFeature(PremiumFeature.WEATHER_DETAILS)
}

/** What a user with access sees: the details, under the time-left bar during a 24 h unlock. */
@Composable
fun WeatherDetailsUnlocked(
    weather: LaunchWeather,
    system: MeasurementSystem,
    actions: WeatherDetailsActions,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        if (!hasPaidWeatherDetails()) {
            WeatherRewardedOffer(actions) { offer, onWatchAd -> UnlockTimeBar(offer, onWatchAd) }
        }
        WeatherDetailsBody(weather, system)
    }
}

/**
 * What a free user sees: the real values, blurred, behind the unlock offer. A screen reader skips
 * the blurred block. The offer has Get Premium and the 24 h rewarded unlock.
 */
@Composable
fun WeatherDetailsLocked(
    weather: LaunchWeather,
    system: MeasurementSystem,
    actions: WeatherDetailsActions,
    modifier: Modifier = Modifier,
    watchAd: @Composable () -> Unit = { WeatherRewardedOffer(actions) { offer, onWatchAd -> WatchAdButton(offer, onWatchAd) } }
) {
    LaunchedEffect(Unit) { actions.onLockedViewed() }
    val sheetColor = MaterialTheme.colorScheme.surfaceContainerLow
    Box(modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
        WeatherDetailsBody(
            weather = weather,
            system = system,
            modifier = Modifier
                .blur(6.dp)
                .alpha(0.55f)
                .clearAndSetSemantics { }
        )
        // The veil also takes the touches, so the blurred hour cards do not scroll.
        Box(
            Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(listOf(sheetColor.copy(alpha = 0.35f), sheetColor.copy(alpha = 0.88f))))
                .pointerInput(Unit) {}
        )
        Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp).widthIn(max = 300.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
            }
            Text(
                text = stringResource(Res.string.weather_unlock_title),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
            )
            Text(
                text = stringResource(Res.string.weather_unlock_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 10.dp)
            )
            Button(onClick = actions.onGetPremium, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(Res.string.weather_unlock_get_premium), modifier = Modifier.padding(start = 8.dp))
            }
            watchAd()
        }
    }
}

/** The app's rewarded 24 h unlock, for the weather details only. */
@Composable
private fun WeatherRewardedOffer(
    actions: WeatherDetailsActions,
    content: @Composable (offer: RewardedPremiumOfferState, onWatchAd: () -> Unit) -> Unit
) {
    RewardedPremiumOffer(
        temporaryPremiumAccess = koinInject<TemporaryPremiumAccess>(),
        source = WEATHER_DETAILS_SOURCE,
        features = WeatherFeatures
    ) { offer ->
        content(offer) {
            actions.onWatchAd()
            offer.requestAd()
        }
    }
}

private val WeatherFeatures = listOf(PremiumFeature.WEATHER_DETAILS)

@Composable
private fun WatchAdButton(offer: RewardedPremiumOfferState, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        enabled = !offer.isLoadingAd,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier.padding(top = 4.dp).fillMaxWidth()
    ) {
        Text(
            text = stringResource(if (offer.isLoadingAd) Res.string.temp_premium_loading_ad else Res.string.temp_premium_watch_ad_button),
            textAlign = TextAlign.Center
        )
    }
}

/** The bar of a 24 h unlock: the time left, and Extend. */
@Composable
private fun UnlockTimeBar(offer: RewardedPremiumOfferState, onExtend: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(
                text = stringResource(Res.string.weather_unlock_time_left, formatTimeRemaining(offer.timeRemaining)),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onExtend,
                enabled = !offer.isLoadingAd,
                colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current)
            ) {
                Text(stringResource(if (offer.isLoadingAd) Res.string.temp_premium_loading_ad else Res.string.weather_unlock_extend))
            }
        }
    }
}

/** The `source` of the rewarded-ad events and of the `weather_details` paywall funnel. */
internal val WEATHER_DETAILS_SOURCE: String = PaywallSource.WEATHER_DETAILS.value

@Preview
@Composable
private fun WeatherDetailsLockedPreviewLight() {
    SpaceLaunchNowPreviewTheme {
        Surface { WeatherDetailsLocked(previewWeather(), MeasurementSystem.METRIC, WeatherDetailsActions(), watchAd = {}) }
    }
}

@Preview
@Composable
private fun WeatherDetailsLockedPreviewDark() {
    SpaceLaunchNowPreviewTheme(isDark = true) {
        Surface { WeatherDetailsLocked(previewWeather(), MeasurementSystem.IMPERIAL, WeatherDetailsActions(), watchAd = {}) }
    }
}
