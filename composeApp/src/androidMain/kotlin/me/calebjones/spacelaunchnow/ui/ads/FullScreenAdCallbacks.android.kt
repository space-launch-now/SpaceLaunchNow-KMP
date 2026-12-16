package me.calebjones.spacelaunchnow.ui.ads

import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.OnPaidEventListener
import com.google.android.gms.ads.ResponseInfo

/**
 * Glue for interstitial and rewarded ads loaded with the Google Mobile Ads SDK directly. The
 * loaded ad object gives the AdMob response id and the paid event that basic-ads keeps private.
 */

/** Tells RevenueCat the ad loaded, with its AdMob response id and the source that filled it. */
internal fun FullScreenAdEvents.loaded(response: ResponseInfo?) =
    loaded(response?.responseId, response?.loadedAdapterResponseInfo?.adSourceName)

/** The SDK's paid-event listener for this ad; it sends the revenue to RevenueCat. */
internal fun FullScreenAdEvents.paidListener() = OnPaidEventListener { value ->
    paid(value.valueMicros, value.currencyCode, value.precisionType)
}

/**
 * Sends the show, click and dismiss callbacks of a loaded ad to RevenueCat, then to the caller.
 * [onShown], [onDismissed] and [onFailedToShow] run on the main thread.
 */
internal fun FullScreenAdEvents.contentCallback(
    onShown: () -> Unit,
    onDismissed: () -> Unit,
    onFailedToShow: (AdError) -> Unit,
) = object : FullScreenContentCallback() {
    override fun onAdShowedFullScreenContent() {
        displayed()
        onShown()
    }

    override fun onAdClicked() = opened()

    override fun onAdDismissedFullScreenContent() = onDismissed()

    override fun onAdFailedToShowFullScreenContent(error: AdError) = onFailedToShow(error)
}
