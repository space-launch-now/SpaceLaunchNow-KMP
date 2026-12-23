package me.calebjones.spacelaunchnow.ui.ads

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.window.core.layout.WindowWidthSizeClass
import app.lexilabs.basic.ads.AdSize
import app.lexilabs.basic.ads.AdState
import app.lexilabs.basic.ads.BannerAdHandler
import app.lexilabs.basic.ads.DependsOnGoogleMobileAds
import app.lexilabs.basic.ads.composable.BannerAd
import com.valentinilk.shimmer.shimmer
import kotlinx.coroutines.delay
import me.calebjones.spacelaunchnow.LocalContextFactory
import me.calebjones.spacelaunchnow.LocalPreloadedBannerAd
import me.calebjones.spacelaunchnow.LocalPreloadedFluidAd
import me.calebjones.spacelaunchnow.LocalPreloadedFullBannerAd
import me.calebjones.spacelaunchnow.LocalPreloadedLargeBannerAd
import me.calebjones.spacelaunchnow.LocalPreloadedLeaderboardAd
import me.calebjones.spacelaunchnow.LocalPreloadedMediumRectangleAd
import me.calebjones.spacelaunchnow.LocalPreloadedNavigationBannerAd
import me.calebjones.spacelaunchnow.LocalPreloadedNavigationLargeBannerAd
import me.calebjones.spacelaunchnow.LocalPreloadedNavigationLeaderboardAd
import me.calebjones.spacelaunchnow.data.model.PremiumFeature
import me.calebjones.spacelaunchnow.getOrientation
import me.calebjones.spacelaunchnow.getPlatform
import me.calebjones.spacelaunchnow.util.logging.SpaceLogger
import kotlin.time.Clock
import me.calebjones.spacelaunchnow.ui.subscription.rememberHasFeature
import org.jetbrains.compose.resources.stringResource
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.ads_remove_ads_button

private val log by lazy { SpaceLogger.getLogger("SmartBannerAd") }

/**
 * iOS implementation of SmartBannerAd using BasicAds library.
 * 
 * Smart banner ad component that automatically handles:
 * - Premium subscription checking (no ads if user has AD_FREE)
 * - Material 3 styling
 * - Proper sizing for different ad formats based on placement type
 * - Optional "Remove Ads" button for premium conversion
 * - Performance tracking and optimization via GlobalAdManager
 */
@OptIn(DependsOnGoogleMobileAds::class)
@Composable
actual fun SmartBannerAd(
    modifier: Modifier,
    placementType: AdPlacementType,
    showRemoveAdsButton: Boolean,
    showCard: Boolean,
    onRemoveAdsClick: (() -> Unit)?,
    onSizeChanged: ((widthDp: Dp, heightPx: Int) -> Unit)?,
    refreshKey: Any?,
    slot: InlineAdSlot?
) {
    val contextFactory = LocalContextFactory.current
    val hasAdFree by rememberHasFeature(PremiumFeature.AD_FREE)

    // 🚀 USE PRELOADED ADS: Get preloaded ads from CompositionLocal for instant rendering
    val preloadedBannerAd = LocalPreloadedBannerAd.current
    val preloadedLargeBannerAd = LocalPreloadedLargeBannerAd.current
    val preloadedMediumRectangleAd = LocalPreloadedMediumRectangleAd.current
    val preloadedNavigationBannerAd = LocalPreloadedNavigationBannerAd.current
    val preloadedNavigationLargeBannerAd = LocalPreloadedNavigationLargeBannerAd.current
    val preloadedNavigationLeaderboardAd = LocalPreloadedNavigationLeaderboardAd.current
    val preloadedLeaderboardAd = LocalPreloadedLeaderboardAd.current
    val preloadedFullBannerAd = LocalPreloadedFullBannerAd.current
    val preloadedFluidAd = LocalPreloadedFluidAd.current

    // Don't show ads if:
    // 1. User has ad-free premium feature
    // 2. Not on a mobile platform (Android/iOS)
    // 3. No context factory available
    // 4. No preloaded ads available
    if (hasAdFree ||
        !getPlatform().type.isMobile ||
        contextFactory == null ||
        (preloadedBannerAd == null && preloadedLargeBannerAd == null && preloadedMediumRectangleAd == null && 
         preloadedNavigationBannerAd == null && preloadedNavigationLargeBannerAd == null && preloadedNavigationLeaderboardAd == null &&
         preloadedLeaderboardAd == null && preloadedFullBannerAd == null && preloadedFluidAd == null)
    ) {
        log.v { "SmartBannerAd: Not showing ad due to conditions." }
        return
    }

    // An inline slot owns its handler (created on first compose, kept by the screen) and is
    // always 300x250; the preloaded pool below is only for the other placements.
    val slotHandler = slot?.handler { BannerAdHandler(contextFactory.getActivity()) }

    // Get the actual ad size based on placement type
    val actualAdSize = if (slotHandler != null) {
        AdSize.MEDIUM_RECTANGLE
    } else {
        getAdSizeForPlacement(placementType)
    }

    // Map AdSize dimensions directly to the appropriate preloaded ad
    // This avoids iOS issues with AdSize constant comparisons
    val bannerAd = when {
        // NAVIGATION placement uses dedicated navigation ads
        placementType == AdPlacementType.NAVIGATION -> {
            when {
                actualAdSize.width == 320 && actualAdSize.height == 50 -> preloadedNavigationBannerAd // BANNER
                actualAdSize.width == 468 && actualAdSize.height == 60 -> preloadedNavigationLargeBannerAd // FULL_BANNER
                actualAdSize.width == 728 && actualAdSize.height == 90 -> preloadedNavigationLeaderboardAd // LEADERBOARD
                else -> preloadedNavigationBannerAd // Default fallback
            }
        }
        // All other placements use regular content ads
        else -> {
            when {
                actualAdSize.width == 320 && actualAdSize.height == 50 -> preloadedBannerAd // BANNER
                actualAdSize.width == 320 && actualAdSize.height == 100 -> preloadedLargeBannerAd // LARGE_BANNER
                actualAdSize.width == 300 && actualAdSize.height == 250 -> preloadedMediumRectangleAd // MEDIUM_RECTANGLE
                actualAdSize.width == 468 && actualAdSize.height == 60 -> preloadedFullBannerAd // FULL_BANNER
                actualAdSize.width == 728 && actualAdSize.height == 90 -> preloadedLeaderboardAd // LEADERBOARD
                actualAdSize.height == -2 -> preloadedFluidAd // FLUID (WRAP_CONTENT)
                else -> preloadedBannerAd // Default fallback
            }
        }
    }

    // Size-aware fallback — never substitute a shorter ad into a taller slot
    // (e.g. a 320x50 banner inside a 300x250 medium-rectangle box would render
    // empty space around the creative). If a height-compatible ad isn't ready,
    // let the shimmer ride until the correct preload fills.
    val availableAd = slotHandler ?: bannerAd ?: run {
        log.w { "SmartBannerAd: Primary ad ($actualAdSize) not available, trying size-compatible fallbacks" }
        when {
            placementType == AdPlacementType.NAVIGATION -> {
                preloadedNavigationBannerAd ?: preloadedNavigationLargeBannerAd
                    ?: preloadedNavigationLeaderboardAd
                    ?: preloadedBannerAd ?: preloadedLargeBannerAd
            }
            actualAdSize.height >= 250 -> preloadedMediumRectangleAd
            actualAdSize.height >= 90 -> preloadedLeaderboardAd ?: preloadedLargeBannerAd ?: preloadedFullBannerAd
            actualAdSize.height >= 100 -> preloadedLargeBannerAd ?: preloadedFullBannerAd
            else -> preloadedBannerAd ?: preloadedFluidAd
        }
    }

    // Safety check: ensure we have a banner ad to show
    if (availableAd == null) {
        log.w { "SmartBannerAd: No preloaded ad available for size $actualAdSize - skipping ad display" }
        return
    }

    // A new screen visit (e.g. a different launch) loads a fresh creative instead of
    // re-showing the one this shared banner already displayed. BannerAd stays out of
    // composition until the check runs, so it first mounts the reloaded view.
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshChecked by remember(availableAd, refreshKey, lifecycleOwner) {
        mutableStateOf(refreshKey == null)
    }
    LaunchedEffect(availableAd, refreshKey, lifecycleOwner) {
        // NONE: no ad to replace yet, and the handler still holds the library's default size
        if (refreshKey != null &&
            availableAd.state != AdState.NONE &&
            BannerRefreshTracker.shouldReload(
                availableAd,
                refreshKey to lifecycleOwner,
                Clock.System.now().toEpochMilliseconds()
            )
        ) {
            log.d { "SmartBannerAd: New screen for placement $placementType - loading a fresh banner" }
            if (!availableAd.reloadBanner(placementType.name)) {
                // The banner keeps the ad it has; the next visit asks again
                BannerRefreshTracker.reloadSkipped(availableAd)
            }
        }
        refreshChecked = true
    }
    if (!refreshChecked) return

    // RETRY LOGIC: backoff state lives per handler in BannerRetryPolicy (1s, 3s, 10s, 30s, 60s,
    // then every 120s, never giving up), so one failed preload no longer hides the handler for
    // the process. NONE means no load has started: only a slot handler is loaded from here, the
    // preloaded ones are loaded (and retried) by WithPreloadedAds.
    val retryPolicy = BannerRetryPolicy.shared
    var retryRound by remember(availableAd) { mutableIntStateOf(0) }
    val adState = availableAd.state
    LaunchedEffect(availableAd, adState, retryRound) {
        when (adState) {
            AdState.READY, AdState.SHOWING, AdState.SHOWN -> {
                retryPolicy.reset(availableAd)
                retryPolicy.markShown(availableAd)
            }

            AdState.FAILING, AdState.NONE -> {
                if (adState == AdState.NONE && slotHandler == null) return@LaunchedEffect
                // A slot handler starts empty and nothing else loads it: its first load is
                // immediate and is not a retry. A skipped load leaves the state at NONE, so the
                // attempt count, not the state, says whether the first load was used.
                val firstSlotLoad = adState == AdState.NONE && !retryPolicy.hasAttempted(availableAd)
                val delayMs = if (firstSlotLoad) 0L else retryPolicy.nextDelayMs(availableAd)
                log.d { "SmartBannerAd: Ad state $adState, retrying in ${delayMs}ms for placement $placementType" }
                delay(delayMs)
                // The preloader or another instance may have moved on while we waited
                if (availableAd.state == adState) {
                    // A new slot handler still holds the library's FULL_BANNER default size
                    val started = if (slotHandler != null) {
                        availableAd.reloadBanner(placementType.name, actualAdSize)
                    } else {
                        availableAd.reloadBanner(placementType.name)
                    }
                    if (!firstSlotLoad || !started) retryPolicy.recordAttempt(availableAd)
                }
                retryRound++
            }

            else -> Unit
        }
    }

    // Debug logging for ad state
    log.v { "SmartBannerAd: Ad state is $adState for placement $placementType" }

    // The library reports FAILING for any failed load, including an auto-refresh no-fill while
    // an earlier creative is still on screen. Keep rendering that creative during the retry.
    val keepShownCreative = adState == AdState.FAILING && retryPolicy.hasShown(availableAd)
    // Shimmer height: the handler's own size once it has loaded (a fallback handler can differ
    // from the requested size); a fresh slot handler still holds the library default, so it
    // uses the requested size
    val reservedSize = if (availableAd.state == AdState.NONE) actualAdSize else availableAd.adSize
    val bannerHeight = if (reservedSize.height > 0) reservedSize.height.dp else 50.dp

    // IMPORTANT: Always render BannerAd Composable to trigger load on iOS
    // Show layout when ad is ready, showing, or loading
    when {
        adState == AdState.READY || adState == AdState.SHOWING || adState == AdState.SHOWN ||
            adState == AdState.LOADING || keepShownCreative -> {
            // Show the banner ad with optional remove ads button
            // SHOWN keeps the banner mounted after a tap instead of swapping to the shimmer
            // Note: We render even in LOADING state because iOS needs the Composable rendered to trigger load
            //
            // AdMob "Resizing Ad Frames": the AdView shows at the size it was LOADED at (the
            // handler's adSize, which can differ from the slot's requested size). A slot too
            // narrow for the card drops chrome (BannerFrame.chromeFor); a slot narrower than the
            // ad shows no ad. The caller's modifier goes on this outer box, once.
            val loadedSize = availableAd.adSize
            // Something covers the screen (sheet, dialog, menu, keyboard): show blank space of
            // the reserved height instead of the AdView, so no ad sits under an overlay (AdMob
            // overlap policy). The nav banner is also gated by its scaffold; the check is safe
            // when both apply.
            if (AdCoverMath.hidesInlineBanner(
                    covered = isAdCovered(),
                    isNavigationPlacement = placementType == AdPlacementType.NAVIGATION,
                    usesSlotHandler = slotHandler != null,
                    // A reload of a banner that already showed a creative is not a first load:
                    // the old creative may still be on screen, so it hides too
                    isLoading = adState == AdState.LOADING && !retryPolicy.hasShown(availableAd)
                )
            ) {
                Spacer(modifier = modifier.fillMaxWidth().height(bannerHeight + 8.dp))
            } else BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
                val chrome = BannerFrame.chromeFor(
                    adWidthDp = loadedSize.width,
                    adHeightDp = loadedSize.height,
                    slotWidthDp = maxWidth.value,
                    preferCard = showCard
                )
                if (chrome == BannerFrame.Chrome.NONE) {
                    log.d {
                        "SmartBannerAd: Skipping ${loadedSize.width}x${loadedSize.height} banner for " +
                            "$placementType: slot is only $maxWidth wide"
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        when (chrome) {
                            BannerFrame.Chrome.CARD -> Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = BannerFrame.CARD_OUTER_PAD_DP.dp,
                                        vertical = 4.dp
                                    ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                                )
                            ) {
                                SmartBannerAdContent(
                                    modifier = Modifier.padding(BannerFrame.CARD_INNER_PAD_DP.dp),
                                    showRemoveAdsButton = showRemoveAdsButton,
                                    onSizeChanged = onSizeChanged,
                                    bannerAd = availableAd
                                )
                            }

                            BannerFrame.Chrome.PADDED -> SmartBannerAdContent(
                                modifier = Modifier.padding(
                                    horizontal = BannerFrame.PADDED_PAD_DP.dp,
                                    vertical = 4.dp
                                ),
                                showRemoveAdsButton = showRemoveAdsButton,
                                onSizeChanged = onSizeChanged,
                                bannerAd = availableAd
                            )

                            else -> SmartBannerAdContent(
                                modifier = Modifier.padding(vertical = 4.dp),
                                showRemoveAdsButton = showRemoveAdsButton,
                                onSizeChanged = onSizeChanged,
                                bannerAd = availableAd
                            )
                        }

                        // Optional "Remove Ads" button, for card placements at any chrome level
                        if (showCard && showRemoveAdsButton && onRemoveAdsClick != null) {
                            OutlinedButton(
                                onClick = onRemoveAdsClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Text(
                                    text = stringResource(Res.string.ads_remove_ads_button),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Log loading state for debugging
            if (adState == AdState.LOADING) {
                log.d { "🔄 SmartBannerAd: Ad is loading for placement $placementType - BannerAd Composable rendered to trigger load" }
            }
        }

        adState == AdState.FAILING || adState == AdState.NONE -> {
            // Shimmer while waiting for a retry: the slot is never left empty
            AdShimmerPlaceholder(height = bannerHeight, showCard = showCard, modifier = modifier)
        }

        adState == AdState.DISMISSED -> {
            // Ad was dismissed - don't show anything
            log.v { "SmartBannerAd: Ad dismissed for placement $placementType - hiding ad space" }
        }

        else -> {
            // Unknown state or SHOWN (already displayed)
            log.w { "SmartBannerAd: Unknown ad state $adState for placement $placementType" }
        }
    }
}

/** Nothing to tear down by hand: UIKit frees a slot's GADBannerView once the handler is dropped. */
internal actual fun destroyBannerHandler(handler: Any) = Unit

/**
 * Reloads with this app's ad unit and [loadSize], by default the handler's own size. A bare
 * load() falls back to the library defaults: Google's test ad unit at FULL_BANNER size.
 *
 * The new GADBannerView's delegate is wrapped so a failure reports the AdMob error code (the
 * library drops it). That wrapper is the single sender of ad_failed: the library's onFailure
 * here does nothing.
 *
 * Every iOS banner load goes through here, because load() is fatal when the library finds no view
 * controller (see [currentAdRootStatus]). In that case nothing is loaded, the handler keeps its
 * state, the first skip in a row is reported as ad_failed, and the caller retries later.
 *
 * @return true when a load started, false when it was skipped.
 */
@OptIn(DependsOnGoogleMobileAds::class)
internal fun BannerAdHandler.reloadBanner(placement: String, loadSize: AdSize = adSize): Boolean {
    val size = AdTelemetry.sizeLabel(loadSize.width, loadSize.height)
    val root = currentAdRootStatus()
    if (root != AdRootStatus.READY) {
        if (BannerRetryPolicy.shared.recordSkip(this)) {
            AdTelemetry.failed("banner", root.reason, null, size, placement)
        }
        return false
    }
    BannerRetryPolicy.shared.recordLoadStarted(this)
    load(
        adUnitId = GlobalAdManager.getPlatformAdUnitId(AdType.BANNER),
        adSize = loadSize,
        onLoad = { AdTelemetry.loaded("banner", size, placement) },
        onFailure = { /* reported with its code by CodeReportingBannerDelegate */ },
        onDismissed = {},
        onShown = {},
        onImpression = { AdTelemetry.impression("banner", size, placement) },
        onClick = { AdTelemetry.clicked("banner", size, placement) }
    )
    installCodeReporting(size, placement)
    return true
}

/** Shimmer placeholder shown while ads are loading or waiting for a retry. */
@Composable
private fun AdShimmerPlaceholder(height: Dp, showCard: Boolean, modifier: Modifier = Modifier) {
    val placeholderContent = @Composable {
        Box(
            modifier = Modifier
                .shimmer()
                .fillMaxWidth()
                .height(height)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
        )
    }

    if (showCard) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
            Box(modifier = Modifier.padding(8.dp)) { placeholderContent() }
        }
    } else {
        Box(modifier = modifier.padding(horizontal = 8.dp, vertical = 4.dp)) { placeholderContent() }
    }
}

@OptIn(DependsOnGoogleMobileAds::class)
@Composable
private fun SmartBannerAdContent(
    modifier: Modifier = Modifier,
    showRemoveAdsButton: Boolean,
    onSizeChanged: ((Dp, Int) -> Unit)?,
    bannerAd: BannerAdHandler,
) {
    val log = SpaceLogger.getLogger("SmartBannerAdContent")
    // The size the AdView was loaded at - the only size it may be shown at
    val adSize = bannerAd.adSize
    val density = LocalDensity.current
    log.v { "SmartBannerAdContent: adSize dimensions = ${adSize.width}x${adSize.height}" }

    // RectangleShape: Surface clips to its shape, and rounded corners would trim the
    // corners of an ad that is as wide as the slot
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (showRemoveAdsButton) 0.dp else 4.dp, // Only elevate if no card wrapper
        shape = RectangleShape
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { size ->
                    onSizeChanged?.invoke(with(density) { size.width.toDp() }, size.height)
                },
            contentAlignment = Alignment.Center
        ) {
            // Host the AdView at exactly its loaded size: never clipped, squeezed or stretched.
            // SmartBannerAd only gets here when the slot is wide enough (BannerFrame.chromeFor).
            Box(modifier = Modifier.size(adSize.width.dp, adSize.height.dp)) {
                BannerAd(ad = bannerAd)
            }
        }
    }
}

/**
 * Get the appropriate ad size based on placement type and device characteristics
 * Returns the actual AdSize constant to use (no comparisons needed)
 */
@OptIn(DependsOnGoogleMobileAds::class)
@Composable
fun getAdSizeForPlacement(placementType: AdPlacementType): AdSize {
    val log = SpaceLogger.getLogger("getAdSizeForPlacement")
    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
    val widthSizeClass = windowSizeClass.windowWidthSizeClass

    log.v { "SmartBannerAd: Placement=$placementType, WidthClass=$widthSizeClass" }

    return when (placementType) {
        AdPlacementType.NAVIGATION -> {
            when (widthSizeClass) {
                WindowWidthSizeClass.COMPACT -> AdSize.BANNER // 320x50 for phones
                // iOS preloads no 468x60 or 728x90 banner (they alias the 320x100 one) and the
                // navigation slot serves the 320x50 handler: ask for a size that is served
                WindowWidthSizeClass.MEDIUM -> AdSize.LARGE_BANNER
                WindowWidthSizeClass.EXPANDED -> AdSize.LARGE_BANNER
                else -> AdSize.BANNER
            }
        }

        AdPlacementType.CONTENT -> {
            when (widthSizeClass) {
                WindowWidthSizeClass.COMPACT -> AdSize.BANNER // 320x50 for phones
                WindowWidthSizeClass.MEDIUM -> AdSize.MEDIUM_RECTANGLE // 300x250 for tablets
                WindowWidthSizeClass.EXPANDED -> AdSize.MEDIUM_RECTANGLE // 300x250 for large tablets
                else -> AdSize.BANNER
            }
        }

        AdPlacementType.FEED -> {
            when (widthSizeClass) {
                WindowWidthSizeClass.COMPACT -> AdSize.LARGE_BANNER // 320x100 for phones
                WindowWidthSizeClass.MEDIUM -> AdSize.MEDIUM_RECTANGLE // 300x250 for tablets
                WindowWidthSizeClass.EXPANDED -> AdSize.MEDIUM_RECTANGLE // 300x250 for large tablets
                else -> AdSize.LARGE_BANNER
            }
        }

        AdPlacementType.INTERSTITIAL -> {
            when (widthSizeClass) {
                WindowWidthSizeClass.COMPACT -> AdSize.MEDIUM_RECTANGLE // 300x250 for phones
                WindowWidthSizeClass.MEDIUM -> AdSize.MEDIUM_RECTANGLE // 300x250 for tablets
                // iOS preloads no 728x90 banner: stay on 300x250
                WindowWidthSizeClass.EXPANDED -> AdSize.MEDIUM_RECTANGLE
                else -> AdSize.MEDIUM_RECTANGLE
            }
        }
    }
}

/**
 * Helper function to choose appropriate ad size based on device characteristics (legacy)
 * @deprecated Use getAdSizeForPlacement with AdPlacementType instead
 */
@OptIn(DependsOnGoogleMobileAds::class)
@Composable
@Deprecated("Use getAdSizeForPlacement with AdPlacementType.FEED instead")
fun getRecommendedAdSize(): AdSize = getAdSizeForPlacement(AdPlacementType.FEED)

/**
 * Content-aware ad size selection for content areas (legacy)
 * @deprecated Use getAdSizeForPlacement with AdPlacementType.CONTENT instead
 */
@OptIn(DependsOnGoogleMobileAds::class)
@Composable
@Deprecated("Use getAdSizeForPlacement with AdPlacementType.CONTENT instead")
fun getContentAdSize(): AdSize = getAdSizeForPlacement(AdPlacementType.CONTENT)

/**
 * Navigation-specific ad size selection (legacy)
 * @deprecated Use getAdSizeForPlacement with AdPlacementType.NAVIGATION instead
 */
@OptIn(DependsOnGoogleMobileAds::class)
@Composable
@Deprecated("Use getAdSizeForPlacement with AdPlacementType.NAVIGATION instead")
fun getNavigationAdSize(): AdSize = getAdSizeForPlacement(AdPlacementType.NAVIGATION)