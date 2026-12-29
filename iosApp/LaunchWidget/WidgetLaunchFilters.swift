// WidgetLaunchFilters.swift
// LaunchWidget
//
// The user's launch filters for the widget (Tasks#2326). Foundation only, so the
// LaunchWidgetTests target compiles it too.

import Foundation

/// The user's launch filters, as the app writes them to the widget's App Group.
///
/// The app computes the final id lists (it expands grouped locations and honours "follow all
/// launches") and writes them as string arrays. An empty list means "no filter". The key names
/// are repeated in `WidgetFilterSnapshot.Keys` in Kotlin (commonMain/widgets); change both.
struct WidgetLaunchFilters: Equatable {
    let agencyIds: [Int]
    let locationIds: [Int]
    let hideTbd: Bool

    static let none = WidgetLaunchFilters(agencyIds: [], locationIds: [], hideTbd: false)

    enum Keys {
        static let agencyIds = "widget_filter_agency_ids"
        static let locationIds = "widget_filter_location_ids"
        static let hideTbd = "widget_filter_hide_tbd"
    }

    /// Status ids shown when TBD (2) and TBC (8) are hidden. The same list as the Kotlin
    /// repository (`TerminusLaunchRepositoryImpl.hideTbdStatusIds`).
    static let statusIdsWithoutTbd = [1, 3, 4, 5, 6, 7, 9]

    /// Reads the filters from the shared defaults. A missing key means no filter.
    static func read(from defaults: UserDefaults?) -> WidgetLaunchFilters {
        guard let defaults else { return .none }
        return WidgetLaunchFilters(
            agencyIds: ids(defaults.array(forKey: Keys.agencyIds)),
            locationIds: ids(defaults.array(forKey: Keys.locationIds)),
            hideTbd: defaults.bool(forKey: Keys.hideTbd)
        )
    }

    private static func ids(_ raw: [Any]?) -> [Int] {
        (raw ?? []).compactMap { item in
            if let text = item as? String { return Int(text) }
            return item as? Int
        }
    }
}
