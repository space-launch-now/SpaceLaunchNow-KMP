package me.calebjones.spacelaunchnow.data.repository

import me.calebjones.spacelaunchnow.domain.model.SimPathResult

/** Launch Library has no flight path, so on that backend no launch has a simulation and no call is made. */
class NoSimulationSimPathRepository : SimPathRepository {
    override suspend fun getSimPath(launchId: String, flightclubUrl: String?, forceRefresh: Boolean): SimPathResult =
        SimPathResult.NoSimulation
}
