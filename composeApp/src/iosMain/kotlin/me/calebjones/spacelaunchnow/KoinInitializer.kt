package me.calebjones.spacelaunchnow

import kotlinx.coroutines.launch
import me.calebjones.spacelaunchnow.data.notifications.IosPushMessagingBridge
import me.calebjones.spacelaunchnow.data.notifications.v6.ReconcileTrigger
import me.calebjones.spacelaunchnow.data.storage.NotificationHistoryStorage
import me.calebjones.spacelaunchnow.util.logging.SpaceLogger
import org.koin.mp.KoinPlatform.getKoin

/**
 * Called from Swift (e.g. `AppDelegate.application(_:didFinishLaunchingWithOptions:)`)
 * after Koin has started and after RevenueCat has been configured by `IosBillingManager`.
 */
fun startRevenueCatAttributesSyncer() {
    val koin = getKoin()
    val rcSyncer =
        koin.get<me.calebjones.spacelaunchnow.data.billing.RevenueCatAttributesSyncer>()
    val tempAccess =
        koin.get<me.calebjones.spacelaunchnow.data.storage.TemporaryPremiumAccess>()
    val appPrefs =
        koin.get<me.calebjones.spacelaunchnow.data.storage.AppPreferences>()
    val themePrefs =
        koin.get<me.calebjones.spacelaunchnow.data.storage.ThemePreferences>()
    val repository =
        koin.get<me.calebjones.spacelaunchnow.data.repository.SubscriptionRepository>()

    @Suppress("OPT_IN_USAGE")
    val scope = kotlinx.coroutines.GlobalScope

    rcSyncer.start(
        scope = scope,
        subscriptionStateFlow = kotlinx.coroutines.flow.flow {
            repository.state.collect { emit(it.subscriptionType.name.lowercase()) }
        },
        themeModeFlow = kotlinx.coroutines.flow.flow {
            appPrefs.themeFlow.collect { emit(it.name.lowercase()) }
        },
        hasCustomThemeFlow = kotlinx.coroutines.flow.flow {
            themePrefs.customPrimaryColorFlow.collect { emit(it != null) }
        },
        grantsTotalFlow = tempAccess.grantsTotalFlow,
        adsShownTotalFlow = tempAccess.adsShownTotalFlow,
        tempAccessActiveFlow = kotlinx.coroutines.flow.flow {
            tempAccess.accessChangeTrigger.collect {
                val active = tempAccess.hasTemporaryAccess(
                    me.calebjones.spacelaunchnow.data.model.PremiumFeature.CUSTOM_THEMES
                ) || tempAccess.hasTemporaryAccess(
                    me.calebjones.spacelaunchnow.data.model.PremiumFeature.ADVANCED_WIDGETS
                ) || tempAccess.hasTemporaryAccess(
                    me.calebjones.spacelaunchnow.data.model.PremiumFeature.WIDGETS_CUSTOMIZATION
                )
                emit(active)
            }
        },
    )

    // Funnel user properties (spec 014 FR-4): app-scoped mirror of subscription
    // dimensions into Firebase user properties. Same lifecycle as the RC syncer,
    // so the existing Swift call site starts both.
    koin.get<me.calebjones.spacelaunchnow.analytics.FunnelUserPropertySyncer>()
        .start(scope = scope, subscriptionStateFlow = repository.state)
}

/**
 * Called from Swift (`AppDelegate.didRegisterForRemoteNotificationsWithDeviceToken`)
 * with the hex-encoded APNS token. Routes through the KMP SDK so the iOS app no
 * longer needs to link the native RevenueCat framework directly.
 *
 * Must never throw: this crosses the Kotlin->ObjC boundary with no `@Throws`, so any
 * escaping exception is an unconditional process abort. APNs registration can be
 * delivered before Koin (or the RevenueCat SDK) has started; RevenueCat re-syncs the
 * token on the next launch, so dropping it here is safe.
 */
fun setRevenueCatPushToken(tokenHex: String) {
    val log = SpaceLogger.getLogger("KoinInitializer")
    val koin = org.koin.mp.KoinPlatformTools.defaultContext().getOrNull() ?: run {
        log.i { "APNs token arrived before Koin started; RC push token will sync on next launch" }
        return
    }
    runCatching {
        koin.get<me.calebjones.spacelaunchnow.data.billing.RevenueCatAttributes>()
            .setPushToken(tokenHex)
    }.onFailure { log.e(it) { "Failed to forward APNS token to RevenueCat" } }
}

/**
 * Called from Swift (`AppDelegate.didRegisterForRemoteNotificationsWithDeviceToken`)
 * once `Messaging.apnsToken` has been set. Firebase iOS declines every FCM
 * token/topic call until then, so a V6 subscription reconcile that ran earlier in
 * this launch has failed fast; this re-runs it -- the iOS counterpart of the
 * Android onNewToken reconcile. Safe before Koin is up (no-op): the app-start
 * reconcile then runs with APNs already registered.
 */
fun onApnsTokenRegistered() {
    val log = SpaceLogger.getLogger("KoinInitializer")
    val koin = org.koin.mp.KoinPlatformTools.defaultContext().getOrNull() ?: run {
        log.i { "APNs registered before Koin started; the app-start reconcile covers it" }
        return
    }
    val repository = koin.get<me.calebjones.spacelaunchnow.data.repository.NotificationRepository>()

    @Suppress("OPT_IN_USAGE")
    val scope = kotlinx.coroutines.GlobalScope
    scope.launch(kotlinx.coroutines.Dispatchers.Default) {
        runCatching { repository.reconcileSubscriptions(ReconcileTrigger.POST_APNS) }
            .onSuccess { log.i { "Post-APNs V6 reconcile: attempted=${it.attempted} failed=${it.failed} skipped=${it.skipped}" } }
            .onFailure { log.e(it) { "Post-APNs V6 reconcile failed; next start or save retries" } }
    }
}
