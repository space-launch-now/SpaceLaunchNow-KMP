package me.calebjones.spacelaunchnow.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.calebjones.spacelaunchnow.analytics.core.AnalyticsManager
import me.calebjones.spacelaunchnow.analytics.events.AnalyticsEvent
import me.calebjones.spacelaunchnow.data.repository.RocketRepository
import me.calebjones.spacelaunchnow.domain.model.VehicleConfig
import me.calebjones.spacelaunchnow.util.logging.logger
import me.calebjones.spacelaunchnow.util.toUserMessage

/**
 * ViewModel for the rocket detail screen.
 *
 * Loads one rocket by id. It does not load the rocket list or the filter options,
 * and its state is separate from [RocketViewModel].
 */
class RocketDetailViewModel(
    private val repository: RocketRepository,
    private val analyticsManager: AnalyticsManager,
    private val rocketId: Int
) : ViewModel() {

    private val log = logger()

    private val _uiState = MutableStateFlow(RocketDetailUiState())
    val uiState: StateFlow<RocketDetailUiState> = _uiState.asStateFlow()

    init {
        loadRocketDetail()
    }

    private fun loadRocketDetail() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            try {
                repository.getRocketDetailsDomain(rocketId).fold(
                    onSuccess = { rocket ->
                        log.i { "Loaded rocket detail: ${rocket.name} (ID: $rocketId)" }
                        _uiState.update { it.copy(rocket = rocket, isLoading = false) }
                        analyticsManager.track(AnalyticsEvent.RocketViewed(rocket.id))
                    },
                    onFailure = { exception ->
                        log.e(exception) { "Failed to load rocket detail (ID: $rocketId)" }
                        _uiState.update {
                            it.copy(isLoading = false, error = exception.toUserMessage())
                        }
                    }
                )
            } catch (e: Exception) {
                log.e(e) { "Unexpected error loading rocket detail (ID: $rocketId)" }
                _uiState.update { it.copy(isLoading = false, error = e.toUserMessage()) }
            }
        }
    }

    /**
     * Retry loading the rocket after a failure.
     */
    fun retry() {
        loadRocketDetail()
    }
}

/**
 * UI state for the rocket detail screen.
 */
data class RocketDetailUiState(
    val rocket: VehicleConfig? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)
