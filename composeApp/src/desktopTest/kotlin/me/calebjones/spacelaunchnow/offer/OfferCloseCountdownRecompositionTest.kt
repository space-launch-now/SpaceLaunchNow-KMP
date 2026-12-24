package me.calebjones.spacelaunchnow.offer

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The close countdown ticks 20 times a second; a canClose reader must recompose once, at the end (Tasks#2221). */
@OptIn(ExperimentalTestApi::class)
class OfferCloseCountdownRecompositionTest {

    @Test
    fun canCloseReaderRecomposesOnceWhenTheDelayEnds() = runComposeUiTest {
        val countdown = OfferCloseCountdown(5)
        var compositions = 0
        var sawCanClose = false
        setContent {
            CanCloseReader(countdown) {
                compositions++
                sawCanClose = it
            }
        }
        waitForIdle()
        val initial = compositions

        repeat(4) {
            countdown.advance(1_000)
            waitForIdle()
        }
        assertEquals(initial, compositions, "ticks before the end must not recompose a canClose reader")

        countdown.advance(1_000)
        waitForIdle()
        assertTrue(sawCanClose)
        assertEquals(initial + 1, compositions)
    }

    @Composable
    private fun CanCloseReader(countdown: OfferCloseCountdown, onValue: (Boolean) -> Unit) {
        onValue(countdown.canClose)
    }
}
