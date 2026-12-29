package me.calebjones.spacelaunchnow.widgets

import me.calebjones.spacelaunchnow.data.model.NotificationState
import me.calebjones.spacelaunchnow.util.logging.SpaceLogger
import platform.Foundation.NSMutableArray
import platform.Foundation.NSUserDefaults

/**
 * Writes the user's launch filters to the App Group the iOS widget can open (Tasks#2326).
 *
 * This is the widget's own group (`group.me.calebjones.spacelaunchnow`, the one
 * [WidgetAccessSharer] fills), not the notification group: the release widget has no
 * entitlement for the other one. The widget reads the keys in
 * `iosApp/LaunchWidget/TerminusLaunchClient.swift`.
 */
object WidgetFilterSharer {
    private const val SUITE_NAME = "group.me.calebjones.spacelaunchnow"
    private val log = SpaceLogger.getLogger("WidgetFilterSharer")

    fun sync(state: NotificationState) {
        val defaults = NSUserDefaults(suiteName = SUITE_NAME)
        if (defaults == null) {
            log.e { "Failed to open the widget App Group: $SUITE_NAME" }
            return
        }
        val snapshot = WidgetFilterSnapshot.from(state)
        defaults.setObject(snapshot.agencyIds.toNSArray(), forKey = WidgetFilterSnapshot.Keys.AGENCY_IDS)
        defaults.setObject(snapshot.locationIds.toNSArray(), forKey = WidgetFilterSnapshot.Keys.LOCATION_IDS)
        defaults.setBool(snapshot.hideTbd, forKey = WidgetFilterSnapshot.Keys.HIDE_TBD)
    }

    // Strings, as the notification bridge writes them: the widget reads [String] and turns each into an Int.
    private fun List<Int>.toNSArray(): NSMutableArray {
        val array = NSMutableArray()
        forEach { array.addObject(it.toString()) }
        return array
    }
}
