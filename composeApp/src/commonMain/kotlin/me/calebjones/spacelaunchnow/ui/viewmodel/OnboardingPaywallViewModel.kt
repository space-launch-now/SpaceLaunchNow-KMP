package me.calebjones.spacelaunchnow.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.calebjones.spacelaunchnow.data.storage.AppPreferences

/**
 * Records that the onboarding paywall is done.
 *
 * The screen leaves right after it asks for the write, and leaving clears the screen's scopes.
 * The write therefore runs in [NonCancellable], so it finishes even when the scope ends first.
 */
class OnboardingPaywallViewModel(
    private val appPreferences: AppPreferences
) : ViewModel() {

    /**
     * Saves the "onboarding completed" flags, then calls [onSaved].
     *
     * @param dismissedAtMs set when the user leaves without a subscription; it starts the
     *   day-7 win-back clock. Leave it null after a purchase or for a subscriber.
     */
    fun completeOnboarding(dismissedAtMs: Long? = null, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                if (dismissedAtMs != null) {
                    appPreferences.markOnboardingPaywallDismissed(dismissedAtMs)
                }
                appPreferences.setOnboardingCompleted(true)
                appPreferences.setOnboardingPaywallV1Shown(true)
            }
            onSaved()
        }
    }
}
