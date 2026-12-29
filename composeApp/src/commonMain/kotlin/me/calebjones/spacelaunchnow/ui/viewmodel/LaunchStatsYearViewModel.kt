package me.calebjones.spacelaunchnow.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.calebjones.spacelaunchnow.data.repository.LaunchStatsRepository
import me.calebjones.spacelaunchnow.domain.model.Launch
import me.calebjones.spacelaunchnow.domain.stats.StatsModel
import me.calebjones.spacelaunchnow.util.logging.logger

/** The launches of a year (or one month of it), loaded a page at a time. */
data class YearLaunchesState(
    val month: Int? = null,
    val launches: List<Launch> = emptyList(),
    val count: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null
) {
    val hasMore: Boolean get() = launches.size < count
}

/**
 * One year of launch statistics (Tasks#2318): the snapshot, the year's daily counts and its
 * launches. [load] switches year in place, so the strip and the previous and next links need no
 * new screen.
 */
class LaunchStatsYearViewModel(
    private val repository: LaunchStatsRepository
) : ViewModel() {
    private val log = logger()

    private val _year = MutableStateFlow<Int?>(null)
    val year: StateFlow<Int?> = _year.asStateFlow()

    private val _model = MutableStateFlow(ViewState<StatsModel?>(data = null, isLoading = true))
    val model: StateFlow<ViewState<StatsModel?>> = _model.asStateFlow()

    private val _days = MutableStateFlow<List<Int>?>(null)
    val days: StateFlow<List<Int>?> = _days.asStateFlow()

    private val _crewed = MutableStateFlow<Set<Int>>(emptySet())

    /** The days of the year (0 is 1 January) with a crewed launch. */
    val crewed: StateFlow<Set<Int>> = _crewed.asStateFlow()

    private val _launches = MutableStateFlow(YearLaunchesState())
    val launches: StateFlow<YearLaunchesState> = _launches.asStateFlow()

    private var daysJob: Job? = null
    private var launchesJob: Job? = null

    /** Shows [year]. A second call with the same year does nothing unless [forceRefresh]. */
    fun load(year: Int, forceRefresh: Boolean = false) {
        if (_year.value == year && !forceRefresh) return
        _year.value = year
        if (_model.value.data == null || forceRefresh) loadModel(forceRefresh)
        daysJob?.cancel()
        _days.value = null
        _crewed.value = emptySet()
        daysJob = viewModelScope.launch {
            repository.getYearDays(year, forceRefresh)
                .onSuccess { if (_year.value == year) _days.value = it.data.counts }
                .onFailure { e -> log.w { "Days of $year failed: ${e.message}" } }
            repository.getYearCrewedDays(year, forceRefresh)
                .onSuccess { if (_year.value == year) _crewed.value = it }
                .onFailure { e -> log.w { "Crewed days of $year failed: ${e.message}" } }
        }
        loadLaunches(year, month = null, forceRefresh = forceRefresh)
    }

    fun refresh() {
        _year.value?.let { load(it, forceRefresh = true) }
    }

    /** Filters the list to [month] (1 to 12), or the whole year for null. The same month again retries a failed list. */
    fun selectMonth(month: Int?) {
        val year = _year.value ?: return
        if (month == _launches.value.month && _launches.value.error == null) return
        loadLaunches(year, month, forceRefresh = false)
    }

    fun loadMore() {
        val year = _year.value ?: return
        val state = _launches.value
        if (state.isLoading || !state.hasMore) return
        _launches.update { it.copy(isLoading = true, error = null) }
        launchesJob = viewModelScope.launch {
            repository.getYearLaunches(year, state.month, offset = state.launches.size, limit = MORE_ROWS)
                .onSuccess { page ->
                    _launches.update { it.copy(launches = it.launches + page.results, count = page.count, isLoading = false) }
                }
                .onFailure { e -> _launches.update { it.copy(isLoading = false, error = e.message ?: "error") } }
        }
    }

    private fun loadModel(forceRefresh: Boolean) {
        _model.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            repository.getLaunchStats(forceRefresh)
                .onSuccess { result ->
                    _model.value = ViewState(StatsModel(result.data, statsCurrentYear()), dataSource = result.source, cacheTimestamp = result.timestamp)
                }
                .onFailure { e ->
                    log.e(e) { "Launch stats failed" }
                    _model.update { it.copy(isLoading = false, error = e.message ?: "error") }
                }
        }
    }

    private fun loadLaunches(year: Int, month: Int?, forceRefresh: Boolean) {
        launchesJob?.cancel()
        _launches.value = YearLaunchesState(month = month, isLoading = true)
        launchesJob = viewModelScope.launch {
            repository.getYearLaunches(year, month, offset = 0, limit = FIRST_ROWS, forceRefresh = forceRefresh)
                .onSuccess { page -> _launches.value = YearLaunchesState(month, page.results, page.count) }
                .onFailure { e ->
                    log.w { "Launches of $year/$month failed: ${e.message}" }
                    _launches.value = YearLaunchesState(month = month, error = e.message ?: "error")
                }
        }
    }

    private companion object {
        const val FIRST_ROWS = 20
        const val MORE_ROWS = 30
    }
}
