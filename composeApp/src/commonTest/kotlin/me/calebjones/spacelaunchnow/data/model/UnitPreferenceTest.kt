package me.calebjones.spacelaunchnow.data.model

import kotlin.test.Test
import kotlin.test.assertEquals

class UnitPreferenceTest {

    @Test
    fun `Metric and Imperial ignore the device`() {
        assertEquals(MeasurementSystem.METRIC, UnitPreference.METRIC.resolve("US"))
        assertEquals(MeasurementSystem.IMPERIAL, UnitPreference.IMPERIAL.resolve("DE"))
        assertEquals(MeasurementSystem.IMPERIAL, UnitPreference.IMPERIAL.resolve(""))
    }

    @Test
    fun `Device default follows the country`() {
        assertEquals(MeasurementSystem.IMPERIAL, UnitPreference.DEVICE.resolve("US"))
        assertEquals(MeasurementSystem.IMPERIAL, UnitPreference.DEVICE.resolve("us"))
        assertEquals(MeasurementSystem.IMPERIAL, UnitPreference.DEVICE.resolve("LR"))
        assertEquals(MeasurementSystem.IMPERIAL, UnitPreference.DEVICE.resolve("MM"))
        assertEquals(MeasurementSystem.METRIC, UnitPreference.DEVICE.resolve("GB"))
        assertEquals(MeasurementSystem.METRIC, UnitPreference.DEVICE.resolve("DE"))
        assertEquals(MeasurementSystem.METRIC, UnitPreference.DEVICE.resolve("JP"))
    }

    @Test
    fun `Device default is metric when the country is unknown`() {
        assertEquals(MeasurementSystem.METRIC, UnitPreference.DEVICE.resolve(""))
        assertEquals(MeasurementSystem.METRIC, UnitPreference.DEVICE.resolve("  "))
    }

    @Test
    fun `a stored name reads back, and an unknown one is the device default`() {
        UnitPreference.entries.forEach { assertEquals(it, UnitPreference.fromStored(it.name)) }
        assertEquals(UnitPreference.DEVICE, UnitPreference.fromStored(null))
        assertEquals(UnitPreference.DEVICE, UnitPreference.fromStored("kelvin"))
    }
}
