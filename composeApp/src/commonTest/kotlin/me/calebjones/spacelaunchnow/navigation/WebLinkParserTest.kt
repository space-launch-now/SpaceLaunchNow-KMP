package me.calebjones.spacelaunchnow.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WebLinkParserTest {

    private fun assertParses(expected: WebLinkTarget?, url: String) {
        assertEquals(expected, WebLinkParser.parse(url), "parse($url)")
    }

    @Test
    fun launchLinks() {
        assertParses(WebLinkTarget.LaunchSlug("falcon-9-block-5-starlink-12-3"), "https://spacelaunchnow.app/launch/falcon-9-block-5-starlink-12-3")
        assertParses(WebLinkTarget.LaunchSlug("a"), "http://spacelaunchnow.app/launch/a")
        assertParses(WebLinkTarget.LaunchSlug("a"), "https://www.spacelaunchnow.app/launch/a")
        assertParses(WebLinkTarget.LaunchSlug("a"), "HTTPS://SpaceLaunchNow.App/launch/a")
        assertParses(WebLinkTarget.LaunchSlug("a"), "https://spacelaunchnow.app:443/launch/a")
        assertParses(WebLinkTarget.LaunchSlug("a"), "  https://spacelaunchnow.app/launch/a  ")
    }

    @Test
    fun queryFragmentAndTrailingSlashAreIgnored() {
        assertParses(WebLinkTarget.LaunchSlug("a"), "https://spacelaunchnow.app/launch/a/")
        assertParses(WebLinkTarget.LaunchSlug("a"), "https://spacelaunchnow.app/launch/a?utm_source=x&y=/z")
        assertParses(WebLinkTarget.LaunchSlug("a"), "https://spacelaunchnow.app/launch/a#top")
        assertParses(WebLinkTarget.LaunchSlug("a"), "https://spacelaunchnow.app/launch/a/?x=1#top")
    }

    @Test
    fun slugIsPercentDecoded() {
        assertParses(WebLinkTarget.LaunchSlug("a b"), "https://spacelaunchnow.app/launch/a%20b")
        assertParses(WebLinkTarget.LaunchSlug("caf\u00e9"), "https://spacelaunchnow.app/launch/caf%C3%A9")
        assertParses(WebLinkTarget.LaunchSlug("100%"), "https://spacelaunchnow.app/launch/100%")
        assertParses(WebLinkTarget.LaunchSlug("a%zzb"), "https://spacelaunchnow.app/launch/a%zzb")
        assertParses(WebLinkTarget.EventSlug("x y"), "https://spacelaunchnow.app/event/x%20y")
    }

    @Test
    fun slugPlusSignStaysAPlusSign() {
        assertParses(WebLinkTarget.LaunchSlug("a+b"), "https://spacelaunchnow.app/launch/a+b")
    }

    @Test
    fun eventLinks() {
        assertParses(WebLinkTarget.EventSlug("x"), "https://spacelaunchnow.app/event/x")
        assertParses(WebLinkTarget.EventSlug("x"), "https://www.spacelaunchnow.app/event/x/")
    }

    @Test
    fun launchListPagesOfTheSiteAreHomeNotSlugs() {
        assertParses(WebLinkTarget.Home, "https://spacelaunchnow.app/launch/upcoming")
        assertParses(WebLinkTarget.Home, "https://spacelaunchnow.app/launch/previous/")
        assertParses(WebLinkTarget.Home, "https://spacelaunchnow.app/launch/provider")
        assertParses(WebLinkTarget.Home, "https://spacelaunchnow.app/launch/schedule")
        assertParses(WebLinkTarget.Home, "https://spacelaunchnow.app/launch/upcoming/blue-origin")
    }

    @Test
    fun launchAndEventWithoutExactlyOneSlugSegmentAreHome() {
        assertParses(WebLinkTarget.Home, "https://spacelaunchnow.app/launch")
        assertParses(WebLinkTarget.Home, "https://spacelaunchnow.app/launch/")
        assertParses(WebLinkTarget.Home, "https://spacelaunchnow.app/launch//")
        assertParses(WebLinkTarget.Home, "https://spacelaunchnow.app/launch/a/b")
        assertParses(WebLinkTarget.Home, "https://spacelaunchnow.app/event")
        assertParses(WebLinkTarget.Home, "https://spacelaunchnow.app/event/")
    }

    @Test
    fun starshipAstronautAndVehiclePaths() {
        assertParses(WebLinkTarget.Starship, "https://spacelaunchnow.app/starship")
        assertParses(WebLinkTarget.Starship, "https://spacelaunchnow.app/starship/")
        assertParses(WebLinkTarget.Starship, "https://spacelaunchnow.app/starship/flight-12")
        assertParses(WebLinkTarget.Astronauts, "https://spacelaunchnow.app/astronaut")
        assertParses(WebLinkTarget.Astronauts, "https://spacelaunchnow.app/astronaut/")
        assertParses(WebLinkTarget.Astronauts, "https://spacelaunchnow.app/astronaut/foo")
        assertParses(WebLinkTarget.Vehicles, "https://spacelaunchnow.app/vehicle")
        assertParses(WebLinkTarget.Vehicles, "https://spacelaunchnow.app/vehicle/launcher/foo")
    }

    @Test
    fun otherPathsAreHome() {
        assertParses(WebLinkTarget.Home, "https://spacelaunchnow.app")
        assertParses(WebLinkTarget.Home, "https://spacelaunchnow.app/")
        assertParses(WebLinkTarget.Home, "https://spacelaunchnow.app/?x=1")
        assertParses(WebLinkTarget.Home, "https://spacelaunchnow.app#top")
        assertParses(WebLinkTarget.Home, "https://spacelaunchnow.app/news")
        assertParses(WebLinkTarget.Home, "https://spacelaunchnow.app/launches/a")
        assertParses(WebLinkTarget.Home, "https://spacelaunchnow.app/starships")
    }

    @Test
    fun otherHostsAreNull() {
        assertNull(WebLinkParser.parse("https://example.com/launch/a"))
        assertNull(WebLinkParser.parse("https://spacelaunchnow.app.evil.com/launch/a"))
        assertNull(WebLinkParser.parse("https://evilspacelaunchnow.app/launch/a"))
        assertNull(WebLinkParser.parse("https://api.spacelaunchnow.app/launch/a"))
        assertNull(WebLinkParser.parse("https://spacelaunchnow.app@evil.com/launch/a"))
        assertNull(WebLinkParser.parse("https://evil.com/?u=https://spacelaunchnow.app/launch/a"))
        assertNull(WebLinkParser.parse("https://evil.com#@spacelaunchnow.app/launch/a"))
    }

    @Test
    fun otherSchemesAndNonUrlsAreNull() {
        assertNull(WebLinkParser.parse("spacelaunchnow://launch/a"))
        assertNull(WebLinkParser.parse("ftp://spacelaunchnow.app/launch/a"))
        assertNull(WebLinkParser.parse("//spacelaunchnow.app/launch/a"))
        assertNull(WebLinkParser.parse("spacelaunchnow.app/launch/a"))
        assertNull(WebLinkParser.parse("/launch/a"))
        assertNull(WebLinkParser.parse(""))
        assertNull(WebLinkParser.parse("https://"))
    }
}
