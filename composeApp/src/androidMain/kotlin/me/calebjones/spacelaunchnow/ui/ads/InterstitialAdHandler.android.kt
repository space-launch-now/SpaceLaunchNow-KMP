package me.calebjones.spacelaunchnow.ui.ads

import androidx.compose.runtime.Composable

/**
 * Android implementation of InterstitialAdHandler. It only counts the visit with the gate and
 * reports the screen to [InterstitialBreakController]; [InterstitialAdHost] loads and shows the ad.
 */
@Composable
actual fun InterstitialAdHandler() = TrackInterstitialVisit()
