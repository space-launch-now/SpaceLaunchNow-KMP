package me.calebjones.spacelaunchnow.ui.subscription

import me.calebjones.spacelaunchnow.analytics.events.PaywallSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RewardedOfferPolicyTest {

    private val gateSources = listOf(
        PaywallSource.THEME_PROMPT,
        PaywallSource.THEME_RESET,
        PaywallSource.THEME_WIDGET_APPLY,
        PaywallSource.WIDGET_LOCK,
    )

    @Test
    fun offersAtEveryThemeAndWidgetGateToFreeUsers() {
        gateSources.forEach { source ->
            assertTrue(
                RewardedOfferPolicy.shouldOffer(source.value, hasPermanentPremium = false),
                "expected an offer at ${source.value}"
            )
        }
    }

    @Test
    fun neverOffersToPermanentPremiumUsers() {
        gateSources.forEach { source ->
            assertFalse(RewardedOfferPolicy.shouldOffer(source.value, hasPermanentPremium = true))
        }
    }

    @Test
    fun doesNotOfferOnPaywallsThatAreNotPremiumFeatureGates() {
        val others = PaywallSource.entries - gateSources.toSet()
        others.forEach { source ->
            assertFalse(
                RewardedOfferPolicy.shouldOffer(source.value, hasPermanentPremium = false),
                "unexpected offer at ${source.value}"
            )
        }
        assertFalse(RewardedOfferPolicy.shouldOffer("unknown_source", hasPermanentPremium = false))
    }

    @Test
    fun analyticsSourceIsDistinctPerGate() {
        val sources = gateSources.map { RewardedOfferPolicy.analyticsSource(it.value) }
        assertEquals(sources.size, sources.toSet().size)
        sources.forEach { assertTrue(it.startsWith("paywall_")) }
        assertEquals("paywall_widget_lock", RewardedOfferPolicy.analyticsSource("widget_lock"))
    }

    @Test
    fun paidAccessMatchesThemeScreenAndCoversLegacy() {
        assertTrue(RewardedOfferPolicy.hasPaidAccess(isSubscribed = true, isExpired = false, isLegacy = false))
        assertFalse(RewardedOfferPolicy.hasPaidAccess(isSubscribed = true, isExpired = true, isLegacy = false))
        assertFalse(RewardedOfferPolicy.hasPaidAccess(isSubscribed = false, isExpired = false, isLegacy = false))
        assertTrue(RewardedOfferPolicy.hasPaidAccess(isSubscribed = true, isExpired = false, isLegacy = true))
    }
}
