import ComposeApp
import FirebaseAnalytics
import FirebaseCore
import FirebaseCrashlytics
import FirebaseMessaging
import GoogleMaps
import UIKit
import UserNotifications
import WidgetKit
import os

/// os.Logger for app-side notification handling. Replaces print() on the notification
/// receipt/display/suppress/tap paths so they are capturable in the field via Console.app /
/// `log stream` / sysdiagnose (print() only reaches the Xcode debug console). Verbose
/// diagnostic banners elsewhere remain print() by design.
private enum NotifLog {
    private static let subsystem = "me.spacelaunchnow.app"
    static let receipt = Logger(subsystem: subsystem, category: "notification.receipt")
    static let tap = Logger(subsystem: subsystem, category: "notification.tap")
}

// MARK: - WidgetKit Bridge Implementation
class SwiftWidgetTimelineReloader: WidgetTimelineReloader {
    func reloadAllTimelines() {
        WidgetCenter.shared.reloadAllTimelines()
    }
}

class AppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate,
    MessagingDelegate
{

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {

        print("\n🚀 ========================================")
        print("🚀 APP LAUNCH - Initializing Notifications")
        print("🚀 ========================================\n")

        // Initialize Google Maps with API key
        print("0️⃣ Configuring Google Maps...")
        let apiKey = AppSecrets.shared.mapsApiKey
        if !apiKey.isEmpty {
            GMSServices.provideAPIKey(apiKey)
            print("✅ Google Maps configured with API key\n")
        } else {
            print("⚠️ Warning: Google Maps API key not found in AppSecrets\n")
        }

        // Initialize Firebase
        print("1️⃣ Configuring Firebase...")
        FirebaseApp.configure()
        Crashlytics.crashlytics().setCrashlyticsCollectionEnabled(true)
        Crashlytics.crashlytics().setCustomValue("app_delegate", forKey: "startup_phase")
        print("✅ Firebase + Crashlytics configured\n")

        // Initialize FCMBridge early so it registers its NSNotification observer
        // before any Kotlin code tries to post notifications
        print("2️⃣ Initializing FCM Bridge...")
        _ = FCMBridge.shared
        print("✅ FCM Bridge initialized\n")

        // Initialize ShareHelper to listen for share requests from Kotlin
        print("2️⃣.5 Initializing Share Helper...")
        _ = ShareHelper.shared
        print("✅ Share Helper initialized\n")

        // Register WidgetKit reload bridge so Kotlin can request timeline reloads
        // when subscription state changes (premium purchase, restore, simulation mode)
        print("2️⃣.6 Registering WidgetKit reload bridge...")
        WidgetKitBridge.shared.reloader = SwiftWidgetTimelineReloader()
        print("✅ WidgetKit reload bridge registered\n")

        // Register the Meta advertiser-tracking hook before any Kotlin ad code runs. Kotlin's
        // AdInitializer calls it with the real ATT status before BasicAds.initialize and again
        // after the ATT prompt resolves.
        print("2️⃣.7 Registering Meta advertiser tracking bridge...")
        AdInitializer.shared.advertiserTrackingFlagSetter = MetaAdvertiserTrackingFlagSetter()
        print("✅ Meta advertiser tracking bridge registered\n")

        // Set delegates
        print("3️⃣ Setting notification delegates...")
        UNUserNotificationCenter.current().delegate = self
        Messaging.messaging().delegate = self
        print("✅ Delegates set\n")

        // NOTE: The notification permission prompt (requestAuthorization) is NOT
        // shown here. It is deferred to the onboarding NotificationPermissionPage
        // so the user sees the prompt in context rather than on cold launch.
        // Kotlin posts "KotlinNotificationPermissionGranted" when the user grants permission.
        print("4️⃣ Listening for notification permission granted from Kotlin...")
        NotificationCenter.default.addObserver(
            self,
            selector: #selector(handleNotificationPermissionGranted),
            name: NSNotification.Name("KotlinNotificationPermissionGranted"),
            object: nil
        )
        print("✅ Observer registered\n")

        // APNs registration, however, is required on EVERY launch once permission
        // has been granted (UIKit does not carry it across launches), and Firebase
        // declines every FCM token/topic call until Messaging.apnsToken is set in
        // this process. Without this, the V6 subscription reconcile on an
        // already-authorized device failed on every cold start. This never prompts:
        // only requestAuthorization does.
        print("4️⃣.5 Re-registering for APNs if notifications are already authorized...")
        registerForRemoteNotificationsIfAuthorized()

        // SwiftUI scene lifecycle: UIKit does not call applicationDidBecomeActive on the
        // app delegate, so observe the notification to drain the NSE shown queue.
        NotificationCenter.default.addObserver(
            forName: UIApplication.didBecomeActiveNotification, object: nil, queue: .main
        ) { [weak self] _ in
            self?.logPendingNseShownEvents()
        }

        // Clear badge when app launches
        if #available(iOS 16.0, *) {
            UNUserNotificationCenter.current().setBadgeCount(0)
        } else {
            UIApplication.shared.applicationIconBadgeNumber = 0
        }

        // Handle notification if app was launched from notification tap
        if let notificationUserInfo = launchOptions?[.remoteNotification] as? [AnyHashable: Any] {
            print("📱 App launched from notification tap")
            handleNotificationTap(userInfo: notificationUserInfo)
        }

        print("🚀 App launch complete - monitoring for notifications...\n")

        // Start RC attributes syncer once the billing manager has had a chance
        // to initialize. We dispatch with a short delay to let the Koin-driven
        // billing init coroutine register the user before we push the snapshot.
        DispatchQueue.main.asyncAfter(deadline: .now() + 2.0) {
            KoinInitializerKt.startRevenueCatAttributesSyncer()
        }

        return true
    }

    @objc private func handleNotificationPermissionGranted() {
        print("📱 Notification permission granted by user — registering for remote notifications")
        DispatchQueue.main.async {
            UIApplication.shared.registerForRemoteNotifications()
        }
    }

    /// Re-register for APNs when the user has already granted notification
    /// permission in an earlier session. Reads the authorization status only --
    /// the permission request itself stays in onboarding / the master toggle
    /// (Kotlin `requestPlatformNotificationPermission`).
    private func registerForRemoteNotificationsIfAuthorized() {
        UNUserNotificationCenter.current().getNotificationSettings { settings in
            switch settings.authorizationStatus {
            case .authorized, .provisional, .ephemeral:
                print("📱 Notifications already authorized (status \(settings.authorizationStatus.rawValue)) — registering for remote notifications")
                DispatchQueue.main.async {
                    UIApplication.shared.registerForRemoteNotifications()
                }
            default:
                print("📱 Notifications not authorized (status \(settings.authorizationStatus.rawValue)) — skipping APNs registration")
            }
        }
    }

    // MARK: - App Lifecycle

    func applicationDidBecomeActive(_ application: UIApplication) {
        // Clear badge when app becomes active
        print("\n📱 App became active - clearing badge")
        if #available(iOS 16.0, *) {
            UNUserNotificationCenter.current().setBadgeCount(0)
        } else {
            UIApplication.shared.applicationIconBadgeNumber = 0
        }

        // Drain NSE delivery breadcrumbs (accumulated while killed/backgrounded) into Datadog.
        // Clears itself after draining, so repeated foregrounds are cheap no-ops when empty.
        // Off the main thread — it does UserDefaults I/O + logging.
        DispatchQueue.global(qos: .utility).async {
            IosNotificationBridge.shared.drainNseEventLog()
        }

        // Log notification_shown for pushes the NSE showed while the app was not active.
        logPendingNseShownEvents()
    }

    func applicationDidEnterBackground(_ application: UIApplication) {
        print("\n🌙 App entered background - background notifications should still work")
    }

    // MARK: - APNs Token

    func application(
        _ application: UIApplication,
        didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data
    ) {
        let tokenString = deviceToken.map { String(format: "%02.2hhx", $0) }.joined()
        print("\n" + String(repeating: "=", count: 60))
        print("✅ APNS DEVICE TOKEN REGISTERED")
        print(String(repeating: "=", count: 60))
        print("Token: \(tokenString.prefix(20))...\(tokenString.suffix(20))")
        print("Full Token: \(tokenString)")
        print(String(repeating: "=", count: 60) + "\n")

        Messaging.messaging().apnsToken = deviceToken
        print("✅ APNs token set on Firebase Messaging")
        print("⏳ Waiting for FCM token...\n")

        // Process any pending Kotlin FCM requests now that we have APNs token
        FCMBridge.shared.processPendingKotlinRequests()

        // APNs readiness is what unblocks FCM topic operations on iOS: Firebase
        // declines them until apnsToken is set, so a V6 reconcile that ran earlier
        // in this launch has failed fast. Re-run it now -- the iOS counterpart of
        // Android's onNewToken reconcile.
        KoinInitializerKt.onApnsTokenRegistered()

        KoinInitializerKt.setRevenueCatPushToken(tokenHex: tokenString)
        print("✅ APNS token forwarded to RevenueCat (length=\(deviceToken.count))")
    }

    func application(
        _ application: UIApplication,
        didFailToRegisterForRemoteNotificationsWithError error: Error
    ) {
        print("\n" + String(repeating: "=", count: 60))
        print("❌ CRITICAL: FAILED TO REGISTER FOR REMOTE NOTIFICATIONS")
        print(String(repeating: "=", count: 60))
        print("Error: \(error.localizedDescription)")
        print("\nPossible causes:")
        print("1. Running on iOS Simulator (APNs not supported)")
        print("2. Missing Push Notification capability in Xcode")
        print("3. Invalid provisioning profile")
        print("4. Network issues")
        print("\n⚠️  This device will NOT receive push notifications!")
        print(String(repeating: "=", count: 60) + "\n")
    }

    // MARK: - FCM Token

    func messaging(_ messaging: Messaging, didReceiveRegistrationToken fcmToken: String?) {
        print("\n========================================")
        print("🔑 FCM REGISTRATION TOKEN RECEIVED")
        print("========================================")
        if let token = fcmToken {
            print("✅ FCM Token: \(token)")
            print("📋 Copy this token to test notifications in Firebase Console")

            // Store token for Kotlin access
            FCMBridge.shared.setCurrentToken(token)
            print("✅ Token stored in FCMBridge")

            // Send token notification
            let dataDict: [String: String] = ["token": token]
            NotificationCenter.default.post(
                name: Notification.Name("FCMToken"),
                object: nil,
                userInfo: dataDict
            )
            print("✅ Token notification posted")

            // Process any pending Kotlin requests (e.g., getToken() calls)
            FCMBridge.shared.processPendingKotlinRequests()
            print("✅ Processed pending Kotlin FCM requests")
        } else {
            print("❌ FCM token is nil - notifications will NOT work")
        }
        print("========================================\n")
    }

    // MARK: - Background Notification Handling

    /// Called when notification is received while app is in ANY state (active, background, killed)
    /// This is the PRIMARY handler for FCM data-only messages with content-available: 1
    /// For data-only messages to work in background:
    /// 1. Message must include "content-available": 1 (becomes "content-available": true in userInfo)
    /// 2. Message data is at ROOT level of userInfo, not nested
    /// 3. This method receives the message and must display local notification if needed
    func application(
        _ application: UIApplication,
        didReceiveRemoteNotification userInfo: [AnyHashable: Any],
        fetchCompletionHandler completionHandler: @escaping (UIBackgroundFetchResult) -> Void
    ) {
        print("\n========================================")
        print("📩 FCM NOTIFICATION RECEIVED (Completion Handler)")
        print("========================================")
        print(
            "App State: \(UIApplication.shared.applicationState.rawValue) (0=active, 1=inactive, 2=background)"
        )

        // Log background refresh status
        let backgroundRefreshStatus = UIApplication.shared.backgroundRefreshStatus
        print(
            "Background Refresh Status: \(backgroundRefreshStatusString(backgroundRefreshStatus))")
        if backgroundRefreshStatus == .denied || backgroundRefreshStatus == .restricted {
            print("⚠️  WARNING: Background App Refresh is disabled!")
            print("⚠️  Notifications may not work when app is killed")
            print("⚠️  Enable in Settings → General → Background App Refresh")
        }

        // Check if this is a data-only message
        let hasContentAvailable =
            (userInfo["aps"] as? [String: Any])?["content-available"] as? Int == 1
        print("Content-Available: \(hasContentAvailable ? "YES (data-only)" : "NO (notification)")")

        if !hasContentAvailable {
            print("⚠️  WARNING: Message does NOT have content-available: 1")
            print("⚠️  This means it won't wake the app when killed")
            print("⚠️  Backend must send: apns.payload.aps.content-available = 1")
        }

        print("UserInfo keys: \(userInfo.keys)")
        print("Full UserInfo: \(userInfo)")

        // Parse notification data
        guard let notificationData = parseNotificationData(from: userInfo) else {
            print("⚠️ Failed to parse notification data")
            completionHandler(.failed)
            return
        }

        // Apply client-side filtering
        let shouldShow = shouldShowNotification(userInfo: userInfo)

        if shouldShow {
            print("✅ Notification passed filters, displaying")
            NotifLog.receipt.log("notification displayed (background path): type=\(notificationData.notificationType, privacy: .public)")

            // ALWAYS create and display local notification regardless of app state
            // This ensures notifications show when app is:
            // - Killed (background delivery)
            // - Background (already not in foreground)
            // - Foreground (will show as banner)
            displayNotification(data: notificationData, userInfo: userInfo)

            // Save to history (displayed and shown)
            saveNotificationToHistory(
                data: notificationData,
                userInfo: userInfo,
                wasFiltered: false,
                filterReason: nil,
                wasShown: true
            )

            completionHandler(.newData)
        } else {
            print("🔇 Notification filtered out by user preferences")
            NotifLog.receipt.log("notification suppressed (background path): type=\(notificationData.notificationType, privacy: .public) reason=user_preferences")

            // Save to history (filtered and not shown)
            saveNotificationToHistory(
                data: notificationData,
                userInfo: userInfo,
                wasFiltered: true,
                filterReason: "Filtered by user notification preferences",
                wasShown: false
            )

            completionHandler(.noData)
        }
    }

    // MARK: - Foreground Notifications

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) ->
            Void
    ) {
        let userInfo = notification.request.content.userInfo

        print("\n========================================")
        print("📩 FCM NOTIFICATION RECEIVED (Foreground)")
        print("========================================")
        print("Title: \(notification.request.content.title)")
        print("Body: \(notification.request.content.body)")
        print("UserInfo: \(userInfo)")

        // Broadcast types (custom / news / event) carry no launch fields, so
        // parseNotificationData would return nil and suppress them. Recognize them here and
        // present using the server-provided title/body the NSE already enriched. These types
        // are NOT agency/location filtered — each is gated only by its own per-type toggle,
        // which the NSE applies when the app is killed and the Kotlin worker applies on
        // Android. In the foreground we mirror that: honor the per-type toggle (read from the
        // same App Group prefs the Kotlin NSEPreferenceBridge writes) and present if enabled.
        //
        // NOTE: we read the App Group UserDefaults directly here rather than via
        // NSEFilterPreferences, which lives in the NotificationServiceExtension target only and
        // is not compiled into the app target. Keys match NSEFilterPreferences.Keys exactly.
        if isCustomNotification(userInfo) || isNewsNotification(userInfo) || isEventNotification(userInfo) {
            let kind: String
            let toggleKey: String
            if isCustomNotification(userInfo) {
                kind = "custom"; toggleKey = "nse_topic_announcements"
            } else if isEventNotification(userInfo) {
                kind = "event"; toggleKey = "nse_topic_events"
            } else {
                kind = "news"; toggleKey = "nse_topic_featured_news"
            }

            guard broadcastForegroundAllowed(toggleKey: toggleKey) else {
                print("🔇 \(kind) notification suppressed in foreground (kill switch or per-type toggle off)")
                NotifLog.receipt.log("notification suppressed (foreground): type=\(kind, privacy: .public) reason=kill_switch_or_per_type_toggle")
                completionHandler([])
                return
            }

            print("✅ Recognized \(kind) notification — presenting")
            NotifLog.receipt.log("notification displayed (foreground): type=\(kind, privacy: .public)")
            if #available(iOS 14.0, *) {
                completionHandler([.banner, .badge, .sound])
            } else {
                completionHandler([.alert, .badge, .sound])
            }
            return
        }

        // Parse notification data for history
        if let notificationData = parseNotificationData(from: userInfo) {
            // Apply client-side filtering
            let shouldShow = shouldShowNotification(userInfo: userInfo)

            if shouldShow {
                print("✅ Notification passed filters, showing to user")
                NotifLog.receipt.log("notification displayed (foreground): type=\(notificationData.notificationType, privacy: .public)")

                // Note: History is saved in didReceiveRemoteNotification handler
                // to avoid duplicates when app is in foreground

                // Show notification even when app is in foreground; sound per re-alert policy
                completionHandler(
                    NotificationAlertPolicy.foregroundOptions(notificationType: notificationData.notificationType)
                )
            } else {
                print("🔇 Notification filtered out by user preferences")
                NotifLog.receipt.log("notification suppressed (foreground): type=\(notificationData.notificationType, privacy: .public) reason=user_preferences")

                // Note: History is saved in didReceiveRemoteNotification handler
                // to avoid duplicates when app is in foreground

                completionHandler([])  // Don't show notification
            }
        } else {
            print("⚠️ Failed to parse notification data for history")
            NotifLog.receipt.log("notification parse failed (foreground) — not presented")
            completionHandler([])
        }
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        let userInfo = response.notification.request.content.userInfo
        print("User tapped notification: \(userInfo)")
        let tappedType = (userInfo["notification_type"] as? String) ?? "unknown"
        NotifLog.tap.log("notification tapped: type=\(tappedType, privacy: .public)")

        handleNotificationTap(userInfo: userInfo)

        completionHandler()
    }

    // MARK: - Notification Parsing and Display

    /// Parse notification data from FCM payload
    private func parseNotificationData(from userInfo: [AnyHashable: Any]) -> NotificationData? {
        print("\n🔍 [Parse] Parsing notification data...")
        print("🔍 [Parse] Raw userInfo keys: \(userInfo.keys)")

        // Extract data from FCM payload
        // For DATA-ONLY messages (content-available: 1):
        //   - Data is at ROOT level of userInfo
        //   - Format: ["notification_type": "value", "launch_id": "value", ...]
        // For NOTIFICATION messages:
        //   - May have nested "data" key
        //   - Or data mixed with "aps" and "gcm.message_id"

        var data: [String: String] = [:]

        // FIRST: Try to extract data from root level (data-only messages)
        for (key, value) in userInfo {
            if let keyString = key as? String {
                // Skip FCM/APNS metadata keys
                if keyString == "aps" || keyString.hasPrefix("gcm.")
                    || keyString.hasPrefix("google.c.")
                {
                    continue
                }
                // Convert value to string
                if let valueString = value as? String {
                    data[keyString] = valueString
                } else {
                    // Handle non-string values (numbers, etc.)
                    data[keyString] = String(describing: value)
                }
            }
        }

        // SECOND: If no data found at root, try nested "data" key (legacy support)
        if data.isEmpty, let fcmData = userInfo["data"] as? [String: String] {
            print("🔍 [Parse] Found nested 'data' key")
            data = fcmData
        }

        print("🔍 [Parse] Extracted data keys: \(data.keys.sorted())")

        // Parse required fields
        guard let notificationType = data["notification_type"],
            let launchId = data["launch_id"],
            let launchName = data["launch_name"],
            let launchNet = data["launch_net"],
            let launchLocation = data["launch_location"],
            let agencyId = data["agency_id"] ?? data["lsp_id"],  // V5 payloads use lsp_id instead of agency_id
            let locationId = data["location_id"]
        else {
            print("❌ [Parse] Missing required notification fields")
            print("❌ [Parse] Available fields: \(data.keys.sorted())")
            print("❌ [Parse] notification_type: \(data["notification_type"] ?? "missing")")
            print("❌ [Parse] launch_id: \(data["launch_id"] ?? "missing")")
            print("❌ [Parse] launch_name: \(data["launch_name"] ?? "missing")")
            return nil
        }

        let notificationData = NotificationData(
            notificationType: notificationType,
            launchId: launchId,
            launchUuid: data["launch_uuid"] ?? "",
            launchName: launchName,
            launchImage: data["launch_image"],
            launchNet: launchNet,
            launchLocation: launchLocation,
            webcast: data["webcast"] ?? "false",
            webcastLive: data["webcast_live"],
            agencyId: agencyId,
            locationId: locationId
        )

        print("✅ [Parse] Successfully parsed notification data")
        print("✅ [Parse] Type: \(notificationType), Launch: \(launchName)")

        return notificationData
    }

    /// Display notification with proper formatting (matches Android implementation)
    private func displayNotification(data: NotificationData, userInfo: [AnyHashable: Any]) {
        let content = UNMutableNotificationContent()

        // Format title - add 🔴 emoji if webcast is live (matches Android)
        let baseTitle = data.launchName
        let displayTitle = data.isWebcastLive() ? "🔴 \(baseTitle)" : baseTitle

        // Format body using same logic as Android
        let displayBody = data.displayBody()

        // Try to use FCM notification payload if available, otherwise use formatted values
        if let fcmNotification = userInfo["aps"] as? [String: Any],
            let alert = fcmNotification["alert"] as? [String: String]
        {
            content.title = alert["title"] ?? displayTitle
            content.body = alert["body"] ?? displayBody
        } else {
            content.title = displayTitle
            content.body = displayBody
        }

        // Add badge
        content.badge = 1

        // Sound + prominence per re-alert policy
        NotificationAlertPolicy.applySound(to: content, notificationType: data.notificationType)

        // Add custom data for handling taps (includes launch UUID for navigation)
        var extendedUserInfo = userInfo
        extendedUserInfo["launch_id"] = data.launchUuid
        extendedUserInfo["launch_uuid"] = data.launchUuid
        extendedUserInfo["launch_name"] = data.launchName
        content.userInfo = extendedUserInfo

        // Add category for action buttons (optional - can add later)
        // content.categoryIdentifier = "LAUNCH_NOTIFICATION"

        print("📱 [Notification] Building notification...")
        print("📱 [Notification] Title: \(content.title ?? "nil")")
        print("📱 [Notification] Body: \(content.body ?? "nil")")
        print("📱 [Notification] Image URL: \(data.launchImage ?? "nil")")

        // Try to add image if available
        if let imageUrlString = data.launchImage,
            let imageUrl = URL(string: imageUrlString)
        {
            downloadImage(from: imageUrl) { attachment in
                if let attachment = attachment {
                    content.attachments = [attachment]
                    print("📱 [Notification] ✅ Image attached")
                } else {
                    print("📱 [Notification] ⚠️ Failed to attach image")
                }
                self.scheduleNotification(content: content, identifier: data.launchUuid)
            }
        } else {
            print("📱 [Notification] No image URL, showing text-only notification")
            scheduleNotification(content: content, identifier: data.launchUuid)
        }
    }

    /// Schedule local notification
    private func scheduleNotification(content: UNNotificationContent, identifier: String) {
        let request = UNNotificationRequest(
            identifier: identifier,
            content: content,
            trigger: nil  // Show immediately
        )

        // Spec 018 US5: notification_shown is the CTR denominator — fired only when the
        // notification was actually posted. Name + params match the Kotlin AnalyticsEvent.
        // Alert-type pushes rendered by the NotificationServiceExtension do not pass through
        // here; the NSE queues them and logPendingNseShownEvents() logs them.
        let shownType = (content.userInfo["notification_type"] as? String) ?? "unknown"

        UNUserNotificationCenter.current().add(request) { error in
            if let error = error {
                print("❌ Failed to display notification: \(error)")
            } else {
                print("✅ Notification displayed successfully")
                Analytics.logEvent(
                    "notification_shown",
                    parameters: [
                        "type": shownType,
                        "platform": "ios",
                    ])
            }
        }
    }

    /// Download image for notification attachment
    private func downloadImage(
        from url: URL, completion: @escaping (UNNotificationAttachment?) -> Void
    ) {
        let task = URLSession.shared.dataTask(with: url) { data, response, error in
            guard let data = data, error == nil else {
                print("Failed to download image: \(error?.localizedDescription ?? "unknown error")")
                completion(nil)
                return
            }

            // Save to temp file
            let tmpDirectory = FileManager.default.temporaryDirectory
            let tmpFile = tmpDirectory.appendingPathComponent(url.lastPathComponent)

            do {
                try data.write(to: tmpFile)
                let attachment = try UNNotificationAttachment(
                    identifier: "image", url: tmpFile, options: nil)
                completion(attachment)
            } catch {
                print("Failed to create notification attachment: \(error)")
                completion(nil)
            }
        }
        task.resume()
    }

    // MARK: - Client-Side Filtering (uses shared Kotlin NotificationFilter)

    private func shouldShowNotification(userInfo: [AnyHashable: Any]) -> Bool {
        print("\n========================================")
        print("🔍 [iOS SWIFT] EVALUATING NOTIFICATION FILTER")
        print("========================================")

        // Convert userInfo to String dictionary for Kotlin interop
        // Extract data from root level (data-only messages) or nested "data" key
        var dataMap: [String: String] = [:]

        // Extract from root level first (skipping metadata)
        for (key, value) in userInfo {
            if let keyString = key as? String {
                // Skip FCM/APNS metadata keys
                if keyString == "aps" || keyString.hasPrefix("gcm.")
                    || keyString.hasPrefix("google.c.")
                {
                    continue
                }
                // Convert value to string
                if let valueString = value as? String {
                    dataMap[keyString] = valueString
                } else {
                    dataMap[keyString] = String(describing: value)
                }
            }
        }

        // Fall back to nested "data" key if no data at root
        if dataMap.isEmpty, let fcmData = userInfo["data"] as? [String: String] {
            dataMap = fcmData
        }

        // Print notification data being evaluated
        print("📩 [iOS SWIFT] Notification Data:")
        print("   - Type: \(dataMap["notification_type"] ?? "unknown")")
        print("   - Launch: \(dataMap["launch_name"] ?? "unknown")")
        print("   - Agency ID: \(dataMap["agency_id"] ?? dataMap["lsp_id"] ?? "unknown")")
        print("   - Location ID: \(dataMap["location_id"] ?? "unknown")")
        print("   - Webcast: \(dataMap["webcast"] ?? "false")")
        print("   - Webcast Live: \(dataMap["webcast_live"] ?? "false")")

        print("\n📲 [iOS SWIFT] Calling Kotlin bridge for filter evaluation...")

        // Use shared Kotlin filter logic (same as Android)
        // This ensures consistent filtering behavior across platforms
        let result = IosNotificationBridge.shared.shouldShowNotification(data: dataMap)

        print("\n🎯 [iOS SWIFT] Filter Decision: \(result ? "SHOW ✅" : "SUPPRESS 🔇")")
        print("========================================\n")

        return result
    }

    // MARK: - Notification History

    /// Save notification to history for debugging
    private func saveNotificationToHistory(
        data: NotificationData,
        userInfo: [AnyHashable: Any],
        wasFiltered: Bool,
        filterReason: String?,
        wasShown: Bool
    ) {
        // Log full notification JSON
        if let jsonData = try? JSONSerialization.data(
            withJSONObject: userInfo, options: .prettyPrinted),
            let jsonString = String(data: jsonData, encoding: .utf8)
        {
            print("📦 Full Notification JSON:\n\(jsonString)")
        }

        print("💾 Saving to history: wasFiltered=\(wasFiltered), wasShown=\(wasShown)")

        // Convert userInfo to parallel arrays for Kotlin interop
        var keys: [String] = []
        var values: [String] = []

        for (key, value) in userInfo {
            if let keyString = key as? String {
                keys.append(keyString)
                values.append(String(describing: value))
            }
        }

        // Format display title and body (same logic as displayNotification)
        let displayTitle = data.isWebcastLive() ? "🔴 \(data.launchName)" : data.launchName
        let displayBody = data.displayBody()

        // Call Kotlin bridge to save notification
        IosPushMessagingBridge.shared.saveNotificationToHistory(
            notificationType: data.notificationType,
            launchId: data.launchId,
            launchUuid: data.launchUuid,
            launchName: data.launchName,
            launchImage: data.launchImage,
            launchNet: data.launchNet,
            launchLocation: data.launchLocation,
            webcast: data.webcast,
            webcastLive: data.webcastLive,
            agencyId: data.agencyId,
            locationId: data.locationId,
            displayedTitle: displayTitle,
            displayedBody: displayBody,
            rawDataKeys: keys,
            rawDataValues: values,
            wasFiltered: wasFiltered,
            filterReason: filterReason,
            wasShown: wasShown
        )

        print("💾 Saved notification to history: \(data.launchName) (filtered: \(wasFiltered))")
    }

    // MARK: - Deep Linking

    private func handleNotificationTap(userInfo: [AnyHashable: Any]) {
        // Spec 018 US5: notification_tapped had zero call sites — GA4 showed 0 rows in
        // 7 months. Kept in this single funnel so both the tap delegate and the
        // cold-start pending-tap path are counted. Matches the Kotlin AnalyticsEvent.
        let tapType = (userInfo["notification_type"] as? String) ?? "unknown"
        var tapParams: [String: Any] = ["type": tapType]
        if let launchId = (userInfo["launch_uuid"] as? String) ?? (userInfo["launch_id"] as? String) {
            tapParams["launch_id"] = launchId
        }
        Analytics.logEvent("notification_tapped", parameters: tapParams)

        // Custom admin notification: route by target_type.
        if isCustomNotification(userInfo) {
            handleCustomNotificationTap(userInfo: userInfo)
            return
        }

        // News notification: open the article IN-APP via the Compose NewsDetail screen
        // (internal WKWebView), mirroring the Android news_url/news_title deep link. This keeps
        // the user inside the app — back from the article returns into the app, not to Safari.
        if isNewsNotification(userInfo) {
            if let urlString = userInfo["article_url"] as? String, !urlString.isEmpty {
                let title = (userInfo["article_title"] as? String) ?? ""
                print("📰 Opening news article in-app: \(urlString)")
                DispatchQueue.main.async {
                    MainViewControllerKt.setNotificationNews(url: urlString, title: title)
                }
            } else {
                print("⚠️ News notification tapped but no valid article_url")
            }
            return
        }

        // Navigate to launch detail screen when notification is tapped
        guard let launchId = userInfo["launch_id"] as? String else {
            print("⚠️ No launch_id found in notification userInfo")
            return
        }

        print("🚀 Navigating to launch detail for ID: \(launchId)")
        // Dispatch to main thread to ensure Compose state is modified safely.
        // During cold-start, didFinishLaunchingWithOptions can fire before the
        // Compose UI is fully initialised; dispatching asynchronously gives the
        // run-loop a chance to finish setting up the view hierarchy first.
        DispatchQueue.main.async {
            MainViewControllerKt.setNotificationLaunchId(launchId: launchId)
        }
    }

    /// Route a tapped custom notification by its target_type.
    ///  - "launch" → launch detail (target_id is the launch UUID)
    ///  - "event"  → event navigation with target_id
    ///  - "news"   → open target_url externally
    ///  - "none"   → bring app to foreground, no navigation
    private func handleCustomNotificationTap(userInfo: [AnyHashable: Any]) {
        let targetType = (userInfo["target_type"] as? String) ?? "none"
        let targetId = (userInfo["target_id"] as? String) ?? ""
        let targetUrl = userInfo["target_url"] as? String

        print("📢 Custom notification tapped — target_type=\(targetType), target_id=\(targetId)")

        switch targetType.lowercased() {
        case "launch":
            guard !targetId.isEmpty else {
                print("⚠️ Custom launch target missing target_id")
                return
            }
            DispatchQueue.main.async {
                MainViewControllerKt.setNotificationLaunchId(launchId: targetId)
            }
        case "event":
            guard !targetId.isEmpty else {
                print("⚠️ Custom event target missing target_id")
                return
            }
            DispatchQueue.main.async {
                MainViewControllerKt.setNotificationEventId(eventId: targetId)
            }
        case "news":
            // Open custom-admin news in-app via NewsDetail (mirrors Android + the plain-news path).
            // Custom payloads carry no dedicated article title, so fall back to the notification
            // title if present.
            if let urlString = targetUrl, !urlString.isEmpty {
                let title = (userInfo["title"] as? String) ?? ""
                DispatchQueue.main.async {
                    MainViewControllerKt.setNotificationNews(url: urlString, title: title)
                }
            } else {
                print("⚠️ Custom news target missing/invalid target_url")
            }
        default:
            // "none" — just bring app to foreground; no navigation.
            print("📢 Custom notification with no deep-link target — opening app home")
        }
    }

    // MARK: - Broadcast-type Recognition

    private func isCustomNotification(_ userInfo: [AnyHashable: Any]) -> Bool {
        return (userInfo["notification_type"] as? String) == "custom"
    }

    private func isNewsNotification(_ userInfo: [AnyHashable: Any]) -> Bool {
        // Custom is checked first elsewhere; news is marked by article_id.
        return userInfo["article_id"] != nil
    }

    private func isEventNotification(_ userInfo: [AnyHashable: Any]) -> Bool {
        // Custom is checked first elsewhere (a custom-with-event-target carries event-like
        // fields but must read as custom). Plain events are marked by event_id.
        return userInfo["event_id"] != nil
    }

    /// Whether a broadcast-type notification (event / news / custom) may present a foreground
    /// banner: gated by the global kill switch AND — only while this device is still on the
    /// V5 broadcast — its own per-type toggle. Once the V5→V6 changeover has completed
    /// (`nse_v6_changeover_complete`) the subscription already encodes the toggle and the
    /// server only sends what was asked for, so re-checking locally could only suppress a
    /// wanted push. Reads the shared App Group UserDefaults the Kotlin NSEPreferenceBridge
    /// writes (keys mirror NSEFilterPreferences.Keys). Missing toggle keys default to TRUE —
    /// these topics are defaultEnabled in Kotlin, so a never-written key should not suppress
    /// them; a missing changeover key reads as "still on V5" (keep filtering).
    private func broadcastForegroundAllowed(toggleKey: String) -> Bool {
        let defaults = UserDefaults(suiteName: "group.me.spacelaunchnow.spacelaunchnow")

        let enabled = defaults?.object(forKey: "nse_enable_notifications") != nil
            ? defaults!.bool(forKey: "nse_enable_notifications")
            : true
        guard enabled else { return false }

        // Same gate as the NSE and the Kotlin LocalFilterPolicy.
        let onV6Topics = defaults?.bool(forKey: "nse_v6_changeover_complete") ?? false
        if onV6Topics { return true }

        let toggleOn = defaults?.object(forKey: toggleKey) != nil
            ? defaults!.bool(forKey: toggleKey)
            : true
        return toggleOn
    }

    // MARK: - NSE shown events (GA4)

    private static let nseShownQueueKey = "nse_shown_pending"
    private static let nseShownDrainQueue = DispatchQueue(
        label: "me.spacelaunchnow.nse-shown-drain", qos: .utility)

    /// Log `notification_shown` for every push the NotificationServiceExtension let through
    /// since the last drain. The NSE cannot log to Firebase Analytics, so it queues one
    /// "ts|type" entry per shown push in the App Group (see NSEShownQueue). Alert pushes never
    /// reach `scheduleNotification`, so they are counted only here and data-only pushes only
    /// there: no push is counted twice. Entries are removed after logging; entries the NSE
    /// appends during the drain stay queued for the next one.
    private func logPendingNseShownEvents() {
        Self.nseShownDrainQueue.async {
            guard let defaults = UserDefaults(suiteName: "group.me.spacelaunchnow.spacelaunchnow")
            else { return }
            let entries = defaults.stringArray(forKey: Self.nseShownQueueKey) ?? []
            if entries.isEmpty { return }

            for entry in entries {
                let type = entry.split(separator: "|", maxSplits: 1).dropFirst().first
                    .map(String.init) ?? "unknown"
                Analytics.logEvent(
                    "notification_shown",
                    parameters: [
                        "type": type.isEmpty ? "unknown" : type,
                        "platform": "ios",
                    ])
            }

            // Drop only the entries logged above; keep any the NSE added meanwhile.
            let current = defaults.stringArray(forKey: Self.nseShownQueueKey) ?? []
            let remaining = Array(current.dropFirst(entries.count))
            if remaining.isEmpty {
                defaults.removeObject(forKey: Self.nseShownQueueKey)
            } else {
                defaults.set(remaining, forKey: Self.nseShownQueueKey)
            }
            print("📊 Logged \(entries.count) NSE notification_shown event(s)")
        }
    }

    // MARK: - Helper Methods

    private func backgroundRefreshStatusString(_ status: UIBackgroundRefreshStatus) -> String {
        switch status {
        case .available:
            return "✅ Available"
        case .denied:
            return "❌ DENIED by user"
        case .restricted:
            return "⚠️  RESTRICTED by system"
        @unknown default:
            return "❓ Unknown"
        }
    }
}

// MARK: - Supporting Data Models

/// Parsed notification data structure (matches Android NotificationData.kt)
struct NotificationData {
    let notificationType: String
    let launchId: String
    let launchUuid: String
    let launchName: String
    let launchImage: String?
    let launchNet: String
    let launchLocation: String
    let webcast: String
    let webcastLive: String?
    let agencyId: String
    let locationId: String

    /// Check if webcast is live (matches Android implementation)
    func isWebcastLive() -> Bool {
        return webcastLive?.lowercased() == "true"
    }

    /// Check if webcast is available (matches Android implementation)
    func hasWebcast() -> Bool {
        return webcast.lowercased() == "true"
    }
}
