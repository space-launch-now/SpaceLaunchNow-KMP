package me.calebjones.spacelaunchnow.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class MissionTimelineTest {

    private val liftoff = Instant.parse("2026-04-01T22:35:00Z")

    private fun row(key: String, hoursAfter: Long?, status: MissionRowStatus? = null) = MissionTimelineRow(
        key = key, kind = MissionRowKind.Event, label = key, phase = MissionRowPhase.InSpace,
        at = hoursAfter?.let { Instant.fromEpochSeconds(liftoff.epochSeconds + it * 3600) },
        offset = hoursAfter?.let { "PT${it}H" }, approximate = false, place = null, port = null,
        count = 1, status = status, note = null
    )

    private fun now(hoursAfter: Long) = Instant.fromEpochSeconds(liftoff.epochSeconds + hoursAfter * 3600)

    @Test
    fun rowsBeforeNowArePassedAndTheFirstAheadIsNext() {
        val rows = listOf(row("a", 0), row("b", 5), row("c", 9), row("d", 20))

        assertEquals(
            listOf(MissionRowProgress.Passed, MissionRowProgress.Passed, MissionRowProgress.Next, MissionRowProgress.Upcoming),
            rows.progressAt(now(6))
        )
    }

    @Test
    fun beforeLiftoffEveryRowIsAheadAndOnlyTheFirstIsNext() {
        val rows = listOf(row("a", 0), row("b", 5))

        assertEquals(listOf(MissionRowProgress.Next, MissionRowProgress.Upcoming), rows.progressAt(now(-3)))
    }

    @Test
    fun aSetStatusWinsOverTheTime() {
        val rows = listOf(
            row("a", 0, MissionRowStatus.Done),
            row("b", 5, MissionRowStatus.Failed),
            row("c", 9, MissionRowStatus.Partial),
            row("d", 20, MissionRowStatus.Skipped)
        )

        assertEquals(
            listOf(MissionRowProgress.Done, MissionRowProgress.Failed, MissionRowProgress.Partial, MissionRowProgress.Skipped),
            rows.progressAt(now(-100))
        )
    }

    @Test
    fun aStatusRowDoesNotTakeTheNextMarker() {
        val rows = listOf(row("a", 5, MissionRowStatus.Failed), row("b", 9))

        assertEquals(listOf(MissionRowProgress.Failed, MissionRowProgress.Next), rows.progressAt(now(0)))
    }

    @Test
    fun aRowWithNoTimeAndNoStatusIsUnscheduled() {
        assertEquals(listOf(MissionRowProgress.Unscheduled), listOf(row("landing", null)).progressAt(now(0)))
    }

    @Test
    fun noRowsGivesNoProgress() {
        assertEquals(emptyList(), emptyList<MissionTimelineRow>().progressAt(now(0)))
    }
}
