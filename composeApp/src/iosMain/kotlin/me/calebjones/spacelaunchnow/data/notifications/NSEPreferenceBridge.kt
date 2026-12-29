package me.calebjones.spacelaunchnow.data.notifications

import me.calebjones.spacelaunchnow.analytics.DatadogRuntime
import me.calebjones.spacelaunchnow.data.model.NotificationAgency
import me.calebjones.spacelaunchnow.data.model.NotificationLocation
import me.calebjones.spacelaunchnow.data.model.NotificationState
import me.calebjones.spacelaunchnow.data.model.NotificationTopic
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import co.touchlab.kermit.Severity
import me.calebjones.spacelaunchnow.util.logging.DiagnosticEventKind
import me.calebjones.spacelaunchnow.util.logging.DiagnosticEvents
import me.calebjones.spacelaunchnow.util.logging.SpaceLogger
import me.calebjones.spacelaunchnow.widgets.WidgetFilterSharer
import platform.Foundation.NSMutableArray
import platform.Foundation.NSUserDefaults

/**
 * Bridge to write NotificationState filter preferences to shared App Group UserDefaults.
 *
 * The Notification Service Extension (NSE) runs in a separate process and cannot call Kotlin
 * code. This bridge writes filter preferences to UserDefaults keyed under the App Group so the
 * NSE can read them independently — including when the app is killed or terminated.
 *
 * IDs are pre-expanded at write time (primary + additionalIds) so the NSE only needs
 * simple Set.contains() lookups rather than knowing the expansion rules.
 *
 * Keys written (all prefixed "nse_"):
 *   nse_enable_notifications  — Bool
 *   nse_follow_all_launches   — Bool
 *   nse_use_strict_matching   — Bool
 *   nse_subscribed_agencies   — [String], expanded IDs
 *   nse_subscribed_locations  — [String], expanded IDs
 *   nse_topic_events          — Bool, EVENTS per-type toggle
 *   nse_topic_featured_news   — Bool, FEATURED_NEWS per-type toggle
 *   nse_topic_announcements   — Bool, ANNOUNCEMENTS per-type toggle
 *   nse_v6_changeover_complete — Bool, this device is on server-targeted V6 topics; the NSE
 *                                skips the legacy filter (kill switch only) when true. Missing
 *                                or false ⇒ still on the V5 broadcast ⇒ legacy filter applies.
 */
object NSEPreferenceBridge {

    private val log = SpaceLogger.getLogger("NSEPreferenceBridge")

    private const val APP_GROUP = "group.me.spacelaunchnow.spacelaunchnow"

    private const val KEY_ENABLE_NOTIFICATIONS = "nse_enable_notifications"
    private const val KEY_FOLLOW_ALL_LAUNCHES = "nse_follow_all_launches"
    private const val KEY_USE_STRICT_MATCHING = "nse_use_strict_matching"
    private const val KEY_SUBSCRIBED_AGENCIES = "nse_subscribed_agencies"
    private const val KEY_SUBSCRIBED_LOCATIONS = "nse_subscribed_locations"
    private const val KEY_TOPIC_EVENTS = "nse_topic_events"
    private const val KEY_TOPIC_FEATURED_NEWS = "nse_topic_featured_news"
    private const val KEY_TOPIC_ANNOUNCEMENTS = "nse_topic_announcements"
    private const val KEY_V6_CHANGEOVER_COMPLETE = "nse_v6_changeover_complete"

    // Cross-process breadcrumb buffer written by the NSE (NotificationService.swift /
    // NSEBreadcrumb) and drained here. Entries are pipe-delimited "ts|type|decision|reason".
    private const val KEY_NSE_EVENT_LOG = "nse_event_log"

    // In-process guard so the two drain callers (startup coroutine + applicationDidBecomeActive,
    // which can fire close together at cold launch) cannot interleave their read-then-clear and
    // double-emit or drop a concurrently-appended breadcrumb. This is NOT cross-process atomic
    // (a rare NSE write between our read and clear may still be dropped — acceptable for
    // diagnostics, per architect); it only prevents our OWN two hooks from racing each other.
    @OptIn(ExperimentalAtomicApi::class)
    private val draining = AtomicBoolean(false)

    /**
     * Sync current [NotificationState] to shared UserDefaults for NSE access.
     *
     * Agency and location IDs are expanded at write time so the NSE filter can use simple
     * Set.contains() lookups without knowing the [NotificationAgency.additionalIds] rules.
     */
    fun syncToUserDefaults(state: NotificationState) {
        // The iOS widget reads the same filters from its own App Group, because the release widget
        // cannot open the group below (Tasks#2326). Every save and refresh passes through here, and
        // the widget copy must not depend on this group opening.
        WidgetFilterSharer.sync(state)

        val userDefaults = NSUserDefaults(suiteName = APP_GROUP)
        if (userDefaults == null) {
            log.e { "Failed to get NSUserDefaults for app group: $APP_GROUP" }
            return
        }

        userDefaults.setBool(state.enableNotifications, forKey = KEY_ENABLE_NOTIFICATIONS)
        userDefaults.setBool(state.followAllLaunches, forKey = KEY_FOLLOW_ALL_LAUNCHES)
        userDefaults.setBool(state.useStrictMatching, forKey = KEY_USE_STRICT_MATCHING)

        val expandedAgencies = expandAgencyIds(state.subscribedAgencies)
        userDefaults.setObject(expandedAgencies.toNSArray(), forKey = KEY_SUBSCRIBED_AGENCIES)

        val expandedLocations = expandLocationIds(state.subscribedLocations)
        userDefaults.setObject(expandedLocations.toNSArray(), forKey = KEY_SUBSCRIBED_LOCATIONS)

        // Broadcast-type per-type toggles (event/news/custom). The NSE applies these in its
        // non-V5 branch so killed-app pushes honor the user's per-type preferences.
        userDefaults.setBool(state.isTopicEnabled(NotificationTopic.EVENTS), forKey = KEY_TOPIC_EVENTS)
        userDefaults.setBool(
            state.isTopicEnabled(NotificationTopic.FEATURED_NEWS),
            forKey = KEY_TOPIC_FEATURED_NEWS
        )
        userDefaults.setBool(
            state.isTopicEnabled(NotificationTopic.ANNOUNCEMENTS),
            forKey = KEY_TOPIC_ANNOUNCEMENTS
        )

        // The client-side filter gate (see LocalFilterPolicy). Once the V5->V6 changeover has
        // completed this device only receives server-targeted sends, and the NSE must stop
        // re-filtering them; until then it is still on the V5 broadcast and must keep filtering.
        userDefaults.setBool(state.hasCompletedV6Changeover, forKey = KEY_V6_CHANGEOVER_COMPLETE)

        userDefaults.synchronize()

        // Debug, Kermit-only: the write-side twin of startup_state.
        DiagnosticEvents.emit(
            kind = DiagnosticEventKind.NSE_PREFS_SYNC,
            severity = Severity.Debug,
            tag = "SLN-NSEPreferenceBridge",
            attrs = mapOf(
                "enabled" to state.enableNotifications,
                "v6_changeover" to state.hasCompletedV6Changeover,
                "follow_all" to state.followAllLaunches,
                "strict" to state.useStrictMatching,
                "agency_count_expanded" to expandedAgencies.size,
                "location_count_expanded" to expandedLocations.size,
            ),
            upload = false,
        )
    }

    fun readStoredPrefs(): NsePrefsSnapshot {
        val userDefaults = NSUserDefaults(suiteName = APP_GROUP)
            ?: return NsePrefsSnapshot(false, null, null, null, null, null, null)

        fun boolOrNull(key: String): Boolean? =
            if (userDefaults.objectForKey(key) != null) userDefaults.boolForKey(key) else null

        @Suppress("UNCHECKED_CAST")
        fun listOrNull(key: String): List<String>? = userDefaults.arrayForKey(key) as? List<String>

        return NsePrefsSnapshot(
            appGroupAvailable = true,
            enableNotifications = boolOrNull(KEY_ENABLE_NOTIFICATIONS),
            followAllLaunches = boolOrNull(KEY_FOLLOW_ALL_LAUNCHES),
            useStrictMatching = boolOrNull(KEY_USE_STRICT_MATCHING),
            subscribedAgencies = listOrNull(KEY_SUBSCRIBED_AGENCIES),
            subscribedLocations = listOrNull(KEY_SUBSCRIBED_LOCATIONS),
            v6ChangeoverComplete = boolOrNull(KEY_V6_CHANGEOVER_COMPLETE),
        )
    }

    /** Read breadcrumbs WITHOUT clearing them — for the Diagnostics screen. */
    fun peekNseEventLog(): List<NseBreadcrumb> {
        val userDefaults = NSUserDefaults(suiteName = APP_GROUP) ?: return emptyList()
        @Suppress("UNCHECKED_CAST")
        val entries = userDefaults.arrayForKey(KEY_NSE_EVENT_LOG) as? List<String> ?: return emptyList()
        return entries.mapNotNull { NseBreadcrumb.parse(it) }
    }

    /**
     * Drain the NSE breadcrumb buffer into Datadog.
     *
     * The Notification Service Extension runs in a separate sandboxed process and cannot reach
     * the app's Kermit/Datadog sink, so it appends compact breadcrumbs ("ts|type|decision|reason")
     * to the shared App Group UserDefaults (see NSEBreadcrumb in NotificationService.swift). This
     * reads them all, clears the key (read-then-clear; rare loss on a concurrent NSE write is
     * acceptable for diagnostics), and re-emits each through the normal logging pipeline so they
     * reach Datadog with full user context.
     *
     * IMPORTANT — Datadog severity: the Kermit [DataDogLogWriter] defaults to minSeverity = Error
     * and drops anything below it. Rather than emit these routine diagnostics at ERROR (which
     * would pollute error dashboards / trip error-rate alerting with non-errors), we call
     * [DatadogLogger] DIRECTLY — bypassing the Kermit severity gate entirely — at an honest
     * severity: info for shown, warn for suppressed (so suppressions stand out without being
     * false errors). This ships them at their true level without globally lowering the app's
     * Datadog minSeverity. UserContext attributes (RevenueCat user id) are attached manually
     * since we are not going through DataDogLogWriter (which would otherwise add them).
     * Call once on app foreground/startup (see IosNotificationBridge).
     * No-op (buffer preserved) when DatadogRuntime.isRemoteLoggingActive() is false.
     *
     * @return the number of breadcrumbs drained (0 when skipped or empty).
     */
    @OptIn(ExperimentalAtomicApi::class)
    fun drainNseEventLog(): Int {
        // CRITICAL: never read-then-clear the buffer unless the logs will actually
        // upload. Draining into an uninitialized/non-consented logger DESTROYS the
        // only evidence of killed-app delivery decisions.
        if (!DatadogRuntime.isRemoteLoggingActive()) {
            log.d { "NSE drain skipped — remote logging inactive; breadcrumbs preserved" }
            return 0
        }

        // Serialize our two callers: if a drain is already in progress, skip (the in-flight one
        // is clearing the buffer anyway). Prevents the startup coroutine and the first
        // applicationDidBecomeActive from interleaving their read-then-clear.
        if (!draining.compareAndSet(expectedValue = false, newValue = true)) {
            log.v { "NSE drain already in progress — skipping concurrent call" }
            return 0
        }
        try {
            val userDefaults = NSUserDefaults(suiteName = APP_GROUP)
            if (userDefaults == null) {
                log.e { "Failed to get NSUserDefaults for app group: $APP_GROUP (NSE drain skipped)" }
                return 0
            }

            @Suppress("UNCHECKED_CAST")
            val entries = userDefaults.arrayForKey(KEY_NSE_EVENT_LOG) as? List<String>
            if (entries.isNullOrEmpty()) return 0

            // Read-then-clear: remove before emitting so a crash mid-drain can't double-ship the
            // whole buffer on next launch (at worst we lose this batch — acceptable for diagnostics).
            userDefaults.removeObjectForKey(KEY_NSE_EVENT_LOG)
            userDefaults.synchronize()

            entries.forEach { entry ->
                val crumb = NseBreadcrumb.parse(entry)
                val ts = crumb?.timestampEpochSeconds?.toString() ?: ""
                val type = crumb?.type ?: "unknown"
                val decision = crumb?.decision ?: "unknown"
                val reason = crumb?.reason ?: ""

                val message = "[NSE-DELIVERY] type=$type decision=$decision reason=$reason ts=$ts platform=ios" // i18n-ignore: log line, not shown to users
                val attributes = mapOf(
                    // log_kind, platform, tag and UserContext are added by DiagnosticEvents.
                    "source" to "nse_breadcrumb",
                    "notification_type" to type,
                    "decision" to decision,
                    "reason" to reason,
                    "nse_ts" to ts,
                )

                // Honest severity: suppressions as warn (stand out), shown as info. Never ERROR;
                // these are normal diagnostics, not failures. The message is the stable label.
                DiagnosticEvents.emit(
                    kind = DiagnosticEventKind.NSE_BREADCRUMB,
                    severity = if (decision == "suppressed") Severity.Warn else Severity.Info,
                    tag = "SLN-NSEPreferenceBridge",
                    attrs = attributes,
                    label = message,
                )
            }
            return entries.size
        } finally {
            draining.store(false)
        }
    }

    // Expand set of primary agency IDs to include all additionalIds.
    private fun expandAgencyIds(subscribedIds: Set<String>): List<String> {
        val allAgencies = NotificationAgency.getAll()
        val expanded = mutableSetOf<String>()
        for (idStr in subscribedIds) {
            val id = idStr.toIntOrNull() ?: continue
            val agency = allAgencies.find { it.id == id }
            if (agency != null) {
                expanded.add(agency.id.toString())
                agency.additionalIds.forEach { expanded.add(it.toString()) }
            } else {
                expanded.add(idStr)
            }
        }
        return expanded.toList()
    }

    // Expand set of primary location IDs to include all additionalIds via getAllIds().
    private fun expandLocationIds(subscribedIds: Set<String>): List<String> {
        val allLocations = NotificationLocation.getAll()
        val expanded = mutableSetOf<String>()
        for (idStr in subscribedIds) {
            val id = idStr.toIntOrNull() ?: continue
            val location = allLocations.find { it.id == id }
            if (location != null) {
                location.getAllIds().forEach { expanded.add(it.toString()) }
            } else {
                expanded.add(idStr)
            }
        }
        return expanded.toList()
    }
}

/** The strings as an NSArray, the form NSUserDefaults stores. Shared with the widget filter sharer. */
internal fun List<String>.toNSArray(): NSMutableArray {
    val array = NSMutableArray()
    forEach { item -> array.addObject(item) }
    return array
}

/** Snapshot of what the NSE reads from the App Group. null field = key MISSING. */
data class NsePrefsSnapshot(
    val appGroupAvailable: Boolean,
    val enableNotifications: Boolean?,
    val followAllLaunches: Boolean?,
    val useStrictMatching: Boolean?,
    val subscribedAgencies: List<String>?,
    val subscribedLocations: List<String>?,
    /** Missing reads as "still on the V5 broadcast" in the NSE, so it is not a filter-key gap. */
    val v6ChangeoverComplete: Boolean?,
) {
    val anyKeyMissing: Boolean
        get() = !appGroupAvailable || enableNotifications == null || followAllLaunches == null ||
            useStrictMatching == null || subscribedAgencies == null || subscribedLocations == null
}
