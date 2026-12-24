package me.calebjones.spacelaunchnow.ui.settings

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SeedColorResyncTest {

    @Test
    fun hsvRoundTripKeepsColour() {
        val color = Color(0xFF3F51B5)
        val hsv = color.toHsv()
        assertFalse(shouldResyncSeedColor(color, hsv.h, hsv.s, hsv.v, isDragging = false))
    }

    @Test
    fun externalChangeResyncs() {
        val shown = Color(0xFF3F51B5).toHsv()
        val palette = Color(0xFFE91E63)
        assertTrue(shouldResyncSeedColor(palette, shown.h, shown.s, shown.v, isDragging = false))
    }

    @Test
    fun oneStepQuantisationIsIgnored() {
        val shown = Color(0xFF3F51B5).toHsv()
        val nearby = Color(0xFF3F51B6)
        assertFalse(shouldResyncSeedColor(nearby, shown.h, shown.s, shown.v, isDragging = false))
    }

    @Test
    fun twoStepsResync() {
        val shown = Color(0xFF3F51B5).toHsv()
        val farther = Color(0xFF3F51B8)
        assertTrue(shouldResyncSeedColor(farther, shown.h, shown.s, shown.v, isDragging = false))
    }

    @Test
    fun neverResyncsWhileDragging() {
        val shown = Color(0xFF3F51B5).toHsv()
        val palette = Color(0xFFE91E63)
        assertFalse(shouldResyncSeedColor(palette, shown.h, shown.s, shown.v, isDragging = true))
    }

    @Test
    fun committedGreyKeepsHue() {
        // User picked saturation 0 at hue 200: the committed colour is grey. The
        // grey matches what is shown, so hue must not reset to 0.
        val committed = Color.hsv(200f, 0f, 0.5f)
        assertFalse(shouldResyncSeedColor(committed, 200f, 0f, 0.5f, isDragging = false))
        assertEquals(0f, committed.toHsv().h)
    }

    @Test
    fun committedBlackKeepsHue() {
        val committed = Color.hsv(120f, 0.8f, 0f)
        assertFalse(shouldResyncSeedColor(committed, 120f, 0.8f, 0f, isDragging = false))
    }
}
