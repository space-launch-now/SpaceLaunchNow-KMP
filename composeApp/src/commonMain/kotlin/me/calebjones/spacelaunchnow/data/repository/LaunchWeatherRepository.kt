package me.calebjones.spacelaunchnow.data.repository

import me.calebjones.spacelaunchnow.domain.model.LaunchWeather

/** The weather at the pad of one launch. */
interface LaunchWeatherRepository {
    /**
     * The best reading of the launch, or `null` when there is none to show: the launch has no
     * reading (`"weather": null`), the server has no weather route (404, an older Terminus) or the
     * call failed. The weather line is optional, so this never throws and the screen shows no
     * placeholder and no error. Only cancellation passes through.
     */
    suspend fun getLaunchWeather(launchId: String, forceRefresh: Boolean = false): LaunchWeather?
}
