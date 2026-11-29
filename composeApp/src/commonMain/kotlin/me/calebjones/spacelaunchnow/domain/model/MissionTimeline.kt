package me.calebjones.spacelaunchnow.domain.model

import kotlin.time.Instant

/** What a mission timeline row stands for (Tasks#953, section 8.1). An unknown value reads as [Event]. */
enum class MissionRowKind { Liftoff, Event, Docking, Undocking, Landing }

/** The part of the flight a row belongs to. Terminus never sends the countdown. */
enum class MissionRowPhase { Ascent, InSpace, Return }

/** Whether a row's event happened as planned. A row with no status is `null`, not a value here. */
enum class MissionRowStatus { Done, Failed, Partial, Skipped }

/**
 * One row of the distilled mission timeline from `GET /launches/{id}/timeline/`. Terminus picks
 * and orders the rows (at most 8, landing last); the app only shows them.
 *
 * @property at when the row happens or happened; null only on a landing that is not scheduled yet.
 * @property offset time from liftoff as an ISO 8601 duration ("PT3H24M"), null when [at] is null.
 * @property approximate true when the time comes from a coarse NET; show the offset, not a clock time.
 * @property count 1, or the number of events merged into this row.
 */
data class MissionTimelineRow(
    val key: String,
    val kind: MissionRowKind,
    val label: String,
    val phase: MissionRowPhase,
    val at: Instant?,
    val offset: String?,
    val approximate: Boolean,
    val place: String?,
    val port: String?,
    val count: Int,
    val status: MissionRowStatus?,
    val note: String?
)

/** Where a row stands now, which decides how the card draws it. */
enum class MissionRowProgress { Done, Failed, Partial, Skipped, Passed, Next, Upcoming, Unscheduled }

/**
 * The progress of each row at [now], in row order. A set status wins. A row with no status is
 * judged from its time: the first row still ahead is [MissionRowProgress.Next], later ones are
 * [MissionRowProgress.Upcoming], and a row with no time is [MissionRowProgress.Unscheduled].
 * Terminus stores no "passed" state, so the stored rows never go stale by the minute.
 */
fun List<MissionTimelineRow>.progressAt(now: Instant): List<MissionRowProgress> {
    var nextTaken = false
    return map { row ->
        when {
            row.status != null -> row.status.toProgress()
            row.at == null -> MissionRowProgress.Unscheduled
            row.at <= now -> MissionRowProgress.Passed
            !nextTaken -> MissionRowProgress.Next.also { nextTaken = true }
            else -> MissionRowProgress.Upcoming
        }
    }
}

private fun MissionRowStatus.toProgress(): MissionRowProgress = when (this) {
    MissionRowStatus.Done -> MissionRowProgress.Done
    MissionRowStatus.Failed -> MissionRowProgress.Failed
    MissionRowStatus.Partial -> MissionRowProgress.Partial
    MissionRowStatus.Skipped -> MissionRowProgress.Skipped
}
