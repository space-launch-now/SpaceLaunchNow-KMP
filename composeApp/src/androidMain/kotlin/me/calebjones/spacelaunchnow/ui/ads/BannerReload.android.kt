package me.calebjones.spacelaunchnow.ui.ads

import android.view.ViewGroup
import app.lexilabs.basic.ads.AdSize
import app.lexilabs.basic.ads.BannerAdHandler
import app.lexilabs.basic.ads.DependsOnGoogleMobileAds
import co.touchlab.kermit.Logger
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.OnPaidEventListener

private val log = Logger.withTag("BannerReload")

/**
 * Reloads this handler with this app's ad unit and [loadSize], by default the handler's own
 * size. A bare load() falls back to the library defaults: Google's test ad unit at FULL_BANNER.
 *
 * The library's load() makes a new AdView and never destroys the old one, so this destroys the
 * replaced AdView once the new one is the handler's bannerView. It also wraps the new view's
 * listener so a failure reports the AdMob error code (the library drops it). That wrapper is
 * the single sender of ad_failed: the library's onFailure here does nothing.
 */
@OptIn(DependsOnGoogleMobileAds::class)
internal fun BannerAdHandler.reloadBannerView(placement: String, loadSize: AdSize = adSize) {
    val previous = bannerView
    val size = AdTelemetry.sizeLabel(loadSize.width, loadSize.height)
    load(
        adUnitId = GlobalAdManager.getPlatformAdUnitId(AdType.BANNER),
        adSize = loadSize,
        onLoad = { AdTelemetry.loaded("banner", size, placement) },
        onFailure = { /* reported with its code by CodeReportingAdListener */ },
        onDismissed = {},
        onShown = {},
        onImpression = { AdTelemetry.impression("banner", size, placement) },
        onClick = { AdTelemetry.clicked("banner", size, placement) }
    )
    installCodeReporting(size, placement)
    // basic-ads 1.1.1 swaps bannerView inside load(). A later version that swaps it later would
    // leave the replaced AdView alive here, so say so instead of leaking silently.
    if (!bannerViewSwapped(previous, bannerView)) {
        log.w { "load() did not swap bannerView for $placement: the replaced AdView is not retired" }
    }
    retireBannerView(previous, bannerView)
}

/**
 * Wraps the handler's AdView listener so ad_failed carries the AdMob error code, and so the
 * banner's events (with its paid event) reach RevenueCat. Every callback still reaches the
 * library's listener, which drives the handler state. Safe to call twice.
 */
@OptIn(DependsOnGoogleMobileAds::class)
internal fun BannerAdHandler.installCodeReporting(size: String, placement: String) {
    val view = bannerView ?: return
    if (view.adListener is CodeReportingAdListener) return
    val events = BannerAdEvents(view, placement)
    view.adListener = CodeReportingAdListener(view.adListener, size, placement, events)
    view.onPaidEventListener = OnPaidEventListener(events::paid)
}

/** Destroys a replaced AdView. No-op for null or when it is still the current view. */
internal fun retireBannerView(previous: AdView?, current: AdView?) {
    if (previous == null || previous === current) return
    (previous.parent as? ViewGroup)?.removeView(previous)
    previous.destroy()
}

/**
 * Forwards every callback to [original], reports a failed load with its error code and sends
 * the banner's lifecycle to RevenueCat through [events].
 */
internal class CodeReportingAdListener(
    private val original: AdListener?,
    private val size: String,
    private val placement: String,
    private val events: BannerAdEvents
) : AdListener() {
    override fun onAdClicked() {
        events.opened()
        original?.onAdClicked()
    }

    override fun onAdClosed() {
        original?.onAdClosed()
    }

    override fun onAdFailedToLoad(error: LoadAdError) {
        AdTelemetry.failed("banner", error.message, error.code, size, placement)
        events.failedToLoad(error.code)
        original?.onAdFailedToLoad(error)
    }

    override fun onAdImpression() {
        events.displayed()
        original?.onAdImpression()
    }

    override fun onAdLoaded() {
        events.loaded()
        original?.onAdLoaded()
    }

    override fun onAdOpened() {
        original?.onAdOpened()
    }

    override fun onAdSwipeGestureClicked() {
        original?.onAdSwipeGestureClicked()
    }
}
