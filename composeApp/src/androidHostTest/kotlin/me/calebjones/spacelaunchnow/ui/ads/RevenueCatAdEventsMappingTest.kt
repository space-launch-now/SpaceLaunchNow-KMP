package me.calebjones.spacelaunchnow.ui.ads

import com.revenuecat.purchases.kmp.models.AdFormat
import com.revenuecat.purchases.kmp.models.AdMediatorName
import com.revenuecat.purchases.kmp.models.AdRevenuePrecision
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RevenueCatAdEventsMappingTest {

    private val banner = TrackedAd(
        type = AdType.BANNER,
        adUnitId = "ca-app-pub-1/2",
        impressionId = "response-1",
        placement = "NAVIGATION",
        networkName = "AdMob Network",
    )

    @Test
    fun revenueKeepsEveryFieldOfTheAd() {
        val data = AdEvent.Revenue(banner, 1_250L, "USD", AdRevenuePrecisionType.ESTIMATED).toRevenueCat()

        assertEquals("AdMob Network", data.networkName)
        assertEquals(AdMediatorName.AD_MOB, data.mediatorName)
        assertEquals(AdFormat.BANNER, data.adFormat)
        assertEquals("NAVIGATION", data.placement)
        assertEquals("ca-app-pub-1/2", data.adUnitId)
        assertEquals("response-1", data.impressionId)
        assertEquals(1_250L, data.revenueMicros)
        assertEquals("USD", data.currency)
        assertEquals(AdRevenuePrecision.ESTIMATED, data.precision)
    }

    @Test
    fun lifecycleEventsShareTheAdFields() {
        val loaded = AdEvent.Loaded(banner).toRevenueCat()
        val displayed = AdEvent.Displayed(banner).toRevenueCat()
        val opened = AdEvent.Opened(banner).toRevenueCat()

        assertEquals(listOf("response-1", "response-1", "response-1"), listOf(loaded.impressionId, displayed.impressionId, opened.impressionId))
        assertEquals(listOf(AdFormat.BANNER, AdFormat.BANNER, AdFormat.BANNER), listOf(loaded.adFormat, displayed.adFormat, opened.adFormat))
        assertEquals("NAVIGATION", loaded.placement)
        assertEquals("ca-app-pub-1/2", opened.adUnitId)
    }

    @Test
    fun fullScreenFormatsMapToTheirRevenueCatFormat() {
        val interstitial = AdEvent.Loaded(TrackedAd(AdType.INTERSTITIAL, "unit", "id")).toRevenueCat()
        val rewarded = AdEvent.Loaded(TrackedAd(AdType.REWARDED, "unit", "id")).toRevenueCat()

        assertEquals(AdFormat.INTERSTITIAL, interstitial.adFormat)
        assertEquals(AdFormat.REWARDED, rewarded.adFormat)
        assertNull(interstitial.networkName)
        assertNull(interstitial.placement)
    }

    @Test
    fun loadFailureCarriesTheErrorCode() {
        val data = AdEvent.FailedToLoad(AdType.BANNER, "ca-app-pub-1/2", "BANNER", 3).toRevenueCat()

        assertEquals(AdMediatorName.AD_MOB, data.mediatorName)
        assertEquals(AdFormat.BANNER, data.adFormat)
        assertEquals("BANNER", data.placement)
        assertEquals("ca-app-pub-1/2", data.adUnitId)
        assertEquals(3, data.mediatorErrorCode)
    }

    /**
     * purchases-kmp is on the Android and iOS targets only and the project has no source set for
     * those two alone, so the mapping lives in two files. They must stay the same text.
     */
    @Test
    fun androidAndIosMappingFilesAreTheSame() {
        val ads = "kotlin/me/calebjones/spacelaunchnow/ui/ads"
        val android = File("src/androidMain/$ads/RevenueCatAdEvents.android.kt")
        val ios = File("src/iosMain/$ads/RevenueCatAdEvents.ios.kt")

        assertEquals(android.readText(), ios.readText())
    }
}
