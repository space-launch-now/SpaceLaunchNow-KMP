package me.calebjones.spacelaunchnow.ui.ads

import com.google.android.gms.ads.AdValue
import com.google.android.gms.ads.AdView

/**
 * Sends one banner AdView's callbacks to RevenueCat.
 *
 * An AdView refreshes itself, so each call reads the response that is loaded at that moment. Its
 * AdMob response id is the impression id, so every event of one ad carries the same id.
 */
internal class BannerAdEvents(private val view: AdView, private val placement: String) {

    fun loaded() = send(AdEvent::Loaded)

    fun displayed() = send(AdEvent::Displayed)

    fun opened() = send(AdEvent::Opened)

    fun paid(value: AdValue) = send { ad ->
        AdEvent.Revenue(
            ad = ad,
            revenueMicros = value.valueMicros,
            currency = value.currencyCode,
            precision = AdRevenuePrecisionType.fromAdMob(value.precisionType),
        )
    }

    fun failedToLoad(errorCode: Int) {
        RevenueCatAdEvents.send(AdEvent.FailedToLoad(AdType.BANNER, view.adUnitId, placement, errorCode))
    }

    private fun send(event: (TrackedAd) -> AdEvent) {
        val response = view.responseInfo ?: return
        val responseId = response.responseId ?: return
        val ad = TrackedAd(
            type = AdType.BANNER,
            adUnitId = view.adUnitId,
            impressionId = responseId,
            placement = placement,
            networkName = response.loadedAdapterResponseInfo?.adSourceName,
        )
        RevenueCatAdEvents.send(event(ad))
    }
}
