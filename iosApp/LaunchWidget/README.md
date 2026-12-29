# Space Launch Now - iOS Widgets

This directory contains the iOS WidgetKit extensions for Space Launch Now, providing home screen
and lock screen widgets for upcoming launch information.

## The widget does not link the Kotlin framework

The widget extension does **not** link `ComposeApp` (Tasks#2326). A static Kotlin framework drags
in everything the app can reach, so the widget used to carry a second copy of the app (about
115 MB). It now fetches its own data in Swift:

| Piece | File | What it does |
|---|---|---|
| Launch source | `TerminusLaunchClient.swift` | Calls `/api/v1/launches/mini/` on Terminus with `URLSession` and decodes the eight fields the widgets draw. Terminus needs no key or login. |
| Last good page | `WidgetLaunchCache.swift` | Keeps the last page read for the same request in the App Group. A failed read draws that page instead of an error. |
| Filters | `WidgetLaunchFilters.swift` | Reads the agency ids, location ids and hide-TBD flag the app wrote to the App Group. |
| Premium gate | `WidgetAccessState.swift` | Reads the subscription cache from the App Group (unchanged). |
| Timeline | `LaunchData.swift` | One provider for the list, next-launch and lock screen widgets. |

The app writes the filters. `NSEPreferenceBridge.syncToUserDefaults` calls `WidgetFilterSharer`
(iosMain), which writes the lists from `WidgetFilterSnapshot` (commonMain) to the widget's App
Group `group.me.calebjones.spacelaunchnow`. The three key names (`widget_filter_agency_ids`,
`widget_filter_location_ids`, `widget_filter_hide_tbd`) are in `WidgetFilterSnapshot.Keys` and in
`WidgetLaunchFilters.Keys`; change both together. A missing key means "no filter".

The widget uses the production Terminus host only. The Debug Settings host switch is app-only.

Tests: `iosApp/LaunchWidgetTests/TerminusLaunchClientTests.swift` runs the real
`TerminusLaunchClient.swift`, `WidgetLaunchFilters.swift` and `WidgetLaunchCache.swift` (they are
members of the test target). Run them with
`xcodebuild test -project iosApp.xcodeproj -scheme iosApp -only-testing:LaunchWidgetTests` on a Mac.

## Adding a Swift file to the widget

The `LaunchWidget` folder is a synchronized group, and the widget target lists its files by name in
the group's exception set in `iosApp.xcodeproj` (`membershipExceptions`). A new file is not in the
widget until its name is added there. Keep new widget files free of `ComposeApp`, and keep the
number of linked packages at zero: every package is code the widget carries and users download.
