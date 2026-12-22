package me.calebjones.spacelaunchnow.ui.ads

/**
 * Platform-specific ad initialization interface.
 * 
 * Provides expect/actual pattern for initializing advertising SDK on supported platforms
 * (Android, iOS) while gracefully handling unsupported platforms (Desktop).
 */
expect object AdInitializer {
    /**
     * Apply the ad request settings (test devices, content rating, etc.), then start the
     * advertising SDK for the current platform.
     *
     * One call on purpose: on Android the SDK holds a lock while it starts, and with WebView 149+
     * it waits for the main thread under that lock. Setting the request configuration on the main
     * thread after the start needs the same lock and hangs the app.
     *
     * @param context Platform-specific context (Activity on Android, null on iOS, ignored on Desktop)
     * @param isDebug Whether to enable debug/test mode
     * @param testDeviceIds List of test device IDs for ad testing
     * @return true if initialization succeeded, false otherwise
     */
    fun initialize(context: Any?, isDebug: Boolean, testDeviceIds: List<String>): Boolean
    
    /**
     * Check if ads are supported on this platform
     */
    val isSupported: Boolean
}
