package me.calebjones.spacelaunchnow.ui.testing

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/**
 * Stable, English, never-localised test tags for UI automation (Maestro, Compose tests).
 *
 * Android exposes them as resource ids through `Modifier.testTagsAsResourceIds()` set once at
 * the Compose root (App.kt); iOS maps testTag to accessibility identifiers by itself.
 * Do not rename a value without updating the flows that use it (Tasks#1512).
 */
object TestTags {

    // ---- Settings (main screen) ----------------------------------------------------------
    const val SETTINGS_SCREEN = "settings_screen"
    const val SETTINGS_NOTIFICATIONS_SWITCH = "settings_notifications_switch"
    const val SETTINGS_NOTIFICATIONS_PERMISSION_BUTTON = "settings_notifications_permission_button"
    const val SETTINGS_NOTIFICATIONS_FILTERS_ENTRY = "settings_notifications_filters_entry"
    const val SETTINGS_NOTIFICATIONS_SYSTEM_ENTRY = "settings_notifications_system_entry"
    const val SETTINGS_GO_PREMIUM_ENTRY = "settings_go_premium_entry"

    // ---- Settings > Notification filters -------------------------------------------------
    const val SETTINGS_NOTIFICATIONS_SCREEN = "settings_notifications_screen"
    const val SETTINGS_NOTIFICATIONS_LIST = "settings_notifications_list"
    const val SETTINGS_NOTIFICATIONS_BACK = "settings_notifications_back"
    const val SETTINGS_NOTIFICATIONS_PERMISSION_PROMPT = "settings_notifications_permission_prompt"
    const val SETTINGS_NOTIFICATIONS_ENABLE_BUTTON = "settings_notifications_enable_button"
    const val SETTINGS_NOTIFICATIONS_FOLLOW_ALL = "settings_notifications_follow_all_toggle"
    const val SETTINGS_NOTIFICATIONS_STRICT_MATCHING = "settings_notifications_strict_matching_toggle"
    const val SETTINGS_NOTIFICATIONS_MUTE_STARLINK = "settings_notifications_mute_starlink_toggle"
    const val SETTINGS_NOTIFICATIONS_PREMIUM_PROMPT = "settings_notifications_premium_prompt"
    const val SETTINGS_NOTIFICATIONS_EVENTS = "settings_notifications_events_toggle"
    const val SETTINGS_NOTIFICATIONS_NEWS = "settings_notifications_news_toggle"
    const val SETTINGS_NOTIFICATIONS_ANNOUNCEMENTS = "settings_notifications_announcements_toggle"
    const val SETTINGS_NOTIFICATIONS_NET_CHANGE = "settings_notifications_net_change_toggle"
    const val SETTINGS_NOTIFICATIONS_24H = "settings_notifications_24h_toggle"
    const val SETTINGS_NOTIFICATIONS_1H = "settings_notifications_1h_toggle"
    const val SETTINGS_NOTIFICATIONS_10M = "settings_notifications_10m_toggle"
    const val SETTINGS_NOTIFICATIONS_1M = "settings_notifications_1m_toggle"
    const val SETTINGS_NOTIFICATIONS_WEBCAST_ONLY = "settings_notifications_webcast_only_toggle"
    const val SETTINGS_NOTIFICATIONS_IN_FLIGHT = "settings_notifications_in_flight_toggle"
    const val SETTINGS_NOTIFICATIONS_SUCCESS = "settings_notifications_success_toggle"

    /** One agency checkbox row; [id] is the stable agency id. */
    fun settingsNotificationsAgency(id: Any): String = "settings_notifications_agency_$id"

    /** One location checkbox row; [id] is the stable location id. */
    fun settingsNotificationsLocation(id: Any): String = "settings_notifications_location_$id"

    // ---- Home ------------------------------------------------------------------------------
    const val HOME_NEXT_LAUNCH_CARD = "home_next_launch_card"
    const val HOME_NEXT_LAUNCH_EXPLORE = "home_next_launch_explore"

    // ---- Launch list (ScheduleScreen) -------------------------------------------------------
    const val LAUNCH_LIST_SCREEN = "launch_list_screen"
    const val LAUNCH_LIST_UPCOMING = "launch_list_upcoming"
    const val LAUNCH_LIST_PREVIOUS = "launch_list_previous"
    const val LAUNCH_LIST_TAB_UPCOMING = "launch_list_tab_upcoming"
    const val LAUNCH_LIST_TAB_PREVIOUS = "launch_list_tab_previous"
    const val LAUNCH_LIST_FILTER_BUTTON = "launch_list_filter_button"
    const val LAUNCH_LIST_SEARCH_BUTTON = "launch_list_search_button"

    /** Same tag on every launch row; match the row by its text (launch name) at run time. */
    const val LAUNCH_LIST_ITEM = "launch_list_item"

    // ---- Launch detail ----------------------------------------------------------------------
    const val LAUNCH_DETAIL_SCREEN = "launch_detail_screen"
    const val LAUNCH_DETAIL_SCROLL = "launch_detail_scroll"
    const val LAUNCH_DETAIL_BACK = "launch_detail_back"
    const val LAUNCH_DETAIL_TABS = "launch_detail_tabs"
    const val LAUNCH_DETAIL_TAB_OVERVIEW = "launch_detail_tab_overview"
    const val LAUNCH_DETAIL_TAB_MISSION = "launch_detail_tab_mission"
    const val LAUNCH_DETAIL_TAB_AGENCY = "launch_detail_tab_agency"
    const val LAUNCH_DETAIL_TAB_ROCKET = "launch_detail_tab_rocket"
    const val LAUNCH_DETAIL_TAB_MISSION_CONTENT = "launch_detail_tab_mission_content"
    const val LAUNCH_DETAIL_TAB_AGENCY_CONTENT = "launch_detail_tab_agency_content"
    const val LAUNCH_DETAIL_TAB_ROCKET_CONTENT = "launch_detail_tab_rocket_content"

    // Sections (tagged inside the shared cards, so phone and tablet layouts both get them)
    const val LAUNCH_DETAIL_OVERVIEW_CARD = "launch_detail_overview_card"
    const val LAUNCH_DETAIL_QUICK_STATS = "launch_detail_quick_stats"
    const val LAUNCH_DETAIL_TIMELINE_CARD = "launch_detail_timeline_card"
    const val LAUNCH_DETAIL_UPDATES = "launch_detail_updates"
    const val LAUNCH_DETAIL_EVENTS = "launch_detail_events"
    const val LAUNCH_DETAIL_NEWS = "launch_detail_news"
    const val LAUNCH_DETAIL_VIDEO_CARD = "launch_detail_video_card"
    const val LAUNCH_DETAIL_CREW_CARD = "launch_detail_crew_card"
    const val LAUNCH_DETAIL_MISSION_CARD = "launch_detail_mission_card"
    const val LAUNCH_DETAIL_LOCATION_CARD = "launch_detail_location_card"
    const val LAUNCH_DETAIL_LANDING_CARD = "launch_detail_landing_card"
    const val LAUNCH_DETAIL_SPACECRAFT_CARD = "launch_detail_spacecraft_card"
    const val LAUNCH_DETAIL_AGENCY_CARD = "launch_detail_agency_card"
    const val LAUNCH_DETAIL_AGENCY_STATS = "launch_detail_agency_stats"
    const val LAUNCH_DETAIL_ROCKET_CARD = "launch_detail_rocket_card"
    const val LAUNCH_DETAIL_ROCKET_STATS = "launch_detail_rocket_stats"

    // ---- Paywall (SupportUsScreen, PremiumFeatureGate) ------------------------------------
    const val PAYWALL_SCREEN = "paywall_screen"
    const val PAYWALL_LIST = "paywall_list"
    const val PAYWALL_CLOSE = "paywall_close"
    const val PAYWALL_RESTORE = "paywall_restore"
    const val PAYWALL_ANNUAL_CARD = "paywall_annual_card"
    const val PAYWALL_ANNUAL_PRICE = "paywall_annual_price"
    const val PAYWALL_ANNUAL_BUTTON = "paywall_annual_button"
    const val PAYWALL_MONTHLY_CARD = "paywall_monthly_card"
    const val PAYWALL_MONTHLY_PRICE = "paywall_monthly_price"
    const val PAYWALL_MONTHLY_BUTTON = "paywall_monthly_button"
    const val PAYWALL_LIFETIME_CARD = "paywall_lifetime_card"
    const val PAYWALL_LIFETIME_PRICE = "paywall_lifetime_price"
    const val PAYWALL_LIFETIME_BUTTON = "paywall_lifetime_button"

    // Premium gates that lead to the paywall
    const val PAYWALL_GATE_CARD = "paywall_gate_card"
    const val PAYWALL_GATE_UPGRADE_BUTTON = "paywall_gate_upgrade_button"
    const val PAYWALL_PROMPT_UPGRADE_BUTTON = "paywall_prompt_upgrade_button"
}

/** Adds [tag] when it is not null; otherwise returns the modifier unchanged. */
fun Modifier.testTagOrNone(tag: String?): Modifier = if (tag == null) this else this.testTag(tag)
