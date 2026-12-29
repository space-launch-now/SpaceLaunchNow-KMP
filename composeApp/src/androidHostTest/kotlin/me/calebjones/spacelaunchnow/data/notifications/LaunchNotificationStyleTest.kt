package me.calebjones.spacelaunchnow.data.notifications

import kotlin.test.Test
import kotlin.test.assertEquals

/** Which expanded style a launch push uses (Tasks#2330). */
class LaunchNotificationStyleTest {

    private val line = "Forecast at liftoff: Overcast · 55°F · wind 15 mph · clouds 100%"

    @Test
    fun imageWithoutWeatherLineKeepsTheBigPicture() {
        assertEquals(LaunchNotificationStyle.BIG_PICTURE, launchNotificationStyle(hasImage = true, weatherLine = null))
        assertEquals(LaunchNotificationStyle.BIG_PICTURE, launchNotificationStyle(hasImage = true, weatherLine = " "))
    }

    /** The system cuts a BigPictureStyle summary to one or two lines, which hides the weather line. */
    @Test
    fun imageWithWeatherLineUsesBigTextSoTheLineShows() {
        assertEquals(LaunchNotificationStyle.BIG_TEXT, launchNotificationStyle(hasImage = true, weatherLine = line))
    }

    @Test
    fun noImageAlwaysUsesBigText() {
        assertEquals(LaunchNotificationStyle.BIG_TEXT, launchNotificationStyle(hasImage = false, weatherLine = null))
        assertEquals(LaunchNotificationStyle.BIG_TEXT, launchNotificationStyle(hasImage = false, weatherLine = line))
    }
}
