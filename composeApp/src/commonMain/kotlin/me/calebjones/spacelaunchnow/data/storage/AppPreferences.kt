package me.calebjones.spacelaunchnow.data.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import me.calebjones.spacelaunchnow.data.model.UnitPreference
import me.calebjones.spacelaunchnow.ui.newsevents.NewsEventsFilterState
import me.calebjones.spacelaunchnow.ui.schedule.ScheduleFilterState
import me.calebjones.spacelaunchnow.ui.viewmodel.ThemeOption

class AppPreferences(private val dataStore: DataStore<Preferences>) {

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private val THEME_OPTION = stringPreferencesKey("theme_option")
        private val USE_UTC = booleanPreferencesKey("use_utc")
        private val HIDE_TBD_LAUNCHES = booleanPreferencesKey("hide_tbd_launches")
        private val UNITS = stringPreferencesKey("units")
        private val INCLUDE_WEATHER_IN_NOTIFICATIONS = booleanPreferencesKey("include_weather_in_notifications")

        // Premium theme customization
        private val CUSTOM_PRIMARY_COLOR = longPreferencesKey("custom_primary_color")
        private val CUSTOM_SECONDARY_COLOR = longPreferencesKey("custom_secondary_color")
        private val PALETTE_STYLE = stringPreferencesKey("palette_style")

        // Debug menu unlock (for release builds)
        private val DEBUG_MENU_UNLOCKED = booleanPreferencesKey("debug_menu_unlocked")

        // Debug: Short cache TTL for testing cache expiration
        private val DEBUG_SHORT_CACHE_TTL = booleanPreferencesKey("debug_short_cache_ttl")

        // Beta warning dialog shown flag
        private val BETA_WARNING_SHOWN = booleanPreferencesKey("beta_warning_shown")

        // Onboarding completed flag (replaces BETA_WARNING_SHOWN for new installs)
        private val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")

        // Versioned paywall-onboarding gate — new key ensures ALL existing users see the
        // onboarding paywall at least once after this version ships.
        private val ONBOARDING_PAYWALL_V1_SHOWN = booleanPreferencesKey("onboarding_paywall_v1_shown")

        // Day-7 win-back sheet: when the user dismissed the onboarding paywall (epoch ms), and
        // whether the sheet was already shown. Both are written once and never reset.
        private val ONBOARDING_PAYWALL_DISMISSED_AT_MS = longPreferencesKey("onboarding_paywall_dismissed_at_ms")
        private val WINBACK_SHEET_SHOWN = booleanPreferencesKey("winback_sheet_shown")
        // Id of the last holiday-offer campaign whose sheet was shown (a new campaign id shows again)
        private val HOLIDAY_OFFER_SHOWN_CAMPAIGN_ID = stringPreferencesKey("holiday_offer_shown_campaign_id")

        // Live onboarding (feature preview carousel) completed flag
        private val LIVE_ONBOARDING_COMPLETED = booleanPreferencesKey("live_onboarding_completed")

        // Onboarding A/B variant actually shown to this install ("control"/"short") — sticky once set
        private val ONBOARDING_VARIANT = stringPreferencesKey("onboarding_variant")

        // Interstitial pacing: detail-view visit count and last show time (epoch ms)
        private val ADS_INTERSTITIAL_VISIT_COUNT = intPreferencesKey("ads_interstitial_visit_count")
        private val ADS_INTERSTITIAL_LAST_SHOWN_MS = longPreferencesKey("ads_interstitial_last_shown_ms")

        // Initial pre-warm completed flag — ensures Tier 2 cache pre-warm only runs on first launch
        private val INITIAL_PREWARM_COMPLETED = booleanPreferencesKey("initial_prewarm_completed")

        // Schedule filter state
        private val SCHEDULE_FILTER_STATE = stringPreferencesKey("schedule_filter_state")

        // News & Events filter state
        private val NEWS_EVENTS_FILTER_STATE = stringPreferencesKey("news_events_filter_state")

        // App rating preferences
        private val APP_LAUNCH_COUNT = longPreferencesKey("app_launch_count")
        private val LAST_RATING_PROMPT_DATE = longPreferencesKey("last_rating_prompt_date")
        private val RATING_DIALOG_SHOWN_COUNT = longPreferencesKey("rating_dialog_shown_count")
        private val USER_HAS_RATED = booleanPreferencesKey("user_has_rated")
        private val USER_GAVE_FEEDBACK = booleanPreferencesKey("user_gave_feedback")
        // Migration: clears corrupt cooldown state written by the dual-instance bug
        private val RATING_V2_MIGRATED = booleanPreferencesKey("rating_v2_migrated")
    }

    val themeFlow: Flow<ThemeOption> = dataStore.data.map { preferences ->
        val themeString = preferences[THEME_OPTION] ?: ThemeOption.Dark.name
        ThemeOption.entries.firstOrNull { it.name == themeString } ?: ThemeOption.Dark
    }

    val useUtcFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[USE_UTC] ?: false
    }

    /** Settings, General, Units. Device default until the user picks one. */
    val unitsFlow: Flow<UnitPreference> = dataStore.data.map { preferences ->
        UnitPreference.fromStored(preferences[UNITS])
    }

    /** Settings, Notifications, Countdown Notifications, "Include weather". On until the user turns it off. */
    val includeWeatherInNotificationsFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[INCLUDE_WEATHER_IN_NOTIFICATIONS] ?: true
    }

    val hideTbdLaunchesFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[HIDE_TBD_LAUNCHES] ?: false
    }

    val customPrimaryColorFlow: Flow<Long?> = dataStore.data.map { preferences ->
        preferences[CUSTOM_PRIMARY_COLOR]
    }

    val customSecondaryColorFlow: Flow<Long?> = dataStore.data.map { preferences ->
        preferences[CUSTOM_SECONDARY_COLOR]
    }

    val paletteStyleFlow: Flow<String?> = dataStore.data.map { preferences ->
        preferences[PALETTE_STYLE]
    }

    suspend fun updateTheme(theme: ThemeOption) {
        dataStore.edit { preferences ->
            preferences[THEME_OPTION] = theme.name
        }
    }

    suspend fun updateUseUtc(useUtc: Boolean) {
        dataStore.edit { preferences ->
            preferences[USE_UTC] = useUtc
        }
    }

    suspend fun updateUnits(units: UnitPreference) {
        dataStore.edit { preferences ->
            preferences[UNITS] = units.name
        }
    }

    suspend fun updateIncludeWeatherInNotifications(include: Boolean) {
        dataStore.edit { preferences ->
            preferences[INCLUDE_WEATHER_IN_NOTIFICATIONS] = include
        }
    }

    suspend fun updateHideTbdLaunches(hideTbd: Boolean) {
        dataStore.edit { preferences ->
            preferences[HIDE_TBD_LAUNCHES] = hideTbd
        }
    }

    suspend fun getTheme(): ThemeOption {
        val themeString = dataStore.data.map { it[THEME_OPTION] }.first() ?: ThemeOption.Dark.name
        return ThemeOption.entries.firstOrNull { it.name == themeString } ?: ThemeOption.Dark
    }

    suspend fun getUseUtc(): Boolean {
        return dataStore.data.map { it[USE_UTC] }.first() ?: false
    }

    suspend fun getHideTbdLaunches(): Boolean {
        return dataStore.data.map { it[HIDE_TBD_LAUNCHES] }.first() ?: false
    }

    // Debug menu unlock methods
    val debugMenuUnlockedFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[DEBUG_MENU_UNLOCKED] ?: false
    }

    suspend fun setDebugMenuUnlocked(unlocked: Boolean) {
        dataStore.edit { preferences ->
            preferences[DEBUG_MENU_UNLOCKED] = unlocked
        }
    }

    suspend fun isDebugMenuUnlocked(): Boolean {
        return dataStore.data.map { it[DEBUG_MENU_UNLOCKED] }.first() ?: false
    }

    // Debug short cache TTL methods
    val debugShortCacheTtlFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[DEBUG_SHORT_CACHE_TTL] ?: false
    }

    suspend fun setDebugShortCacheTtl(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[DEBUG_SHORT_CACHE_TTL] = enabled
        }
    }

    suspend fun isDebugShortCacheTtlEnabled(): Boolean {
        return dataStore.data.map { it[DEBUG_SHORT_CACHE_TTL] }.first() ?: false
    }

    // Beta warning dialog methods
    val betaWarningShownFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[BETA_WARNING_SHOWN] ?: false
    }

    suspend fun setBetaWarningShown(shown: Boolean) {
        dataStore.edit { preferences ->
            preferences[BETA_WARNING_SHOWN] = shown
        }
    }

    suspend fun isBetaWarningShown(): Boolean {
        return dataStore.data.map { it[BETA_WARNING_SHOWN] }.first() ?: false
    }

    // Onboarding completed methods
    val onboardingCompletedFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[ONBOARDING_COMPLETED] ?: false
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { preferences ->
            preferences[ONBOARDING_COMPLETED] = completed
        }
    }

    // Versioned paywall onboarding gate methods
    val onboardingPaywallV1ShownFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[ONBOARDING_PAYWALL_V1_SHOWN] ?: false
    }

    suspend fun setOnboardingPaywallV1Shown(shown: Boolean) {
        dataStore.edit { preferences ->
            preferences[ONBOARDING_PAYWALL_V1_SHOWN] = shown
        }
    }

    // Day-7 win-back sheet methods
    suspend fun getOnboardingPaywallDismissedAtMs(): Long? =
        dataStore.data.map { it[ONBOARDING_PAYWALL_DISMISSED_AT_MS] }.first()

    /** Records the first dismissal only; a later call never moves the date. */
    suspend fun markOnboardingPaywallDismissed(nowMs: Long) {
        dataStore.edit { preferences ->
            if (preferences[ONBOARDING_PAYWALL_DISMISSED_AT_MS] == null) {
                preferences[ONBOARDING_PAYWALL_DISMISSED_AT_MS] = nowMs
            }
        }
    }

    suspend fun isWinbackSheetShown(): Boolean =
        dataStore.data.map { it[WINBACK_SHEET_SHOWN] }.first() ?: false

    suspend fun markWinbackSheetShown() {
        dataStore.edit { preferences -> preferences[WINBACK_SHEET_SHOWN] = true }
    }

    suspend fun getHolidayOfferShownCampaignId(): String? =
        dataStore.data.map { it[HOLIDAY_OFFER_SHOWN_CAMPAIGN_ID] }.first()

    suspend fun markHolidayOfferShown(campaignId: String) {
        dataStore.edit { preferences -> preferences[HOLIDAY_OFFER_SHOWN_CAMPAIGN_ID] = campaignId }
    }

    // Live onboarding completed methods
    val liveOnboardingCompletedFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[LIVE_ONBOARDING_COMPLETED] ?: false
    }

    suspend fun setLiveOnboardingCompleted(completed: Boolean) {
        dataStore.edit { preferences ->
            preferences[LIVE_ONBOARDING_COMPLETED] = completed
        }
    }

    val onboardingVariantFlow: Flow<String?> = dataStore.data.map { preferences ->
        preferences[ONBOARDING_VARIANT]
    }

    suspend fun setOnboardingVariant(variant: String) {
        dataStore.edit { preferences -> preferences[ONBOARDING_VARIANT] = variant }
    }

    // Interstitial pacing methods
    suspend fun getInterstitialVisitCount(): Int =
        dataStore.data.map { it[ADS_INTERSTITIAL_VISIT_COUNT] }.first() ?: 0

    suspend fun getInterstitialLastShownMs(): Long =
        dataStore.data.map { it[ADS_INTERSTITIAL_LAST_SHOWN_MS] }.first() ?: 0L

    suspend fun setInterstitialState(visitCount: Int, lastShownAtMs: Long) {
        dataStore.edit { preferences ->
            preferences[ADS_INTERSTITIAL_VISIT_COUNT] = visitCount
            preferences[ADS_INTERSTITIAL_LAST_SHOWN_MS] = lastShownAtMs
        }
    }

    // Initial pre-warm flag methods
    val initialPrewarmCompletedFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[INITIAL_PREWARM_COMPLETED] ?: false
    }

    suspend fun setInitialPrewarmCompleted() {
        dataStore.edit { preferences ->
            preferences[INITIAL_PREWARM_COMPLETED] = true
        }
    }

    // Schedule filter state methods
    val scheduleFilterStateFlow: Flow<ScheduleFilterState> = dataStore.data.map { preferences ->
        val jsonString = preferences[SCHEDULE_FILTER_STATE]
        if (jsonString != null) {
            try {
                json.decodeFromString<ScheduleFilterState>(jsonString)
            } catch (e: Exception) {
                ScheduleFilterState() // Return default if deserialization fails
            }
        } else {
            ScheduleFilterState() // Return default if no saved state
        }
    }

    suspend fun updateScheduleFilterState(state: ScheduleFilterState) {
        dataStore.edit { preferences ->
            val jsonString = json.encodeToString(state)
            preferences[SCHEDULE_FILTER_STATE] = jsonString
        }
    }

    suspend fun getScheduleFilterState(): ScheduleFilterState {
        val jsonString = dataStore.data.map { it[SCHEDULE_FILTER_STATE] }.first()
        return if (jsonString != null) {
            try {
                json.decodeFromString<ScheduleFilterState>(jsonString)
            } catch (e: Exception) {
                ScheduleFilterState()
            }
        } else {
            ScheduleFilterState()
        }
    }

    // News & Events filter state methods
    val newsEventsFilterStateFlow: Flow<NewsEventsFilterState> = dataStore.data.map { preferences ->
        val jsonString = preferences[NEWS_EVENTS_FILTER_STATE]
        if (jsonString != null) {
            try {
                json.decodeFromString<NewsEventsFilterState>(jsonString)
            } catch (e: Exception) {
                NewsEventsFilterState()
            }
        } else {
            NewsEventsFilterState()
        }
    }

    suspend fun updateNewsEventsFilterState(state: NewsEventsFilterState) {
        dataStore.edit { preferences ->
            val jsonString = json.encodeToString(state)
            preferences[NEWS_EVENTS_FILTER_STATE] = jsonString
        }
    }

    suspend fun getNewsEventsFilterState(): NewsEventsFilterState {
        val jsonString = dataStore.data.map { it[NEWS_EVENTS_FILTER_STATE] }.first()
        return if (jsonString != null) {
            try {
                json.decodeFromString<NewsEventsFilterState>(jsonString)
            } catch (e: Exception) {
                NewsEventsFilterState()
            }
        } else {
            NewsEventsFilterState()
        }
    }

    // App rating methods
    val appLaunchCountFlow: Flow<Long> = dataStore.data.map { preferences ->
        preferences[APP_LAUNCH_COUNT] ?: 0L
    }

    suspend fun incrementLaunchCount() {
        dataStore.edit { preferences ->
            val currentCount = preferences[APP_LAUNCH_COUNT] ?: 0L
            preferences[APP_LAUNCH_COUNT] = currentCount + 1
        }
    }

    suspend fun getAppLaunchCount(): Long {
        return dataStore.data.map { it[APP_LAUNCH_COUNT] }.first() ?: 0L
    }

    val lastRatingPromptDateFlow: Flow<Long?> = dataStore.data.map { preferences ->
        preferences[LAST_RATING_PROMPT_DATE]
    }

    suspend fun updateLastRatingPromptDate(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[LAST_RATING_PROMPT_DATE] = timestamp
        }
    }

    suspend fun getLastRatingPromptDate(): Long? {
        return dataStore.data.map { it[LAST_RATING_PROMPT_DATE] }.first()
    }

    val ratingDialogShownCountFlow: Flow<Long> = dataStore.data.map { preferences ->
        preferences[RATING_DIALOG_SHOWN_COUNT] ?: 0L
    }

    suspend fun incrementRatingDialogShownCount() {
        dataStore.edit { preferences ->
            val currentCount = preferences[RATING_DIALOG_SHOWN_COUNT] ?: 0L
            preferences[RATING_DIALOG_SHOWN_COUNT] = currentCount + 1
        }
    }

    suspend fun getRatingDialogShownCount(): Long {
        return dataStore.data.map { it[RATING_DIALOG_SHOWN_COUNT] }.first() ?: 0L
    }

    val userHasRatedFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[USER_HAS_RATED] ?: false
    }

    suspend fun setUserHasRated(hasRated: Boolean) {
        dataStore.edit { preferences ->
            preferences[USER_HAS_RATED] = hasRated
        }
    }

    suspend fun hasUserRated(): Boolean {
        return dataStore.data.map { it[USER_HAS_RATED] }.first() ?: false
    }

    val userGaveFeedbackFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[USER_GAVE_FEEDBACK] ?: false
    }

    suspend fun setUserGaveFeedback(gaveFeedback: Boolean) {
        dataStore.edit { preferences ->
            preferences[USER_GAVE_FEEDBACK] = gaveFeedback
        }
    }

    suspend fun hasUserGivenFeedback(): Boolean {
        return dataStore.data.map { it[USER_GAVE_FEEDBACK] }.first() ?: false
    }

    /**
     * One-time migration to recover users silently blocked by the dual-instance bug.
     * Clears `last_rating_prompt_date` and `rating_dialog_shown_count` for users who
     * never actually saw the dialog (i.e. they have not given feedback and have not rated).
     * Safe to call repeatedly — the `rating_v2_migrated` flag prevents re-running.
     */
    suspend fun applyRatingV2Migration() {
        val alreadyMigrated = dataStore.data.map { it[RATING_V2_MIGRATED] }.first() ?: false
        if (alreadyMigrated) return

        val hasRated = dataStore.data.map { it[USER_HAS_RATED] }.first() ?: false
        val gaveFeedback = dataStore.data.map { it[USER_GAVE_FEEDBACK] }.first() ?: false

        // Only reset state for users who never genuinely engaged with the dialog
        if (!hasRated && !gaveFeedback) {
            dataStore.edit { preferences ->
                preferences.remove(LAST_RATING_PROMPT_DATE)
                preferences[RATING_DIALOG_SHOWN_COUNT] = 0L
                preferences[RATING_V2_MIGRATED] = true
            }
        } else {
            dataStore.edit { preferences ->
                preferences[RATING_V2_MIGRATED] = true
            }
        }
    }
}