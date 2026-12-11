package me.calebjones.spacelaunchnow.domain.mapper.terminus

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import me.calebjones.spacelaunchnow.api.terminus.models.MissionTimelineRow as TerminusRow
import me.calebjones.spacelaunchnow.domain.model.MissionRowKind
import me.calebjones.spacelaunchnow.domain.model.MissionRowPhase
import me.calebjones.spacelaunchnow.domain.model.MissionRowStatus

class MissionTimelineMappersTest {

    private fun row(
        kind: String = "event",
        phase: String = "in_space",
        status: String? = null,
        at: Instant? = Instant.parse("2026-04-02T01:59:00Z"),
        offset: String? = "PT3H24M",
        place: String? = null,
        port: String? = null,
        note: String? = null
    ) = TerminusRow(
        key = "event:1", kind = kind, label = "Orion separation", phase = phase,
        at = at, offset = offset, approximate = false, place = place, port = port,
        count = 1, status = status, note = note
    )

    @Test
    fun mapsAFullDockingRow() {
        val domain = row(kind = "docking", status = "done", place = "ISS", port = "Harmony forward", note = "On time").toDomain()

        assertEquals(MissionRowKind.Docking, domain.kind)
        assertEquals(MissionRowStatus.Done, domain.status)
        assertEquals("ISS", domain.place)
        assertEquals("Harmony forward", domain.port)
        assertEquals("On time", domain.note)
        assertEquals("PT3H24M", domain.offset)
        assertEquals(Instant.parse("2026-04-02T01:59:00Z"), domain.at)
    }

    @Test
    fun mapsEveryKnownKindAndPhase() {
        val kinds = listOf("liftoff", "event", "docking", "undocking", "landing").map { row(kind = it).toDomain().kind }
        assertEquals(MissionRowKind.entries, kinds)

        val phases = listOf("ascent", "in_space", "return").map { row(phase = it).toDomain().phase }
        assertEquals(MissionRowPhase.entries, phases)
    }

    @Test
    fun anUnknownKindPhaseOrStatusFallsBackInsteadOfThrowing() {
        val domain = row(kind = "flyby", phase = "orbit", status = "delayed").toDomain()

        assertEquals(MissionRowKind.Event, domain.kind)
        assertEquals(MissionRowPhase.InSpace, domain.phase)
        assertNull(domain.status, "an unknown status must not show as an outcome")
    }

    @Test
    fun mapsEveryStatus() {
        val statuses = listOf("done", "failed", "partial", "skipped").map { row(status = it).toDomain().status }
        assertEquals(MissionRowStatus.entries, statuses)
    }

    @Test
    fun aLandingWithNoDateKeepsNullTimes() {
        val domain = row(kind = "landing", at = null, offset = null, place = "Pacific Ocean").toDomain()

        assertNull(domain.at)
        assertNull(domain.offset)
        assertEquals("Pacific Ocean", domain.place)
    }

    @Test
    fun blankPlacePortAndNoteBecomeNull() {
        val domain = row(place = " ", port = "", note = "  ").toDomain()

        assertNull(domain.place)
        assertNull(domain.port)
        assertNull(domain.note)
    }
}
