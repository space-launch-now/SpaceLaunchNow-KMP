package me.calebjones.spacelaunchnow.wear.util

import kotlin.test.Test
import kotlin.test.assertEquals

class MinuteTickTest {
    @Test
    fun midMinuteWaitsForRemainder() {
        assertEquals(45_000L, millisUntilNextMinute(120_000L + 15_000L))
    }

    @Test
    fun exactBoundaryWaitsFullMinute() {
        assertEquals(60_000L, millisUntilNextMinute(180_000L))
    }

    @Test
    fun oneMillisecondBeforeBoundary() {
        assertEquals(1L, millisUntilNextMinute(59_999L))
    }
}
