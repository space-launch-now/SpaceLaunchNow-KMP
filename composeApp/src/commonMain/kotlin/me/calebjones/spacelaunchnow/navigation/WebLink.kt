package me.calebjones.spacelaunchnow.navigation

import io.ktor.http.decodeURLPart

/**
 * Where a `spacelaunchnow.app` web link points, before any lookup. See [WebLinkParser].
 */
sealed interface WebLinkTarget {
    /** `/launch/<slug>`. The launch detail screen needs an id, so the slug is looked up first. */
    data class LaunchSlug(val slug: String) : WebLinkTarget

    /** `/event/<slug>`. The event detail screen needs an id, so the slug is looked up first. */
    data class EventSlug(val slug: String) : WebLinkTarget

    /** `/starship` and anything under it. */
    data object Starship : WebLinkTarget

    /** `/astronaut` and anything under it: the astronaut list screen. */
    data object Astronauts : WebLinkTarget

    /** `/vehicle` and anything under it: the Rockets list screen. */
    data object Vehicles : WebLinkTarget

    /** A link on the site that the app has no screen for, such as `/` or `/launch`. */
    data object Home : WebLinkTarget
}

/**
 * Reads a `spacelaunchnow.app` web link into a [WebLinkTarget]. Pure Kotlin: no platform URL type.
 *
 * Accepts `http` and `https` URLs on the host `spacelaunchnow.app` or `www.spacelaunchnow.app`
 * (the host is not case-sensitive; a port is ignored). Anything else returns null, so a caller can
 * hand the URL to the browser. The query, the fragment and a trailing slash are ignored, and the
 * slug is percent-decoded.
 *
 * | Path                              | Target                         |
 * |-----------------------------------|--------------------------------|
 * | `/launch/<slug>`                  | [WebLinkTarget.LaunchSlug]     |
 * | `/event/<slug>`                   | [WebLinkTarget.EventSlug]      |
 * | `/starship`, `/starship/...`      | [WebLinkTarget.Starship]       |
 * | `/astronaut`, `/astronaut/...`    | [WebLinkTarget.Astronauts]     |
 * | `/vehicle`, `/vehicle/...`        | [WebLinkTarget.Vehicles]       |
 * | anything else, including `/`      | [WebLinkTarget.Home]           |
 *
 * A slug is exactly one non-empty path segment: `/launch`, `/launch/` and `/launch/a/b` are
 * [WebLinkTarget.Home].
 *
 * Astronaut and vehicle detail screens in the app take a numeric id, and the web paths carry a
 * name, so a link such as `/astronaut/neil-armstrong` lands on the astronaut list and
 * `/vehicle/launcher/falcon-9` on the Rockets list. The detail page is not opened.
 */
object WebLinkParser {
    private val hosts = setOf("spacelaunchnow.app", "www.spacelaunchnow.app")

    /** Site pages under `/launch/` that are lists, not launches: `/launch/upcoming` is no slug. */
    private val launchSectionPages = setOf("upcoming", "previous", "provider", "schedule")

    fun parse(url: String): WebLinkTarget? {
        val trimmed = url.trim()
        val afterScheme = when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed.substring("https://".length)
            trimmed.startsWith("http://", ignoreCase = true) -> trimmed.substring("http://".length)
            else -> return null
        }

        val authorityEnd = afterScheme.indexOfFirst { it == '/' || it == '?' || it == '#' }
            .let { if (it < 0) afterScheme.length else it }
        val authority = afterScheme.substring(0, authorityEnd)
        // A user name or password before an "@" is not a link the site serves.
        if ('@' in authority) return null
        if (hostOf(authority) !in hosts) return null

        val rest = afterScheme.substring(authorityEnd)
        val path = rest.substringBefore('#').substringBefore('?')
        val segments = path.split('/').drop(1).dropLastWhile { it.isEmpty() }

        return when (segments.firstOrNull()) {
            "launch" -> segments.slugAt()
                ?.takeIf { it !in launchSectionPages }
                ?.let { WebLinkTarget.LaunchSlug(it) }
                ?: WebLinkTarget.Home
            "event" -> segments.slugAt()?.let { WebLinkTarget.EventSlug(it) } ?: WebLinkTarget.Home
            "starship" -> WebLinkTarget.Starship
            "astronaut" -> WebLinkTarget.Astronauts
            "vehicle" -> WebLinkTarget.Vehicles
            else -> WebLinkTarget.Home
        }
    }

    /** The lower-case host of [authority], without a port. */
    private fun hostOf(authority: String): String {
        val colon = authority.lastIndexOf(':')
        val host = if (colon >= 0 && authority.substring(colon + 1).all { it.isDigit() }) {
            authority.substring(0, colon)
        } else {
            authority
        }
        return host.lowercase()
    }

    /**
     * Decodes `%XX` bytes as UTF-8. `+` stays `+`. A segment with a malformed `%` escape is
     * returned whole and unchanged.
     */
    private fun decodeSegment(value: String): String =
        runCatching { value.decodeURLPart() }.getOrDefault(value)

    /** The decoded slug of a `/<kind>/<slug>` path, or null when the path has another shape. */
    private fun List<String>.slugAt(): String? {
        if (size != 2) return null
        return decodeSegment(this[1]).takeIf { it.isNotEmpty() }
    }
}
