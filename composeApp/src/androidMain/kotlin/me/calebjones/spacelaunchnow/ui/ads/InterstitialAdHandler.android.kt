package me.calebjones.spacelaunchnow.ui.ads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.calebjones.spacelaunchnow.LocalContextFactory
import me.calebjones.spacelaunchnow.data.model.PremiumFeature
import me.calebjones.spacelaunchnow.data.repository.SubscriptionRepository
import me.calebjones.spacelaunchnow.getPlatform
import me.calebjones.spacelaunchnow.ui.subscription.rememberHasFeature
import org.koin.compose.koinInject

/**
 * Android implementation of InterstitialAdHandler. It only counts the visit with the gate and
 * reports the screen to [InterstitialBreakController]; [InterstitialAdHost] loads and shows the ad.
 */
@Composable
actual fun InterstitialAdHandler() {
    val contextFactory = LocalContextFactory.current
    val hasAdFree by rememberHasFeature(PremiumFeature.AD_FREE)
    val subscriptionState by koinInject<SubscriptionRepository>().state.collectAsStateWithLifecycle()

    // No ads while the subscription state loads, for ad-free users, off mobile, or with no context.
    if (subscriptionState.isLoading ||
        hasAdFree ||
        !getPlatform().type.isMobile ||
        contextFactory == null
    ) {
        return
    }

    TrackInterstitialVisit()
}
