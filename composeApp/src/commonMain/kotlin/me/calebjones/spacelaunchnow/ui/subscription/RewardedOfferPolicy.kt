package me.calebjones.spacelaunchnow.ui.subscription

import me.calebjones.spacelaunchnow.analytics.events.PaywallSource

/**
 * Decides where the rewarded "24 h of premium" offer ([TemporaryPremiumCard]) shows next to a
 * premium gate. Pure logic, so it is unit tested without a UI.
 *
 * The offer shows on the paywall that a locked theme or widget control opens, to free users only.
 * "Free" is the caller's own entitlement check; this policy adds no second one.
 */
object RewardedOfferPolicy {
    private val gateSources: Set<String> = setOf(
        PaywallSource.THEME_PROMPT.value,
        PaywallSource.THEME_RESET.value,
        PaywallSource.THEME_WIDGET_APPLY.value,
        PaywallSource.WIDGET_LOCK.value,
    )

    /** Paid access as the theme screen reads it. Legacy counts as paid: its plan has AD_FREE, so no rewarded ad can load. */
    fun hasPaidAccess(isSubscribed: Boolean, isExpired: Boolean, isLegacy: Boolean): Boolean =
        (isSubscribed && !isExpired) || isLegacy

    fun shouldOffer(paywallSource: String, hasPermanentPremium: Boolean): Boolean =
        !hasPermanentPremium && paywallSource in gateSources

    /** The `source` on the rewarded ad events; "paywall_" keeps it apart from the theme screen card. */
    fun analyticsSource(paywallSource: String): String = "paywall_$paywallSource"
}
