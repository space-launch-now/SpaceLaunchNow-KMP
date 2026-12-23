package me.calebjones.spacelaunchnow.ui.compose

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Tasks#1144: a final launch status hides the countdown digits. */
class CountdownVisibilityTest {

    private val secondPrecision = 0

    @Test
    fun finalStatusesHideCountdown() {
        // 3 = Success, 4 = Failure, 7 = Partial Failure
        listOf(3, 4, 7).forEach { statusId ->
            assertFalse(
                isCountdownShown(days = 0, precisionId = secondPrecision, statusId = statusId),
                "status $statusId should hide the countdown"
            )
        }
    }

    @Test
    fun openStatusesShowCountdown() {
        // 1 = Go, 2 = TBD, 5 = Hold, 6 = In Flight, 8 = TBC, null = unknown
        listOf(1, 2, 5, 6, 8, null).forEach { statusId ->
            assertTrue(
                isCountdownShown(days = 0, precisionId = secondPrecision, statusId = statusId),
                "status $statusId should show the countdown"
            )
        }
    }

    @Test
    fun farOutOrImpreciseHidesCountdown() {
        assertFalse(isCountdownShown(days = 30, precisionId = secondPrecision, statusId = 1))
        assertFalse(isCountdownShown(days = 0, precisionId = 5, statusId = 1))
        assertFalse(isCountdownShown(days = 0, precisionId = null, statusId = 1))
    }

    @Test
    fun normalTickIsOneSecond() {
        assertEquals(1.seconds, nextCountdownDelay(2.days, precisionId = 0, statusId = 1))
        assertEquals(1.seconds, nextCountdownDelay(29.days + 23.hours, precisionId = 4, statusId = null))
        // Past launches still show T+ digits, so they keep ticking.
        assertEquals(1.seconds, nextCountdownDelay((-5).minutes, precisionId = 0, statusId = 6))
    }

    @Test
    fun boundaryAtThirtyDays() {
        // Just under 30 days: digits are shown, so tick.
        assertEquals(1.seconds, nextCountdownDelay(30.days - 1.milliseconds, precisionId = 0, statusId = 1))
        // Exactly 30 days: hidden, so sleep (minimum 1 second) and re-check.
        assertEquals(1.seconds, nextCountdownDelay(30.days, precisionId = 0, statusId = 1))
        // 30 days and 2 hours out: sleep exactly until it crosses.
        assertEquals(2.hours, nextCountdownDelay(30.days + 2.hours, precisionId = 0, statusId = 1))
    }

    @Test
    fun longRangeSleepIsCapped() {
        assertEquals(6.hours, nextCountdownDelay(200.days, precisionId = 0, statusId = 1))
        assertEquals(6.hours, nextCountdownDelay(30.days + 7.hours, precisionId = 2, statusId = 8))
    }

    @Test
    fun impreciseOrFinalNeverTicks() {
        assertNull(nextCountdownDelay(2.days, precisionId = 5, statusId = 1))
        assertNull(nextCountdownDelay(2.days, precisionId = null, statusId = 1))
        assertNull(nextCountdownDelay(200.days, precisionId = 5, statusId = 1))
        listOf(3, 4, 7).forEach { statusId ->
            assertNull(nextCountdownDelay(2.days, precisionId = 0, statusId = statusId))
            assertNull(nextCountdownDelay(200.days, precisionId = 0, statusId = statusId))
        }
    }

    @Test
    fun longPastLaunchNeverTicks() {
        assertNull(nextCountdownDelay((-31).days, precisionId = 0, statusId = 1))
    }
}
