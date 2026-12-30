package me.calebjones.spacelaunchnow.data.repository

import me.calebjones.spacelaunchnow.domain.model.SimPathResult

/** The computed flight path of one launch, for the launch simulation (Tasks#2300). */
interface SimPathRepository {
    /**
     * The flight path of the launch.
     *
     * - [flightclubUrl] `null` or blank: the launch has no simulation, so the result is
     *   [SimPathResult.NoSimulation] and no call is made.
     * - HTTP 404, or an answer whose state is not `ready` or `past`, or whose track has fewer than
     *   two usable points: [SimPathResult.NoSimulation].
     * - 5xx, no network, any other failure or an answer the app cannot read:
     *   [SimPathResult.CouldNotLoad]. When a path was read before, a 5xx or a network failure
     *   serves it as [SimPathResult.Available] instead.
     *
     * This never throws. Only cancellation passes through.
     */
    suspend fun getSimPath(launchId: String, flightclubUrl: String?, forceRefresh: Boolean = false): SimPathResult
}
