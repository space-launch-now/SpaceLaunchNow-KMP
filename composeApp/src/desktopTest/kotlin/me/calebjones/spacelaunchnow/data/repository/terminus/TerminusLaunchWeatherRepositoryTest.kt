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
import me.calebjones.spacelaunchnow.api.terminus.apis.LaunchesApi
import me.calebjones.spacelaunchnow.domain.model.WeatherSource
import me.calebjones.spacelaunchnow.domain.model.WeatherState
import me.calebjones.spacelaunchnow.util.TestSpaceLoggerInit
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The weather route of one launch (Tasks#1691): `GET /api/v1/launches/{id}/weather/`. The fixtures
 * in `resources/terminus` are a real answer of the route (a forecast row with its hours); the
 * `now` and `liftoff` ones are that row with the state changed.
 */
class TerminusLaunchWeatherRepositoryTest {

    private val launchId = "548df42c-ae26-4cc9-921a-f0042941911a"

    @BeforeTest
    fun setup() {
        TestSpaceLoggerInit.ensureInitialized()
    }

    private fun resource(name: String): String = checkNotNull(
        TerminusLaunchWeatherRepositoryTest::class.java.getResourceAsStream("/terminus/$name")
    ) { "missing fixture $name" }.bufferedReader().use { it.readText() }

    private val json = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    private class Fixture(val repository: TerminusLaunchWeatherRepositoryImpl, val requests: MutableList<Url>)

    private fun repository(
        cache: TerminusMemoryCache = TerminusMemoryCache(),
        reply: (callNumber: Int) -> Pair<HttpStatusCode, String> = { HttpStatusCode.OK to resource("launch-weather-forecast.json") },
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
            TerminusLaunchWeatherRepositoryImpl(
                launchesApi = LaunchesApi(baseUrl = "https://terminus.test", httpClientEngine = engine),
                cache = cache
            ),
            requests
        )
    }

    @Test
    fun `a forecast reading maps to the domain model`() = runTest {
        val f = repository()
        val weather = assertNotNull(f.repository.getLaunchWeather(launchId))

        assertEquals("/api/v1/launches/$launchId/weather/", f.requests.single().encodedPath)
        assertEquals(WeatherState.FORECAST, weather.state)
        assertEquals(WeatherSource.MODEL, weather.source)
        assertEquals(51, weather.weatherCode)
        assertEquals(22.0, weather.temperatureC)
        assertEquals(6.7, weather.windSpeedMs)
        assertEquals(14.5, weather.windGustMs)
        assertEquals(344.0, weather.windDirectionDeg)
        assertEquals(27.0, weather.precipProbabilityPct)
        assertEquals(70.0, weather.cloudLowPct)
        assertEquals(true, weather.isDay)
        assertEquals("Weather: Open-Meteo", weather.creditText)
        assertEquals("https://open-meteo.com/", weather.creditUrl)
        assertEquals(7, weather.hourly.size)
        assertTrue(weather.hourly.any { it.validTime == weather.validTime }, "the hours include T-0")
    }

    @Test
    fun `now and liftoff readings map their state and source`() = runTest {
        val now = assertNotNull(repository(reply = { HttpStatusCode.OK to resource("launch-weather-now.json") }).repository.getLaunchWeather(launchId))
        assertEquals(WeatherState.NOW, now.state)
        assertTrue(now.hourly.isEmpty())

        val liftoff = assertNotNull(repository(reply = { HttpStatusCode.OK to resource("launch-weather-liftoff.json") }).repository.getLaunchWeather(launchId))
        assertEquals(WeatherState.LIFTOFF, liftoff.state)
        assertEquals(WeatherSource.ARCHIVE, liftoff.source)
    }

    @Test
    fun `a credit link that is not http or https is dropped`() = runTest {
        val body = resource("launch-weather-forecast.json").replace("https://open-meteo.com/", "intent://evil")
        val weather = assertNotNull(repository(reply = { HttpStatusCode.OK to body }).repository.getLaunchWeather(launchId))
        assertNull(weather.creditUrl)
        assertEquals("Weather: Open-Meteo", weather.creditText)
    }

    @Test
    fun `a launch with no reading gives null`() = runTest {
        val f = repository(reply = { HttpStatusCode.OK to resource("launch-weather-null.json") })
        assertNull(f.repository.getLaunchWeather(launchId))
    }

    @Test
    fun `a 404 from an older server gives null and no error`() = runTest {
        val f = repository(reply = { HttpStatusCode.NotFound to """{"detail":"Not found."}""" })
        assertNull(f.repository.getLaunchWeather(launchId))
    }

    @Test
    fun `a server error gives null`() = runTest {
        val f = repository(reply = { HttpStatusCode.InternalServerError to "boom" })
        assertNull(f.repository.getLaunchWeather(launchId))
    }

    @Test
    fun `a failed call gives null`() = runTest {
        val f = repository(fail = { IOException("offline") })
        assertNull(f.repository.getLaunchWeather(launchId))
    }

    @Test
    fun `an answer the app cannot read gives null`() = runTest {
        val brokenState = resource("launch-weather-forecast.json").replace("\"state\": \"forecast\"", "\"state\": \"hurricane\"")
        assertNull(repository(reply = { HttpStatusCode.OK to brokenState }).repository.getLaunchWeather(launchId))
        assertNull(repository(reply = { HttpStatusCode.OK to "<html>not json</html>" }).repository.getLaunchWeather(launchId))
    }

    @Test
    fun `a second read inside the cache time makes no call`() = runTest {
        val f = repository()
        assertNotNull(f.repository.getLaunchWeather(launchId))
        assertNotNull(f.repository.getLaunchWeather(launchId))
        assertEquals(1, f.requests.size)
        assertNotNull(f.repository.getLaunchWeather(launchId, forceRefresh = true))
        assertEquals(2, f.requests.size)
    }

    @Test
    fun `the last reading stands in when a later call fails`() = runTest {
        var now = 0L
        val cache = TerminusMemoryCache(now = { now })
        val f = repository(cache = cache, fail = { n -> if (n >= 2) IOException("offline") else null })
        val first = assertNotNull(f.repository.getLaunchWeather(launchId))
        now += 10 * 60_000L
        val second = assertNotNull(f.repository.getLaunchWeather(launchId))
        assertEquals(first, second)
    }
}
