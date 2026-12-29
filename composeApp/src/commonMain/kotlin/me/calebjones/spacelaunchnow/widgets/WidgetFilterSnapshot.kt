package me.calebjones.spacelaunchnow.widgets

import me.calebjones.spacelaunchnow.data.model.NotificationState
import me.calebjones.spacelaunchnow.data.services.LaunchFilterService

/**
 * The agency and location filters the iOS widget needs, as plain lists (Tasks#2326).
 *
 * The iOS widget no longer links the Kotlin framework, so it cannot read the DataStore file or
 * call [LaunchFilterService]. The app computes the final id lists here and writes them to the
 * widget's App Group ([Keys]); the widget reads the lists and puts them on the request as they
 * are. An empty list means "no filter". The "hide TBD" setting is a separate key, because it
 * lives in the app settings and not in [NotificationState].
 *
 * The key names are repeated in `iosApp/LaunchWidget/TerminusLaunchClient.swift`
 * (`WidgetLaunchFilters.Keys`); change both together.
 */
data class WidgetFilterSnapshot(
    val agencyIds: List<Int>,
    val locationIds: List<Int>,
) {
    object Keys {
        const val AGENCY_IDS = "widget_filter_agency_ids"
        const val LOCATION_IDS = "widget_filter_location_ids"
        const val HIDE_TBD = "widget_filter_hide_tbd"
    }

    companion object {
        /** Same ids as the home list and the Android widget: [LaunchFilterService] decides. */
        fun from(
            state: NotificationState,
            filterService: LaunchFilterService = LaunchFilterService(),
        ): WidgetFilterSnapshot = WidgetFilterSnapshot(
            agencyIds = filterService.getAgencyIds(state).orEmpty(),
            locationIds = filterService.getLocationIds(state).orEmpty(),
        )
    }
}
