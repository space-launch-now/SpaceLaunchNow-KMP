package me.calebjones.spacelaunchnow.navigation

import androidx.navigation.NavController
import me.calebjones.spacelaunchnow.util.logging.SpaceLogger

private val log by lazy { SpaceLogger.getLogger("WebLinkNavigation") }

/**
 * Opens a `spacelaunchnow.app` web link: parses [url], resolves any slug through [resolver] and
 * navigates to the matching screen. A URL that is not ours, or a link with no screen, is logged
 * and the current screen stays. Lookup failures that [resolver] does not handle are thrown.
 */
suspend fun NavController.openWebLink(url: String, resolver: WebLinkResolver) {
    val target = WebLinkParser.parse(url)
    if (target == null) {
        log.w { "Ignoring a link that is not a spacelaunchnow.app web link" }
        return
    }
    when (val resolved = resolver.resolve(target)) {
        is ResolvedWebLink.Launch -> navigate(LaunchDetail(resolved.id))
        is ResolvedWebLink.Event -> navigate(EventDetail(resolved.id))
        ResolvedWebLink.Starship -> navigate(Starship)
        ResolvedWebLink.Astronauts -> navigate(Astronauts)
        ResolvedWebLink.Vehicles -> navigate(Rockets)
        ResolvedWebLink.None -> log.d { "Web link has no screen; staying on the current screen" }
    }
}
