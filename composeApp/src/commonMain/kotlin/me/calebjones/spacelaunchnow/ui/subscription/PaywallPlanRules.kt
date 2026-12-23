package me.calebjones.spacelaunchnow.ui.subscription

import me.calebjones.spacelaunchnow.data.model.SubscriptionState
import me.calebjones.spacelaunchnow.data.model.SubscriptionType

/**
 * User State enum - Represents the 5 different user states for package filtering
 */
enum class UserState {
    NEW_USER,           // No previous SKUs
    LEGACY_USER,        // Has legacy SKUs
    MONTHLY_SUBSCRIBER, // Active monthly subscription
    ANNUAL_SUBSCRIBER,  // Active annual subscription
    LIFETIME_USER       // Has lifetime purchase
}

/**
 * Packages to Show - Flags indicating which packages to display
 */
data class PackagesToShow(
    val showLifetime: Boolean,
    val showAnnual: Boolean,
    val showMonthly: Boolean,
    val showPerks: Boolean
)

/**
 * Determine the user's current state based on their subscription
 *
 * @param subscriptionState Current subscription state from repository
 * @return UserState enum representing user's subscription status
 */
internal fun determineUserState(
    subscriptionState: SubscriptionState
): UserState {
    return when (subscriptionState.subscriptionType) {
        SubscriptionType.LIFETIME -> UserState.LIFETIME_USER
        SubscriptionType.PREMIUM -> {
            // For Premium users, determine if monthly or annual based on productId
            val isMonthly = subscriptionState.productId?.let { productId ->
                productId.contains("monthly", ignoreCase = true) ||
                        productId.contains("base-plan", ignoreCase = true) ||
                        productId.contains("base_plan", ignoreCase = true)
            } ?: false

            if (isMonthly) UserState.MONTHLY_SUBSCRIBER else UserState.ANNUAL_SUBSCRIBER
        }

        SubscriptionType.LEGACY -> UserState.LEGACY_USER
        SubscriptionType.FREE -> UserState.NEW_USER
    }
}

/**
 * Get packages to show based on user state
 *
 * Rules:
 * 1) New User - Show all (lifetime, annual, monthly)
 * 2) Legacy User - Show lifetime and monthly (no annual - they can upgrade to Pro monthly or go straight to lifetime)
 * 3) Monthly Subscriber (Pro) - Show lifetime only (already have Pro, can only upgrade to lifetime)
 * 4) Annual Subscriber (Pro) - Show lifetime only (already have Pro, can only upgrade to lifetime)
 * 5) Lifetime User - Show nothing (they have the best tier)
 *
 * @param userState The user's current state
 * @return PackagesToShow with boolean flags for each package type
 */
internal fun getPackagesToShow(
    userState: UserState
): PackagesToShow {
    return when (userState) {
        UserState.NEW_USER -> PackagesToShow(
            showLifetime = true,
            showAnnual = true,
            showMonthly = true,
            showPerks = true
        )

        UserState.LEGACY_USER -> PackagesToShow(
            showLifetime = true,   // Show lifetime upgrade option
            showAnnual = true,    // Don't show annual (they can upgrade to lifetime)
            showMonthly = true,     // Show monthly Pro option
            showPerks = false
        )

        UserState.MONTHLY_SUBSCRIBER -> PackagesToShow(
            showLifetime = true,   // Pro users get lifetime upgrade option only
            showAnnual = true,    // Don't show annual (they're already Pro)
            showMonthly = false,    // Don't show monthly (they already have it)
            showPerks = true

        )

        UserState.ANNUAL_SUBSCRIBER -> PackagesToShow(
            showLifetime = true,   // Pro users get lifetime upgrade option only
            showAnnual = false,    // Don't show annual (they already have it)
            showMonthly = false,    // Don't show monthly (they're already Pro)
            showPerks = true
        )

        UserState.LIFETIME_USER -> PackagesToShow(
            showLifetime = false,  // They already have lifetime
            showAnnual = false,    // No downgrades
            showMonthly = false,    // No downgrades
            showPerks = false
        )
    }
}
