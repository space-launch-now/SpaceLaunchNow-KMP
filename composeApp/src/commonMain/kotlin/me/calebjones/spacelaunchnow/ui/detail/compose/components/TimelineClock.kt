package me.calebjones.spacelaunchnow.ui.detail.compose.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.delay

private const val TIMELINE_TICK_MILLIS = 60_000L

/**
 * A time source that ticks once a minute. Read it with `by` inside the card that needs it, so only
 * that card recomposes on a tick and not the screen around it.
 */
@Composable
fun rememberMinuteNow(): State<Instant> = produceState(initialValue = Clock.System.now()) {
    while (true) {
        delay(TIMELINE_TICK_MILLIS)
        value = Clock.System.now()
    }
}
