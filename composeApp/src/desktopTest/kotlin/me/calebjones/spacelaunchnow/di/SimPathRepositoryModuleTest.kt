package me.calebjones.spacelaunchnow.di

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import me.calebjones.spacelaunchnow.data.model.DataBackend
import me.calebjones.spacelaunchnow.data.repository.NoSimulationSimPathRepository
import me.calebjones.spacelaunchnow.data.repository.SimPathRepository
import me.calebjones.spacelaunchnow.data.repository.terminus.TerminusSimPathRepositoryImpl
import me.calebjones.spacelaunchnow.di.terminus.terminusApiModule
import me.calebjones.spacelaunchnow.domain.model.SimPathResult
import me.calebjones.spacelaunchnow.util.TestSpaceLoggerInit
import org.koin.core.Koin
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The backend switch of [simPathRepositoryModule] (Tasks#2300): LL has no simulation, Terminus reads the viewing route. */
class SimPathRepositoryModuleTest {

    private val launchId = "0825dab9-0f0f-4855-818e-3e88038d5799"
    private val requests = mutableListOf<Url>()

    private val engine = MockEngine { request ->
        requests += request.url
        respond(
            content = """{"detail":"Not found."}""",
            status = HttpStatusCode.NotFound,
            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
        )
    }

    @BeforeTest
    fun setup() {
        TestSpaceLoggerInit.ensureInitialized()
    }

    private inline fun <T> withGraph(backend: DataBackend, block: (Koin) -> T): T {
        val app = koinApplication {
            modules(
                simPathRepositoryModule(),
                terminusApiModule,
                module {
                    single<DataBackend> { backend }
                    single<HttpClientEngine> { engine }
                    single<String>(named("TerminusBaseUrl")) { "https://terminus.test" }
                }
            )
        }
        return try {
            block(app.koin)
        } finally {
            app.close()
        }
    }

    @Test
    fun `the launch library backend resolves to the no simulation repository and makes no call`() = runTest {
        withGraph(DataBackend.LL) { koin ->
            val repository = koin.get<SimPathRepository>()
            assertIs<NoSimulationSimPathRepository>(repository)
            assertEquals(SimPathResult.NoSimulation, repository.getSimPath(launchId, "https://flightclub.io/x"))
        }
        assertTrue(requests.isEmpty(), "the LL backend makes no request")
    }

    @Test
    fun `the terminus backend resolves to the terminus repository`() {
        withGraph(DataBackend.TERMINUS) { koin ->
            assertIs<TerminusSimPathRepositoryImpl>(koin.get<SimPathRepository>())
        }
    }
}
