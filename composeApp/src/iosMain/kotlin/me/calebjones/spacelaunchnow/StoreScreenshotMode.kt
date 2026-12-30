package me.calebjones.spacelaunchnow

import kotlinx.coroutines.runBlocking
import me.calebjones.spacelaunchnow.data.model.SubscriptionType
import me.calebjones.spacelaunchnow.data.storage.AppPreferences
import me.calebjones.spacelaunchnow.data.subscription.LocalSubscriptionStorage
import me.calebjones.spacelaunchnow.ui.viewmodel.ThemeOption
import me.calebjones.spacelaunchnow.util.BuildConfig
import me.calebjones.spacelaunchnow.util.logging.SpaceLogger
import org.koin.mp.KoinPlatform.getKoin
import platform.Foundation.NSUserDefaults

private val log by lazy { SpaceLogger.getLogger("StoreScreenshotMode") }

/** App Store screenshot run (Tasks#2269). `capture/run.sh` sets this key in the simulator with `defaults write`. */
private const val ENABLED_KEY = "slnStoreScreenshots"

/** Optional: a spacelaunchnow.app web link to open at launch, for example `https://spacelaunchnow.app/starship`. */
private const val WEB_LINK_KEY = "slnOpenWebLink"

private const val DEMO_PRODUCT_ID = "store_screenshots_demo"

/**
 * Puts a debug build into the state the App Store screenshots need, so a script can capture the
 * screens with no hand work: Premium (no ads, widgets unlocked), the Night theme and every
 * first-run screen and prompt marked as seen.
 *
 * It does nothing in a release build (`BuildConfig.IS_DEBUG` is false there) and nothing unless the
 * app's user defaults hold `slnStoreScreenshots = YES`. A real user never has that key.
 *
 * Call it once, after Koin has started and before the first screen is drawn.
 *
 * @return the web link to open (key `slnOpenWebLink`), or null.
 */
internal fun applyStoreScreenshotMode(): String? {
    if (!BuildConfig.IS_DEBUG) return null
    val defaults = NSUserDefaults.standardUserDefaults
    if (!defaults.boolForKey(ENABLED_KEY)) return null

    try {
        val koin = getKoin()
        val subscriptions = koin.get<LocalSubscriptionStorage>()
        val preferences = koin.get<AppPreferences>()
        runBlocking {
            subscriptions.setDebugSubscription(SubscriptionType.LIFETIME, DEMO_PRODUCT_ID)
            preferences.updateTheme(ThemeOption.Dark)
            preferences.setOnboardingCompleted(true)
            preferences.setLiveOnboardingCompleted(true)
            preferences.setOnboardingPaywallV1Shown(true)
            preferences.setBetaWarningShown(true)
            preferences.setUserHasRated(true)
            preferences.setInitialPrewarmCompleted()
            preferences.markWinbackSheetShown()
        }
        log.i { "Store screenshot mode on: Premium, Night theme, first-run screens skipped" }
    } catch (e: Exception) {
        // A screenshot run must never stop the app from starting.
        log.e(e) { "Store screenshot mode could not be applied" }
    }
    return defaults.stringForKey(WEB_LINK_KEY)?.takeIf { it.isNotBlank() }
}
