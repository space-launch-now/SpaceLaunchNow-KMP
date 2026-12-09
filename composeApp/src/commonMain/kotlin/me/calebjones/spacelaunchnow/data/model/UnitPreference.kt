package me.calebjones.spacelaunchnow.data.model

/** The unit system a value is shown in. */
enum class MeasurementSystem { METRIC, IMPERIAL }

/**
 * The Settings, General, Units choice (Tasks#1691). [DEVICE] follows the country of the device.
 * Today it applies to launch weather: metric is degrees Celsius and km/h, imperial is degrees
 * Fahrenheit and mph.
 */
enum class UnitPreference {
    DEVICE,
    METRIC,
    IMPERIAL;

    /** The system to show for this choice on a device whose country code is [countryCode] (ISO 3166, any case). */
    fun resolve(countryCode: String): MeasurementSystem = when (this) {
        METRIC -> MeasurementSystem.METRIC
        IMPERIAL -> MeasurementSystem.IMPERIAL
        DEVICE -> deviceSystem(countryCode)
    }

    companion object {
        /** Countries that use Fahrenheit and miles per hour in daily life: the United States, Liberia and Myanmar. */
        private val IMPERIAL_COUNTRIES = setOf("US", "LR", "MM")

        fun deviceSystem(countryCode: String): MeasurementSystem =
            if (countryCode.trim().uppercase() in IMPERIAL_COUNTRIES) MeasurementSystem.IMPERIAL else MeasurementSystem.METRIC

        /** The stored name as a choice; an unknown or missing name is [DEVICE]. */
        fun fromStored(name: String?): UnitPreference = entries.firstOrNull { it.name == name } ?: DEVICE
    }
}
