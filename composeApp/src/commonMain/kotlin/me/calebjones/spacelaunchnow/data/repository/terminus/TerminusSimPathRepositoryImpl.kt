package me.calebjones.spacelaunchnow.data.repository.terminus

import kotlinx.coroutines.CancellationException
import me.calebjones.spacelaunchnow.api.terminus.apis.ViewingApi
import me.calebjones.spacelaunchnow.api.terminus.models.ViewingDetail
import me.calebjones.spacelaunchnow.data.repository.SimPathRepository
import me.calebjones.spacelaunchnow.domain.mapper.terminus.toSimPath
import me.calebjones.spacelaunchnow.domain.model.SimPathResult
import me.calebjones.spacelaunchnow.util.logging.logger

/**
 * Reads `GET /api/v1/viewing/launches/{id}/` (Tasks#2300). Public route: no key, no account.
 * It answers 404 unless the launch has a computed track. The parsed answer is not kept, the
 * viewing detail is: a read is fresh for the default 30 seconds (the route's Cache-Control), and
 * the last detail serves when a later call fails with a 5xx or a network error.
 */
internal class TerminusSimPathRepositoryImpl(
    private val viewingApi: ViewingApi,
    private val cache: TerminusMemoryCache = TerminusMemoryCache()
) : SimPathRepository {

    private val log = logger()

    override suspend fun getSimPath(launchId: String, flightclubUrl: String?, forceRefresh: Boolean): SimPathResult {
        if (flightclubUrl.isNullOrBlank()) return SimPathResult.NoSimulation
        return try {
            val fetched = terminusMemoryCachedFetch<ViewingDetail>(
                cache = cache,
                key = launchId,
                what = "sim path $launchId",
                forceRefresh = forceRefresh,
                fetch = { viewingApi.viewingLaunchRetrieve(launchId) }
            )
            val failure = fetched.exceptionOrNull()
            when {
                failure is TerminusNotFoundException -> SimPathResult.NoSimulation
                failure != null -> SimPathResult.CouldNotLoad
                else -> fetched.getOrThrow().value.toSimPath()
                    ?.let { SimPathResult.Available(it) }
                    ?: SimPathResult.NoSimulation
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.w(e) { "sim path $launchId unreadable" }
            SimPathResult.CouldNotLoad
        }
    }
}
