//
//  NSEFilterPreferences.swift
//  NotificationServiceExtension
//
//  Filter preferences for the Notification Service Extension.
//  Mirrors the relevant fields from Kotlin NotificationState, read from shared
//  App Group UserDefaults written by NSEPreferenceBridge.kt.
//

import Foundation

/// NSE-local snapshot of notification filter preferences.
/// Loaded from shared App Group UserDefaults written by the Kotlin NSEPreferenceBridge.
struct NSEFilterPreferences {
    let enableNotifications: Bool
    let followAllLaunches: Bool
    let useStrictMatching: Bool
    /// Pre-expanded agency IDs (primary + additionalIds) — use Set.contains() directly.
    let subscribedAgencies: Set<String>
    /// Pre-expanded location IDs (primary + additionalIds) — use Set.contains() directly.
    let subscribedLocations: Set<String>
    /// Broadcast-type per-type toggles (not agency/location filtered).
    let topicEvents: Bool
    let topicFeaturedNews: Bool
    let topicAnnouncements: Bool
    /// True once this device's V5→V6 changeover has completed: it then receives only
    /// server-targeted sends and the NSE must not re-filter them (kill switch aside).
    /// Missing key ⇒ false ⇒ the device is still on the V5 broadcast and the legacy
    /// filter applies — so the gate can only ever be more permissive than today.
    let v6ChangeoverComplete: Bool
    /// Weather line of the pre-launch notices (Tasks#1811). Written by the app from "Include weather",
    /// the Premium state (WEATHER_DETAILS, including the 24 h unlock) and the Units setting.
    /// Missing key ⇒ false ⇒ no weather line, so the notification stays as it is.
    let weatherInclude: Bool
    let weatherPremium: Bool
    let weatherImperial: Bool

    private static let appGroup = "group.me.spacelaunchnow.spacelaunchnow"

    enum Keys {
        static let enableNotifications = "nse_enable_notifications"
        static let followAllLaunches = "nse_follow_all_launches"
        static let useStrictMatching = "nse_use_strict_matching"
        static let subscribedAgencies = "nse_subscribed_agencies"
        static let subscribedLocations = "nse_subscribed_locations"
        static let topicEvents = "nse_topic_events"
        static let topicFeaturedNews = "nse_topic_featured_news"
        static let topicAnnouncements = "nse_topic_announcements"
        static let v6ChangeoverComplete = "nse_v6_changeover_complete"
        static let weatherInclude = "nse_weather_include"
        static let weatherPremium = "nse_weather_premium"
        static let weatherImperial = "nse_weather_imperial"
    }

    /// Load current preferences from shared App Group UserDefaults.
    ///
    /// Fail-closed when keys are missing: `followAllLaunches` defaults to `false` and the
    /// subscription sets default to empty, so the filter suppresses everything rather than
    /// flooding the user with launches it can't evaluate. The Kotlin bridge writes these keys
    /// on every settings change and at app launch (NSEPreferenceBridge.syncToUserDefaults),
    /// so a missing-key state should only occur before the app has ever run.
    static func load() -> NSEFilterPreferences {
        let defaults = UserDefaults(suiteName: appGroup)

        // Bool keys: use object(forKey:) first so we can distinguish missing vs explicit false.
        let enableNotifications: Bool = defaults?.object(forKey: Keys.enableNotifications) != nil
            ? defaults!.bool(forKey: Keys.enableNotifications)
            : true

        // followAllLaunches defaults to FALSE — fail closed when the bridge hasn't written yet,
        // so unevaluable pushes are suppressed rather than shown.
        let followAllLaunches: Bool = defaults?.object(forKey: Keys.followAllLaunches) != nil
            ? defaults!.bool(forKey: Keys.followAllLaunches)
            : false

        let useStrictMatching: Bool = defaults?.object(forKey: Keys.useStrictMatching) != nil
            ? defaults!.bool(forKey: Keys.useStrictMatching)
            : false

        let agencies = Set(defaults?.stringArray(forKey: Keys.subscribedAgencies) ?? [])
        let locations = Set(defaults?.stringArray(forKey: Keys.subscribedLocations) ?? [])

        // Per-type broadcast toggles default to TRUE when missing — these topics are
        // defaultEnabled in Kotlin, so a missing key (app never ran) should not suppress them.
        let topicEvents: Bool = defaults?.object(forKey: Keys.topicEvents) != nil
            ? defaults!.bool(forKey: Keys.topicEvents)
            : true
        let topicFeaturedNews: Bool = defaults?.object(forKey: Keys.topicFeaturedNews) != nil
            ? defaults!.bool(forKey: Keys.topicFeaturedNews)
            : true
        let topicAnnouncements: Bool = defaults?.object(forKey: Keys.topicAnnouncements) != nil
            ? defaults!.bool(forKey: Keys.topicAnnouncements)
            : true

        // Missing ⇒ false: an unwritten key means the app has not reconciled onto V6 topics
        // yet (or never ran), so the legacy filter must stay in force.
        let v6ChangeoverComplete: Bool = defaults?.bool(forKey: Keys.v6ChangeoverComplete) ?? false

        let weatherInclude = defaults?.bool(forKey: Keys.weatherInclude) ?? false
        let weatherPremium = defaults?.bool(forKey: Keys.weatherPremium) ?? false
        let weatherImperial = defaults?.bool(forKey: Keys.weatherImperial) ?? false

        return NSEFilterPreferences(
            enableNotifications: enableNotifications,
            followAllLaunches: followAllLaunches,
            useStrictMatching: useStrictMatching,
            subscribedAgencies: agencies,
            subscribedLocations: locations,
            topicEvents: topicEvents,
            topicFeaturedNews: topicFeaturedNews,
            topicAnnouncements: topicAnnouncements,
            v6ChangeoverComplete: v6ChangeoverComplete,
            weatherInclude: weatherInclude,
            weatherPremium: weatherPremium,
            weatherImperial: weatherImperial
        )
    }
}
