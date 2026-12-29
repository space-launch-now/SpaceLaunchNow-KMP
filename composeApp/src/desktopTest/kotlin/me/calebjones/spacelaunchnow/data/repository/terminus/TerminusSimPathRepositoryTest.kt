package me.calebjones.spacelaunchnow.data.repository.terminus

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import me.calebjones.spacelaunchnow.api.terminus.apis.ViewingApi
import me.calebjones.spacelaunchnow.data.repository.NoSimulationSimPathRepository
import me.calebjones.spacelaunchnow.domain.model.SimPathResult
import me.calebjones.spacelaunchnow.domain.model.SimPathState
import me.calebjones.spacelaunchnow.util.TestSpaceLoggerInit
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * The flight path of one launch (Tasks#2300): `GET /api/v1/viewing/launches/{id}/`. The fixture in
 * `resources/terminus` is a real answer of the route.
 */
class TerminusSimPathRepositoryTest {

    private val launchId = "0825dab9-0f0f-4855-818e-3e88038d5799"
    private val flightclubUrl = "https://flightclub.io/result?llId=$launchId"

    @BeforeTest
    fun setup() {
        TestSpaceLoggerInit.ensureInitialized()
    }

    private fun resource(name: String): String = checkNotNull(
        TerminusSimPathRepositoryTest::class.java.getResourceAsStream("/terminus/$name")
    ) { "missing fixture $name" }.bufferedReader().use { it.readText() }

    /** The ussf-494 answer with its state changed; fails if the fixture has no `"state":"ready"` to change. */
    private fun withState(state: String): String {
        val body = resource("viewing-detail-ussf-494.json")
        check("\"state\":\"ready\"" in body) { "fixture state key not found" }
        return body.replace("\"state\":\"ready\"", "\"state\":\"$state\"")
    }

    private val json = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    private class Fixture(val repository: TerminusSimPathRepositoryImpl, val requests: MutableList<Url>)

    private fun repository(
        cache: TerminusMemoryCache = TerminusMemoryCache(),
        reply: (callNumber: Int) -> Pair<HttpStatusCode, String> = { HttpStatusCode.OK to resource("viewing-detail-ussf-494.json") },
        fail: ((callNumber: Int) -> Throwable?) = { null }
    ): Fixture {
        val requests = mutableListOf<Url>()
        var calls = 0
        val engine = MockEngine { request ->
            requests += request.url
            calls++
            fail(calls)?.let { throw it }
            val (status, body) = reply(calls)
            respond(content = body, status = status, headers = json)
        }
        return Fixture(
            TerminusSimPathRepositoryImpl(
                viewingApi = ViewingApi(baseUrl = "https://terminus.test", httpClientEngine = engine),
                cache = cache
            ),
            requests
        )
    }

    @Test
    fun `a ready launch gives its path from the viewing route`() = runTest {
        val f = repository()
        val result = assertIs<SimPathResult.Available>(f.repository.getSimPath(launchId, flightclubUrl))

        assertEquals("/api/v1/viewing/launches/$launchId/", f.requests.single().encodedPath)
        assertEquals(launchId, result.path.launchId)
        assertEquals(SimPathState.READY, result.path.state)
        assertEquals(40, result.path.points.size)
    }

    @Test
    fun `a launch with no flightclub url gives no simulation and makes no call`() = runTest {
        val f = repository()
        assertEquals(SimPathResult.NoSimulation, f.repository.getSimPath(launchId, null))
        assertEquals(SimPathResult.NoSimulation, f.repository.getSimPath(launchId, ""))
        assertEquals(SimPathResult.NoSimulation, f.repository.getSimPath(launchId, "   "))
        assertTrue(f.requests.isEmpty(), "no request for a launch without a flightclub url")
    }

    @Test
    fun `a 404 gives no simulation`() = runTest {
        val f = repository(reply = { HttpStatusCode.NotFound to """{"detail":"Not found."}""" })
        assertEquals(SimPathResult.NoSimulation, f.repository.getSimPath(launchId, flightclubUrl))
        assertEquals(1, f.requests.size)
    }

    @Test
    fun `an answer in the due state gives no simulation`() = runTest {
        val body = withState("due")
        val f = repository(reply = { HttpStatusCode.OK to body })
        assertEquals(SimPathResult.NoSimulation, f.repository.getSimPath(launchId, flightclubUrl))
    }

    @Test
    fun `a server error gives could not load`() = runTest {
        val f = repository(reply = { HttpStatusCode.InternalServerError to "boom" })
        assertEquals(SimPathResult.CouldNotLoad, f.repository.getSimPath(launchId, flightclubUrl))
    }

    @Test
    fun `a failed call gives could not load`() = runTest {
        val f = repository(fail = { IOException("offline") })
        assertEquals(SimPathResult.CouldNotLoad, f.repository.getSimPath(launchId, flightclubUrl))
    }

    @Test
    fun `an answer the app cannot read gives could not load`() = runTest {
        val brokenState = withState("exploded")
        assertEquals(
            SimPathResult.CouldNotLoad,
            repository(reply = { HttpStatusCode.OK to brokenState }).repository.getSimPath(launchId, flightclubUrl)
        )
        assertEquals(
            SimPathResult.CouldNotLoad,
            repository(reply = { HttpStatusCode.OK to "<html>not json</html>" }).repository.getSimPath(launchId, flightclubUrl)
        )
    }

    @Test
    fun `a second read inside the cache time makes no call and force refresh does`() = runTest {
        val f = repository()
        assertIs<SimPathResult.Available>(f.repository.getSimPath(launchId, flightclubUrl))
        assertIs<SimPathResult.Available>(f.repository.getSimPath(launchId, flightclubUrl))
        assertEquals(1, f.requests.size)
        assertIs<SimPathResult.Available>(f.repository.getSimPath(launchId, flightclubUrl, forceRefresh = true))
        assertEquals(2, f.requests.size)
    }

    @Test
    fun `each launch id has its own cache entry`() = runTest {
        val otherId = "11111111-2222-3333-4444-555555555555"
        val bodies = mapOf(launchId to resource("viewing-detail-ussf-494.json"))
            .plus(otherId to resource("viewing-detail-ussf-494.json").replace(launchId, otherId))
        val f = repository(reply = { n -> HttpStatusCode.OK to bodies.getValue(if (n == 1) launchId else otherId) })

        val first = assertIs<SimPathResult.Available>(f.repository.getSimPath(launchId, flightclubUrl))
        val second = assertIs<SimPathResult.Available>(f.repository.getSimPath(otherId, flightclubUrl))
        assertEquals(2, f.requests.size, "a second launch id is a cache miss")
        assertEquals(
            listOf("/api/v1/viewing/launches/$launchId/", "/api/v1/viewing/launches/$otherId/"),
            f.requests.map { it.encodedPath }
        )
        assertEquals(launchId, first.path.launchId)
        assertEquals(otherId, second.path.launchId)

        assertEquals(first, f.repository.getSimPath(launchId, flightclubUrl))
        assertEquals(2, f.requests.size, "a repeat of the first id inside the cache time makes no third request")
    }

    @Test
    fun `the last path stands in when a later call fails`() = runTest {
        var now = 0L
        val cache = TerminusMemoryCache(now = { now })
        val f = repository(cache = cache, fail = { n -> if (n >= 2) IOException("offline") else null })
        val first = assertIs<SimPathResult.Available>(f.repository.getSimPath(launchId, flightclubUrl))
        now += 10 * 60_000L
        val second = assertIs<SimPathResult.Available>(f.repository.getSimPath(launchId, flightclubUrl))
        assertEquals(2, f.requests.size)
        assertEquals(first.path, second.path)
    }

    @Test
    fun `the last path stands in when a later call answers 500`() = runTest {
        var now = 0L
        val cache = TerminusMemoryCache(now = { now })
        val f = repository(cache = cache, reply = { n ->
            if (n == 1) HttpStatusCode.OK to resource("viewing-detail-ussf-494.json") else HttpStatusCode.BadGateway to "down"
        })
        val first = assertIs<SimPathResult.Available>(f.repository.getSimPath(launchId, flightclubUrl))
        now += 10 * 60_000L
        assertEquals(first, f.repository.getSimPath(launchId, flightclubUrl))
    }

    @Test
    fun `the launch library backend has no simulation`() = runTest {
        assertEquals(SimPathResult.NoSimulation, NoSimulationSimPathRepository().getSimPath(launchId, flightclubUrl))
    }
}
