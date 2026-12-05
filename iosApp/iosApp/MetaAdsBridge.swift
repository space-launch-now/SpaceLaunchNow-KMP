import ComposeApp
import FBAudienceNetwork

/// Hands Meta Audience Network the App Tracking Transparency decision.
///
/// Google's Meta mediation guide requires `FBAdSettings.setAdvertiserTrackingEnabled` before the
/// Google Mobile Ads SDK initializes. That happens in Kotlin (`AdInitializer.initialize`), so Kotlin
/// owns the sequencing and calls back here: once before `BasicAds.initialize`, and again when the
/// ATT prompt resolves. The value is always the real ATT status (`authorized` only), never a fixed
/// `true`.
///
/// Registered in AppDelegate before the Compose view controller is created:
///   AdInitializer.shared.advertiserTrackingFlagSetter = MetaAdvertiserTrackingFlagSetter()
final class MetaAdvertiserTrackingFlagSetter: AdvertiserTrackingFlagSetter {
    func setAdvertiserTrackingEnabled(enabled: Bool) {
        FBAdSettings.setAdvertiserTrackingEnabled(enabled)
    }
}
