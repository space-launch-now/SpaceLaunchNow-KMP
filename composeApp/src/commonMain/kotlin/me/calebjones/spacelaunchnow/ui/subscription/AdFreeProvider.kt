package me.calebjones.spacelaunchnow.ui.subscription

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import me.calebjones.spacelaunchnow.data.model.PremiumFeature

/**
 * The app-wide ad-free state, collected once at the app root by [rememberAdFreeState]
 * and provided down with this local. Null when no provider is present (previews, tests).
 */
val LocalHasAdFree = compositionLocalOf<State<Boolean>?> { null }

/**
 * Collects the ad-free state (subscription plus temporary access from rewarded ads).
 * Call it once at the app root and provide the result through [LocalHasAdFree].
 */
@Composable
fun rememberAdFreeState(): State<Boolean> = rememberHasFeature(PremiumFeature.AD_FREE)

/**
 * Reads the ad-free state. Uses the app-level state from [LocalHasAdFree] when present,
 * and falls back to computing it here when there is no provider.
 */
@Composable
fun rememberHasAdFree(): State<Boolean> = LocalHasAdFree.current ?: rememberAdFreeState()
