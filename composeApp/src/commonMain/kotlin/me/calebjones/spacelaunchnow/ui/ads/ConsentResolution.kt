package me.calebjones.spacelaunchnow.ui.ads

import kotlinx.coroutines.delay

/** Result of [awaitCanRequestAds]. */
enum class ConsentPollOutcome { CAN_REQUEST_ADS, TIMED_OUT }

/** Poll interval for the consent fallback. */
const val CONSENT_POLL_INTERVAL_MS = 250L

/** Overall wait before ads are allowed to load anyway (regions with no consent form never wait). */
const val CONSENT_TIMEOUT_MS = 15_000L

/**
 * Fires a "consent resolved" callback at most once, however many UMP callbacks,
 * poll hits or timeouts try to resolve it.
 */
class ConsentResolver(private val onResolved: (() -> Unit)?) {
    var isResolved: Boolean = false
        private set

    /** @return true if this call resolved consent, false if it was already resolved. */
    fun resolve(): Boolean {
        if (isResolved) return false
        isResolved = true
        onResolved?.invoke()
        return true
    }
}

/**
 * UMP's `canRequestAds` is a plain getter, not Compose state, so nothing recomposes when it
 * flips. Poll it instead: returns as soon as it is true, or [TIMED_OUT][ConsentPollOutcome.TIMED_OUT]
 * after [timeoutMs].
 *
 * The timeout only covers UMP never calling back. While [holdTimeoutWhile] is true (a consent
 * form is required, so the user may still be reading it) the clock does not advance: ads must
 * not be requested in a consent region before the user answers.
 */
suspend fun awaitCanRequestAds(
    canRequestAds: () -> Boolean,
    holdTimeoutWhile: () -> Boolean = { false },
    intervalMs: Long = CONSENT_POLL_INTERVAL_MS,
    timeoutMs: Long = CONSENT_TIMEOUT_MS,
): ConsentPollOutcome {
    var waited = 0L
    while (true) {
        if (canRequestAds()) return ConsentPollOutcome.CAN_REQUEST_ADS
        if (waited >= timeoutMs) return ConsentPollOutcome.TIMED_OUT
        delay(intervalMs)
        if (!holdTimeoutWhile()) waited += intervalMs
    }
}

/** How long [runConsentForm] waits for a view controller to present from. */
const val CONSENT_PRESENTER_TIMEOUT_MS = 10_000L

/** Result of [runConsentForm]. */
internal sealed interface ConsentFormOutcome {
    /** The user closed the form, or UMP did not need one. */
    data object Completed : ConsentFormOutcome
    data class UpdateFailed(val error: Throwable) : ConsentFormOutcome
    data object NoPresenter : ConsentFormOutcome
    data class FormFailed(val error: Throwable) : ConsentFormOutcome
}

/**
 * One UMP pass: one info update, then at most one form.
 *
 * [showForm] runs after every good update, also when ads are already allowed: UMP shows a form
 * only if one is required, and a changed consent message can require one while canRequestAds is
 * still true. [canPresent] is polled every [intervalMs] for at most [timeoutMs], and [showForm]
 * is called right after it returns true. [updateInfo] and [showForm] return their error, or null.
 */
internal suspend fun runConsentForm(
    updateInfo: suspend () -> Throwable?,
    canPresent: () -> Boolean,
    showForm: suspend () -> Throwable?,
    intervalMs: Long = CONSENT_POLL_INTERVAL_MS,
    timeoutMs: Long = CONSENT_PRESENTER_TIMEOUT_MS,
): ConsentFormOutcome {
    updateInfo()?.let { return ConsentFormOutcome.UpdateFailed(it) }
    var waited = 0L
    while (!canPresent()) {
        if (waited >= timeoutMs) return ConsentFormOutcome.NoPresenter
        delay(intervalMs)
        waited += intervalMs
    }
    showForm()?.let { return ConsentFormOutcome.FormFailed(it) }
    return ConsentFormOutcome.Completed
}
