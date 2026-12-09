package me.calebjones.spacelaunchnow.data.repository.terminus

import kotlinx.coroutines.CancellationException
import me.calebjones.spacelaunchnow.api.terminus.apis.LaunchesApi
import me.calebjones.spacelaunchnow.api.terminus.models.LaunchWeather as TerminusLaunchWeather
import me.calebjones.spacelaunchnow.data.repository.LaunchWeatherRepository
import me.calebjones.spacelaunchnow.domain.mapper.terminus.toDomain
import me.calebjones.spacelaunchnow.domain.model.LaunchWeather
import me.calebjones.spacelaunchnow.util.logging.logger
import kotlin.time.Duration.Companion.minutes

/**
 * Reads `GET /api/v1/launches/{id}/weather/` (Tasks#1688). Public route: no key, no account.
 * A read is kept for five minutes, the shortest cache lifetime the route sets, and the last
 * answer is served when a later call fails.
 */
internal class TerminusLaunchWeatherRepositoryImpl(
    private val launchesApi: LaunchesApi,
    private val cache: TerminusMemoryCache = TerminusMemoryCache(ttl = 5.minutes)
) : LaunchWeatherRepository {

    private val log = logger()

    override suspend fun getLaunchWeather(launchId: String, forceRefresh: Boolean): LaunchWeather? =
        try {
            terminusMemoryCachedFetch<TerminusLaunchWeather>(
                cache = cache,
                key = launchId,
                what = "launch weather $launchId",
                forceRefresh = forceRefresh,
                fetch = { launchesApi.launchesWeatherRetrieve(launchId) }
            ).getOrNull()?.value?.weather?.toDomain()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // A bad body (an unknown enum value, say) hides the line like any other failure.
            log.w(e) { "launch weather $launchId unreadable" }
            null
        }
}
