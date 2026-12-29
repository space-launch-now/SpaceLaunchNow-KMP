package me.calebjones.spacelaunchnow.data.notifications

import android.graphics.Bitmap
import androidx.core.app.NotificationCompat
import me.calebjones.spacelaunchnow.domain.weather.NotificationWeatherText

/**
 * The text of a launch notification.
 *
 * @property contentText the text of the collapsed notification
 * @property pictureCaption the one line under the expanded photo, or `null` for no caption
 */
internal data class LaunchNotificationText(val contentText: String, val pictureCaption: String?)

/**
 * With a photo the push keeps the big picture. The system shows one line under the photo, so the weather goes there as
 * the short caption, and the collapsed text is the body alone (Tasks#2330). With no photo the full weather line goes
 * under the body.
 */
internal fun launchNotificationText(hasImage: Boolean, body: String, weather: NotificationWeatherText?): LaunchNotificationText =
    if (hasImage) {
        LaunchNotificationText(contentText = body, pictureCaption = weather?.caption)
    } else {
        LaunchNotificationText(contentText = NotificationDisplayHelper.withWeatherLine(body, weather?.line), pictureCaption = null)
    }

/** Sets the text, the large icon and the expanded style of a launch notification. */
internal fun NotificationCompat.Builder.setLaunchContent(
    image: Bitmap?,
    body: String,
    weather: NotificationWeatherText?
): NotificationCompat.Builder {
    val text = launchNotificationText(hasImage = image != null, body = body, weather = weather)
    setContentText(text.contentText)
    if (image == null) return setStyle(NotificationCompat.BigTextStyle().bigText(text.contentText))
    setLargeIcon(image)
    val style = NotificationCompat.BigPictureStyle()
        .bigPicture(image)
        .bigLargeIcon(null as Bitmap?) // Hide the large icon when expanded
    text.pictureCaption?.let { style.setSummaryText(it) }
    return setStyle(style)
}
