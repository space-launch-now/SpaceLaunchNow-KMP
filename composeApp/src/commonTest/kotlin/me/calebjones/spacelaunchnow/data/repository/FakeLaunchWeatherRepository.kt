package me.calebjones.spacelaunchnow.data.repository

import me.calebjones.spacelaunchnow.domain.model.LaunchWeather

/** Serves one reading, or none (`null`): the cases of the weather route that leave the line hidden. */
class FakeLaunchWeatherRepository(var weather: LaunchWeather? = null) : LaunchWeatherRepository {
    val requestedIds = mutableListOf<String>()

    override suspend fun getLaunchWeather(launchId: String, forceRefresh: Boolean): LaunchWeather? {
        requestedIds += launchId
        return weather
    }
}
