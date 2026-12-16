package me.calebjones.spacelaunchnow.ui.ads

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class RevenueCatAdEventsTest {

    /** Runs [block] with the events that reach the sink collected in a list. */
    private fun recordingEvents(block: (MutableList<AdEvent>) -> Unit) {
        val original = RevenueCatAdEvents.sink
        val events = mutableListOf<AdEvent>()
        RevenueCatAdEvents.sink = { events += it }
        try {
            block(events)
        } finally {
            RevenueCatAdEvents.sink = original
        }
    }

    private fun fullScreenEvents(type: AdType = AdType.INTERSTITIAL): FullScreenAdEvents {
        var next = 0
        return FullScreenAdEvents(type, adUnitId = "unit-1", newImpressionId = { "id-${++next}" })
    }

    @Test
    fun precisionFollowsAdMobNumbers() {
        assertEquals(AdRevenuePrecisionType.UNKNOWN, AdRevenuePrecisionType.fromAdMob(0))
        assertEquals(AdRevenuePrecisionType.ESTIMATED, AdRevenuePrecisionType.fromAdMob(1))
        assertEquals(AdRevenuePrecisionType.PUBLISHER_DEFINED, AdRevenuePrecisionType.fromAdMob(2))
        assertEquals(AdRevenuePrecisionType.EXACT, AdRevenuePrecisionType.fromAdMob(3))
        assertEquals(AdRevenuePrecisionType.UNKNOWN, AdRevenuePrecisionType.fromAdMob(99))
    }

    @Test
    fun revenueMicrosRoundsToTheNearestMicro() {
        assertEquals(1_250L, revenueMicros(0.00125))
        assertEquals(0L, revenueMicros(0.0))
        assertEquals(2_000_000L, revenueMicros(2.0))
        // 0.0000029 is not exact in binary; it must not become 2.
        assertEquals(3L, revenueMicros(0.0000029))
    }

    @Test
    fun oneLoadKeepsOneImpressionIdForAllItsEvents() = recordingEvents { events ->
        val ad = fullScreenEvents()

        ad.loaded()
        ad.displayed()
        ad.opened()

        val expected = TrackedAd(AdType.INTERSTITIAL, "unit-1", "id-1")
        assertEquals(
            listOf(AdEvent.Loaded(expected), AdEvent.Displayed(expected), AdEvent.Opened(expected)),
            events,
        )
    }

    @Test
    fun eachLoadGetsANewImpressionId() = recordingEvents { events ->
        val ad = fullScreenEvents(AdType.REWARDED)

        ad.loaded()
        ad.loaded()
        ad.displayed()

        val ids = events.map {
            when (it) {
                is AdEvent.Loaded -> it.ad.impressionId
                is AdEvent.Displayed -> it.ad.impressionId
                else -> error("unexpected $it")
            }
        }
        assertEquals(listOf("id-1", "id-2", "id-2"), ids)
    }

    @Test
    fun nothingIsSentForAnAdThatNeverLoaded() = recordingEvents { events ->
        val ad = fullScreenEvents()

        ad.displayed()
        ad.opened()

        assertTrue(events.isEmpty())
    }

    @Test
    fun loadFailureCarriesTheErrorCode() = recordingEvents { events ->
        val ad = fullScreenEvents()

        ad.failedToLoad(3)
        ad.failedToLoad(null)

        assertEquals(
            listOf<AdEvent>(
                AdEvent.FailedToLoad(AdType.INTERSTITIAL, "unit-1", errorCode = 3),
                AdEvent.FailedToLoad(AdType.INTERSTITIAL, "unit-1", errorCode = null),
            ),
            events,
        )
    }

    @Test
    fun theAdMobResponseIdIsTheImpressionIdForEveryEventOfTheAd() = recordingEvents { events ->
        val ad = fullScreenEvents(AdType.REWARDED)

        ad.loaded(responseId = "resp-9", networkName = "AdMob Network")
        ad.displayed()
        ad.paid(valueMicros = 1_250, currency = "USD", precision = 3)

        val tracked = TrackedAd(AdType.REWARDED, "unit-1", "resp-9", networkName = "AdMob Network")
        assertEquals(
            listOf(
                AdEvent.Loaded(tracked),
                AdEvent.Displayed(tracked),
                AdEvent.Revenue(tracked, 1_250, "USD", AdRevenuePrecisionType.EXACT),
            ),
            events,
        )
    }

    @Test
    fun aBlankResponseIdFallsBackToAMadeId() = recordingEvents { events ->
        val ad = fullScreenEvents()

        ad.loaded(responseId = " ")

        assertEquals("id-1", (events.single() as AdEvent.Loaded).ad.impressionId)
    }

    @Test
    fun noRevenueIsSentForAnAdThatNeverLoaded() = recordingEvents { events ->
        fullScreenEvents().paid(valueMicros = 5, currency = "USD", precision = 1)

        assertTrue(events.isEmpty())
    }

    @Test
    fun defaultImpressionIdsAreUnique() = recordingEvents { events ->
        val ad = FullScreenAdEvents(AdType.INTERSTITIAL, adUnitId = "unit-1")

        ad.loaded()
        ad.loaded()

        val (first, second) = events.map { (it as AdEvent.Loaded).ad.impressionId }
        assertTrue(first.isNotBlank())
        assertNotEquals(first, second)
    }

    @Test
    fun aFailingSinkNeverReachesTheCaller() {
        val original = RevenueCatAdEvents.sink
        RevenueCatAdEvents.sink = { throw IllegalStateException("SDK not ready") }
        try {
            RevenueCatAdEvents.send(AdEvent.FailedToLoad(AdType.BANNER, "unit-1"))
        } finally {
            RevenueCatAdEvents.sink = original
        }
    }
}
