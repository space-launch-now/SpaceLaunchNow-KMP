package me.calebjones.spacelaunchnow.services

import androidx.work.Data
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Shared push payload helpers. The FCM service and the debug fake-push receiver both use
 * [buildNotificationWorkData], so a fake push takes the same path as a real one.
 */
object PushPayloadParser {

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
