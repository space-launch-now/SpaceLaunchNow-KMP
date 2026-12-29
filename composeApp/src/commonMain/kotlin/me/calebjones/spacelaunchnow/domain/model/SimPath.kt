package me.calebjones.spacelaunchnow.domain.model

import androidx.compose.runtime.Immutable
import kotlin.time.Instant

/** The state of a computed flight path that the app can draw. Other Terminus states give no [SimPath]. */
enum class SimPathState { READY, PAST }

/**
 * One point of a flight path. [timeSeconds] counts from T-0 and is negative before liftoff.
 * [lit] says whether the sun lights the vehicle there; it is `null` where the server gives no
 * answer (booster points carry none).
 */
@Immutable
data class SimPoint(
    val timeSeconds: Double,
    val latitudeDeg: Double,
    val longitudeDeg: Double,
    val altitudeKm: Double,
    val lit: Boolean?
)

/** The path of one booster stage, points in time order. */
@Immutable
data class SimBoosterTrack(val stage: Int, val points: List<SimPoint>)

/** A named moment of the flight (for example a stage separation), [timeSeconds] from T-0. */
@Immutable
data class SimEvent(val key: String, val timeSeconds: Double)

/**
 * The flight path of one launch (Terminus `GET /api/v1/viewing/launches/{id}/`), ready to draw.
 * [points] has at least two entries and is sorted by time. [stale] is true when the server knows
 * the launch moved after it computed the path.
 */
@Immutable
data class SimPath(
    val launchId: String,
    val state: SimPathState,
    val stale: Boolean,
    val computedAt: Instant?,
    val points: List<SimPoint>,
    val boosterTracks: List<SimBoosterTrack>,
    val events: List<SimEvent>
)

/** The answer of [me.calebjones.spacelaunchnow.data.repository.SimPathRepository]. */
sealed interface SimPathResult {
    /** A path to draw. */
    data class Available(val path: SimPath) : SimPathResult

    /** The launch has no simulation, and asking again will not change that soon. Show no simulation. */
    data object NoSimulation : SimPathResult

    /** The call failed and no earlier path is kept. A retry may work. */
    data object CouldNotLoad : SimPathResult
}
