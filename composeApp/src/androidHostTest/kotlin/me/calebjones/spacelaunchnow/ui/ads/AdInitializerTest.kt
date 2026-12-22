package me.calebjones.spacelaunchnow.ui.ads

import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class AdInitializerTest {

    /**
     * A null context stops BasicAds.initialize before it touches the SDK, so whatever the SDK
     * holds afterwards was set before the start. Set after it, on WebView 149+, the main thread
     * deadlocks with the SDK's init thread.
     */
    @Test
    fun requestConfigurationIsAppliedBeforeTheSdkStarts() {
        val started = AdInitializer.initialize(
            context = null,
            isDebug = true,
            testDeviceIds = listOf("TEST_DEVICE"),
        )

        assertFalse(started)
        val applied = MobileAds.getRequestConfiguration()
        assertEquals(listOf("TEST_DEVICE"), applied.testDeviceIds)
        assertEquals(RequestConfiguration.MAX_AD_CONTENT_RATING_PG, applied.maxAdContentRating)
        assertEquals(
            RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_FALSE,
            applied.tagForChildDirectedTreatment
        )
        assertEquals(
            RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_FALSE,
            applied.tagForUnderAgeOfConsent
        )
        assertEquals(
            RequestConfiguration.PublisherPrivacyPersonalizationState.ENABLED,
            applied.publisherPrivacyPersonalizationState
        )
    }
}
