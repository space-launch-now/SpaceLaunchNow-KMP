package me.calebjones.spacelaunchnow.domain.weather

import kotlinx.coroutines.test.runTest
import me.calebjones.spacelaunchnow.data.model.MeasurementSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The English words of the notification weather line, as in strings_weather.xml. */
internal object EnglishWeatherLabels : WeatherNotificationLabels {
    override suspend fun sky(sky: WeatherSky): String = when (sky) {
        WeatherSky.CLEAR -> "Clear"
        WeatherSky.MOSTLY_CLEAR -> "Mostly clear"
        WeatherSky.PARTLY_CLOUDY -> "Partly cloudy"
        WeatherSky.OVERCAST -> "Overcast"
        WeatherSky.FOG -> "Fog"
        WeatherSky.DRIZZLE -> "Drizzle"
        WeatherSky.RAIN -> "Rain"
        WeatherSky.SNOW -> "Snow"
        WeatherSky.SHOWERS -> "Showers"
        WeatherSky.THUNDERSTORM -> "Thunderstorm"
    }

    override suspend fun temperature(whole: Int, system: MeasurementSystem) =
        "$whole°${if (system == MeasurementSystem.METRIC) "C" else "F"}"

    override suspend fun wind(speed: Int, system: MeasurementSystem) =
        "wind $speed ${if (system == MeasurementSystem.METRIC) "km/h" else "mph"}"

    override suspend fun rain(percent: Int) = "rain $percent%"
    override suspend fun clouds(percent: Int) = "clouds $percent%"
    override suspend fun join(first: String, second: String) = "$first · $second"
    override suspend fun line(parts: String) = "Forecast at liftoff: $parts"
}

class WeatherNotificationLineTest {

    private val payload = mapOf(
        "wx_state" to "forecast", "wx_code" to "51", "wx_is_day" to "True", "wx_temp_c" to "26.0",
        "wx_wind_ms" to "2.2", "wx_wind_dir_deg" to "67", "wx_gust_ms" to "5.5", "wx_rain_pct" to "92", "wx_cloud_pct" to "98"
    )

    private suspend fun line(data: Map<String, String>, system: MeasurementSystem = MeasurementSystem.METRIC) =
        PushWeather.fromMap(data)?.let { WeatherNotificationLine.build(it, system, EnglishWeatherLabels) }

    @Test
    fun `the example of the task`() = runTest {
        assertEquals("Forecast at liftoff: Drizzle · 26°C · wind 8 km/h · rain 92%", line(payload))
    }

    @Test
    fun `imperial units follow the Units setting`() = runTest {
        assertEquals("Forecast at liftoff: Drizzle · 79°F · wind 5 mph · rain 92%", line(payload, MeasurementSystem.IMPERIAL))
    }

    @Test
    fun `thunderstorm comes first for codes 95 to 99`() = runTest {
        for (code in 95..99) {
            assertTrue(line(payload + ("wx_code" to "$code"))!!.contains("Thunderstorm · 26°C"), "code $code")
        }
    }

    @Test
    fun `rain shows from 30 percent, else cloud`() = runTest {
        assertTrue(line(payload + ("wx_rain_pct" to "30"))!!.endsWith("rain 30%"))
        assertTrue(line(payload + ("wx_rain_pct" to "29"))!!.endsWith("clouds 98%"))
    }

    @Test
    fun `a missing key leaves its part out`() = runTest {
        val noTemperature = payload - "wx_temp_c" - "wx_wind_ms"
        assertEquals("Forecast at liftoff: Drizzle · rain 92%", line(noTemperature))
    }

    @Test
    fun `no wx keys gives no weather`() {
        assertNull(PushWeather.fromMap(mapOf("notification_type" to "oneHour")))
    }

    private suspend fun caption(data: Map<String, String>, system: MeasurementSystem = MeasurementSystem.METRIC) =
        PushWeather.fromMap(data)?.let { WeatherNotificationLine.caption(it, system, EnglishWeatherLabels) }

    @Test
    fun `the caption has a symbol, no label and rain from 30 percent`() = runTest {
        assertEquals("🌦️ Drizzle · 26°C · wind 8 km/h · rain 92%", caption(payload))
    }

    @Test
    fun `the caption leaves cloud cover out`() = runTest {
        assertEquals("☁️ Overcast · 55°F · wind 15 mph", caption(
            mapOf("wx_code" to "3", "wx_temp_c" to "12.6", "wx_wind_ms" to "6.9", "wx_rain_pct" to "13", "wx_cloud_pct" to "100"),
            MeasurementSystem.IMPERIAL
        ))
    }

    @Test
    fun `a caption with only cloud cover is null`() = runTest {
        assertNull(caption(mapOf("wx_cloud_pct" to "100")))
    }

    @Test
    fun `wx keys with nothing to show give no weather`() {
        assertNull(PushWeather.fromMap(mapOf("wx_state" to "forecast", "wx_code" to "abc", "wx_temp_c" to "")))
        assertNull(PushWeather.fromMap(mapOf("wx_code" to "13")))
    }

    @Test
    fun `only the four pre-launch types carry the line`() {
        listOf("twentyFourHour", "oneHour", "tenMinutes", "oneMinute").forEach {
            assertTrue(WeatherNotificationLine.isPreLaunchType(it), it)
        }
        listOf("netstampChanged", "success", "failure", "partialFailure", "inFlight", "webcastLive", "custom", "").forEach {
            assertFalse(WeatherNotificationLine.isPreLaunchType(it), it)
        }
        assertNotNull(PushWeather.fromMap(payload))
    }
}
