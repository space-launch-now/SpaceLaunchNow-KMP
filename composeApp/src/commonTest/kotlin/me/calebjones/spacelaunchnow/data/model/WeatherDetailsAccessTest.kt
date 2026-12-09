package me.calebjones.spacelaunchnow.data.model

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import me.calebjones.spacelaunchnow.analytics.events.AnalyticsEvent
import me.calebjones.spacelaunchnow.analytics.events.PaywallSource
import me.calebjones.spacelaunchnow.data.storage.TemporaryPremiumAccess
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Who sees the Premium part of the launch weather sheet (Tasks#1691): Premium and Lifetime yes,
 * Free and Legacy no, and anyone with a 24 h rewarded unlock.
 */
class WeatherDetailsAccessTest {

    private fun state(type: SubscriptionType, subscribed: Boolean = type != SubscriptionType.FREE, expiresAt: Long? = null) =
        SubscriptionState(
            isSubscribed = subscribed,
            subscriptionType = type,
            features = PremiumFeature.getFeaturesForType(type),
            expiresAt = expiresAt
        )

    @Test
    fun `Free has no weather details`() {
        assertFalse(SubscriptionState.free().hasFeature(PremiumFeature.WEATHER_DETAILS))
        assertFalse(state(SubscriptionType.FREE).hasFeature(PremiumFeature.WEATHER_DETAILS))
    }

    @Test
    fun `Premium has weather details`() {
        assertTrue(state(SubscriptionType.PREMIUM).hasFeature(PremiumFeature.WEATHER_DETAILS))
    }

    @Test
    fun `Lifetime has weather details`() {
        assertTrue(state(SubscriptionType.LIFETIME).hasFeature(PremiumFeature.WEATHER_DETAILS))
    }

    @Test
    fun `Legacy has no weather details`() {
        assertFalse(state(SubscriptionType.LEGACY).hasFeature(PremiumFeature.WEATHER_DETAILS))
        assertFalse(PremiumFeature.getBasicFeatures().contains(PremiumFeature.WEATHER_DETAILS))
        assertFalse(PremiumFeature.getFeaturesForType(SubscriptionType.LEGACY).contains(PremiumFeature.WEATHER_DETAILS))
    }

    @Test
    fun `a Premium plan that expired has no weather details`() {
        assertFalse(state(SubscriptionType.PREMIUM, expiresAt = 1L).hasFeature(PremiumFeature.WEATHER_DETAILS))
    }

    @Test
    fun `the Premium and Lifetime plans list the feature, the free plan does not`() {
        assertTrue(PremiumFeature.getPremiumFeatures().contains(PremiumFeature.WEATHER_DETAILS))
        assertTrue(PremiumFeature.getFeaturesForType(SubscriptionType.LIFETIME).contains(PremiumFeature.WEATHER_DETAILS))
        assertFalse(PremiumFeature.getFreeFeatures().contains(PremiumFeature.WEATHER_DETAILS))
    }

    private fun fakeDataStore(): DataStore<Preferences> {
        val state = MutableStateFlow(emptyPreferences())
        return object : DataStore<Preferences> {
            override val data = state
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
                val updated = transform(state.value)
                state.value = updated
                return updated
            }
        }
    }

    @Test
    fun `the 24 h unlock opens the weather details and nothing else`() = runTest {
        val access = TemporaryPremiumAccess(fakeDataStore())
        assertFalse(access.hasTemporaryAccess(PremiumFeature.WEATHER_DETAILS))

        access.grantTemporaryAccess(PremiumFeature.WEATHER_DETAILS)

        assertTrue(access.hasTemporaryAccess(PremiumFeature.WEATHER_DETAILS))
        assertFalse(access.hasTemporaryAccess(PremiumFeature.CUSTOM_THEMES))
        assertTrue(access.getTemporaryAccessInfo(PremiumFeature.WEATHER_DETAILS)?.hasAccess == true)
    }

    @Test
    fun `the unlock ends when temporary access is cleared`() = runTest {
        val access = TemporaryPremiumAccess(fakeDataStore())
        access.grantTemporaryAccess(PremiumFeature.WEATHER_DETAILS)
        access.clearAllTemporaryAccess()
        assertFalse(access.hasTemporaryAccess(PremiumFeature.WEATHER_DETAILS))
    }

    @Test
    fun `a theme unlock does not open the weather details`() = runTest {
        val access = TemporaryPremiumAccess(fakeDataStore())
        access.grantTemporaryAccess(PremiumFeature.CUSTOM_THEMES)
        assertFalse(access.hasTemporaryAccess(PremiumFeature.WEATHER_DETAILS))
    }

    @Test
    fun `the weather analytics event carries feature weather_details and no launch data`() {
        val event = AnalyticsEvent.WeatherDetailsAction("locked_viewed")
        assertEquals("weather_details_action", event.name)
        assertEquals(mapOf("feature" to "weather_details", "action" to "locked_viewed"), event.toParameters())
        assertEquals("weather_details", PaywallSource.WEATHER_DETAILS.value)
    }
}
