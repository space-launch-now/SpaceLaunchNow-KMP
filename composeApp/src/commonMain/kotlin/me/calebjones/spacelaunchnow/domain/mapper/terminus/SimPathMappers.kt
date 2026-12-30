package me.calebjones.spacelaunchnow.domain.mapper.terminus

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import me.calebjones.spacelaunchnow.api.terminus.models.StateEnum
import me.calebjones.spacelaunchnow.api.terminus.models.ViewingDetail
import me.calebjones.spacelaunchnow.domain.model.SimBoosterTrack
import me.calebjones.spacelaunchnow.domain.model.SimEvent
import me.calebjones.spacelaunchnow.domain.model.SimPath
import me.calebjones.spacelaunchnow.domain.model.SimPathState
import me.calebjones.spacelaunchnow.domain.model.SimPoint

private const val MIN_TRACK_POINTS = 2

/**
 * The flight path of a Terminus viewing detail, or `null` when there is nothing to draw: the state
 * is not `ready` or `past`, or `track` has fewer than two usable points.
 *
 * `track`, `booster_tracks` and `events` reach the client as untyped JSON, so they are read by
 * hand and never throw. Garbage is dropped: a point without a number for `t_s`, `lat`, `lon` or
 * `alt_km`, a latitude outside [-90, 90], a longitude outside [-180, 180], a booster track
 * without an integer `stage` or with fewer than two usable points, an event without a string
 * `key` or a number for `t_s`. Optional parts that are absent or of the wrong type give an empty
 * list. Points are sorted by time.
 */
fun ViewingDetail.toSimPath(): SimPath? {
    val simState = when (state) {
        StateEnum.ready -> SimPathState.READY
        StateEnum.past -> SimPathState.PAST
        else -> return null
    }
    val points = track.toSimPoints()
    if (points.size < MIN_TRACK_POINTS) return null
    return SimPath(
        launchId = id,
        state = simState,
        stale = stale,
        computedAt = computedAt,
        points = points,
        boosterTracks = boosterTracks.toBoosterTracks(),
        events = events.toSimEvents()
    )
}

private fun JsonElement?.toSimPoints(): List<SimPoint> =
    (this as? JsonArray).orEmpty().mapNotNull { it.toSimPoint() }.sortedBy { it.timeSeconds }

private fun JsonElement.toSimPoint(): SimPoint? {
    val obj = this as? JsonObject ?: return null
    val time = obj["t_s"].finiteNumber() ?: return null
    val lat = obj["lat"].finiteNumber()?.takeIf { it in -90.0..90.0 } ?: return null
    val lon = obj["lon"].finiteNumber()?.takeIf { it in -180.0..180.0 } ?: return null
    val alt = obj["alt_km"].finiteNumber() ?: return null
    return SimPoint(time, lat, lon, alt, lit = obj["lit"].nonString()?.booleanOrNull)
}

private fun JsonElement?.toBoosterTracks(): List<SimBoosterTrack> =
    (this as? JsonArray).orEmpty().mapNotNull { element ->
        val obj = element as? JsonObject ?: return@mapNotNull null
        val stage = obj["stage"].nonString()?.intOrNull ?: return@mapNotNull null
        val points = obj["points"].toSimPoints()
        if (points.size < MIN_TRACK_POINTS) null else SimBoosterTrack(stage, points)
    }

private fun JsonElement?.toSimEvents(): List<SimEvent> =
    (this as? JsonArray).orEmpty().mapNotNull { element ->
        val obj = element as? JsonObject ?: return@mapNotNull null
        val key = (obj["key"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return@mapNotNull null
        val time = obj["t_s"].finiteNumber() ?: return@mapNotNull null
        SimEvent(key, time)
    }

/** A JSON number (integer or fraction) as a finite double; a string, a boolean, null or anything else gives `null`. */
private fun JsonElement?.finiteNumber(): Double? =
    nonString()?.doubleOrNull?.takeIf { it.isFinite() }

/** A JSON primitive that is not a string: a quoted value such as `"5"` or `"true"` is garbage here, not a number or a boolean. */
private fun JsonElement?.nonString(): JsonPrimitive? =
    (this as? JsonPrimitive)?.takeUnless { it.isString }
