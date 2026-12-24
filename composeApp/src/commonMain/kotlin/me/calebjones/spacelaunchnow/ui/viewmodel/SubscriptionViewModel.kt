package me.calebjones.spacelaunchnow.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import me.calebjones.spacelaunchnow.PlatformType
import me.calebjones.spacelaunchnow.analytics.DatadogLogger
import me.calebjones.spacelaunchnow.analytics.core.AnalyticsManager
import me.calebjones.spacelaunchnow.analytics.events.AnalyticsEvent
import me.calebjones.spacelaunchnow.data.billing.BillingManager
import me.calebjones.spacelaunchnow.data.billing.PurchaseFlowException
import me.calebjones.spacelaunchnow.data.model.PremiumFeature
import me.calebjones.spacelaunchnow.data.model.ProductInfo
import me.calebjones.spacelaunchnow.data.model.ProductPricing
import me.calebjones.spacelaunchnow.data.model.SubscriptionState
import me.calebjones.spacelaunchnow.data.repository.SubscriptionRepository
import me.calebjones.spacelaunchnow.getPlatform
import me.calebjones.spacelaunchnow.util.logging.logger
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import me.calebjones.spacelaunchnow.util.ErrorKind
import me.calebjones.spacelaunchnow.util.toErrorKind
import me.calebjones.spacelaunchnow.util.toUserMessage
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.subscription_error_purchase_failed
import spacelaunchnow_kmp.composeapp.generated.resources.subscription_error_restore_failed
import spacelaunchnow_kmp.composeapp.generated.resources.subscription_error_verify_failed

/**
 * ViewModel for subscription management
 *
 * Phase 7: Updated to use platform-agnostic BillingManager instead of RevenueCatManager
 */
class SubscriptionViewModel(
    private val repository: SubscriptionRepository,
    private val billingManager: BillingManager,
    private val analyticsManager: AnalyticsManager
) : ViewModel() {

    private val log = logger()

    // ========== Analytics (spec 014 conversion funnel) ==========

    private fun platformName(): String = when (getPlatform().type) {
        PlatformType.ANDROID -> "android"
        PlatformType.IOS -> "ios"
        PlatformType.DESKTOP -> "desktop"
    }

    /** Single source for the FR-4 subscriber-context dimensions — do not read state at call sites. */
    private fun funnelDimensions(): AnalyticsEvent.FunnelDimensions {
        val state = subscriptionState.value
        return AnalyticsEvent.FunnelDimensions(
            subscriptionType = state.subscriptionType.name.lowercase(),
            isTrial = state.isInTrialPeriod,
            activeEntitlements = billingManager.getActiveEntitlements().sorted().joinToString(","),
            platform = platformName()
        )
    }

    /** Dual-pipeline emission: Firebase via AnalyticsManager, Datadog explicitly (spec 014 FR-6). */
    private fun trackFunnelStep(event: AnalyticsEvent) {
        analyticsManager.track(event)
        DatadogLogger.info(event.name, event.toParameters())
    }

    /** The RevenueCat app user ID for support, or null when billing has none. */
    fun getAppUserId(): String? = billingManager.getAppUserId()

    fun trackPaywallViewed(source: String) {
        trackFunnelStep(AnalyticsEvent.PaywallViewed(source = source, dimensions = funnelDimensions()))
    }

    fun trackTierSelected(type: ProductType, productId: String, source: String = "support_us") {
        val tier = when (type) {
            ProductType.MONTHLY -> "monthly"
            ProductType.ANNUAL -> "annual"
            ProductType.LIFETIME -> "lifetime"
        }
        trackFunnelStep(
            AnalyticsEvent.PaywallTierSelected(
                tier = tier,
                productId = productId,
                source = source,
                dimensions = funnelDimensions()
            )
        )
    }

    fun trackPaywallDismissed(source: String, secondsOnScreen: Long) {
        trackFunnelStep(
            AnalyticsEvent.PaywallDismissed(
                source = source,
                secondsOnScreen = secondsOnScreen,
                dimensions = funnelDimensions()
            )
        )
    }

    /** Fires paywall_dismissed only when the user leaves without a subscription (a purchase is not a dismiss). */
    fun trackPaywallDismissedIfNotSubscribed(source: String, secondsOnScreen: Long) {
        if (!repository.state.value.isSubscribed) trackPaywallDismissed(source, secondsOnScreen)
    }

    // Subscription state from repository
    val subscriptionState: StateFlow<SubscriptionState> = repository.state

    // UI-specific state
    private val _uiState = MutableStateFlow(SubscriptionUiState())
    val uiState: StateFlow<SubscriptionUiState> = _uiState.asStateFlow()

    // Available products - platform-agnostic list
    private val _availableProducts = MutableStateFlow<List<ProductInfo>>(emptyList())
    val availableProducts: StateFlow<List<ProductInfo>> = _availableProducts.asStateFlow()

    init {
        // Initialize repository on creation
        viewModelScope.launch {
            repository.initialize()
            // Load available products from BillingManager
            loadAvailableProducts()
        }

        // User-property mirroring of these dimensions lives in
        // FunnelUserPropertySyncer (app-scoped), NOT here: a viewModelScope
        // collector would duplicate per VM instance and leak across unit tests.
    }

    /**
     * Load available products from BillingManager and derive pricing
     */
    private fun loadAvailableProducts() {
        viewModelScope.launch {
            billingManager.getAvailableProducts().fold(
                onSuccess = { products ->
                    _availableProducts.value = products
                    log.i { "Loaded ${products.size} products from BillingManager" }

                    // Empty products means billing is unavailable on this platform (e.g. Desktop)
                    if (products.isEmpty()) {
                        log.i { "No products available - marking billing as unavailable" }
                        _uiState.value = _uiState.value.copy(billingUnavailable = true)
                        return@fold
                    }

                    // Find products by RevenueCat package identifier
                    val monthlyProduct = products.find {
                        it.basePlanId?.contains("monthly", ignoreCase = true) == true
                    }
                    val yearlyProduct = products.find {
                        it.basePlanId?.contains("annual", ignoreCase = true) == true ||
                                it.basePlanId?.contains("yearly", ignoreCase = true) == true
                    }
                    val lifetimeProduct = products.find {
                        it.basePlanId?.contains("lifetime", ignoreCase = true) == true ||
                                it.productId.contains("lifetime", ignoreCase = true) ||
                                it.productId.contains("pro", ignoreCase = true)
                    }

                    // Derive pricing from loaded products
                    val monthlyPricing = monthlyProduct?.toProductPricing(billingPeriod = "P1M")
                    val yearlyPricing = yearlyProduct?.toProductPricing(billingPeriod = "P1Y")
                    val lifetimePricing = lifetimeProduct?.toProductPricing(billingPeriod = "LIFETIME")

                    // Compute trial offer state
                    val hasAnyTrial = products.any { it.hasFreeTrial }

                    _uiState.value = _uiState.value.copy(
                        monthlyPricing = monthlyPricing,
                        yearlyPricing = yearlyPricing,
                        lifetimePricing = lifetimePricing,
                        hasAnyTrialOffer = hasAnyTrial,
                        trialPeriodDisplay = yearlyProduct?.freeTrialPeriodDisplay,
                        trialPostPrice = if (yearlyProduct?.hasFreeTrial == true) {
                            "${yearlyProduct.formattedPrice}/year"
                        } else null
                    )

                    log.i { "Pricing derived - monthly: ${monthlyPricing?.formattedPrice}, yearly: ${yearlyPricing?.formattedPrice}, lifetime: ${lifetimePricing?.formattedPrice}" }
                },
                onFailure = { error ->
                    log.e(error) { "Failed to get available products: ${error.message}" }
                    // Any failure to load products means purchases can't proceed — treat all
                    // errors as billing unavailable so the UI exits the endless shimmer state.
                    // Specific known-unavailable messages are silently hidden; unexpected errors
                    // (e.g. configuration issues) are surfaced so the user isn't left stuck.
                    val isKnownUnavailable = error.message?.let { msg ->
                        msg.contains("StoreProblemError", ignoreCase = true) ||
                        msg.contains("Billing is not available", ignoreCase = true) ||
                        msg.contains("not allowed to make the purchase", ignoreCase = true) ||
                        msg.contains("PurchaseNotAllowedError", ignoreCase = true) ||
                        msg.contains("not supported", ignoreCase = true)
                    } == true
                    _uiState.value = _uiState.value.copy(
                        billingUnavailable = true,
                        errorMessage = if (isKnownUnavailable) null else error.toUserMessage()
                    )
                }
            )
        }
    }

    /**
     * Convert a ProductInfo to ProductPricing
     */
    private fun ProductInfo.toProductPricing(billingPeriod: String): ProductPricing {
        return ProductPricing(
            productId = productId,
            basePlanId = basePlanId ?: "",
            formattedPrice = formattedPrice,
            priceAmountMicros = priceAmountMicros,
            priceCurrencyCode = currencyCode,
            billingPeriod = billingPeriod,
            title = title,
            description = description
        )
    }



    /**
     * Verify subscription status with platform
     */
    fun verifySubscription(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessing = true, errorMessage = null)

            repository.verifySubscription(forceRefresh).fold(
                onSuccess = { state ->
                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        successMessage = "Subscription verified"
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        errorMessage = error.toSubscriptionMessage(Res.string.subscription_error_verify_failed)
                    )
                }
            )
        }
    }

    /**
     * Purchase a product by ID
     *
     * @param productId The product ID to purchase
     * @param basePlanId The base plan (e.g., "monthly", "annual", "lifetime")
     * @param priceAmountMicros Price in micros, used to attach revenue to the
     *   purchase_completed analytics event (spec 018 FR-1.2)
     * @param source Which paywall surface initiated the purchase ("support_us" | "onboarding"),
     *   stamped on every purchase funnel event
     */
    fun purchaseProduct(
        productId: String,
        basePlanId: String? = null,
        priceAmountMicros: Long? = null,
        source: String = "support_us"
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessing = true, errorMessage = null)
            analyticsManager.track(
                AnalyticsEvent.PurchaseStarted(productId = productId, dimensions = funnelDimensions(), source = source)
            )

            billingManager.launchPurchaseFlow(productId, basePlanId).fold(
                onSuccess = { _ ->
                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        successMessage = "Purchase completed successfully!"
                    )
                    trackFunnelStep(
                        AnalyticsEvent.PurchaseCompleted(
                            productId = productId,
                            revenue = priceAmountMicros?.let { it / 1_000_000.0 },
                            dimensions = funnelDimensions(),
                            source = source
                        )
                    )
                    log.i { "Purchase successful for $productId" }
                },
                onFailure = { error ->
                    // Spec 018 FR-1.1: 73% of purchase attempts previously ended in
                    // silence — attribute every failure with a coarse step + error code.
                    val (step, errorCode) = when (error) {
                        is PurchaseFlowException -> error.step to error.errorCode
                        is IllegalArgumentException -> "setup" to "product_not_found"
                        is IllegalStateException -> "setup" to "not_initialized"
                        else -> "unknown" to "unknown"
                    }
                    trackFunnelStep(
                        AnalyticsEvent.PurchaseFailed(
                            productId = productId,
                            step = step,
                            errorCode = errorCode,
                            dimensions = funnelDimensions(),
                            source = source
                        )
                    )
                    log.e(error) { "Purchase failed for $productId ($step/$errorCode)" }
                    // Last: the text loads from a resource and may suspend.
                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        errorMessage = error.toSubscriptionMessage(Res.string.subscription_error_purchase_failed)
                    )
                }
            )
        }
    }

    /**
     * Purchase a product (convenience method using ProductInfo)
     *
     * @param product The ProductInfo to purchase
     * @param source The source of the purchase action (default: "support_us")
     */
    fun purchaseProduct(product: ProductInfo, source: String = "support_us") {
        purchaseProduct(product.productId, product.basePlanId, product.priceAmountMicros, source)
    }

    /**
     * Legacy method - Purchase a subscription
     *
     * @param productId The product ID to purchase
     * @param basePlanId The base plan (e.g., "base-plan" for monthly, "yearly" for yearly)
     */
    @Deprecated(
        "Use purchaseProduct() instead",
        ReplaceWith("purchaseProduct(productId, basePlanId)")
    )
    fun purchaseSubscription(productId: String, basePlanId: String? = null) {
        purchaseProduct(productId, basePlanId)
    }

    /**
     * Helper method to find products by type
     */
    fun getProductByType(type: ProductType): ProductInfo? {
        return when (type) {
            ProductType.MONTHLY -> _availableProducts.value.find {
                it.basePlanId?.contains("monthly", ignoreCase = true) == true
            }

            ProductType.ANNUAL -> _availableProducts.value.find {
                it.basePlanId?.contains("annual", ignoreCase = true) == true ||
                        it.basePlanId?.contains("yearly", ignoreCase = true) == true
            }

            ProductType.LIFETIME -> _availableProducts.value.find {
                it.basePlanId?.contains("lifetime", ignoreCase = true) == true ||
                        it.productId.contains("lifetime", ignoreCase = true) ||
                        it.productId.contains("pro", ignoreCase = true)
            }
        }
    }

    /**
     * Restore previous purchases
     *
     * @param source The source of the restore action (default: "support_us")
     */
    fun restorePurchases(source: String = "support_us") {
        log.i { "🔄 restorePurchases() called" }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessing = true, errorMessage = null)
            log.i { "🔄 Calling repository.restorePurchases()..." }

            repository.restorePurchases().fold(
                onSuccess = { state ->
                    analyticsManager.track(
                        AnalyticsEvent.PurchaseRestored(
                            success = state.isSubscribed,
                            dimensions = funnelDimensions(),
                            source = source
                        )
                    )
                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        successMessage = if (state.isSubscribed) {
                            "Subscription restored"
                        } else {
                            "No active subscriptions found"
                        }
                    )
                },
                onFailure = { error ->
                    analyticsManager.track(
                        AnalyticsEvent.PurchaseRestored(success = false, dimensions = funnelDimensions(), source = source)
                    )
                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        errorMessage = error.toSubscriptionMessage(Res.string.subscription_error_restore_failed)
                    )
                }
            )
        }
    }

    /**
     * Check if user has access to a feature
     *
     * Uses RevenueCat entitlements as authoritative source with cached state fallback.
     *
     * @param feature The feature to check
     */
    fun hasFeature(feature: PremiumFeature): Boolean {
        return subscriptionState.value.hasFeature(feature)
    }

    /**
     * Clear UI messages
     */
    fun clearMessages() {
        _uiState.value = _uiState.value.copy(
            successMessage = null,
            errorMessage = null
        )
    }

    /**
     * Shows the shared text for a known error kind (offline, timeout, rate limit, server). Any
     * other failure shows [fallback], the text for the step that failed. The raw text stays in logs.
     */
    private suspend fun Throwable.toSubscriptionMessage(fallback: StringResource): String =
        if (toErrorKind() == ErrorKind.UNKNOWN) getString(fallback) else toUserMessage()
}

/**
 * Product type categories for easier lookup
 */
enum class ProductType {
    MONTHLY,
    ANNUAL,
    LIFETIME
}

/**
 * UI state for subscription screen
 */
data class SubscriptionUiState(
    val isProcessing: Boolean = false,
    val successMessage: String? = null,
    val errorMessage: String? = null,
    val billingUnavailable: Boolean = false,
    val monthlyPricing: me.calebjones.spacelaunchnow.data.model.ProductPricing? = null,
    val yearlyPricing: me.calebjones.spacelaunchnow.data.model.ProductPricing? = null,
    val lifetimePricing: me.calebjones.spacelaunchnow.data.model.ProductPricing? = null,
    val hasAnyTrialOffer: Boolean = false,
    val trialPeriodDisplay: String? = null,
    val trialPostPrice: String? = null
) {
    /**
     * Get formatted monthly price or fallback
     */
    fun getMonthlyPrice(): String = monthlyPricing?.formattedPrice ?: "$2.99"

    /**
     * Get formatted yearly price or fallback
     */
    fun getYearlyPrice(): String = yearlyPricing?.formattedPrice ?: "$12.99"

    /**
     * Get formatted lifetime price or fallback
     */
    fun getLifetimePrice(): String = lifetimePricing?.formattedPrice ?: "$29.99"

    /**
     * Calculate savings percentage
     */
    fun getSavingsPercent(): String {
        val monthly = monthlyPricing
        val yearly = yearlyPricing

        if (monthly != null && yearly != null) {
            val savings = yearly.calculateSavingsPercent(monthly)
            return if (savings > 0) "Save $savings% via yearly plan!" else ""
        }

        return ""
    }

    /**
     * Self-contained monthly equivalent for annual plan (e.g. "Just $1.08/mo").
     * More compelling than a vague percentage—shows the actual per-month cost.
     */
    fun getAnnualMonthlyEquivalent(): String? {
        val yearly = yearlyPricing ?: return null
        if (yearly.priceAmountMicros <= 0) return null
        val monthlyMicros = yearly.priceAmountMicros / 12
        val rawCents = (monthlyMicros % 1_000_000 + 5_000) / 10_000
        val dollars = monthlyMicros / 1_000_000 + rawCents / 100
        val cents = rawCents % 100
        val prefix = yearly.formattedPrice.takeWhile { !it.isDigit() }
        return "Just $prefix$dollars.${cents.toString().padStart(2, '0')}/mo"
    }
}
