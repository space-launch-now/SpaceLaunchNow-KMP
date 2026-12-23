package me.calebjones.spacelaunchnow.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import me.calebjones.spacelaunchnow.analytics.core.AnalyticsManager
import me.calebjones.spacelaunchnow.analytics.events.AnalyticsEvent
import me.calebjones.spacelaunchnow.data.model.MeasurementSystem
import me.calebjones.spacelaunchnow.data.model.UnitPreference
import me.calebjones.spacelaunchnow.data.repository.LaunchWeatherRepository
import me.calebjones.spacelaunchnow.data.storage.AppPreferences
import me.calebjones.spacelaunchnow.domain.model.LaunchWeather
import me.calebjones.spacelaunchnow.platform.AppEnvironmentInfo
import me.calebjones.spacelaunchnow.ui.weather.ACTION_GET_PREMIUM_TAPPED
import me.calebjones.spacelaunchnow.ui.weather.ACTION_LOCKED_VIEWED
import me.calebjones.spacelaunchnow.ui.weather.ACTION_SHEET_OPENED
import me.calebjones.spacelaunchnow.ui.weather.ACTION_WATCH_AD_TAPPED

/**
 * State and actions behind the weather line of one launch (Tasks#1691): the reading from the
 * Terminus weather route, the user's unit system and the analytics events of the details sheet.
 */
class LaunchWeatherViewModel(
    private val launchId: String,
    private val repository: LaunchWeatherRepository,
    private val preferences: AppPreferences,
    environmentInfo: AppEnvironmentInfo,
    private val analytics: AnalyticsManager,
) : ViewModel() {

    private val deviceCountry = environmentInfo.country

    private val _weather = MutableStateFlow<LaunchWeather?>(null)

    /** The reading for the launch; null until it loads, and for good when there is none. */
    val weather: StateFlow<LaunchWeather?> = _weather

    /** The unit system until the stored choice loads: the one the device region implies. */
    val initialSystem: MeasurementSystem = UnitPreference.DEVICE.resolve(deviceCountry)

    /** The unit system the user chose, or the one the device region implies. */
    val system: Flow<MeasurementSystem> = preferences.unitsFlow.map { it.resolve(deviceCountry) }

    init {
        viewModelScope.launch { _weather.value = repository.getLaunchWeather(launchId) }
    }

    fun onSheetOpened() = trackAction(ACTION_SHEET_OPENED)

    fun onLockedViewed() = trackAction(ACTION_LOCKED_VIEWED)

    fun onGetPremiumTapped() = trackAction(ACTION_GET_PREMIUM_TAPPED)

    fun onWatchAdTapped() = trackAction(ACTION_WATCH_AD_TAPPED)

    fun onSystemChange(chosen: MeasurementSystem) {
        viewModelScope.launch {
            preferences.updateUnits(
                if (chosen == MeasurementSystem.METRIC) UnitPreference.METRIC else UnitPreference.IMPERIAL
            )
        }
    }

    private fun trackAction(action: String) = analytics.track(AnalyticsEvent.WeatherDetailsAction(action))
}
