package me.calebjones.spacelaunchnow.navigation

import kotlinx.coroutines.test.runTest
import me.calebjones.spacelaunchnow.data.repository.FakeEventsRepository
import me.calebjones.spacelaunchnow.data.repository.FakeLaunchRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WebLinkResolverTest {

    private val launches = FakeLaunchRepository().apply {
        launchIdsBySlug = mapOf("falcon-9-starlink" to "8f1c0c4e-0000-4000-8000-000000000001")
    }
    private val events = FakeEventsRepository().apply {
        eventIdsBySlug = mapOf("crew-12-docking" to 1234)
    }
    private val resolver = WebLinkResolver(launches, events)

    @Test
    fun launchSlugFoundGivesLaunchId() = runTest {
        assertEquals(
            ResolvedWebLink.Launch("8f1c0c4e-0000-4000-8000-000000000001"),
            resolver.resolve(WebLinkTarget.LaunchSlug("falcon-9-starlink"))
        )
        assertEquals("falcon-9-starlink", launches.lastLaunchIdSlug)
    }

    @Test
    fun launchSlugNotFoundGivesNone() = runTest {
        assertEquals(ResolvedWebLink.None, resolver.resolve(WebLinkTarget.LaunchSlug("no-such-launch")))
    }

    @Test
    fun launchLookupFailureGivesNone() = runTest {
        launches.shouldFail = true
        assertEquals(ResolvedWebLink.None, resolver.resolve(WebLinkTarget.LaunchSlug("falcon-9-starlink")))
    }

    @Test
    fun eventSlugFoundGivesEventId() = runTest {
        assertEquals(ResolvedWebLink.Event(1234), resolver.resolve(WebLinkTarget.EventSlug("crew-12-docking")))
        assertEquals("crew-12-docking", events.lastEventIdSlug)
    }

    @Test
    fun eventSlugNotFoundGivesNone() = runTest {
        assertEquals(ResolvedWebLink.None, resolver.resolve(WebLinkTarget.EventSlug("no-such-event")))
    }

    @Test
    fun eventLookupFailureGivesNone() = runTest {
        events.shouldFail = true
        assertEquals(ResolvedWebLink.None, resolver.resolve(WebLinkTarget.EventSlug("crew-12-docking")))
    }

    @Test
    fun targetsWithoutAnIdNeedNoLookup() = runTest {
        launches.shouldFail = true
        events.shouldFail = true
        assertEquals(ResolvedWebLink.Starship, resolver.resolve(WebLinkTarget.Starship))
        assertEquals(ResolvedWebLink.Astronauts, resolver.resolve(WebLinkTarget.Astronauts))
        assertEquals(ResolvedWebLink.Vehicles, resolver.resolve(WebLinkTarget.Vehicles))
        assertEquals(ResolvedWebLink.None, resolver.resolve(WebLinkTarget.Home))
        assertNull(launches.lastLaunchIdSlug)
        assertNull(events.lastEventIdSlug)
    }
}
