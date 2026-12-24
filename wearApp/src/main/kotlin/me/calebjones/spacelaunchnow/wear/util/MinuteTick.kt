package me.calebjones.spacelaunchnow.wear.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlin.time.Clock
import kotlin.time.Instant

private const val MINUTE_MILLIS = 60_000L

/** Milliseconds from [nowMillis] to the next whole-minute boundary. Always in 1..60_000. */
internal fun millisUntilNextMinute(nowMillis: Long): Long =
    MINUTE_MILLIS - Math.floorMod(nowMillis, MINUTE_MILLIS)

/**
 * One shared clock for a screen: emits the current time on each minute boundary while the
 * lifecycle is at least STARTED, and refreshes on resume. Read the returned State where the
 * time is used so only that scope recomposes.
 */
@Composable
internal fun rememberMinuteTick(): State<Instant> {
    val now = remember { mutableStateOf(Clock.System.now()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            now.value = Clock.System.now()
            while (true) {
                delay(millisUntilNextMinute(Clock.System.now().toEpochMilliseconds()))
                now.value = Clock.System.now()
            }
        }
    }
    return now
}
