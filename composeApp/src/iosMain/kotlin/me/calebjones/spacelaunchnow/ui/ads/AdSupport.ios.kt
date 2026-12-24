package me.calebjones.spacelaunchnow.ui.ads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidedValue
import me.calebjones.spacelaunchnow.util.logging.SpaceLogger
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import app.lexilabs.basic.ads.AdSize
import app.lexilabs.basic.ads.AdState
import app.lexilabs.basic.ads.BannerAdHandler
import app.lexilabs.basic.ads.Consent
import app.lexilabs.basic.ads.DependsOnGoogleMobileAds
import app.lexilabs.basic.ads.DependsOnGoogleUserMessagingPlatform
import me.calebjones.spacelaunchnow.LocalPreloadedBannerAd
import me.calebjones.spacelaunchnow.LocalPreloadedLargeBannerAd
import me.calebjones.spacelaunchnow.LocalPreloadedMediumRectangleAd
import me.calebjones.spacelaunchnow.LocalPreloadedNavigationBannerAd
import me.calebjones.spacelaunchnow.LocalPreloadedNavigationLargeBannerAd
import me.calebjones.spacelaunchnow.LocalPreloadedNavigationLeaderboardAd
import me.calebjones.spacelaunchnow.LocalPreloadedLeaderboardAd
import me.calebjones.spacelaunchnow.LocalPreloadedFullBannerAd
import me.calebjones.spacelaunchnow.LocalPreloadedFluidAd
import me.calebjones.spacelaunchnow.LocalContextFactory

private val log by lazy { SpaceLogger.getLogger("AdSupport") }

/**
 * iOS implementation of AdConsentPopup using Google UMP.
 */
@OptIn(DependsOnGoogleUserMessagingPlatform::class)
@Composable
actual fun AdConsentPopup(
    onFailure: ((Throwable) -> Unit)?,
    onConsentResolved: (() -> Unit)?
) {
    // Resolve at most once, however many paths (poll, failure) try to.
    val latestOnResolved by rememberUpdatedState(onConsentResolved)
    // Google's order: UMP form first, then ATT, then ads. ATT is bounded and never throws,
    // so it cannot block the gate.
    val scope = rememberCoroutineScope()
    val resolver = remember {
        ConsentResolver {
            scope.launch {
                AppTracking.requestIfNeeded()
                latestOnResolved?.invoke()
            }
        }
    }

    // The library's rememberConsent and ConsentPopup start an info update (and another form) on
    // every recomposition, so this drives UMP itself. On iOS, Consent ignores its activity.
    val consent = remember { Consent(null) }

    LaunchedEffect(consent) {
        // canRequestAds is a plain getter, not Compose state: reading it at composition time never
        // sees UMP finish, which left the ad gate closed until relaunch on fresh installs. So poll
        // it. A timeout resolves anyway (regions with no consent form must never wait) unless a
        // form is required, in which case we wait for the answer.
        launch {
            when (
                awaitCanRequestAds(
                    canRequestAds = { resolver.isResolved || consent.canRequestAds },
                    // A required form means the user may still be reading it: never time out.
                    holdTimeoutWhile = { consent.isPrivacyOptionsRequired() },
                )
            ) {
                ConsentPollOutcome.CAN_REQUEST_ADS -> {
                    if (resolver.resolve()) log.d { "Consent resolved via canRequestAds poll" }
                }
                ConsentPollOutcome.TIMED_OUT -> {
                    if (resolver.resolve()) log.w { "Consent not resolved after ${CONSENT_TIMEOUT_MS}ms, allowing ad loading anyway" }
                }
            }
        }

        // Only a failed form resolves here. After a failed update or with no view controller the user
        // was never asked, so the poll above decides: it times out, unless a form is still required.
        when (
            val outcome = runConsentForm(
                updateInfo = { consent.updateInfo() },
                canPresent = { currentAdRootStatus() == AdRootStatus.READY },
                showForm = { consent.showForm() },
            )
        ) {
            // Resolved by the poll: UMP also completes without an error when it showed no form.
            ConsentFormOutcome.Completed -> log.d { "Consent flow complete" }
            is ConsentFormOutcome.UpdateFailed -> {
                log.w(outcome.error) { "Consent info update failed: ${outcome.error.message}" }
            }
            ConsentFormOutcome.NoPresenter -> {
                log.w { "⚠️ AdConsentPopup: no view controller after ${CONSENT_PRESENTER_TIMEOUT_MS}ms, consent form not shown" }
            }
            is ConsentFormOutcome.FormFailed -> {
                log.e(outcome.error) { "❌ Consent popup failure" }
                onFailure?.invoke(outcome.error)
                resolver.resolve()
            }
        }
    }
}

/** Runs one UMP info update. Returns its error, or null. */
@OptIn(DependsOnGoogleUserMessagingPlatform::class)
private suspend fun Consent.updateInfo(): Throwable? = suspendCancellableCoroutine { cont ->
    requestConsentInfoUpdate(
        onCompletion = { if (cont.isActive) cont.resume(null) },
        onError = { if (cont.isActive) cont.resume(it) },
    )
}

/**
 * Shows the UMP form if one is required and returns when it closes: its error, or null. Call only
 * when [currentAdRootStatus] is READY.
 */
@OptIn(DependsOnGoogleUserMessagingPlatform::class)
private suspend fun Consent.showForm(): Throwable? = suspendCancellableCoroutine { cont ->
    loadAndShowConsentForm(
        onLoaded = {},
        onShown = { if (cont.isActive) cont.resume(null) },
        onError = { if (cont.isActive) cont.resume(it) },
    )
}

/**
 * iOS implementation of WithPreloadedAds.
 *
 * Preloads only the banner sizes used by the vast majority of (phone) sessions and
 * one dedicated banner for the persistent bottom navigation. Larger/rare sizes
 * (LEADERBOARD, FULL_BANNER, FLUID) and tablet-specific variants are aliased to
 * the closest preloaded size; SmartBannerAd has fallback logic that picks the
 * best available preload at render time.
 *
 * Interstitial and rewarded ads are NOT preloaded here — they are loaded
 * on-demand inside their respective handlers only when the gating logic decides
 * to show one. This keeps AdMob "show rate" healthy by not requesting an ad we
 * are unlikely to display.
 */
@OptIn(DependsOnGoogleMobileAds::class)
@Composable
actual fun WithPreloadedAds(
    context: Any?,
    shouldPreloadAds: Boolean,
    content: @Composable () -> Unit
) {
    // One content() call site: consent turning shouldPreloadAds on changes only the providers
    // around it, so the app subtree keeps its navigation and scroll state.
    val providers: Array<ProvidedValue<*>> =
        if (shouldPreloadAds) rememberPreloadedAdProviders() else emptyArray()
    CompositionLocalProvider(*providers) { content() }
}

/** Starts the preloaded banners and returns the locals that hand them to the app. */
@OptIn(DependsOnGoogleMobileAds::class)
@Composable
private fun rememberPreloadedAdProviders(): Array<ProvidedValue<*>> {
    // Primary banner ad (most common - used in content areas)
    val preloadedBannerAd = rememberPreloadedBanner(AdSize.BANNER, "BANNER")

    // Large banner for detail pages and featured content
    val preloadedLargeBannerAd = rememberPreloadedBanner(AdSize.LARGE_BANNER, "LARGE_BANNER")

    // Medium rectangle for inline list ads (also phone INTERSTITIAL placement)
    val preloadedMediumRectangleAd = rememberPreloadedBanner(AdSize.MEDIUM_RECTANGLE, "MEDIUM_RECTANGLE")

    // Dedicated navigation banner — separate request to avoid recomposition fights
    // with the content banner when transitioning between screens.
    val preloadedNavigationBannerAd = rememberPreloadedBanner(AdSize.BANNER, "NAVIGATION")

    // Aliased fallbacks for sizes/placements that produced ~$0 in production.
    val preloadedNavigationLargeBannerAd = preloadedLargeBannerAd
    val preloadedNavigationLeaderboardAd = preloadedLargeBannerAd
    val preloadedLeaderboardAd = preloadedLargeBannerAd
    val preloadedFullBannerAd = preloadedLargeBannerAd
    val preloadedFluidAd = preloadedBannerAd

    return arrayOf(
        LocalPreloadedBannerAd provides preloadedBannerAd,
        LocalPreloadedLargeBannerAd provides preloadedLargeBannerAd,
        LocalPreloadedMediumRectangleAd provides preloadedMediumRectangleAd,
        LocalPreloadedNavigationBannerAd provides preloadedNavigationBannerAd,
        LocalPreloadedNavigationLargeBannerAd provides preloadedNavigationLargeBannerAd,
        LocalPreloadedNavigationLeaderboardAd provides preloadedNavigationLeaderboardAd,
        LocalPreloadedLeaderboardAd provides preloadedLeaderboardAd,
        LocalPreloadedFullBannerAd provides preloadedFullBannerAd,
        LocalPreloadedFluidAd provides preloadedFluidAd
        // Interstitial + rewarded intentionally omitted — loaded on-demand by their handlers.
    )
}

/**
 * iOS implementation — shows the UMP privacy options form via BasicAds. With no view controller
 * to present from (see [currentAdRootStatus]) it calls [onFailure]; the user can tap again.
 */
@OptIn(DependsOnGoogleUserMessagingPlatform::class)
actual fun showPrivacyOptionsForm(
    activity: Any?,
    onDismiss: () -> Unit,
    onFailure: (Throwable) -> Unit
) {
    val root = currentAdRootStatus()
    if (root != AdRootStatus.READY) {
        log.w { "Privacy options form not shown: ${root.reason}" }
        onFailure(IllegalStateException(root.reason))
        return
    }
    val consent = Consent(activity)
    consent.showPrivacyOptionsForm(
        onDismissed = { onDismiss() },
        onError = { exception ->
            log.w(exception) { "Privacy options form error: ${exception.message}" }
            onFailure(exception)
        }
    )
}

/**
 * iOS implementation — checks whether the UMP privacy options entry
 * point should be visible via BasicAds.
 */
@OptIn(DependsOnGoogleUserMessagingPlatform::class)
@Composable
actual fun rememberPrivacyOptionsRequired(): Boolean {
    val contextFactory = LocalContextFactory.current
    val vc = contextFactory?.getActivity()
    val consent = remember(vc) { Consent(vc) }
    return consent.isPrivacyOptionsRequired()
}

/**
 * Remembers one preloaded banner and loads it whenever it is empty or dismissed.
 *
 * Replaces the library's rememberBannerAd, which calls load() inside composition with no check
 * for a view controller. [reloadBanner] skips the load when there is none, and the skipped load
 * is retried on the [BannerRetryPolicy] backoff. SmartBannerAd retries the failed ones.
 */
@OptIn(DependsOnGoogleMobileAds::class)
@Composable
private fun rememberPreloadedBanner(size: AdSize, placement: String): BannerAdHandler {
    // No key: the iOS handler ignores its activity and finds a view controller at each load.
    val handler = remember { BannerAdHandler(null) }
    val state = handler.state
    LaunchedEffect(handler, state) {
        if (state != AdState.NONE && state != AdState.DISMISSED) return@LaunchedEffect
        BannerRetryPolicy.shared.loadUntilStarted(
            handler = handler,
            stillNeeded = { handler.state == state },
            load = { handler.reloadBanner(placement, size) },
        )
    }
    return handler
}
