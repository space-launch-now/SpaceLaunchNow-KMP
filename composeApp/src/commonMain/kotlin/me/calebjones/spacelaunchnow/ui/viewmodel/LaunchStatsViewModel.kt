package me.calebjones.spacelaunchnow.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import me.calebjones.spacelaunchnow.data.repository.LaunchStatsRepository
import me.calebjones.spacelaunchnow.domain.stats.StatsModel
import me.calebjones.spacelaunchnow.util.logging.logger
import kotlin.time.Clock

/** The current year in UTC, the year the statistics count in. */
internal fun statsCurrentYear(clock: Clock = Clock.System): Int = clock.now().toLocalDateTime(TimeZone.UTC).year

/**
 * The launch statistics hub (Tasks#2318): the all-years snapshot and this year's daily counts.
 * The days are optional: when they fail, the hub still draws everything else.
 */
class LaunchStatsViewModel(
    private val repository: LaunchStatsRepository
) : ViewModel() {
    private val log = logger()

    private val _model = MutableStateFlow(ViewState<StatsModel?>(data = null, isLoading = true))
    val model: StateFlow<ViewState<StatsModel?>> = _model.asStateFlow()

    /** Launches per day of this year; null until read or when the read failed. */
    private val _days = MutableStateFlow<List<Int>?>(null)
    val days: StateFlow<List<Int>?> = _days.asStateFlow()

    init {
        load(forceRefresh = false)
    }

    fun refresh() = load(forceRefresh = true, userInitiated = true)

    private fun load(forceRefresh: Boolean, userInitiated: Boolean = false) {
        _model.update { it.copy(isLoading = true, isUserInitiated = userInitiated, error = null) }
        val year = statsCurrentYear()
        viewModelScope.launch {
            repository.getLaunchStats(forceRefresh)
                .onSuccess { result ->
                    _model.value = ViewState(
                        data = StatsModel(result.data, year),
                        dataSource = result.source,
                        cacheTimestamp = result.timestamp
                    )
                }
                .onFailure { e ->
                    log.e(e) { "Launch stats failed" }
                    _model.update { it.copy(isLoading = false, isUserInitiated = false, error = e.message ?: "error") }
                }
        }
        viewModelScope.launch {
            repository.getYearDays(year, forceRefresh)
                .onSuccess { _days.value = it.data.counts }
                .onFailure { e -> log.w { "Days of $year failed: ${e.message}" } }
        }
    }

}
