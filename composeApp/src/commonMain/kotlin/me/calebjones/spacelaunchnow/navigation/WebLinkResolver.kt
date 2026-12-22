package me.calebjones.spacelaunchnow.navigation

import me.calebjones.spacelaunchnow.data.repository.EventsRepository
import me.calebjones.spacelaunchnow.data.repository.LaunchRepository
import me.calebjones.spacelaunchnow.util.logging.logger
import me.calebjones.spacelaunchnow.util.rethrowIfCancellation

/** The screen a web link opens, with every id known. See [WebLinkResolver]. */
sealed interface ResolvedWebLink {
    data class Launch(val id: String) : ResolvedWebLink
    data class Event(val id: Int) : ResolvedWebLink
    data object Starship : ResolvedWebLink
    data object Astronauts : ResolvedWebLink

    /** The Rockets list screen. */
    data object Vehicles : ResolvedWebLink

    /** Stay where the app is: the link has no screen, or its slug could not be resolved. */
    data object None : ResolvedWebLink
}

/**
 * Turns a [WebLinkTarget] into a [ResolvedWebLink]. A launch or event slug is looked up in the
 * repositories; an unknown slug and a failed lookup both give [ResolvedWebLink.None].
 */
class WebLinkResolver(
    private val launchRepository: LaunchRepository,
    private val eventsRepository: EventsRepository
) {
    private val log = logger()

    suspend fun resolve(target: WebLinkTarget): ResolvedWebLink = when (target) {
        is WebLinkTarget.LaunchSlug -> lookup("launch", target.slug) {
            launchRepository.getLaunchIdBySlug(target.slug)
        }?.let { ResolvedWebLink.Launch(it) } ?: ResolvedWebLink.None

        is WebLinkTarget.EventSlug -> lookup("event", target.slug) {
            eventsRepository.getEventIdBySlug(target.slug)
        }?.let { ResolvedWebLink.Event(it) } ?: ResolvedWebLink.None

        WebLinkTarget.Starship -> ResolvedWebLink.Starship
        WebLinkTarget.Astronauts -> ResolvedWebLink.Astronauts
        WebLinkTarget.Vehicles -> ResolvedWebLink.Vehicles
        WebLinkTarget.Home -> ResolvedWebLink.None
    }

    /** The id, or null for an unknown slug or a failed lookup. */
    private suspend fun <T : Any> lookup(kind: String, slug: String, block: suspend () -> Result<T?>): T? {
        val result = try {
            block()
        } catch (e: Exception) {
            e.rethrowIfCancellation()
            Result.failure(e)
        }
        result.exceptionOrNull()?.let { log.w(it) { "Web link $kind lookup failed for slug $slug" } }
        return result.getOrNull()
    }
}
