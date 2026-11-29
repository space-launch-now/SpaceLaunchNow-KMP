package me.calebjones.spacelaunchnow.domain.mapper.terminus

import me.calebjones.spacelaunchnow.api.terminus.models.MissionTimelineRow as TerminusMissionTimelineRow
import me.calebjones.spacelaunchnow.domain.model.MissionRowKind
import me.calebjones.spacelaunchnow.domain.model.MissionRowPhase
import me.calebjones.spacelaunchnow.domain.model.MissionRowStatus
import me.calebjones.spacelaunchnow.domain.model.MissionTimelineRow

/** One Terminus `mission_timeline` row to the domain row. A value the app does not know falls back, it never throws. */
fun TerminusMissionTimelineRow.toDomain(): MissionTimelineRow = MissionTimelineRow(
    key = key,
    kind = kind.toMissionRowKind(),
    label = label,
    phase = phase.toMissionRowPhase(),
    at = at,
    offset = offset,
    approximate = approximate,
    place = place?.takeIf { it.isNotBlank() },
    port = port?.takeIf { it.isNotBlank() },
    count = count,
    status = status.toMissionRowStatus(),
    note = note?.takeIf { it.isNotBlank() }
)

private fun String.toMissionRowKind(): MissionRowKind = when (this) {
    "liftoff" -> MissionRowKind.Liftoff
    "docking" -> MissionRowKind.Docking
    "undocking" -> MissionRowKind.Undocking
    "landing" -> MissionRowKind.Landing
    else -> MissionRowKind.Event
}

private fun String.toMissionRowPhase(): MissionRowPhase = when (this) {
    "ascent" -> MissionRowPhase.Ascent
    "return" -> MissionRowPhase.Return
    else -> MissionRowPhase.InSpace
}

/** An unknown status reads as "not set": a future value must not show as a wrong outcome. */
private fun String?.toMissionRowStatus(): MissionRowStatus? = when (this) {
    "done" -> MissionRowStatus.Done
    "failed" -> MissionRowStatus.Failed
    "partial" -> MissionRowStatus.Partial
    "skipped" -> MissionRowStatus.Skipped
    else -> null
}
