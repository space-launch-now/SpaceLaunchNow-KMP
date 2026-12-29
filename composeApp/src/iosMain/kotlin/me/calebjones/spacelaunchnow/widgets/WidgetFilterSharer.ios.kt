package me.calebjones.spacelaunchnow.widgets

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import me.calebjones.spacelaunchnow.data.model.NotificationState
import me.calebjones.spacelaunchnow.data.storage.AppPreferences
import me.calebjones.spacelaunchnow.util.logging.SpaceLogger
import platform.Foundation.NSMutableArray
import platform.Foundation.NSUserDefaults

/**
 * Writes the user's launch filters to the App Group the iOS widget can open (Tasks#2326).
 *
 * This is the widget's own group (`group.me.calebjones.spacelaunchnow`, the one
 * [WidgetAccessSharer] fills), not the notification group: the release widget has no
 * entitlement for the other one. The widget reads the keys in
 * `iosApp/LaunchWidget/TerminusLaunchClient.swift`. When a value changes, the widget timelines
 * reload so the widget shows the new filter without waiting for its next refresh.
 */
object WidgetFilterSharer {
    private const val SUITE_NAME = "group.me.calebjones.spacelaunchnow"
    private val log = SpaceLogger.getLogger("WidgetFilterSharer")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Agency and location ids, from the notification settings. */
    fun sync(state: NotificationState) {
        val defaults = open() ?: return
        val snapshot = WidgetFilterSnapshot.from(state)
        val agenciesChanged = writeIds(defaults, WidgetFilterSnapshot.Keys.AGENCY_IDS, snapshot.agencyIds)
        val locationsChanged = writeIds(defaults, WidgetFilterSnapshot.Keys.LOCATION_IDS, snapshot.locationIds)
        if (agenciesChanged || locationsChanged) WidgetKitBridge.requestReload()
    }

    /** The "hide TBD launches" switch. It is an app setting, so it does not come with [sync]. */
    fun syncHideTbd(hideTbd: Boolean) {
        val defaults = open() ?: return
        val key = WidgetFilterSnapshot.Keys.HIDE_TBD
        val changed = defaults.objectForKey(key) == null || defaults.boolForKey(key) != hideTbd
        defaults.setBool(hideTbd, forKey = key)
        if (changed) WidgetKitBridge.requestReload()
    }

    /** Keeps the widget's copy of the switch in step with the app setting, from now on. */
    fun observeHideTbd(appPreferences: AppPreferences) {
        scope.launch {
            appPreferences.hideTbdLaunchesFlow.distinctUntilChanged().collect { syncHideTbd(it) }
        }
    }

    private fun open(): NSUserDefaults? =
        NSUserDefaults(suiteName = SUITE_NAME).also {
            if (it == null) log.e { "Failed to open the widget App Group: $SUITE_NAME" }
        }

    /** Writes [ids] as strings, as the notification bridge does. Returns true when the stored list differs. */
    private fun writeIds(defaults: NSUserDefaults, key: String, ids: List<Int>): Boolean {
        val wanted = ids.map { it.toString() }
        val stored = (defaults.arrayForKey(key) as? List<*>)?.map { it.toString() }
        if (stored == wanted) return false
        val array = NSMutableArray()
        wanted.forEach { array.addObject(it) }
        defaults.setObject(array, forKey = key)
        return true
    }
}
