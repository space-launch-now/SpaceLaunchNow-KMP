package me.calebjones.spacelaunchnow.ui.ads

/** What one connected iOS scene offers a caller that needs a view controller. */
internal enum class AdScene { NOT_A_WINDOW, NO_ROOT, HAS_ROOT }

/** Whether basic-ads can find a view controller on iOS. [reason] is the ad_failed message. */
internal enum class AdRootStatus(val reason: String) {
    READY("ready"),
    NO_SCENE("no_connected_scene"),
    NON_WINDOW_SCENE("non_window_scene"),
    NO_ROOT("no_root_view_controller"),
}

/**
 * Applies the rules of the basic-ads 1.2.1 resolver to [scenes], in the order iOS returns them:
 * it casts every scene to a window scene, takes the first (there must be one) and needs a view
 * controller there. It never looks at a second scene.
 */
internal fun adRootStatusOf(scenes: List<AdScene>): AdRootStatus = when {
    scenes.isEmpty() -> AdRootStatus.NO_SCENE
    AdScene.NOT_A_WINDOW in scenes -> AdRootStatus.NON_WINDOW_SCENE
    scenes.first() == AdScene.HAS_ROOT -> AdRootStatus.READY
    else -> AdRootStatus.NO_ROOT
}
