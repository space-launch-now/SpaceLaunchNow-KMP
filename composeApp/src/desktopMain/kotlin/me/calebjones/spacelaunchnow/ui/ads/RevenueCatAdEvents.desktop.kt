package me.calebjones.spacelaunchnow.ui.ads

/** Desktop has no RevenueCat SDK and shows no ads: an intentional no-op. */
internal actual fun platformTrackAdEvent(event: AdEvent) = Unit
