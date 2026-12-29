package me.calebjones.spacelaunchnow.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import me.calebjones.spacelaunchnow.data.repository.LaunchStatsRepository
import me.calebjones.spacelaunchnow.domain.model.stats.YearDays
import me.calebjones.spacelaunchnow.domain.stats.StatsModel
import me.calebjones.spacelaunchnow.util.logging.logger
import kotlin.time.Clock

/** The current year in UTC, the year the statistics count in. */
internal fun statsCurrentYear(clock: Clock = Clock.System): Int = clock.now().toLocalDateTime(TimeZone.UTC).year

/**
 * The launch statistics hub (Tasks#2318): the all-years snapshot.
 */
class LaunchStatsViewModel(
    private val repository: LaunchStatsRepository
) : ViewModel() {
    private val log = logger()

    private val _model = MutableStateFlow(ViewState<StatsModel?>(data = null, isLoading = true))
    val model: StateFlow<ViewState<StatsModel?>> = _model.asStateFlow()

    private val _days = MutableStateFlow<YearDays?>(null)

    /** The launches a day of the year the hub panel shows, or null while they load. */
    val days: StateFlow<YearDays?> = _days.asStateFlow()

    private var daysJob: Job? = null

    init {
        load(forceRefresh = false)
    }

    fun refresh() {
        load(forceRefresh = true, userInitiated = true)
        _days.value?.year?.let { loadDays(it, forceRefresh = true) }
    }

    /** Loads the day counts of [year], the year the hub panel shows. The same year again does nothing. */
    fun showYear(year: Int) {
        if (_days.value?.year == year || daysJob?.isActive == true && pendingYear == year) return
        loadDays(year, forceRefresh = false)
    }

    private var pendingYear: Int? = null

    private fun loadDays(year: Int, forceRefresh: Boolean) {
        daysJob?.cancel()
        pendingYear = year
        if (_days.value?.year != year) _days.value = null
        daysJob = viewModelScope.launch {
            repository.getYearDays(year, forceRefresh)
                .onSuccess { _days.value = it.data }
                .onFailure { e -> log.w { "Days of $year failed: ${e.message}" } }
            repository.getYearCrewedDays(year, forceRefresh)
                .onSuccess { crewed -> _days.value?.takeIf { it.year == year }?.let { _days.value = it.copy(crewed = crewed) } }
                .onFailure { e -> log.w { "Crewed days of $year failed: ${e.message}" } }
        }
    }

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
    }

}
