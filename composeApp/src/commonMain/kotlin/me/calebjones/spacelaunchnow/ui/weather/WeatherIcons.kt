package me.calebjones.spacelaunchnow.ui.weather

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import me.calebjones.spacelaunchnow.domain.weather.WeatherSky
import me.calebjones.spacelaunchnow.domain.weather.WeatherUnits

/**
 * The colours of the sky icons. [onContainer] is for an icon on a strong colour, such as the T-0
 * hour card: the cloud and the water take the content colour there, or they would not read.
 */
internal data class WeatherIconColors(
    val sun: Color,
    val moon: Color,
    val cloud: Color,
    val water: Color,
    val snow: Color
) {
    fun onContainer(content: Color) = copy(moon = content, cloud = content, water = content, snow = content)
}

@Composable
internal fun weatherIconColors(): WeatherIconColors {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return WeatherIconColors(
        sun = Color(0xFFF6B73C),
        // The pale moon and snow of the dark theme vanish on a light band.
        moon = if (isDark) Color(0xFFC9D4FF) else Color(0xFF6C7FC9),
        cloud = MaterialTheme.colorScheme.outline,
        water = Color(0xFF5AA9FF),
        snow = if (isDark) Color(0xFFDBEAFF) else Color(0xFF5AA9FF)
    )
}

/** The sky icon. Decorative: the words beside it carry the meaning. `null` draws a plain cloud. */
@Composable
internal fun WeatherSkyIcon(
    sky: WeatherSky?,
    isDay: Boolean,
    modifier: Modifier = Modifier,
    colors: WeatherIconColors = weatherIconColors()
) {
    val vector = remember(sky, isDay, colors) { skyVector(sky, isDay, colors) }
    Icon(imageVector = vector, contentDescription = null, tint = Color.Unspecified, modifier = modifier)
}

/** The wind arrow. It points where the wind blows to; [fromDegrees] is where it comes from. */
@Composable
internal fun WindArrow(fromDegrees: Double, modifier: Modifier = Modifier) {
    Icon(
        imageVector = WindArrowVector,
        contentDescription = null,
        modifier = modifier.rotate(WeatherUnits.arrowRotation(fromDegrees))
    )
}

private val WindArrowVector: ImageVector by lazy {
    skyBuilder("WindArrow").fill("M12 3l5 9h-3.5v9h-3v-9H7z", Color.Black).build()
}

private const val SUN = "M12 7.4a4.6 4.6 0 1 0 0 9.2a4.6 4.6 0 1 0 0-9.2z"
private const val SUN_RAYS = "M12 2.6v2.4M12 19v2.4M2.6 12H5M19 12h2.4M5.3 5.3 7 7M17 17l1.7 1.7M5.3 18.7 7 17M17 7l1.7-1.7"
private const val MOON = "M15.4 3.4a8.3 8.3 0 1 0 5.2 14A7.2 7.2 0 0 1 15.4 3.4z"

/** A small sun and moon that look out from behind the top left of a cloud. */
private const val SMALL_SUN = "M8 4.4a3.6 3.6 0 1 0 0 7.2a3.6 3.6 0 1 0 0-7.2z"
private const val SMALL_SUN_RAYS = "M8 1.3v1.5M1.3 8h1.5M3.3 3.3l1 1M12.7 3.3l-1 1"
private const val SMALL_MOON = "M8.6 1.8a5 5 0 1 0 3.1 8.4A4.5 4.5 0 0 1 8.6 1.8z"

private const val CLOUD = "M7 19h11a4.2 4.2 0 0 0 .4-8.4 6 6 0 0 0-11.5 1.6A3.5 3.5 0 0 0 7 19z"
private const val CLOUD_LOW = "M8.5 20h9a3.8 3.8 0 0 0 .3-7.6A5 5 0 0 0 8.4 13.6 3.2 3.2 0 0 0 8.5 20z"
private const val CLOUD_SHOWER = "M9 17h8.6a3.6 3.6 0 0 0 .3-7.2A4.8 4.8 0 0 0 8.9 10.9 3.05 3.05 0 0 0 9 17z"
private const val CLOUD_HIGH = "M7 15.5h10.5a3.9 3.9 0 0 0 .3-7.8A5.6 5.6 0 0 0 7 9.3a3.1 3.1 0 0 0 0 6.2z"
private const val CLOUD_STORM = "M7 14.5h10.5a3.9 3.9 0 0 0 .3-7.8A5.6 5.6 0 0 0 7 8.3a3.1 3.1 0 0 0 0 6.2z"

private const val DRIZZLE_DROPS = "M8.5 18.2l-.6 1.6M12.5 18.2l-.6 1.6M16.5 18.2l-.6 1.6"
private const val RAIN_DROPS = "M8.8 17.9l-1.3 3.6M12.8 17.9l-1.3 3.6M16.8 17.9l-1.3 3.6"
private const val SHOWER_DROPS = "M11.4 19.2l-.9 2.6M15.8 19.2l-.9 2.6"
private const val FOG_LINES = "M5.5 18.3h13M8 21.4h8"
private const val SNOW_FLAKES = "M8 18.9v.01M12 21v.01M16 18.9v.01"
private const val BOLT = "M12.6 13.5 9.8 18h2.6l-1.2 4 4-5.6h-2.7l1.4-2.9z"

/** Paths in a 24 by 24 box, from the board "Launch Weather · KMP app" (Tasks#1691) and in its style. */
private fun skyVector(sky: WeatherSky?, isDay: Boolean, colors: WeatherIconColors): ImageVector {
    val builder = skyBuilder("WeatherSky")
    when (sky) {
        WeatherSky.CLEAR, WeatherSky.MOSTLY_CLEAR ->
            if (isDay) builder.fill(SUN, colors.sun).stroke(SUN_RAYS, colors.sun, 1.9f) else builder.fill(MOON, colors.moon)
        WeatherSky.PARTLY_CLOUDY -> builder.smallSunOrMoon(isDay, colors).fill(CLOUD_LOW, colors.cloud)
        WeatherSky.OVERCAST, null -> builder.fill(CLOUD, colors.cloud)
        WeatherSky.FOG -> builder.fill(CLOUD_HIGH, colors.cloud).stroke(FOG_LINES, colors.cloud, 1.8f)
        WeatherSky.DRIZZLE -> builder.fill(CLOUD_HIGH, colors.cloud).stroke(DRIZZLE_DROPS, colors.water, 1.8f)
        WeatherSky.RAIN -> builder.fill(CLOUD_HIGH, colors.cloud).stroke(RAIN_DROPS, colors.water, 1.8f)
        WeatherSky.SHOWERS ->
            builder.smallSunOrMoon(isDay, colors).fill(CLOUD_SHOWER, colors.cloud).stroke(SHOWER_DROPS, colors.water, 1.8f)
        WeatherSky.SNOW -> builder.fill(CLOUD_HIGH, colors.cloud).stroke(SNOW_FLAKES, colors.snow, 2.4f)
        WeatherSky.THUNDERSTORM -> builder.fill(CLOUD_STORM, colors.cloud).fill(BOLT, colors.sun)
    }
    return builder.build()
}

private fun skyBuilder(name: String) = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
)

private fun ImageVector.Builder.smallSunOrMoon(isDay: Boolean, colors: WeatherIconColors) =
    if (isDay) fill(SMALL_SUN, colors.sun).stroke(SMALL_SUN_RAYS, colors.sun, 1.6f) else fill(SMALL_MOON, colors.moon)

private fun ImageVector.Builder.fill(path: String, color: Color) =
    addPath(pathData = addPathNodes(path), fill = SolidColor(color))

private fun ImageVector.Builder.stroke(path: String, color: Color, width: Float) =
    addPath(
        pathData = addPathNodes(path),
        stroke = SolidColor(color),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round
    )
