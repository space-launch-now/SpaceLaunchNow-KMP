package me.calebjones.spacelaunchnow.ui.ads

import app.lexilabs.basic.ads.BasicAds
import app.lexilabs.basic.ads.DependsOnGoogleMobileAds
import app.lexilabs.basic.ads.RequestConfiguration
import me.calebjones.spacelaunchnow.util.logging.logger
import platform.AppTrackingTransparency.ATTrackingManager
import platform.AppTrackingTransparency.ATTrackingManagerAuthorizationStatusAuthorized

/**
 * Receives the App Tracking Transparency decision for mediated ad networks that need it before
 * the Google Mobile Ads SDK starts (Meta: `FBAdSettings.setAdvertiserTrackingEnabled`).
 *
 * The shared framework cannot link FBAudienceNetwork, so Swift implements this and registers it
 * from AppDelegate before the Compose view controller exists:
 *   AdInitializer.shared.advertiserTrackingFlagSetter = MetaAdvertiserTrackingFlagSetter()
 */
interface AdvertiserTrackingFlagSetter {
    fun setAdvertiserTrackingEnabled(enabled: Boolean)
}

/**
 * iOS implementation of AdInitializer using BasicAds library
 */
@OptIn(DependsOnGoogleMobileAds::class)
actual object AdInitializer {
    private val log = logger()
    actual val isSupported: Boolean = true

    private var isInitialized = false

    /** Swift-side hook; see [AdvertiserTrackingFlagSetter]. */
    var advertiserTrackingFlagSetter: AdvertiserTrackingFlagSetter? = null

    actual fun initialize(context: Any?, isDebug: Boolean, testDeviceIds: List<String>): Boolean {
        if (isInitialized) {
            log.w { "⚠️ AdInitializer (iOS): Already initialized" }
            return true
        }

        // Before the SDK starts, never after: see the expect declaration.
        configure(isDebug, testDeviceIds)

        return try {
            // Meta reads this flag at SDK start, so it has to be set before BasicAds.initialize.
            syncAdvertiserTrackingFlag()
            log.d { "🎯 AdInitializer (iOS): Initializing BasicAds (no context required)" }
            BasicAds.initialize(null) // iOS doesn't require context
            isInitialized = true
            log.d { "✅ AdInitializer (iOS): BasicAds initialized successfully" }
            true
        } catch (e: Exception) {
            log.e(e) { "❌ AdInitializer (iOS): Failed to initialize BasicAds: ${e.message}" }
            false
        }
    }

    /**
     * Pushes the current ATT status to the registered [AdvertiserTrackingFlagSetter]. Only
     * `authorized` enables advertiser tracking; not determined, restricted and denied all disable
     * it. Runs before [initialize] starts the SDK and again when the ATT prompt resolves.
     */
    fun syncAdvertiserTrackingFlag() {
        val setter = advertiserTrackingFlagSetter
        if (setter == null) {
            log.w { "AdInitializer (iOS): No AdvertiserTrackingFlagSetter registered, Meta keeps its default" }
            return
        }
        val authorized =
            ATTrackingManager.trackingAuthorizationStatus == ATTrackingManagerAuthorizationStatusAuthorized
        try {
            setter.setAdvertiserTrackingEnabled(authorized)
            log.d { "AdInitializer (iOS): Advertiser tracking flag set to $authorized" }
        } catch (e: Exception) {
            log.w(e) { "AdInitializer (iOS): Failed to set advertiser tracking flag: ${e.message}" }
        }
    }

    private fun configure(isDebug: Boolean, testDeviceIds: List<String>) {
        try {
            BasicAds.configuration = RequestConfiguration(
                maxAdContentRating = RequestConfiguration.MAX_AD_CONTENT_RATING_PG,
                publisherPrivacyPersonalizationState = RequestConfiguration.PublisherPrivacyPersonalizationState.ENABLED,
                tagForChildDirectedTreatment = RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_FALSE,
                tagForUnderAgeOfConsent = RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_FALSE,
                testDeviceIds = testDeviceIds
            )
            log.d { "✅ AdInitializer (iOS): Configuration applied (Debug: $isDebug, Test devices: ${testDeviceIds.size})" }
        } catch (e: Exception) {
            log.e(e) { "❌ AdInitializer (iOS): Failed to configure: ${e.message}" }
        }
    }
}
