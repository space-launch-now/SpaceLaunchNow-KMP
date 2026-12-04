package me.calebjones.spacelaunchnow.ui.ads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import me.calebjones.spacelaunchnow.util.logging.SpaceLogger

private val log by lazy { SpaceLogger.getLogger("RewardedAdHandler") }

/**
 * Desktop implementation of RewardedAdHandler.
 * Desktop has no rewarded ads. Report `not_mobile` at once so the caller's card stops
 * instead of waiting for its 30 s timeout (same reason string as the Android handler).
 */
@Composable
actual fun RewardedAdHandler(
    shouldShow: Boolean,
    onRewardEarned: ((rewardAmount: Int, rewardType: String) -> Unit)?,
    onAdShown: (() -> Unit)?,
    onAdFailed: ((String) -> Unit)?,
    onAdDismissed: (() -> Unit)?
) {
    if (!shouldShow) return
    LaunchedEffect(Unit) {
        log.d { "RewardedAdHandler (Desktop): rewarded ads not supported, reporting not_mobile" }
        onAdFailed?.invoke("not_mobile")
    }
}
