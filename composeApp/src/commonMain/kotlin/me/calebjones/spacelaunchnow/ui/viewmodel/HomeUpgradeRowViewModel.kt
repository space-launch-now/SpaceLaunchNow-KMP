package me.calebjones.spacelaunchnow.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.calebjones.spacelaunchnow.data.repository.RemoteConfigRepository
import me.calebjones.spacelaunchnow.data.repository.SubscriptionRepository
import me.calebjones.spacelaunchnow.data.storage.HomeUpgradeRowPreferences
import me.calebjones.spacelaunchnow.ui.home.components.shouldShowHomeUpgradeRow

/**
 * Decides whether the Home upgrade row shows: the remote flag is on, the user is not
 * premium and has not closed the row. It starts hidden until the flag and the stored close
 * are known, so the row never flashes.
 */
class HomeUpgradeRowViewModel(
    private val remoteConfig: RemoteConfigRepository,
    private val preferences: HomeUpgradeRowPreferences,
    subscriptionRepository: SubscriptionRepository,
) : ViewModel() {

    private val flagEnabled = MutableStateFlow(false)

    val visible: StateFlow<Boolean> = combine(
        flagEnabled,
        subscriptionRepository.state.map { it.isSubscribed },
        preferences.dismissedFlow,
    ) { flag, isPremium, dismissed -> shouldShowHomeUpgradeRow(flag, isPremium, dismissed) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    init {
        viewModelScope.launch { flagEnabled.value = remoteConfig.getHomeUpgradeRowEnabled() }
    }

    /** Hides the row for good. */
    fun dismiss() {
        viewModelScope.launch { preferences.dismiss() }
    }
}
