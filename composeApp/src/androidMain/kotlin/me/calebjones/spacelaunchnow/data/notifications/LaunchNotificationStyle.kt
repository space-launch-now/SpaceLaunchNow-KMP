package me.calebjones.spacelaunchnow.data.notifications

import android.graphics.Bitmap
import androidx.core.app.NotificationCompat

/** The expanded style of a launch notification. */
internal enum class LaunchNotificationStyle { BIG_PICTURE, BIG_TEXT }

/**
 * BIG_PICTURE only for a push with an image and no weather line. The system cuts a BigPictureStyle summary to one or
 * two lines, so a weather line there is hidden (Tasks#2330). With a weather line the push uses BIG_TEXT, and the image
 * stays as the large icon.
 */
internal fun launchNotificationStyle(hasImage: Boolean, weatherLine: String?): LaunchNotificationStyle =
    if (hasImage && weatherLine.isNullOrBlank()) LaunchNotificationStyle.BIG_PICTURE else LaunchNotificationStyle.BIG_TEXT

/** Sets the large icon and the expanded style of a launch notification. [body] already holds any weather line. */
internal fun NotificationCompat.Builder.setLaunchStyle(
    image: Bitmap?,
    body: String,
    weatherLine: String?
): NotificationCompat.Builder {
    if (image != null) setLargeIcon(image)
    val style = when (launchNotificationStyle(hasImage = image != null, weatherLine = weatherLine)) {
        LaunchNotificationStyle.BIG_PICTURE -> NotificationCompat.BigPictureStyle()
            .bigPicture(image)
            .bigLargeIcon(null as Bitmap?) // Hide the large icon when expanded
        LaunchNotificationStyle.BIG_TEXT -> NotificationCompat.BigTextStyle().bigText(body)
    }
    return setStyle(style)
}
