package me.calebjones.spacelaunchnow.data.notifications

import kotlinx.coroutines.test.runTest
import me.calebjones.spacelaunchnow.data.model.MeasurementSystem
import me.calebjones.spacelaunchnow.domain.weather.EnglishWeatherLabels
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The gate of the weather line: type, wx keys, "Include weather" and Premium, checked on the device. */
class NotificationWeatherLineProviderTest {

    private val payload = mapOf("wx_code" to "0", "wx_temp_c" to "20", "wx_wind_ms" to "1", "wx_cloud_pct" to "10")
    private val expected = "Forecast at liftoff: Clear · 20°C · wind 4 km/h · clouds 10%"

    private fun provider(
        include: Boolean = true,
        premium: Boolean = true,
        system: MeasurementSystem = MeasurementSystem.METRIC,
        fail: Boolean = false
    ) = NotificationWeatherLineProvider(
        includeWeather = { include },
        hasWeatherDetails = { if (fail) error("billing unavailable") else premium },
        measurementSystem = { system },
        labels = { EnglishWeatherLabels }
    )

    @Test
    fun `Premium with the switch on sees the line on all four notices`() = runTest {
        listOf("twentyFourHour", "oneHour", "tenMinutes", "oneMinute").forEach {
            assertEquals(expected, provider().weatherFor(it, payload)?.line, it)
        }
    }

    @Test
    fun `the caption is short, and falls back to the line when it has nothing`() = runTest {
        assertEquals("☀️ Clear · 20°C · wind 4 km/h", provider().weatherFor("oneHour", payload)?.caption)
        val cloudOnly = provider().weatherFor("oneHour", mapOf("wx_cloud_pct" to "100"))
        assertEquals("Forecast at liftoff: clouds 100%", cloudOnly?.caption)
    }

    @Test
    fun `a free user sees no line`() = runTest {
        assertNull(provider(premium = false).weatherFor("oneHour", payload))
    }

    @Test
    fun `the switch off hides the line`() = runTest {
        assertNull(provider(include = false).weatherFor("oneHour", payload))
    }

    @Test
    fun `a push without wx keys is as today`() = runTest {
        assertNull(provider().weatherFor("oneHour", mapOf("notification_type" to "oneHour")))
    }

    @Test
    fun `other notification types never get the line`() = runTest {
        listOf("netstampChanged", "success", "failure", "inFlight", "webcastLive").forEach {
            assertNull(provider().weatherFor(it, payload), it)
        }
    }

    @Test
    fun `a failing premium check never breaks the notification`() = runTest {
        assertNull(provider(fail = true).weatherFor("oneHour", payload))
    }
}
