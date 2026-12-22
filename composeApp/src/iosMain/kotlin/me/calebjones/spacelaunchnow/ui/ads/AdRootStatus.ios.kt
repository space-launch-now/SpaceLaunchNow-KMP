package me.calebjones.spacelaunchnow.ui.ads

import platform.UIKit.UIApplication
import platform.UIKit.UINavigationController
import platform.UIKit.UITabBarController
import platform.UIKit.UIViewController
import platform.UIKit.UIWindowScene

/**
 * Answers "would basic-ads find a view controller right now?" without its crashes.
 *
 * Pinned to basic-ads 1.2.1, `GetViewController.kt`. Read that file again when the library
 * version changes. Its banner load(), consent form and privacy options form ignore the activity
 * we pass and call an internal getCurrentViewController(), which throws when no scene is connected
 * and returns null (fatal in load()) when the first scene has no key window. A caught throw is no
 * help: load() sets LOADING first, so the handler would stay in LOADING for good.
 *
 * ContextFactory.getActivity() cannot answer this: it accepts windows that the library does not.
 *
 * Call on the main thread, right before the library call, with no suspension between the two.
 */
internal fun currentAdRootStatus(): AdRootStatus =
    adRootStatusOf(
        UIApplication.sharedApplication.connectedScenes.map { scene ->
            when {
                scene !is UIWindowScene -> AdScene.NOT_A_WINDOW
                scene.keyWindow?.rootViewController?.libraryTarget() == null -> AdScene.NO_ROOT
                else -> AdScene.HAS_ROOT
            }
        }
    )

/** The view controller the library picks when this one is the root. */
private fun UIViewController.libraryTarget(): UIViewController? = when (this) {
    is UINavigationController -> visibleViewController
    is UITabBarController -> selectedViewController
    else -> presentedViewController ?: this
}
