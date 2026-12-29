package me.calebjones.spacelaunchnow.domain.mapper.terminus

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import me.calebjones.spacelaunchnow.api.terminus.infrastructure.ApiClient
import me.calebjones.spacelaunchnow.api.terminus.models.ViewingDetail
import me.calebjones.spacelaunchnow.domain.model.SimPath
import me.calebjones.spacelaunchnow.domain.model.SimPathState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The viewing detail of a launch (Tasks#2300) read into a [SimPath]. The three fixtures are full real answers. */
class SimPathMappersTest {

    private val fixtures = listOf("ussf-494", "starlink-15-19", "nrol-195")

    private fun fixtureJson(name: String): String = checkNotNull(
        SimPathMappersTest::class.java.getResourceAsStream("/terminus/viewing-detail-$name.json")
    ) { "missing fixture $name" }.bufferedReader().use { it.readText() }

    /** The ussf-494 answer with the given top-level keys replaced; `null` removes the key. */
    private fun detail(vararg changes: Pair<String, String?>): ViewingDetail {
        val base = ApiClient.JSON_DEFAULT.parseToJsonElement(fixtureJson("ussf-494")).jsonObject.toMutableMap()
        for ((key, raw) in changes) {
            if (raw == null) base.remove(key) else base[key] = ApiClient.JSON_DEFAULT.parseToJsonElement(raw)
        }
        return ApiClient.JSON_DEFAULT.decodeFromJsonElement(ViewingDetail.serializer(), JsonObject(base))
    }

    private fun point(t: String, lat: String = "10", lon: String = "20", alt: String = "1.5") =
        """{"t_s": $t, "lat": $lat, "lon": $lon, "alt_km": $alt, "lit": false}"""

    private fun track(vararg points: String) = points.joinToString(prefix = "[", postfix = "]")

    private fun path(vararg changes: Pair<String, String?>): SimPath? = detail(*changes).toSimPath()

    @Test
    fun `each real fixture gives a ready path with 40 sorted points and one booster track`() {
        for (name in fixtures) {
            val detail = ApiClient.JSON_DEFAULT.decodeFromString(ViewingDetail.serializer(), fixtureJson(name))
            val path = assertNotNull(detail.toSimPath(), name)
            assertEquals(detail.id, path.launchId, name)
            assertEquals(SimPathState.READY, path.state, name)
            assertEquals(false, path.stale, name)
            assertNotNull(path.computedAt, name)
            assertEquals(40, path.points.size, name)
            assertEquals(path.points.sortedBy { it.timeSeconds }, path.points, "$name sorted")
            assertEquals(-10.0, path.points.first().timeSeconds, name)
            assertEquals(false, path.points.first().lit, name)
            val booster = path.boosterTracks.single()
            assertEquals(1, booster.stage, name)
            assertEquals(20, booster.points.size, name)
            assertNull(booster.points.first().lit, "$name booster points carry no lit")
            assertTrue(path.events.isEmpty(), name)
        }
    }

    @Test
    fun `computedAt keeps the instant of the answer`() {
        val path = assertNotNull(path())
        assertEquals("2026-12-29T13:23:34Z", path.computedAt.toString())
    }

    @Test
    fun `events with a key and a time are read`() {
        val path = assertNotNull(
            path("events" to """[{"key": "meco", "t_s": 150}, {"key": "seco", "t_s": 512.5}]""")
        )
        assertEquals(listOf("meco" to 150.0, "seco" to 512.5), path.events.map { it.key to it.timeSeconds })
    }

    @Test
    fun `an event without a string key or a numeric time is dropped`() {
        val path = assertNotNull(
            path(
                "events" to """[{"key": "ok", "t_s": 1}, {"t_s": 2}, {"key": 7, "t_s": 3}, {"key": "no-time"},
                    {"key": "text-time", "t_s": "5"}, {"key": "null-time", "t_s": null}, "junk", null]"""
            )
        )
        assertEquals(listOf("ok"), path.events.map { it.key })
    }

    @Test
    fun `a point with a missing or non-numeric field is dropped`() {
        val path = assertNotNull(
            path(
                "track" to track(
                    point("0"),
                    point("1"),
                    """{"lat": 1, "lon": 2, "alt_km": 3}""",
                    """{"t_s": "4", "lat": 1, "lon": 2, "alt_km": 3}""",
                    """{"t_s": 5, "lat": null, "lon": 2, "alt_km": 3}""",
                    """{"t_s": 6, "lat": 1, "lon": true, "alt_km": 3}""",
                    """{"t_s": 7, "lat": 1, "lon": 2}""",
                    "42",
                    "null"
                )
            )
        )
        assertEquals(listOf(0.0, 1.0), path.points.map { it.timeSeconds })
    }

    @Test
    fun `a point with a latitude or longitude out of range is dropped`() {
        val path = assertNotNull(
            path(
                "track" to track(
                    point("0"),
                    point("1", lat = "90", lon = "-180"),
                    point("2", lat = "90.5"),
                    point("3", lat = "-91"),
                    point("4", lon = "180.1"),
                    point("5", lon = "-181")
                )
            )
        )
        assertEquals(listOf(0.0, 1.0), path.points.map { it.timeSeconds })
    }

    @Test
    fun `unsorted points are sorted by time`() {
        val path = assertNotNull(path("track" to track(point("30"), point("-10"), point("2.5"), point("0"))))
        assertEquals(listOf(-10.0, 0.0, 2.5, 30.0), path.points.map { it.timeSeconds })
    }

    @Test
    fun `integer and fractional times both parse and a missing lit stays null`() {
        val path = assertNotNull(
            path("track" to """[{"t_s": -10, "lat": 1, "lon": 2, "alt_km": 0}, {"t_s": 1.25, "lat": 1.5, "lon": 2.5, "alt_km": 0.5, "lit": true}]""")
        )
        assertEquals(-10.0, path.points[0].timeSeconds)
        assertNull(path.points[0].lit)
        assertEquals(1.25, path.points[1].timeSeconds)
        assertEquals(true, path.points[1].lit)
    }

    @Test
    fun `a track with one usable point gives no simulation`() {
        assertNull(path("track" to track(point("0"))))
        assertNull(path("track" to track(point("0"), """{"t_s": 1}""")))
    }

    @Test
    fun `a missing null or non-array track gives no simulation`() {
        assertNull(path("track" to null))
        assertNull(path("track" to "null"))
        assertNull(path("track" to """{"t_s": 0}"""))
        assertNull(path("track" to "[]"))
    }

    @Test
    fun `the past state reads and the due not found and withdrawn states give no simulation`() {
        assertEquals(SimPathState.PAST, assertNotNull(path("state" to "\"past\"")).state)
        for (state in listOf("due", "not_found", "withdrawn")) {
            assertNull(path("state" to "\"$state\""), state)
        }
        assertNull(path("state" to null))
    }

    @Test
    fun `a stale answer keeps its flag`() {
        assertEquals(true, assertNotNull(path("stale" to "true")).stale)
    }

    @Test
    fun `absent null or non-array booster tracks and events give empty lists`() {
        for (value in listOf(null, "null", "{}", "\"x\"", "7")) {
            val path = assertNotNull(path("booster_tracks" to value, "events" to value), "value $value")
            assertTrue(path.boosterTracks.isEmpty(), "booster_tracks $value")
            assertTrue(path.events.isEmpty(), "events $value")
        }
    }

    @Test
    fun `a booster track without an integer stage or with fewer than two points is dropped`() {
        val good = """{"stage": 2, "points": ${track(point("5"), point("1"))}}"""
        val path = assertNotNull(
            path(
                "booster_tracks" to """[
                    $good,
                    {"points": ${track(point("0"), point("1"))}},
                    {"stage": "1", "points": ${track(point("0"), point("1"))}},
                    {"stage": 1.5, "points": ${track(point("0"), point("1"))}},
                    {"stage": 3, "points": ${track(point("0"))}},
                    {"stage": 4},
                    5
                ]"""
            )
        )
        val booster = path.boosterTracks.single()
        assertEquals(2, booster.stage)
        assertEquals(listOf(1.0, 5.0), booster.points.map { it.timeSeconds })
    }
}
