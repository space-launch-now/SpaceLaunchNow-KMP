package me.calebjones.spacelaunchnow.data.repository

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Severity
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.ResponseException
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import me.calebjones.spacelaunchnow.api.snapi.apis.InfoApi
import me.calebjones.spacelaunchnow.util.logging.LogConfig
import me.calebjones.spacelaunchnow.util.logging.SpaceLogger
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class InfoRepositoryImplTest {

    private val errors = mutableListOf<Throwable?>()

    private fun repository(vararg answers: Pair<HttpStatusCode, String>): InfoRepositoryImpl {
        // The repository captures its logger at construction, so install the writer first.
        SpaceLogger.initialize(LogConfig(Severity.Verbose, listOf(object : LogWriter() {
            override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
                if (severity >= Severity.Error) errors += throwable
            }
        })))
        val remaining = answers.toMutableList()
        return InfoRepositoryImpl(
            InfoApi(
                baseUrl = "https://snapi.test",
                httpClientEngine = MockEngine {
                    val (status, body) = remaining.removeAt(0)
                    respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
                }
            )
        )
    }

    @AfterTest
    fun resetLogger() {
        SpaceLogger.initialize(LogConfig(Severity.Verbose, emptyList()))
    }

    @Test
    fun serverErrorIsAResponseExceptionNotADecodeFailure() = runTest {
        val result = repository(HttpStatusCode.GatewayTimeout to """{"detail":"timeout"}""").getNewsSites()

        val error = assertIs<ResponseException>(result.exceptionOrNull())
        assertEquals(HttpStatusCode.GatewayTimeout, error.response.status)
        assertIs<ResponseException>(errors.single())
    }

    @Test
    fun outageAfterASuccessfulReadServesTheKeptSitesWithoutAnError() = runTest {
        val repository = repository(
            HttpStatusCode.OK to """{"version":"4.0","news_sites":["NASA"]}""",
            HttpStatusCode.GatewayTimeout to ""
        )

        repeat(2) { assertEquals(listOf("NASA"), repository.getNewsSites().getOrThrow()) }

        assertTrue(errors.isEmpty(), "Unexpected Error logs: $errors")
    }
}
