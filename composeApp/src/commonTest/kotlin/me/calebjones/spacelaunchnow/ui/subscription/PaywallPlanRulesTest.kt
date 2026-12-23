package me.calebjones.spacelaunchnow.ui.subscription

import me.calebjones.spacelaunchnow.data.model.SubscriptionState
import me.calebjones.spacelaunchnow.data.model.SubscriptionType
import kotlin.test.Test
import kotlin.test.assertEquals

class PaywallPlanRulesTest {

    private fun state(type: SubscriptionType, productId: String? = null) =
        SubscriptionState(isSubscribed = type != SubscriptionType.FREE, subscriptionType = type, productId = productId)

    @Test
    fun `plan types map to user states`() {
        assertEquals(UserState.NEW_USER, determineUserState(state(SubscriptionType.FREE)))
        assertEquals(UserState.LEGACY_USER, determineUserState(state(SubscriptionType.LEGACY)))
        assertEquals(UserState.LIFETIME_USER, determineUserState(state(SubscriptionType.LIFETIME)))
    }

    @Test
    fun `premium reads monthly from the product id and is annual otherwise`() {
        assertEquals(UserState.MONTHLY_SUBSCRIBER, determineUserState(state(SubscriptionType.PREMIUM, "pro_Monthly")))
        assertEquals(UserState.MONTHLY_SUBSCRIBER, determineUserState(state(SubscriptionType.PREMIUM, "sub:base-plan")))
        assertEquals(UserState.MONTHLY_SUBSCRIBER, determineUserState(state(SubscriptionType.PREMIUM, "sub:base_plan")))
        assertEquals(UserState.ANNUAL_SUBSCRIBER, determineUserState(state(SubscriptionType.PREMIUM, "pro_annual")))
        assertEquals(UserState.ANNUAL_SUBSCRIBER, determineUserState(state(SubscriptionType.PREMIUM, null)))
    }

    @Test
    fun `packages shown per user state`() {
        assertEquals(PackagesToShow(true, true, true, true), getPackagesToShow(UserState.NEW_USER))
        assertEquals(PackagesToShow(true, true, true, false), getPackagesToShow(UserState.LEGACY_USER))
        assertEquals(PackagesToShow(true, true, false, true), getPackagesToShow(UserState.MONTHLY_SUBSCRIBER))
        assertEquals(PackagesToShow(true, false, false, true), getPackagesToShow(UserState.ANNUAL_SUBSCRIBER))
        assertEquals(PackagesToShow(false, false, false, false), getPackagesToShow(UserState.LIFETIME_USER))
    }
}
