package me.calebjones.spacelaunchnow.ui.ads

import me.calebjones.spacelaunchnow.util.logging.SpaceLogger
import kotlin.math.roundToLong
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * One loaded ad as RevenueCat sees it. Every event of that ad carries the same [impressionId]:
 * RevenueCat joins loaded, displayed, opened and revenue on it.
 */
internal data class TrackedAd(
    val type: AdType,
    val adUnitId: String,
    val impressionId: String,
    val placement: String? = null,
    /** The ad source that filled the request, for example "AdMob Network". */
    val networkName: String? = null,
)

/** How exact an ad revenue value is. AdMob uses the same numbers on Android and iOS. */
internal enum class AdRevenuePrecisionType {
    EXACT,
    PUBLISHER_DEFINED,
    ESTIMATED,
    UNKNOWN;

    companion object {
        /** Maps `AdValue.PrecisionType` (Android) and `GADAdValuePrecision` (iOS). */
        fun fromAdMob(precision: Int): AdRevenuePrecisionType = when (precision) {
            1 -> ESTIMATED
            2 -> PUBLISHER_DEFINED
            3 -> EXACT
            else -> UNKNOWN
        }
    }
}

/** An ad lifecycle event for RevenueCat's ad tracker. */
internal sealed interface AdEvent {
    data class Loaded(val ad: TrackedAd) : AdEvent

    data class Displayed(val ad: TrackedAd) : AdEvent

    data class Opened(val ad: TrackedAd) : AdEvent

    data class Revenue(
        val ad: TrackedAd,
        val revenueMicros: Long,
        val currency: String,
        val precision: AdRevenuePrecisionType,
    ) : AdEvent

    data class FailedToLoad(
        val type: AdType,
        val adUnitId: String,
        val placement: String? = null,
        val errorCode: Int? = null,
    ) : AdEvent
}

/**
 * Hands [event] to the RevenueCat SDK. purchases-kmp is on the Android and iOS targets only, so
 * each platform builds the SDK's data classes; desktop does nothing.
 */
internal expect fun platformTrackAdEvent(event: AdEvent)

/**
 * Sends ad events to RevenueCat. Observation only: a failure here is logged and never reaches
 * the ad code.
 */
internal object RevenueCatAdEvents {
    private val log by lazy { SpaceLogger.getLogger("RevenueCatAdEvents") }

    /** Replaced in tests. */
    internal var sink: (AdEvent) -> Unit = ::platformTrackAdEvent

    fun send(event: AdEvent) {
        try {
            sink(event)
        } catch (e: Exception) {
            log.w { "Ad event not sent to RevenueCat: ${e.message}" }
        }
    }
}

/**
 * RevenueCat events for an interstitial or a rewarded ad.
 *
 * Both formats load through the Google Mobile Ads SDK directly (basic-ads keeps its ad objects
 * private), so each load gives the AdMob response id and each paid event gives the revenue. The
 * response id is the impression id; an id made here stands in only when the SDK gives none.
 */
internal class FullScreenAdEvents(
    private val type: AdType,
    private val adUnitId: String = GlobalAdManager.getPlatformAdUnitId(type),
    private val newImpressionId: () -> String = ::randomImpressionId,
) {
    private var ad: TrackedAd? = null

    /** [responseId] is the AdMob response id and [networkName] the source that filled the request. */
    fun loaded(responseId: String? = null, networkName: String? = null) {
        val loaded = TrackedAd(
            type = type,
            adUnitId = adUnitId,
            impressionId = responseId?.takeIf { it.isNotBlank() } ?: newImpressionId(),
            networkName = networkName,
        )
        ad = loaded
        RevenueCatAdEvents.send(AdEvent.Loaded(loaded))
    }

    fun displayed() {
        ad?.let { RevenueCatAdEvents.send(AdEvent.Displayed(it)) }
    }

    fun opened() {
        ad?.let { RevenueCatAdEvents.send(AdEvent.Opened(it)) }
    }

    /** [precision] is the AdMob precision number (see [AdRevenuePrecisionType.fromAdMob]). */
    fun paid(valueMicros: Long, currency: String, precision: Int) {
        ad?.let {
            RevenueCatAdEvents.send(
                AdEvent.Revenue(it, valueMicros, currency, AdRevenuePrecisionType.fromAdMob(precision)),
            )
        }
    }

    /** [errorCode] is the AdMob load error code, when the SDK gave one. */
    fun failedToLoad(errorCode: Int?) {
        RevenueCatAdEvents.send(AdEvent.FailedToLoad(type, adUnitId, errorCode = errorCode))
    }
}

@OptIn(ExperimentalUuidApi::class)
private fun randomImpressionId(): String = Uuid.random().toString()

/** Ad revenue in micros (one millionth of the currency unit) from an amount in currency units. */
internal fun revenueMicros(amount: Double): Long = (amount * 1_000_000).roundToLong()
