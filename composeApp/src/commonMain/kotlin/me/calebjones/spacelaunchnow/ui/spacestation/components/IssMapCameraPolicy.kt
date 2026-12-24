package me.calebjones.spacelaunchnow.ui.spacestation.components

/**
 * Whether a new ISS position moves the map camera.
 *
 * A fixed map (the user cannot pan or zoom it) follows the ISS, so the marker stays in view.
 * An interactive map never moves on a tick: the user's pan and zoom stay. Both platforms use
 * this rule for every position update after the first one.
 */
internal fun shouldRecenterOnTick(isInteractive: Boolean): Boolean = !isInteractive
