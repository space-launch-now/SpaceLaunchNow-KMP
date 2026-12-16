package me.calebjones.spacelaunchnow.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.calebjones.spacelaunchnow.analytics.core.AnalyticsManager
import me.calebjones.spacelaunchnow.analytics.events.AnalyticsEvent
import me.calebjones.spacelaunchnow.data.model.NotificationAgency
import me.calebjones.spacelaunchnow.data.model.NotificationLocation
import me.calebjones.spacelaunchnow.data.model.NotificationState
import me.calebjones.spacelaunchnow.data.model.NotificationTopic
import me.calebjones.spacelaunchnow.data.model.PremiumFeature
import me.calebjones.spacelaunchnow.data.model.UnitPreference
import me.calebjones.spacelaunchnow.data.repository.NotificationRepository
import me.calebjones.spacelaunchnow.data.repository.SubscriptionRepository
import me.calebjones.spacelaunchnow.data.storage.AppPreferences
import me.calebjones.spacelaunchnow.util.logging.logger
import org.jetbrains.compose.resources.StringResource
import spacelaunchnow_kmp.composeapp.generated.resources.*

data class SettingsUiState(
    val notificationSettings: NotificationState = NotificationState.DEFAULT,
    val availableAgencies: List<NotificationAgency> = emptyList(),
    val availableLocations: List<NotificationLocation> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val theme: ThemeOption = ThemeOption.Dark,
    val useUtc: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val hideTbdLaunches: Boolean = false,
    val units: UnitPreference = UnitPreference.DEVICE,
    val hasNotificationCustomization: Boolean = false,
    /** "Include weather" of the countdown notices: the switch, and whether this user may turn it on (Premium). */
    val includeWeather: Boolean = true,
    val hasWeatherDetails: Boolean = false,
    val hasCalendarSync: Boolean = false,
    val snackbarMessage: String? = null
)

enum class ThemeOption(val label: StringResource) {
    System(Res.string.settings_theme_option_system),
    Light(Res.string.settings_theme_option_light),
    Dark(Res.string.settings_theme_option_dark)
}

class AppSettingsViewModel(
    private val appPreferences: AppPreferences
) : ViewModel() {

    val themeFlow = appPreferences.themeFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ThemeOption.Dark
    )

    val useUtcFlow = appPreferences.useUtcFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )

    val unitsFlow = appPreferences.unitsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UnitPreference.DEVICE
    )

    val includeWeatherFlow = appPreferences.includeWeatherInNotificationsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = true
    )

    val hideTbdLaunchesFlow = appPreferences.hideTbdLaunchesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )

    suspend fun updateHideTbdLaunches(hide: Boolean) {
        appPreferences.updateHideTbdLaunches(hide)
    }

    suspend fun updateUnits(units: UnitPreference) {
        appPreferences.updateUnits(units)
    }

    suspend fun updateIncludeWeather(include: Boolean) {
        appPreferences.updateIncludeWeatherInNotifications(include)
    }

    suspend fun updateTheme(theme: ThemeOption) {
        appPreferences.updateTheme(theme)
    }

    suspend fun updateUseUtc(useUtc: Boolean) {
        appPreferences.updateUseUtc(useUtc)
    }
}

class SettingsViewModel(
    private val notificationRepository: NotificationRepository,
    private val appSettingsViewModel: AppSettingsViewModel,
    private val subscriptionRepository: SubscriptionRepository,
    private val analyticsManager: AnalyticsManager
) : ViewModel() {
    private val log = logger()

    // Separate state flows for available options
    private val _availableAgencies = MutableStateFlow<List<NotificationAgency>>(emptyList())
    private val _availableLocations = MutableStateFlow<List<NotificationLocation>>(emptyList())

    // Premium feature state
    private val _hasNotificationCustomization = MutableStateFlow(false)
    val hasNotificationCustomization: StateFlow<Boolean> =
        _hasNotificationCustomization.asStateFlow()
    
    private val _hasWeatherDetails = MutableStateFlow(false)

    private val _hasCalendarSync = MutableStateFlow(false)
    val hasCalendarSync: StateFlow<Boolean> = _hasCalendarSync.asStateFlow()
    
    // Snackbar message state
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // Reactive state flow that updates when agencies/locations are loaded
    val uiState: StateFlow<SettingsUiState> = combine(
        notificationRepository.state,
        _availableAgencies,
        _availableLocations,
        appSettingsViewModel.themeFlow,
        appSettingsViewModel.useUtcFlow,
        appSettingsViewModel.hideTbdLaunchesFlow,
        _hasNotificationCustomization,
        _hasCalendarSync,
        _snackbarMessage,
        appSettingsViewModel.unitsFlow,
        appSettingsViewModel.includeWeatherFlow,
        _hasWeatherDetails
    ) { flows ->
        val notificationState = flows[0] as NotificationState
        val agencies = flows[1] as List<NotificationAgency>
        val locations = flows[2] as List<NotificationLocation>
        val theme = flows[3] as ThemeOption
        val useUtc = flows[4] as Boolean
        val hideTbdLaunches = flows[5] as Boolean
        val hasNotificationCustomization = flows[6] as Boolean
        val hasCalendarSync = flows[7] as Boolean
        val snackbarMessage = flows[8] as String?
        val units = flows[9] as UnitPreference
        val includeWeather = flows[10] as Boolean
        val hasWeatherDetails = flows[11] as Boolean

        SettingsUiState(
            notificationSettings = notificationState,
            availableAgencies = agencies,
            availableLocations = locations,
            notificationsEnabled = notificationState.enableNotifications,
            isLoading = notificationState.isLoading,
            errorMessage = notificationState.lastError,
            theme = theme,
            useUtc = useUtc,
            hideTbdLaunches = hideTbdLaunches,
            units = units,
            hasNotificationCustomization = hasNotificationCustomization,
            includeWeather = includeWeather,
            hasWeatherDetails = hasWeatherDetails,
            hasCalendarSync = hasCalendarSync,
            snackbarMessage = snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly, // Load immediately to avoid UI flicker
        initialValue = SettingsUiState()
    )

    init {
        loadAvailableOptions()

        // Collect subscription state and update premium features following ThemeCustomizationViewModel pattern
        viewModelScope.launch {
            subscriptionRepository.state.collect { subscriptionState ->
                _hasNotificationCustomization.value =
                    subscriptionRepository.hasFeature(PremiumFeature.NOTIFICATION_CUSTOMIZATION)
                _hasWeatherDetails.value =
                    subscriptionRepository.hasFeature(PremiumFeature.WEATHER_DETAILS)
                _hasCalendarSync.value =
                    subscriptionRepository.hasFeature(PremiumFeature.CAL_SYNC)
            }
        }
    }

    private fun loadAvailableOptions() {
        viewModelScope.launch {
            try {
                val agencies = notificationRepository.getAvailableAgencies()
                val locations = notificationRepository.getAvailableLocations()

                _availableAgencies.value = agencies
                _availableLocations.value = locations

                log.i { "Loaded ${agencies.size} agencies and ${locations.size} locations" }
            } catch (e: Exception) {
                log.e(e) { "Failed to load available agencies/locations" }
            }
        }
    }

    // Simple delegation methods - no complex logic, just state updates

    fun updateNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            try {
                if (enabled) {
                    val hasPermission = notificationRepository.requestNotificationPermission()
                    if (!hasPermission) {
                        log.w { "Notification permission denied" }
                        return@launch
                    }
                }
                notificationRepository.setNotificationsEnabled(enabled)
            } catch (e: Exception) {
                log.e(e) { "Failed to update notifications enabled" }
            }
        }
    }

    fun updateFollowAllLaunches(enabled: Boolean) {
        viewModelScope.launch {
            notificationRepository.setFollowAllLaunches(enabled)
        }
    }

    fun updateStrictMatching(enabled: Boolean) {
        viewModelScope.launch {
            notificationRepository.setUseStrictMatching(enabled)
        }
    }

    fun toggleAgencySubscription(agency: NotificationAgency) {
        val currentState = uiState.value.notificationSettings
        val isCurrentlyEnabled = currentState.isAgencyEnabled(agency)
        
        // Check if trying to disable the last agency
        if (isCurrentlyEnabled && currentState.subscribedAgencies.size == 1) {
            _snackbarMessage.value = "At least one agency must be selected"
            return
        }

        viewModelScope.launch {
            notificationRepository.setAgencyEnabled(agency, !isCurrentlyEnabled)
        }
    }

    fun toggleLocationSubscription(location: NotificationLocation) {
        val currentState = uiState.value.notificationSettings
        val isCurrentlyEnabled = currentState.isLocationEnabled(location)
        
        // Check if trying to disable the last location
        if (isCurrentlyEnabled && currentState.subscribedLocations.size == 1) {
            _snackbarMessage.value = "At least one location must be selected"
            return
        }

        viewModelScope.launch {
            notificationRepository.setLocationEnabled(location, !isCurrentlyEnabled)
        }
    }

    // Topic update methods
    fun updateTopic(topic: NotificationTopic, enabled: Boolean) {
        analyticsManager.track(
            AnalyticsEvent.NotificationSettingChanged(type = topic.name, enabled = enabled)
        )
        viewModelScope.launch {
            notificationRepository.setTopicEnabled(topic, enabled)
        }
    }

    /**
     * Mute routine Starlink launch notifications (failure sends still deliver —
     * enforced server-side via the v6 starlinkMuted opt-out topic).
     * Premium-gated like the other notification customization toggles.
     */
    fun toggleMuteStarlink() {
        if (!_hasNotificationCustomization.value) return
        val enabled = !uiState.value.notificationSettings.muteStarlink
        analyticsManager.track(
            AnalyticsEvent.NotificationSettingChanged(type = "starlink_mute", enabled = enabled)
        )
        analyticsManager.setUserProperty("starlink_muted", enabled.toString())
        viewModelScope.launch {
            notificationRepository.setMuteStarlink(enabled)
        }
    }
    
    // Snackbar message management
    fun clearSnackbarMessage() {
        _snackbarMessage.value = null
    }

    // V6 note: there is no explicit save step. Every filter mutation applies immediately
    // and the repository queues a debounced FCM reconcile (AutoReconcileTrigger), so
    // subscriptions follow settings the same way the rest of the app's toggles behave.

    // Convenience methods for backward compatibility with UI
    fun updateEventNotifications(enabled: Boolean) = updateTopic(NotificationTopic.EVENTS, enabled)
    fun updateFeaturedNews(enabled: Boolean) = updateTopic(NotificationTopic.FEATURED_NEWS, enabled)
    fun updateAnnouncements(enabled: Boolean) = updateTopic(NotificationTopic.ANNOUNCEMENTS, enabled)
    fun updateNetstampChanged(enabled: Boolean) =
        updateTopic(NotificationTopic.NETSTAMP_CHANGED, enabled)

    fun updateWebcastOnly(enabled: Boolean) = updateTopic(NotificationTopic.WEBCAST_ONLY, enabled)
    fun updateTwentyFourHour(enabled: Boolean) =
        updateTopic(NotificationTopic.TWENTY_FOUR_HOUR, enabled)

    fun updateOneHour(enabled: Boolean) = updateTopic(NotificationTopic.ONE_HOUR, enabled)
    fun updateTenMinutes(enabled: Boolean) = updateTopic(NotificationTopic.TEN_MINUTES, enabled)
    fun updateOneMinute(enabled: Boolean) = updateTopic(NotificationTopic.ONE_MINUTE, enabled)
    fun updateInFlight(enabled: Boolean) = updateTopic(NotificationTopic.IN_FLIGHT, enabled)
    fun updateSuccess(enabled: Boolean) = updateTopic(NotificationTopic.SUCCESS, enabled)

    // App settings delegation
    fun updateTheme(theme: ThemeOption) {
        analyticsManager.track(AnalyticsEvent.ThemeChanged(theme = theme.name))
        viewModelScope.launch {
            try {
                appSettingsViewModel.updateTheme(theme)
            } catch (e: Exception) {
                log.e(e) { "Failed to update theme" }
            }
        }
    }

    fun updateUseUtc(useUtc: Boolean) {
        viewModelScope.launch {
            try {
                appSettingsViewModel.updateUseUtc(useUtc)
            } catch (e: Exception) {
                log.e(e) { "Failed to update UTC setting" }
            }
        }
    }

    fun updateUnits(units: UnitPreference) {
        viewModelScope.launch {
            try {
                appSettingsViewModel.updateUnits(units)
            } catch (e: Exception) {
                log.e(e) { "Failed to update units setting" }
            }
        }
    }

    fun updateIncludeWeather(include: Boolean) {
        viewModelScope.launch {
            try {
                appSettingsViewModel.updateIncludeWeather(include)
            } catch (e: Exception) {
                log.e(e) { "Failed to update include weather setting" }
            }
        }
    }

    fun updateHideTbdLaunches(hide: Boolean) {
        viewModelScope.launch {
            try {
                appSettingsViewModel.updateHideTbdLaunches(hide)
            } catch (e: Exception) {
                log.e(e) { "Failed to update hide TBD launches" }
            }
        }
    }

    fun requestNotificationPermission() {
        viewModelScope.launch {
            try {
                val hasPermission = notificationRepository.requestNotificationPermission()
                if (!hasPermission) {
                    log.w { "Notification permission denied or not available" }
                }
            } catch (e: Exception) {
                log.e(e) { "Failed to request notification permission" }
            }
        }
    }

    fun clearError() {
        // Errors are now handled in the repository state
        // UI will automatically reflect when error is cleared
    }

    // For backward compatibility with existing UI components
    suspend fun getAvailableAgencies(): List<NotificationAgency> {
        return notificationRepository.getAvailableAgencies()
    }

    suspend fun getAvailableLocations(): List<NotificationLocation> {
        return notificationRepository.getAvailableLocations()
    }
}