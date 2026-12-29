package me.calebjones.spacelaunchnow.data.repository

import me.calebjones.spacelaunchnow.domain.model.SimPathResult

/** Serves one set result and records the launch ids asked for. */
class FakeSimPathRepository(var result: SimPathResult = SimPathResult.NoSimulation) : SimPathRepository {
    val requestedIds = mutableListOf<String>()

    override suspend fun getSimPath(launchId: String, flightclubUrl: String?, forceRefresh: Boolean): SimPathResult {
        requestedIds += launchId
        return result
    }
}
