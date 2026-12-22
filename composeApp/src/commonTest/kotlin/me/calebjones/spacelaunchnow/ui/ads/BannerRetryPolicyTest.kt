package me.calebjones.spacelaunchnow.ui.ads

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class BannerRetryPolicyTest {

    private var clock = 0L
    private val policy = BannerRetryPolicy(now = { clock })

    /** Waits out the full delay, then records the attempt, like the composable does. */
    private fun attempt(handler: Any): Long {
        val delay = policy.nextDelayMs(handler)
        clock += delay
        policy.recordAttempt(handler)
        return delay
    }

    @Test
    fun backoffGrowsThenCaps() {
        val handler = Any()
        val delays = List(8) { attempt(handler) }
        assertEquals(
            listOf(1_000L, 3_000L, 10_000L, 30_000L, 60_000L, 120_000L, 120_000L, 120_000L),
            delays
        )
    }

    @Test
    fun neverGivesUp() {
        val handler = Any()
        repeat(500) { attempt(handler) }
        assertEquals(120_000L, policy.nextDelayMs(handler))
    }

    @Test
    fun resetRestartsBackoff() {
        val handler = Any()
        repeat(4) { attempt(handler) }
        policy.reset(handler)
        clock += 1_000_000
        assertEquals(1_000L, policy.nextDelayMs(handler))
    }

    @Test
    fun handlersAreIndependent() {
        val a = Any()
        val b = Any()
        repeat(3) { attempt(a) }
        assertEquals(1_000L, policy.nextDelayMs(b))
    }

    @Test
    fun elapsedTimeShortensDelayButKeepsOneSecondFloor() {
        val handler = Any()
        attempt(handler)
        attempt(handler) // next backoff step is 10s
        clock += 9_500
        assertEquals(1_000L, policy.nextDelayMs(handler))
        clock += 100_000
        assertEquals(1_000L, policy.nextDelayMs(handler))
    }

    @Test
    fun shownSurvivesReset() {
        val handler = Any()
        assertFalse(policy.hasShown(handler))
        policy.markShown(handler)
        policy.reset(handler)
        assertTrue(policy.hasShown(handler))
        assertFalse(policy.hasShown(Any()))
    }

    @Test
    fun skipIsReportedOncePerStreak() {
        val handler = Any()
        assertTrue(policy.recordSkip(handler))
        assertFalse(policy.recordSkip(handler))
        policy.recordAttempt(handler)
        assertFalse(policy.recordSkip(handler))
        policy.recordLoadStarted(handler)
        assertTrue(policy.recordSkip(handler))
        assertTrue(policy.recordSkip(Any()))
    }

    @Test
    fun hasAttemptedFollowsAttemptsAndReset() {
        val handler = Any()
        assertFalse(policy.hasAttempted(handler))
        policy.recordAttempt(handler)
        assertTrue(policy.hasAttempted(handler))
        policy.reset(handler)
        assertFalse(policy.hasAttempted(handler))
    }

    @Test
    fun loadUntilStartedDoesNotWaitWhenTheFirstLoadStarts() = runTest {
        var loads = 0
        policy.loadUntilStarted(Any(), stillNeeded = { true }) { loads++; true }
        assertEquals(1, loads)
        assertEquals(0, currentTime)
    }

    @Test
    fun loadUntilStartedRetriesSkippedLoadsOnTheBackoff() = runTest {
        val policy = BannerRetryPolicy(now = { currentTime })
        val loadTimes = mutableListOf<Long>()
        policy.loadUntilStarted(Any(), stillNeeded = { true }) {
            loadTimes += currentTime
            loadTimes.size == 4
        }
        assertEquals(listOf(0L, 1_000L, 4_000L, 14_000L), loadTimes)
    }

    @Test
    fun loadUntilStartedStopsWhenAnotherCallerLoadedTheHandler() = runTest {
        val policy = BannerRetryPolicy(now = { currentTime })
        var loads = 0
        policy.loadUntilStarted(Any(), stillNeeded = { currentTime < 1_000 }) { loads++; false }
        assertEquals(1, loads)
    }
}
