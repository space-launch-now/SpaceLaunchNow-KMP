package me.calebjones.spacelaunchnow.ui.ads

import com.revenuecat.purchases.kmp.Purchases
import com.revenuecat.purchases.kmp.models.AdDisplayedData
import com.revenuecat.purchases.kmp.models.AdFailedToLoadData
import com.revenuecat.purchases.kmp.models.AdFormat
import com.revenuecat.purchases.kmp.models.AdLoadedData
import com.revenuecat.purchases.kmp.models.AdMediatorName
import com.revenuecat.purchases.kmp.models.AdOpenedData
import com.revenuecat.purchases.kmp.models.AdRevenueData
import com.revenuecat.purchases.kmp.models.AdRevenuePrecision

// Same code as the other mobile target: purchases-kmp is not in commonMain (no desktop artifact)
// and the project has no source set shared by Android and iOS only.

internal actual fun platformTrackAdEvent(event: AdEvent) {
    // Ads can load before billing configures the SDK, and sharedInstance throws until then.
    if (!Purchases.isConfigured) return
    val tracker = Purchases.sharedInstance.adTracker
    when (event) {
        is AdEvent.Loaded -> tracker.trackAdLoaded(event.toRevenueCat())
        is AdEvent.Displayed -> tracker.trackAdDisplayed(event.toRevenueCat())
        is AdEvent.Opened -> tracker.trackAdOpened(event.toRevenueCat())
        is AdEvent.Revenue -> tracker.trackAdRevenue(event.toRevenueCat())
        is AdEvent.FailedToLoad -> tracker.trackAdFailedToLoad(event.toRevenueCat())
    }
}

internal fun AdEvent.Loaded.toRevenueCat() = AdLoadedData(
    networkName = ad.networkName,
    mediatorName = AdMediatorName.AD_MOB,
    adFormat = ad.type.toRevenueCat(),
    placement = ad.placement,
    adUnitId = ad.adUnitId,
    impressionId = ad.impressionId,
)

internal fun AdEvent.Displayed.toRevenueCat() = AdDisplayedData(
    networkName = ad.networkName,
    mediatorName = AdMediatorName.AD_MOB,
    adFormat = ad.type.toRevenueCat(),
    placement = ad.placement,
    adUnitId = ad.adUnitId,
    impressionId = ad.impressionId,
)

internal fun AdEvent.Opened.toRevenueCat() = AdOpenedData(
    networkName = ad.networkName,
    mediatorName = AdMediatorName.AD_MOB,
    adFormat = ad.type.toRevenueCat(),
    placement = ad.placement,
    adUnitId = ad.adUnitId,
    impressionId = ad.impressionId,
)

internal fun AdEvent.Revenue.toRevenueCat() = AdRevenueData(
    networkName = ad.networkName,
    mediatorName = AdMediatorName.AD_MOB,
    adFormat = ad.type.toRevenueCat(),
    placement = ad.placement,
    adUnitId = ad.adUnitId,
    impressionId = ad.impressionId,
    revenueMicros = revenueMicros,
    currency = currency,
    precision = precision.toRevenueCat(),
)

internal fun AdEvent.FailedToLoad.toRevenueCat() = AdFailedToLoadData(
    mediatorName = AdMediatorName.AD_MOB,
    adFormat = type.toRevenueCat(),
    placement = placement,
    adUnitId = adUnitId,
    mediatorErrorCode = errorCode,
)

private fun AdType.toRevenueCat(): AdFormat = when (this) {
    AdType.BANNER -> AdFormat.BANNER
    AdType.INTERSTITIAL -> AdFormat.INTERSTITIAL
    AdType.REWARDED -> AdFormat.REWARDED
}

private fun AdRevenuePrecisionType.toRevenueCat(): AdRevenuePrecision = when (this) {
    AdRevenuePrecisionType.EXACT -> AdRevenuePrecision.EXACT
    AdRevenuePrecisionType.PUBLISHER_DEFINED -> AdRevenuePrecision.PUBLISHER_DEFINED
    AdRevenuePrecisionType.ESTIMATED -> AdRevenuePrecision.ESTIMATED
    AdRevenuePrecisionType.UNKNOWN -> AdRevenuePrecision.UNKNOWN
}
