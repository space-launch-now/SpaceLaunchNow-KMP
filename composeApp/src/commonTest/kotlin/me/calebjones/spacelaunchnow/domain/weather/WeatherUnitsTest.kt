package me.calebjones.spacelaunchnow.domain.weather

import me.calebjones.spacelaunchnow.data.model.MeasurementSystem
import me.calebjones.spacelaunchnow.domain.model.LaunchWeather
import me.calebjones.spacelaunchnow.domain.model.WeatherSource
import me.calebjones.spacelaunchnow.domain.model.WeatherState
import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WeatherUnitsTest {

    private fun reading(rain: Double? = null, cloud: Double? = null) = LaunchWeather(
        state = WeatherState.FORECAST,
        validTime = Instant.fromEpochMilliseconds(0),
        fetchedAt = Instant.fromEpochMilliseconds(0),
        isDay = true,
        temperatureC = 20.0,
        windSpeedMs = 1.0,
        windGustMs = null,
        windDirectionDeg = null,
        cloudCoverPct = cloud,
        cloudLowPct = null,
        cloudMidPct = null,
        cloudHighPct = null,
        precipProbabilityPct = rain,
        weatherCode = 0,
        source = WeatherSource.MODEL,
        creditText = "Weather: Open-Meteo",
        creditUrl = null,
        hourly = emptyList()
    )

    @Test
    fun `temperature converts from Celsius to the unit system`() {
        assertEquals(26, WeatherUnits.temperature(26.0, MeasurementSystem.METRIC))
        assertEquals(79, WeatherUnits.temperature(26.0, MeasurementSystem.IMPERIAL))
        assertEquals(32, WeatherUnits.temperature(0.0, MeasurementSystem.IMPERIAL))
        assertEquals(-40, WeatherUnits.temperature(-40.0, MeasurementSystem.IMPERIAL))
        assertEquals(212, WeatherUnits.temperature(100.0, MeasurementSystem.IMPERIAL))
    }

    @Test
    fun `temperature rounds to a whole number`() {
        assertEquals(22, WeatherUnits.temperature(21.6, MeasurementSystem.METRIC))
        assertEquals(-13, WeatherUnits.temperature(-13.3, MeasurementSystem.METRIC))
        // 16.0 C is 60.8 F
        assertEquals(61, WeatherUnits.temperature(16.0, MeasurementSystem.IMPERIAL))
    }

    @Test
    fun `speed converts from metres per second`() {
        assertEquals(36, WeatherUnits.speed(10.0, MeasurementSystem.METRIC))
        assertEquals(22, WeatherUnits.speed(10.0, MeasurementSystem.IMPERIAL))
        // The card in the design: 2.2 m/s is 8 km/h and 5 mph.
        assertEquals(8, WeatherUnits.speed(2.2, MeasurementSystem.METRIC))
        assertEquals(5, WeatherUnits.speed(2.2, MeasurementSystem.IMPERIAL))
        assertEquals(0, WeatherUnits.speed(0.0, MeasurementSystem.METRIC))
    }

    @Test
    fun `compass names the point the wind comes from`() {
        assertEquals(CompassPoint.N, WeatherUnits.compass(0.0))
        assertEquals(CompassPoint.N, WeatherUnits.compass(360.0))
        assertEquals(CompassPoint.N, WeatherUnits.compass(350.0))
        assertEquals(CompassPoint.ENE, WeatherUnits.compass(67.0))
        assertEquals(CompassPoint.E, WeatherUnits.compass(90.0))
        assertEquals(CompassPoint.S, WeatherUnits.compass(180.0))
        assertEquals(CompassPoint.WNW, WeatherUnits.compass(292.5))
        assertEquals(CompassPoint.NW, WeatherUnits.compass(-45.0))
    }

    @Test
    fun `the arrow points where the wind blows to`() {
        // A wind from the north blows to the south: the up arrow turns half a circle.
        assertEquals(180f, WeatherUnits.arrowRotation(0.0))
        assertEquals(270f, WeatherUnits.arrowRotation(90.0))
        assertEquals(0f, WeatherUnits.arrowRotation(180.0))
        assertEquals(90f, WeatherUnits.arrowRotation(270.0))
    }

    @Test
    fun `weather codes name the sky`() {
        assertEquals(WeatherSky.CLEAR, WeatherSky.fromCode(0))
        assertEquals(WeatherSky.MOSTLY_CLEAR, WeatherSky.fromCode(1))
        assertEquals(WeatherSky.PARTLY_CLOUDY, WeatherSky.fromCode(2))
        assertEquals(WeatherSky.OVERCAST, WeatherSky.fromCode(3))
        assertEquals(WeatherSky.FOG, WeatherSky.fromCode(45))
        assertEquals(WeatherSky.FOG, WeatherSky.fromCode(48))
        assertEquals(WeatherSky.DRIZZLE, WeatherSky.fromCode(51))
        assertEquals(WeatherSky.DRIZZLE, WeatherSky.fromCode(57))
        assertEquals(WeatherSky.RAIN, WeatherSky.fromCode(61))
        assertEquals(WeatherSky.RAIN, WeatherSky.fromCode(67))
        assertEquals(WeatherSky.SNOW, WeatherSky.fromCode(71))
        assertEquals(WeatherSky.SNOW, WeatherSky.fromCode(86))
        assertEquals(WeatherSky.SHOWERS, WeatherSky.fromCode(80))
        assertEquals(WeatherSky.SHOWERS, WeatherSky.fromCode(82))
        assertNull(WeatherSky.fromCode(null))
        assertNull(WeatherSky.fromCode(1234))
    }

    @Test
    fun `codes 95 to 99 are a thunderstorm`() {
        listOf(95, 96, 97, 98, 99).forEach { assertEquals(WeatherSky.THUNDERSTORM, WeatherSky.fromCode(it), "code $it") }
        assertEquals(WeatherSky.SHOWERS, WeatherSky.fromCode(82))
        assertNull(WeatherSky.fromCode(94))
    }

    @Test
    fun `the extra fact is the rain chance from 30 percent, else the cloud cover`() {
        assertEquals(WeatherExtraFact.RainChance(92), WeatherUnits.extraFact(reading(rain = 92.0, cloud = 98.0)))
        assertEquals(WeatherExtraFact.RainChance(30), WeatherUnits.extraFact(reading(rain = 30.0, cloud = 10.0)))
        assertEquals(WeatherExtraFact.CloudCover(10), WeatherUnits.extraFact(reading(rain = 29.0, cloud = 10.0)))
        assertEquals(WeatherExtraFact.CloudCover(0), WeatherUnits.extraFact(reading(rain = null, cloud = 0.0)))
        assertNull(WeatherUnits.extraFact(reading(rain = 5.0, cloud = null)))
    }

    @Test
    fun overcastIsAddedOnlyToRainOrSnowUnderACoveredSky() {
        assertTrue(WeatherUnits.addsOvercast(WeatherSky.DRIZZLE, 98.0))
        assertFalse(WeatherUnits.addsOvercast(WeatherSky.DRIZZLE, 60.0))
        assertFalse(WeatherUnits.addsOvercast(WeatherSky.RAIN, null))
        assertFalse(WeatherUnits.addsOvercast(WeatherSky.OVERCAST, 100.0))
    }
}
