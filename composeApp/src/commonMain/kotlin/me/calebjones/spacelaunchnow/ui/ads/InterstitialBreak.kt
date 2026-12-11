package me.calebjones.spacelaunchnow.ui.ads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import me.calebjones.spacelaunchnow.LocalContextFactory
import me.calebjones.spacelaunchnow.data.model.PremiumFeature
import me.calebjones.spacelaunchnow.data.repository.SubscriptionRepository
import me.calebjones.spacelaunchnow.getPlatform
import me.calebjones.spacelaunchnow.ui.subscription.rememberHasFeature
import org.koin.compose.koinInject

/** Where an interstitial is in its life, from the pacing gate to the break in use. */
enum class InterstitialPhase {
    /** No interstitial is wanted. */
    Idle,

    /** The gate opened on a detail screen. The ad loads, but never shows over a detail screen. */
    Armed,

    /** The user left the last detail screen. A loaded ad may show now. */
    Break,
}

/**
 * Keeps an interstitial away from screens the user is using.
 *
 * Detail screens report when they enter and leave. The ad shows only at the break after the
 * last detail screen closes (back press or the up arrow), never while one is on screen.
 * Main-thread only: called from composition effects.
 */
class InterstitialBreakController {
    private val _phase = MutableStateFlow(InterstitialPhase.Idle)
    val phase: StateFlow<InterstitialPhase> = _phase.asStateFlow()

    private var detailDepth = 0

    /** A detail screen opened. A pending break goes back to waiting, so the ad never covers it. */
    fun detailEntered() {
        detailDepth++
        if (_phase.value == InterstitialPhase.Break) _phase.value = InterstitialPhase.Armed
    }

    /** Moves an armed interstitial to [InterstitialPhase.Break] once no detail screen is left. */
    fun detailLeft() {
        detailDepth = maxOf(0, detailDepth - 1)
        if (detailDepth == 0 && _phase.value == InterstitialPhase.Armed) {
            _phase.value = InterstitialPhase.Break
        }
    }

    /** The gate opened on a detail screen. Ignored while an earlier interstitial is pending. */
    fun arm() {
        if (_phase.value == InterstitialPhase.Idle) _phase.value = InterstitialPhase.Armed
    }

    /** The ad shown, dismissed, failed or dropped. */
    fun finish() {
        _phase.value = InterstitialPhase.Idle
    }
}

/** What the host knows about the loaded ad. */
enum class HostAdStatus { Loading, Ready, Showing, Ended }

enum class HostAction { Wait, Present, Finish }

/**
 * Decides what the host does for the current [phase] and ad status.
 * An ad that is not ready at the break is dropped, so it never lands on a screen in use.
 */
fun hostAction(phase: InterstitialPhase, ad: HostAdStatus, eligible: Boolean): HostAction = when {
    phase == InterstitialPhase.Idle -> HostAction.Wait
    ad == HostAdStatus.Ended -> HostAction.Finish
    ad == HostAdStatus.Showing -> HostAction.Wait
    phase == InterstitialPhase.Armed -> HostAction.Wait
    ad == HostAdStatus.Ready && eligible -> HostAction.Present
    else -> HostAction.Finish
}

/**
 * Counts a detail visit with the gate and reports the screen's enter and leave to the
 * [InterstitialBreakController]. Call it once per detail screen. It does nothing for users who
 * see no ads: while the subscription state loads, with ad-free, off mobile, or with no context.
 */
@Composable
internal fun TrackInterstitialVisit() {
    val hasAdFree by rememberHasFeature(PremiumFeature.AD_FREE)
    val subscriptionState by koinInject<SubscriptionRepository>().state.collectAsStateWithLifecycle()
    if (subscriptionState.isLoading ||
        hasAdFree ||
        !getPlatform().type.isMobile ||
        LocalContextFactory.current == null
    ) {
        return
    }

    val globalAdManager: GlobalAdManager = koinInject()
    val breaks: InterstitialBreakController = koinInject()
    // Counts the visit as a side effect, so only users who can see ads reach it.
    val gateOpen = remember { globalAdManager.shouldShowInterstitialOnDetailView() }
    DisposableEffect(breaks) {
        breaks.detailEntered()
        if (gateOpen) breaks.arm()
        onDispose { breaks.detailLeft() }
    }
}

/**
 * The host's decision for the current [phase] and ad [status]. Re-checks at display time that the
 * user still sees ads, and ends the interstitial when the action is [HostAction.Finish].
 */
@Composable
internal fun rememberHostAction(phase: InterstitialPhase, status: HostAdStatus): HostAction {
    val breaks: InterstitialBreakController = koinInject()
    val hasAdFree by rememberHasFeature(PremiumFeature.AD_FREE)
    val subscriptionState by koinInject<SubscriptionRepository>().state.collectAsStateWithLifecycle()
    val eligible = !hasAdFree && !subscriptionState.isLoading && !subscriptionState.isSubscribed
    val action = hostAction(phase, status, eligible)
    LaunchedEffect(action) {
        if (action == HostAction.Finish) breaks.finish()
    }
    return action
}

/**
 * Loads and shows the interstitial the gate asked for, once the user leaves the detail screens.
 * Place it once, above the navigation host. No-op on desktop.
 */
@Composable
expect fun InterstitialAdHost()
