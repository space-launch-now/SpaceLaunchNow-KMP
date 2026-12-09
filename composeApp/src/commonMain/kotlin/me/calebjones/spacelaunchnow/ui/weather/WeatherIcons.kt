package me.calebjones.spacelaunchnow.ui.weather

import androidx.compose.foundation.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.LongArrowAltUp
import me.calebjones.spacelaunchnow.domain.weather.WeatherSky
import me.calebjones.spacelaunchnow.domain.weather.WeatherUnits
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import spacelaunchnow_kmp.composeapp.generated.resources.Res
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_clear_day
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_clear_day_mono
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_clear_night
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_clear_night_mono
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_cloudy
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_cloudy_mono
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_drizzle
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_drizzle_mono
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_fog
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_fog_mono
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_mostly_clear_day
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_mostly_clear_day_mono
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_mostly_clear_night
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_mostly_clear_night_mono
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_overcast
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_overcast_mono
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_partly_cloudy_day
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_partly_cloudy_day_mono
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_partly_cloudy_day_rain
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_partly_cloudy_day_rain_mono
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_partly_cloudy_night
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_partly_cloudy_night_mono
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_partly_cloudy_night_rain
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_partly_cloudy_night_rain_mono
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_rain
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_rain_mono
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_snow
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_snow_mono
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_thunderstorms
import spacelaunchnow_kmp.composeapp.generated.resources.meteocon_thunderstorms_mono

/**
 * The sky icon, from Meteocons (https://meteocons.com, MIT; the licence ships in `files/licenses/meteocons.txt`).
 * Decorative: the words beside it carry the meaning.
 *
 * Dark theme: the colour ("fill") set, in the colours Meteocons publishes. Light theme: the one-colour set, tinted with
 * the theme's `onSurfaceVariant`, because the colour set's white clouds do not show on a light surface (Caleb, option 1,
 * Tasks#1691). Neither set is recoloured.
 *
 * @param sky `null`, an unknown weather code, draws a plain cloud
 * @param onStrongColor the icon sits on a strong colour, such as the blue T-0 hour card: always the colour set
 */
@Composable
internal fun WeatherSkyIcon(
    sky: WeatherSky?,
    isDay: Boolean,
    modifier: Modifier = Modifier,
    onStrongColor: Boolean = false
) {
    val drawable = skyDrawable(sky, isDay)
    val scheme = MaterialTheme.colorScheme
    if (!onStrongColor && scheme.surface.luminance() >= 0.5f) {
        Image(painterResource(drawable.mono), contentDescription = null, colorFilter = ColorFilter.tint(scheme.onSurfaceVariant), modifier = modifier)
    } else {
        Image(painterResource(drawable.colour), contentDescription = null, modifier = modifier)
    }
}

/** The wind arrow. It points where the wind blows to; [fromDegrees] is where it comes from. */
@Composable
internal fun WindArrow(fromDegrees: Double, modifier: Modifier = Modifier) {
    Icon(FontAwesomeIcons.Solid.LongArrowAltUp, contentDescription = null, modifier = modifier.rotate(WeatherUnits.arrowRotation(fromDegrees)))
}

/** One sky in the two Meteocons sets: [colour] ("fill") and [mono] (one colour). */
private class SkyDrawable(val colour: DrawableResource, val mono: DrawableResource)

private fun skyDrawable(sky: WeatherSky?, isDay: Boolean): SkyDrawable = when (sky) {
    WeatherSky.CLEAR -> if (isDay) {
        SkyDrawable(Res.drawable.meteocon_clear_day, Res.drawable.meteocon_clear_day_mono)
    } else {
        SkyDrawable(Res.drawable.meteocon_clear_night, Res.drawable.meteocon_clear_night_mono)
    }
    WeatherSky.MOSTLY_CLEAR -> if (isDay) {
        SkyDrawable(Res.drawable.meteocon_mostly_clear_day, Res.drawable.meteocon_mostly_clear_day_mono)
    } else {
        SkyDrawable(Res.drawable.meteocon_mostly_clear_night, Res.drawable.meteocon_mostly_clear_night_mono)
    }
    WeatherSky.PARTLY_CLOUDY -> if (isDay) {
        SkyDrawable(Res.drawable.meteocon_partly_cloudy_day, Res.drawable.meteocon_partly_cloudy_day_mono)
    } else {
        SkyDrawable(Res.drawable.meteocon_partly_cloudy_night, Res.drawable.meteocon_partly_cloudy_night_mono)
    }
    WeatherSky.OVERCAST -> SkyDrawable(Res.drawable.meteocon_overcast, Res.drawable.meteocon_overcast_mono)
    WeatherSky.FOG -> SkyDrawable(Res.drawable.meteocon_fog, Res.drawable.meteocon_fog_mono)
    WeatherSky.DRIZZLE -> SkyDrawable(Res.drawable.meteocon_drizzle, Res.drawable.meteocon_drizzle_mono)
    WeatherSky.RAIN -> SkyDrawable(Res.drawable.meteocon_rain, Res.drawable.meteocon_rain_mono)
    WeatherSky.SNOW -> SkyDrawable(Res.drawable.meteocon_snow, Res.drawable.meteocon_snow_mono)
    WeatherSky.SHOWERS -> if (isDay) {
        SkyDrawable(Res.drawable.meteocon_partly_cloudy_day_rain, Res.drawable.meteocon_partly_cloudy_day_rain_mono)
    } else {
        SkyDrawable(Res.drawable.meteocon_partly_cloudy_night_rain, Res.drawable.meteocon_partly_cloudy_night_rain_mono)
    }
    WeatherSky.THUNDERSTORM -> SkyDrawable(Res.drawable.meteocon_thunderstorms, Res.drawable.meteocon_thunderstorms_mono)
    null -> SkyDrawable(Res.drawable.meteocon_cloudy, Res.drawable.meteocon_cloudy_mono)
}
