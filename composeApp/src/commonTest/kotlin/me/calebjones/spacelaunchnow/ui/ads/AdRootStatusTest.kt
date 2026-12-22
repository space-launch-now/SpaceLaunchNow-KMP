package me.calebjones.spacelaunchnow.ui.ads

import kotlin.test.Test
import kotlin.test.assertEquals

class AdRootStatusTest {

    @Test
    fun readyWhenTheFirstSceneHasARoot() {
        assertEquals(AdRootStatus.READY, adRootStatusOf(listOf(AdScene.HAS_ROOT)))
        assertEquals(AdRootStatus.READY, adRootStatusOf(listOf(AdScene.HAS_ROOT, AdScene.NO_ROOT)))
    }

    @Test
    fun noConnectedSceneIsNotReady() {
        assertEquals(AdRootStatus.NO_SCENE, adRootStatusOf(emptyList()))
    }

    @Test
    fun onlyTheFirstSceneCounts() {
        // The library reads the first scene and never looks at the others.
        assertEquals(AdRootStatus.NO_ROOT, adRootStatusOf(listOf(AdScene.NO_ROOT, AdScene.HAS_ROOT)))
    }

    @Test
    fun aNonWindowSceneAnywhereIsNotReady() {
        // The library casts every scene before it takes the first one.
        assertEquals(AdRootStatus.NON_WINDOW_SCENE, adRootStatusOf(listOf(AdScene.HAS_ROOT, AdScene.NOT_A_WINDOW)))
    }
}
