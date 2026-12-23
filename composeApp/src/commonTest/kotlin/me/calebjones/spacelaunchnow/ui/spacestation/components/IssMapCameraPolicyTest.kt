package me.calebjones.spacelaunchnow.ui.spacestation.components

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IssMapCameraPolicyTest {

    @Test
    fun interactiveMapKeepsUserCameraOnTick() {
        assertFalse(shouldRecenterOnTick(isInteractive = true))
    }

    @Test
    fun fixedMapFollowsIssOnTick() {
        assertTrue(shouldRecenterOnTick(isInteractive = false))
    }
}
