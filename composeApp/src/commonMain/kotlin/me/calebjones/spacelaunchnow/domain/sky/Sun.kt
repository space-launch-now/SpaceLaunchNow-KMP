package me.calebjones.spacelaunchnow.domain.sky

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/** Where the Sun is, as the sky strip names it. Thresholds are the website's (Tycho `lib/sun.ts`). */
enum class SunPhase { DAYLIGHT, LOW_SUN, CIVIL_TWILIGHT, NAUTICAL_TWILIGHT, ASTRONOMICAL_TWILIGHT, NIGHT }

enum class SunEventKind { SUNRISE, SUNSET }

data class SunEvent(val kind: SunEventKind, val epochMs: Long)

/**
 * Sun maths for the launch window sky strip (Tasks#1821), ported from the website's At the Pad card (Tycho `lib/sun.ts`)
 * so the app and the site agree. NOAA low-precision solar position: about 0.1 degree for the elevation and about a minute
 * for sunrise and sunset. Terminus sends no solar fields; the app computes them from the pad's latitude and longitude.
 */
object Sun {
    /** The Sun's centre at this elevation is the sunrise and the sunset (refraction and the Sun's radius). */
    const val HORIZON_DEG = -0.833

    private const val RAD = PI / 180
    private const val MINUTE_MS = 60_000L

    private fun mod(n: Double, m: Double) = ((n % m) + m) % m

    /** The Sun's geometric elevation in degrees above the horizon. [lon] is east positive. */
    fun elevation(epochMs: Long, lat: Double, lon: Double): Double {
        val jd = epochMs / 86_400_000.0 + 2440587.5
        val t = (jd - 2451545) / 36525
        val l0 = mod(280.46646 + t * (36000.76983 + t * 0.0003032), 360.0)
        val m = 357.52911 + t * (35999.05029 - 0.0001537 * t)
        val e = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)
        val c = sin(m * RAD) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
            sin(2 * m * RAD) * (0.019993 - 0.000101 * t) +
            sin(3 * m * RAD) * 0.000289
        val omega = 125.04 - 1934.136 * t
        val apparent = l0 + c - 0.00569 - 0.00478 * sin(omega * RAD)
        val meanObliq = 23 + (26 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60) / 60
        val obliq = meanObliq + 0.00256 * cos(omega * RAD)
        val decl = asin(sin(obliq * RAD) * sin(apparent * RAD))
        val y = tan(obliq * RAD / 2).let { it * it }
        val eqTime = 4 * (
            y * sin(2 * l0 * RAD) -
                2 * e * sin(m * RAD) +
                4 * e * y * sin(m * RAD) * cos(2 * l0 * RAD) -
                0.5 * y * y * sin(4 * l0 * RAD) -
                1.25 * e * e * sin(2 * m * RAD)
            ) / RAD
        val utcMinutes = mod(epochMs.toDouble() / MINUTE_MS, 1440.0)
        val solarTime = mod(utcMinutes + eqTime + 4 * lon, 1440.0)
        val hourAngle = (solarTime / 4 - 180) * RAD
        val cosZenith = sin(lat * RAD) * sin(decl) + cos(lat * RAD) * cos(decl) * cos(hourAngle)
        return 90 - acos(cosZenith.coerceIn(-1.0, 1.0)) / RAD
    }

    /** Daylight from 6 degrees up, low sun to the horizon, then the three twilights, then night. */
    fun phase(elevationDeg: Double): SunPhase = when {
        elevationDeg >= 6 -> SunPhase.DAYLIGHT
        elevationDeg >= HORIZON_DEG -> SunPhase.LOW_SUN
        elevationDeg >= -6 -> SunPhase.CIVIL_TWILIGHT
        elevationDeg >= -12 -> SunPhase.NAUTICAL_TWILIGHT
        elevationDeg >= -18 -> SunPhase.ASTRONOMICAL_TWILIGHT
        else -> SunPhase.NIGHT
    }

    /** Whole degrees, never "-0". */
    fun wholeDegrees(elevationDeg: Double): Int = elevationDeg.roundToInt().let { if (it == 0) 0 else it }

    /**
     * Sunrises and sunsets in [fromMs]..[toMs], in time order. Scans every 5 minutes and bisects each crossing of
     * [HORIZON_DEG] to a second. A polar day or night gives none.
     */
    fun events(fromMs: Long, toMs: Long, lat: Double, lon: Double): List<SunEvent> {
        val step = 5 * MINUTE_MS
        val out = mutableListOf<SunEvent>()
        fun above(ms: Long) = elevation(ms, lat, lon) >= HORIZON_DEG
        var lo = fromMs
        var loAbove = above(lo)
        while (lo < toMs) {
            val hi = minOf(lo + step, toMs)
            val hiAbove = above(hi)
            if (hiAbove != loAbove) {
                var a = lo
                var b = hi
                while (b - a > 1000) {
                    val mid = (a + b) / 2
                    if (above(mid) == hiAbove) b = mid else a = mid
                }
                out += SunEvent(if (hiAbove) SunEventKind.SUNRISE else SunEventKind.SUNSET, b)
            }
            lo = hi
            loAbove = hiAbove
        }
        return out
    }

    /** True when the two times are at most [minutes] apart. */
    internal fun near(a: Long, b: Long, minutes: Int) = abs(a - b) <= minutes * MINUTE_MS
}

/**
 * The website's sky ramp (boards AtThePad, ExploreWeather): elevation to an illustration colour, the same in both
 * themes. Linear between the stops. Copied from Tycho `lib/sun.ts`; change both together.
 */
object SkyRamp {
    private val STOPS: List<DoubleArray> = listOf(
        doubleArrayOf(-90.0, 0x05.d, 0x08.d, 0x13.d), doubleArrayOf(-80.0, 0x05.d, 0x09.d, 0x13.d),
        doubleArrayOf(-70.0, 0x06.d, 0x09.d, 0x14.d), doubleArrayOf(-50.0, 0x06.d, 0x0a.d, 0x15.d),
        doubleArrayOf(-35.0, 0x06.d, 0x0a.d, 0x16.d), doubleArrayOf(-25.0, 0x07.d, 0x0b.d, 0x17.d),
        doubleArrayOf(-18.0, 0x07.d, 0x0b.d, 0x18.d), doubleArrayOf(-17.3, 0x08.d, 0x0d.d, 0x1c.d),
        doubleArrayOf(-15.3, 0x0d.d, 0x13.d, 0x29.d), doubleArrayOf(-14.15, 0x0f.d, 0x16.d, 0x30.d),
        doubleArrayOf(-12.3, 0x13.d, 0x1b.d, 0x3c.d), doubleArrayOf(-11.0, 0x1a.d, 0x20.d, 0x45.d),
        doubleArrayOf(-9.2, 0x26.d, 0x27.d, 0x51.d), doubleArrayOf(-7.9, 0x2e.d, 0x2c.d, 0x59.d),
        doubleArrayOf(-6.2, 0x39.d, 0x34.d, 0x65.d), doubleArrayOf(-4.85, 0x5e.d, 0x43.d, 0x6a.d),
        doubleArrayOf(-3.3, 0x8c.d, 0x58.d, 0x6f.d), doubleArrayOf(-1.8, 0xb4.d, 0x6f.d, 0x67.d),
        doubleArrayOf(-0.4, 0xd8.d, 0x86.d, 0x5d.d), doubleArrayOf(-0.05, 0xe1.d, 0x8b.d, 0x5a.d),
        doubleArrayOf(1.2, 0xe5.d, 0x9a.d, 0x63.d), doubleArrayOf(2.5, 0xe8.d, 0xa9.d, 0x6d.d),
        doubleArrayOf(2.93, 0xe9.d, 0xae.d, 0x70.d), doubleArrayOf(4.14, 0xe9.d, 0xba.d, 0x7a.d),
        doubleArrayOf(5.34, 0xd2.d, 0xb6.d, 0x8e.d), doubleArrayOf(7.04, 0xb1.d, 0xb2.d, 0xab.d),
        doubleArrayOf(8.45, 0x96.d, 0xae.d, 0xc2.d), doubleArrayOf(9.88, 0x7a.d, 0xaa.d, 0xda.d),
        doubleArrayOf(11.2, 0x77.d, 0xaa.d, 0xdc.d), doubleArrayOf(13.56, 0x76.d, 0xa9.d, 0xdc.d),
        doubleArrayOf(21.0, 0x71.d, 0xa6.d, 0xdb.d), doubleArrayOf(30.0, 0x6c.d, 0xa3.d, 0xdb.d),
        doubleArrayOf(36.0, 0x68.d, 0xa0.d, 0xda.d), doubleArrayOf(39.0, 0x66.d, 0x9f.d, 0xda.d),
        doubleArrayOf(64.0, 0x5c.d, 0x99.d, 0xd9.d), doubleArrayOf(70.0, 0x51.d, 0x93.d, 0xd8.d),
        doubleArrayOf(90.0, 0x51.d, 0x93.d, 0xd8.d),
    )

    private val Int.d get() = toDouble()

    /** The sky colour for an elevation, as 0xRRGGBB. */
    fun rgb(elevationDeg: Double): Int {
        val rgb = when {
            elevationDeg <= STOPS.first()[0] -> STOPS.first().drop(1)
            elevationDeg >= STOPS.last()[0] -> STOPS.last().drop(1)
            else -> {
                val i = STOPS.indexOfFirst { it[0] > elevationDeg }
                val lo = STOPS[i - 1]
                val hi = STOPS[i]
                val f = (elevationDeg - lo[0]) / (hi[0] - lo[0])
                (1..3).map { k -> lo[k] + (hi[k] - lo[k]) * f }
            }
        }.map { it.roundToInt() }
        return (rgb[0] shl 16) or (rgb[1] shl 8) or rgb[2]
    }
}
