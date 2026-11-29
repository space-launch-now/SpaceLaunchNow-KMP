package me.calebjones.spacelaunchnow.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import me.calebjones.spacelaunchnow.data.notifications.NotificationDisplayHelper
import me.calebjones.spacelaunchnow.services.PushPayloadParser
import me.calebjones.spacelaunchnow.util.logging.logger
import me.calebjones.spacelaunchnow.workers.NotificationWorker

/**
 * Debug-only: feeds a V5 push payload into the same path as FCM onMessageReceived.
 *
 * adb shell am broadcast -a me.calebjones.spacelaunchnow.debug.FAKE_PUSH \
 *     -p me.calebjones.spacelaunchnow.kmpdebug --es payload '{"notification_type":"tenMinutes","lsp_id":"121"}'
 */
class FakePushReceiver : BroadcastReceiver() {

    private val log = logger()

    override fun onReceive(context: Context, intent: Intent) {
        val payload = PushPayloadParser.parseJsonPayload(intent.getStringExtra(EXTRA_PAYLOAD))
        if (payload == null) {
            log.w { "Fake push ignored: missing or invalid '$EXTRA_PAYLOAD' extra (need a flat JSON object)" }
            return
        }
        log.i { "Fake push received - keys: ${payload.keys}" }

        // The FCM service creates the channels in onCreate; do the same here.
        runCatching { NotificationDisplayHelper.createNotificationChannel(context) }
            .onFailure { log.w(it) { "Fake push: channel creation failed" } }

        val workData = PushPayloadParser.buildNotificationWorkData(
            data = payload,
            hasNotificationPayload = false,
        )
        val workRequest = OneTimeWorkRequestBuilder<NotificationWorker>()
            .setInputData(workData)
            .build()
        runCatching {
            WorkManager.getInstance(context).enqueue(workRequest)
        }.onSuccess {
            log.i { "Fake push delegated to WorkManager - workRequestId: ${workRequest.id}" }
        }.onFailure { throwable ->
            log.e(throwable) { "Fake push: WorkManager unavailable - dropping work" }
        }
    }

    companion object {
        const val ACTION = "me.calebjones.spacelaunchnow.debug.FAKE_PUSH"
        const val EXTRA_PAYLOAD = "payload"
    }
}
