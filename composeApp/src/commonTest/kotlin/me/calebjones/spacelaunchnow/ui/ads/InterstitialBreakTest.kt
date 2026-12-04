package me.calebjones.spacelaunchnow.ui.ads

import kotlin.test.Test
import kotlin.test.assertEquals

class InterstitialBreakTest {

    private val controller = InterstitialBreakController()
    private val phase get() = controller.phase.value

    @Test
    fun staysArmedWhileADetailScreenIsOnScreen() {
        controller.detailEntered()
        controller.arm()
        assertEquals(InterstitialPhase.Armed, phase)
        // A ready ad still must not show: the screen is in use.
        assertEquals(HostAction.Wait, hostAction(phase, HostAdStatus.Ready, eligible = true))
    }

    @Test
    fun breaksWhenTheDetailScreenCloses() {
        controller.detailEntered()
        controller.arm()
        controller.detailLeft()
        assertEquals(InterstitialPhase.Break, phase)
        assertEquals(HostAction.Present, hostAction(phase, HostAdStatus.Ready, eligible = true))
    }

    @Test
    fun noBreakWhileAnotherDetailScreenIsStillOpen() {
        controller.detailEntered() // detail A
        controller.arm()
        controller.detailEntered() // detail B opened from A
        controller.detailLeft() // back to A
        assertEquals(InterstitialPhase.Armed, phase)
        controller.detailLeft() // out of A
        assertEquals(InterstitialPhase.Break, phase)
    }

    @Test
    fun leavingWithoutAnArmedAdChangesNothing() {
        controller.detailEntered()
        controller.detailLeft()
        assertEquals(InterstitialPhase.Idle, phase)
    }

    @Test
    fun openingADetailScreenAtTheBreakMovesTheAdBackToWaiting() {
        controller.detailEntered()
        controller.arm()
        controller.detailLeft()
        controller.detailEntered()
        controller.arm() // ignored: an ad is pending
        assertEquals(InterstitialPhase.Armed, phase)
        assertEquals(HostAction.Wait, hostAction(phase, HostAdStatus.Ready, eligible = true))
        controller.detailLeft()
        assertEquals(InterstitialPhase.Break, phase)
    }

    @Test
    fun finishReturnsToIdleSoTheNextGateOpeningArms() {
        controller.detailEntered()
        controller.arm()
        controller.detailLeft()
        controller.finish()
        assertEquals(InterstitialPhase.Idle, phase)
        controller.detailEntered()
        controller.arm()
        assertEquals(InterstitialPhase.Armed, phase)
    }

    @Test
    fun unmatchedLeaveNeverGoesNegative() {
        controller.detailLeft()
        controller.detailEntered()
        controller.arm()
        assertEquals(InterstitialPhase.Armed, phase)
    }

    @Test
    fun adNotReadyAtTheBreakIsDropped() {
        assertEquals(HostAction.Finish, hostAction(InterstitialPhase.Break, HostAdStatus.Loading, eligible = true))
    }

    @Test
    fun ineligibleUserAtTheBreakGetsNoAd() {
        assertEquals(HostAction.Finish, hostAction(InterstitialPhase.Break, HostAdStatus.Ready, eligible = false))
    }

    @Test
    fun failedOrDismissedAdFinishesInAnyPhase() {
        assertEquals(HostAction.Finish, hostAction(InterstitialPhase.Armed, HostAdStatus.Ended, eligible = true))
        assertEquals(HostAction.Finish, hostAction(InterstitialPhase.Break, HostAdStatus.Ended, eligible = true))
    }

    @Test
    fun loadingWhileArmedWaits() {
        assertEquals(HostAction.Wait, hostAction(InterstitialPhase.Armed, HostAdStatus.Loading, eligible = true))
    }
}
