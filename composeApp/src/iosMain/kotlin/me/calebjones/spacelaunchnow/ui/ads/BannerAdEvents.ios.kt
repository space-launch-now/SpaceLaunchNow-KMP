package me.calebjones.spacelaunchnow.ui.ads

import cocoapods.Google_Mobile_Ads_SDK.GADAdValue
import cocoapods.Google_Mobile_Ads_SDK.GADBannerView
import kotlinx.cinterop.ExperimentalForeignApi

/**
 * Sends a banner view's callbacks to RevenueCat.
 *
 * A GADBannerView refreshes itself, so each call reads the response that is loaded at that
 * moment. Its AdMob response id is the impression id, so every event of one ad carries the same
 * id. The view is a parameter, not a field: the view owns this object (through its delegate and
 * its paid event handler), so a field would make a retain cycle.
 */
@OptIn(ExperimentalForeignApi::class)
internal class BannerAdEvents(private val placement: String) {

    fun loaded(view: GADBannerView) = send(view, AdEvent::Loaded)

    fun displayed(view: GADBannerView) = send(view, AdEvent::Displayed)

    fun opened(view: GADBannerView) = send(view, AdEvent::Opened)

    fun paid(view: GADBannerView, value: GADAdValue) = send(view) { ad ->
        AdEvent.Revenue(
            ad = ad,
            revenueMicros = revenueMicros(value.value.doubleValue),
            currency = value.currencyCode,
            precision = AdRevenuePrecisionType.fromAdMob(value.precision.toInt()),
        )
    }

    fun failedToLoad(view: GADBannerView, errorCode: Int) {
        val adUnitId = view.adUnitID ?: return
        RevenueCatAdEvents.send(AdEvent.FailedToLoad(AdType.BANNER, adUnitId, placement, errorCode))
    }

    private fun send(view: GADBannerView, event: (TrackedAd) -> AdEvent) {
        val response = view.responseInfo ?: return
        val responseId = response.responseIdentifier ?: return
        val adUnitId = view.adUnitID ?: return
        val ad = TrackedAd(
            type = AdType.BANNER,
            adUnitId = adUnitId,
            impressionId = responseId,
            placement = placement,
            networkName = response.loadedAdNetworkResponseInfo?.adSourceName,
        )
        RevenueCatAdEvents.send(event(ad))
    }
}
