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
import com.google.android.gms.ads.AdView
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
import me.calebjones.spacelaunchnow.ui.subscription.rememberHasFeature
import me.calebjones.spacelaunchnow.util.logging.SpaceLogger
import kotlin.time.Clock
import org.jetbrains.compose.resources.stringResource
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.ads_remove_ads_button

private val log by lazy { SpaceLogger.getLogger("SmartBannerAd") }

/**
 * Android implementation of SmartBannerAd using BasicAds library.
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

    // Early return if user has ad-free or not on mobile platform
    if (hasAdFree || !getPlatform().type.isMobile || contextFactory == null) {
        return
    }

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

    // Early return if no preloaded ads available
    if (preloadedBannerAd == null && preloadedLargeBannerAd == null && preloadedMediumRectangleAd == null && 
        preloadedNavigationBannerAd == null && preloadedNavigationLargeBannerAd == null && preloadedNavigationLeaderboardAd == null &&
        preloadedLeaderboardAd == null && preloadedFullBannerAd == null && preloadedFluidAd == null) {
        return
    }

    // An inline slot owns its handler (created on first compose, kept by the screen) and is
    // always 300x250; the preloaded pool below is only for the other placements.
    val slotHandler = slot?.handler { BannerAdHandler(contextFactory.getActivity()) }

    // Get the actual ad size based on placement type (only once)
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

    // If the selected ad is not available, try to find a SIZE-COMPATIBLE fallback.
    //
    // Size-aware fallback rules: never substitute an ad that is shorter than the
    // reserved slot — doing so makes a small 320x50 banner render inside a
    // 300x250 medium-rectangle box (creative gets stretched/centered with empty
    // space around it, which looks broken and tanks CTR). We only fall back to
    // ads that match or exceed the reserved height, otherwise we let the
    // shimmer placeholder ride until the correctly-sized preload fills.
    val availableAd = slotHandler ?: bannerAd ?: run {
        log.w { "Primary ad ($actualAdSize) not available, trying size-compatible fallbacks" }
        when {
            placementType == AdPlacementType.NAVIGATION -> {
                // Navigation slots are short (<=90dp); any nav ad or short content banner is OK.
                preloadedNavigationBannerAd ?: preloadedNavigationLargeBannerAd
                    ?: preloadedNavigationLeaderboardAd
                    ?: preloadedBannerAd ?: preloadedLargeBannerAd
            }
            // 300x250 MEDIUM_RECTANGLE — only fall back to other tall formats.
            actualAdSize.height >= 250 -> {
                preloadedMediumRectangleAd
            }
            // 728x90 LEADERBOARD — accept large banner / full banner as visual fallback.
            actualAdSize.height >= 90 -> {
                preloadedLeaderboardAd ?: preloadedLargeBannerAd ?: preloadedFullBannerAd
            }
            // 320x100 LARGE_BANNER — accept full banner; do NOT downgrade to 320x50.
            actualAdSize.height >= 100 -> {
                preloadedLargeBannerAd ?: preloadedFullBannerAd
            }
            // 320x50 BANNER and FLUID — small slots, banner-only.
            else -> {
                preloadedBannerAd ?: preloadedFluidAd
            }
        }
    }

    // Safety check: ensure we have a banner ad to show
    if (availableAd == null) {
        log.d { "No preloaded ad available for size $actualAdSize - skipping ad display" }
        return
    }

    // Shimmer height: the handler's own size once it has loaded (a fallback handler can differ
    // from the requested size); a fresh slot handler still holds the library default, so it
    // uses the requested size
    val reservedSize = if (availableAd.state == AdState.NONE) actualAdSize else availableAd.adSize
    val bannerHeight = if (reservedSize.height > 0) reservedSize.height.dp else 50.dp

    // Inline slot handlers are not preloaded, so they reload here when their loaded display
    // config differs from the current one (preloaded handlers reload in WithPreloadedAds). The
    // record covers a display change while this host was out of composition (scrolled away).
    val displayKey = rememberDisplayConfigKey()
    // Every reload goes through here so a slot handler's loaded config is always recorded.
    val reload: (BannerAdHandler, AdSize?) -> Unit = { handler, size ->
        if (handler === slotHandler) LoadedDisplayKeys.shared.markLoaded(handler, displayKey)
        if (size != null) handler.reloadBannerView(placementType.name, size)
        else handler.reloadBannerView(placementType.name)
    }
    LaunchedEffect(slotHandler, displayKey) {
        if (slotHandler != null && isBannerLoaded(slotHandler.state) &&
            LoadedDisplayKeys.shared.isStale(slotHandler, displayKey)
        ) {
            reload(slotHandler, actualAdSize)
        }
    }

    // A new screen visit (e.g. a different launch) loads a fresh creative instead of
    // re-showing the one this shared banner already displayed. Hold the shimmer until
    // the check runs so the old creative never flashes.
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshChecked by remember(availableAd, refreshKey, lifecycleOwner) {
        mutableStateOf(refreshKey == null)
    }
    LaunchedEffect(availableAd, refreshKey, lifecycleOwner) {
        if (refreshKey != null &&
            BannerRefreshTracker.shouldReload(
                availableAd,
                refreshKey to lifecycleOwner,
                Clock.System.now().toEpochMilliseconds()
            )
        ) {
            log.d { "New screen for placement $placementType - loading a fresh banner" }
            reload(availableAd, null)
        }
        refreshChecked = true
    }
    if (!refreshChecked) {
        AdShimmerPlaceholder(height = bannerHeight, showCard = showCard, modifier = modifier)
        return
    }

    // RETRY LOGIC: backoff state lives per handler in BannerRetryPolicy, so the persistent nav
    // banner keeps retrying (1s, 3s, 10s, 30s, 60s, then every 120s) instead of dying after a
    // cold-start no-fill. A successful load resets the backoff.
    val retryPolicy = BannerRetryPolicy.shared
    var retryRound by remember(availableAd) { mutableIntStateOf(0) }
    val adState = availableAd.state
    LaunchedEffect(adState, retryRound) {
        when (adState) {
            AdState.READY, AdState.SHOWING, AdState.SHOWN -> {
                retryPolicy.reset(availableAd)
                retryPolicy.markShown(availableAd)
            }

            // Preloaded handlers load themselves; a slot handler starts empty (at the library's
            // FULL_BANNER default size), so load it now at the slot's size
            AdState.NONE -> if (slotHandler != null) {
                reload(availableAd, actualAdSize)
            }

            AdState.FAILING -> {
                val delayMs = retryPolicy.nextDelayMs(availableAd)
                log.d { "Ad failed, retrying in ${delayMs}ms for placement $placementType" }
                delay(delayMs)
                retryPolicy.recordAttempt(availableAd)
                reload(availableAd, null)
                retryRound++
            }

            else -> Unit
        }
    }

    // Debug logging for ad state
    log.d { "Ad state is $adState for placement $placementType" }

    // The library reports FAILING for any failed load, including an auto-refresh no-fill while
    // an earlier creative is still on screen. Keep rendering that creative during the retry.
    val keepShownCreative = adState == AdState.FAILING && retryPolicy.hasShown(availableAd)

    // IMPORTANT: Always render BannerAd Composable to trigger load
    // Show shimmer during loading/retry, ad when ready, nothing after final failure
    when {
        adState == AdState.LOADING || adState == AdState.NONE ||
            (adState == AdState.FAILING && !keepShownCreative) -> {
            // Shimmer while loading or waiting for a retry: the slot is never left empty
            AdShimmerPlaceholder(
                height = bannerHeight,
                showCard = showCard,
                modifier = modifier
            )
        }

        adState == AdState.READY || adState == AdState.SHOWING || adState == AdState.SHOWN ||
            keepShownCreative -> {
            // Show the banner ad with optional remove ads button
            // SHOWN must keep hosting the AndroidView: tearing it down mid-tap triggers a
            // focus-driven remeasure while the LazyColumn is already laying out (issue #179)
            // Note: We render even in LOADING state because iOS needs the Composable rendered to trigger load
            //
            // AdMob "Resizing Ad Frames": the AdView shows at the size it was LOADED at (the
            // handler's adSize, which can differ from the slot's requested size). A slot too
            // narrow for the card drops chrome (BannerFrame.chromeFor); a slot narrower than the
            // ad shows no ad. The caller's modifier goes on this outer box, once.
            val loadedSize = availableAd.adSize
            // Something covers the screen (sheet, dialog, menu, keyboard): show blank space of
            // the reserved height instead of the AdView. The nav banner is also gated by its
            // scaffold; the check is safe when both apply.
            if (AdCoverMath.hidesInlineBanner(
                    covered = isAdCovered(),
                    isNavigationPlacement = placementType == AdPlacementType.NAVIGATION,
                    usesSlotHandler = slotHandler != null,
                    isLoading = false // LOADING shows the shimmer above and never reaches here
                )
            ) {
                Spacer(modifier = modifier.fillMaxWidth().height(bannerHeight + 8.dp))
            } else BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
                val chrome = BannerFrame.chromeFor(
                    adWidthDp = loadedSize.width,
                    adHeightDp = loadedSize.height,
                    slotWidthDp = maxWidth.value,
                    // Infinity in an unbounded slot, which chromeFor reads as no height limit
                    slotHeightDp = maxHeight.value,
                    preferCard = showCard
                )
                if (chrome == BannerFrame.Chrome.NONE) {
                    log.d {
                        "Skipping ${loadedSize.width}x${loadedSize.height} banner for $placementType: " +
                            "slot is only $maxWidth x $maxHeight"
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
                                    bannerAd = availableAd,
                                    adView = availableAd.bannerView,
                                    placement = placementType.name
                                )
                            }

                            BannerFrame.Chrome.PADDED -> SmartBannerAdContent(
                                modifier = Modifier.padding(
                                    horizontal = BannerFrame.PADDED_PAD_DP.dp,
                                    vertical = 4.dp
                                ),
                                showRemoveAdsButton = showRemoveAdsButton,
                                onSizeChanged = onSizeChanged,
                                bannerAd = availableAd,
                                adView = availableAd.bannerView,
                                placement = placementType.name
                            )

                            else -> SmartBannerAdContent(
                                modifier = Modifier.padding(vertical = 4.dp),
                                showRemoveAdsButton = showRemoveAdsButton,
                                onSizeChanged = onSizeChanged,
                                bannerAd = availableAd,
                                adView = availableAd.bannerView,
                                placement = placementType.name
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
            if (availableAd.state == AdState.LOADING) {
                log.d { "Ad is loading for placement $placementType - BannerAd Composable rendered to trigger load" }
            }
        }

        adState == AdState.DISMISSED -> {
            // Ad was dismissed - don't show anything
            log.w { "Ad dismissed for placement $placementType - hiding ad space" }
        }

        else -> {
            // Unknown state - show shimmer as fallback
            log.w { "Unknown ad state $adState for placement $placementType" }
            AdShimmerPlaceholder(
                height = bannerHeight,
                showCard = showCard,
                modifier = modifier
            )
        }
    }
}

/** Destroys the AdView of an inline slot handler. */
@OptIn(DependsOnGoogleMobileAds::class)
internal actual fun destroyBannerHandler(handler: Any) {
    (handler as? BannerAdHandler)?.bannerView?.destroy()
}

/**
 * Shimmer placeholder shown while ads are loading or during retry attempts.
 * Prevents layout shift and provides visual feedback.
 */
@Composable
private fun AdShimmerPlaceholder(
    height: Dp,
    showCard: Boolean,
    modifier: Modifier = Modifier
) {
    val placeholderContent = @Composable {
        Box(
            modifier = Modifier
                .shimmer()
                .fillMaxWidth()
                .height(height)
                .background(
                    MaterialTheme.colorScheme.surfaceVariant,
                    RoundedCornerShape(8.dp)
                )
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
            Box(modifier = Modifier.padding(8.dp)) {
                placeholderContent()
            }
        }
    } else {
        Box(modifier = modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            placeholderContent()
        }
    }
}

@OptIn(DependsOnGoogleMobileAds::class)
@Composable
private fun SmartBannerAdContent(
    modifier: Modifier = Modifier,
    showRemoveAdsButton: Boolean,
    onSizeChanged: ((Dp, Int) -> Unit)?,
    bannerAd: BannerAdHandler,
    // Read by the caller: bannerView is not Compose state, so a new AdView must arrive as a
    // changed parameter or this content would skip recomposition
    adView: AdView?,
    placement: String,
) {
    // The size the AdView was loaded at - the only size it may be shown at
    val adSize = bannerAd.adSize
    val density = LocalDensity.current
    log.v { "adSize dimensions = ${adSize.width}x${adSize.height}" }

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
            // The handler's AdView is not Compose state; the state change that got us here
            // (LOADING to READY) recomposes this, so a reloaded AdView is read fresh.
            adView?.let { BannerAdViewHost(view = it, placement = placement) }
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
    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
    val widthSizeClass = windowSizeClass.windowWidthSizeClass

    return when (placementType) {
        AdPlacementType.NAVIGATION -> {
            when (widthSizeClass) {
                WindowWidthSizeClass.COMPACT -> AdSize.BANNER // 320x50 for phones
                WindowWidthSizeClass.MEDIUM -> AdSize.LARGE_BANNER // 320x100 for medium tablets (higher visibility)
                // Android preloads no 728x90 banner (WithPreloadedAds): ask for the 320x100 it serves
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
                // Android preloads no 728x90 banner (WithPreloadedAds): stay on 300x250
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