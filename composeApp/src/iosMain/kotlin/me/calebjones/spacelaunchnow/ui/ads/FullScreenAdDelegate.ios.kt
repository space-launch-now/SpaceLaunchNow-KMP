package me.calebjones.spacelaunchnow.ui.ads

import cocoapods.Google_Mobile_Ads_SDK.GADAdValue
import cocoapods.Google_Mobile_Ads_SDK.GADFullScreenContentDelegateProtocol
import cocoapods.Google_Mobile_Ads_SDK.GADFullScreenPresentingAdProtocol
import cocoapods.Google_Mobile_Ads_SDK.GADResponseInfo
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSError
import platform.darwin.NSObject

/**
 * Glue for interstitial and rewarded ads loaded with the Google Mobile Ads SDK directly. The
 * loaded ad object gives the AdMob response id and the paid event that basic-ads keeps private.
 */

/** Tells RevenueCat the ad loaded, with its AdMob response id and the source that filled it. */
@OptIn(ExperimentalForeignApi::class)
internal fun FullScreenAdEvents.loaded(response: GADResponseInfo?) =
    loaded(response?.responseIdentifier, response?.loadedAdNetworkResponseInfo?.adSourceName)

/** Sends one paid event to RevenueCat. */
@OptIn(ExperimentalForeignApi::class)
internal fun FullScreenAdEvents.paid(value: GADAdValue) =
    paid(revenueMicros(value.value.doubleValue), value.currencyCode, value.precision.toInt())

/**
 * Sends the impression, click, present and dismiss callbacks of a full-screen ad to RevenueCat,
 * then to the caller. GADFullScreenPresentingAd.fullScreenContentDelegate is a weak property, so
 * the caller keeps this object (`remember`) for as long as the ad lives. The callbacks run on the
 * main thread.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class FullScreenAdDelegate(
    private val events: FullScreenAdEvents,
    private val onShown: () -> Unit,
    private val onDismissed: () -> Unit,
    private val onFailedToShow: (message: String?, code: Int) -> Unit,
) : NSObject(), GADFullScreenContentDelegateProtocol {

    override fun adWillPresentFullScreenContent(ad: GADFullScreenPresentingAdProtocol) = onShown()

    override fun adDidRecordImpression(ad: GADFullScreenPresentingAdProtocol) = events.displayed()

    override fun adDidRecordClick(ad: GADFullScreenPresentingAdProtocol) = events.opened()

    override fun adDidDismissFullScreenContent(ad: GADFullScreenPresentingAdProtocol) = onDismissed()

    override fun ad(ad: GADFullScreenPresentingAdProtocol, didFailToPresentFullScreenContentWithError: NSError) =
        onFailedToShow(
            didFailToPresentFullScreenContentWithError.localizedDescription,
            didFailToPresentFullScreenContentWithError.code.toInt(),
        )
}
