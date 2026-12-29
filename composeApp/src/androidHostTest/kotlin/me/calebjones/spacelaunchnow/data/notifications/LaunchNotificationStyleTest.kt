package me.calebjones.spacelaunchnow.data.notifications

import me.calebjones.spacelaunchnow.domain.weather.NotificationWeatherText
import kotlin.test.Test
import kotlin.test.assertEquals

/** The text of a launch push with and without a photo (Tasks#2330). */
class LaunchNotificationStyleTest {

    private val body = "Launch attempt from Vandenberg SFB, CA, USA in 13 hours."
    private val weather = NotificationWeatherText(
        line = "Forecast at liftoff: Overcast · 55°F · wind 15 mph · clouds 100%",
        caption = "☁️ Overcast · 55°F · wind 15 mph"
    )

    /** The system shows one line under the photo, so the short caption goes there and the body stays whole. */
    @Test
    fun photoWithWeatherPutsTheCaptionUnderThePhoto() {
        assertEquals(
            LaunchNotificationText(contentText = body, pictureCaption = weather.caption),
            launchNotificationText(hasImage = true, body = body, weather = weather)
        )
    }

    @Test
    fun photoWithoutWeatherHasNoCaption() {
        assertEquals(
            LaunchNotificationText(contentText = body, pictureCaption = null),
            launchNotificationText(hasImage = true, body = body, weather = null)
        )
    }

    @Test
    fun noPhotoPutsTheFullLineUnderTheBody() {
        assertEquals(
            LaunchNotificationText(contentText = "$body\n${weather.line}", pictureCaption = null),
            launchNotificationText(hasImage = false, body = body, weather = weather)
        )
        assertEquals(
            LaunchNotificationText(contentText = body, pictureCaption = null),
            launchNotificationText(hasImage = false, body = body, weather = null)
        )
    }
}
