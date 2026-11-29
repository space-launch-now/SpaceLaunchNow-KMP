package me.calebjones.spacelaunchnow.services

import android.content.Context
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import me.calebjones.spacelaunchnow.util.logging.logger
import me.calebjones.spacelaunchnow.workers.NotificationWorker

/**
 * Shared push payload helpers. The FCM service and the debug fake-push receiver both use
 * [buildNotificationWorkData], so a fake push takes the same path as a real one.
 */
object PushPayloadParser {

    private val log = logger()

    /**
     * Enqueues a NotificationWorker run with [data]. Shared by the FCM service and the debug
     * fake-push receiver.
     */
    fun enqueueNotificationWork(context: Context, data: Data, messageId: String?) {
        val workRequest = OneTimeWorkRequestBuilder<NotificationWorker>()
            .setInputData(data)
            .build()

        // WorkManager initializes on demand (its androidx.startup auto-initializer is
        // removed in the manifest, issue #181), so initialization failures land here.
        // runCatching, not try/catch (e: Exception): the reported failure mode is a
        // NoSuchMethodError, which is an Error. A device that cannot init WorkManager
        // loses this notification rather than crashing the process.
        runCatching {
            WorkManager.getInstance(context).enqueue(workRequest)
        }.onSuccess {
            log.i { "Notification processing delegated to WorkManager - workRequestId: ${workRequest.id}, messageId: $messageId" }
        }.onFailure { throwable ->
            log.e(throwable) { "WorkManager unavailable - dropping FCM notification work - messageId: $messageId" }
        }
    }

    /**
     * Builds the WorkManager input for NotificationWorker: every data key as-is, plus
     * `fcm_title` / `fcm_body` when the message has a notification payload.
     */
    fun buildNotificationWorkData(
        data: Map<String, String>,
        hasNotificationPayload: Boolean,
        fcmTitle: String? = null,
        fcmBody: String? = null,
    ): Data {
        val workData = Data.Builder()
        data.forEach { (key, value) -> workData.putString(key, value) }
        if (hasNotificationPayload) {
            workData.putString("fcm_title", fcmTitle)
            workData.putString("fcm_body", fcmBody)
        }
        return workData.build()
    }

    /**
     * Parses a flat JSON object into a string map. Numbers and booleans become their string
     * form. Returns null when the text is not a flat JSON object (bad JSON, arrays, nested
     * values, nulls).
     */
    fun parseJsonPayload(json: String?): Map<String, String>? {
        if (json.isNullOrBlank()) return null
        val obj = runCatching { Json.parseToJsonElement(json) }.getOrNull() as? JsonObject
            ?: return null
        val result = LinkedHashMap<String, String>()
        for ((key, value) in obj) {
            val primitive = value as? JsonPrimitive ?: return null
            if (primitive.content == "null" && !primitive.isString) return null
            result[key] = primitive.content
        }
        return result
    }
}
