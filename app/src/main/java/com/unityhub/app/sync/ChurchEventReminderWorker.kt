package com.unityhub.app.sync

import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.unityhub.app.data.SupabaseClientProvider
import com.unityhub.app.push.UnityHubNotificationManager
import io.github.jan.supabase.auth.auth

class ChurchEventReminderWorker(
    appContext: Context,
    workerParameters: WorkerParameters
) : CoroutineWorker(appContext, workerParameters) {
    override suspend fun doWork(): Result {
        val userId = inputData.getString(USER).orEmpty()
        val organizationId = inputData.getString(ORG).orEmpty()
        val eventId = inputData.getString(EVENT).orEmpty()
        val title = inputData.getString(TITLE).orEmpty()
        val startLabel = inputData.getString(START).orEmpty()
        val minutes = inputData.getInt(MINUTES, -1)
        if (userId.isBlank() || organizationId.isBlank() || eventId.isBlank() || title.isBlank() || startLabel.isBlank() || minutes <= 0) {
            return Result.failure()
        }
        if (!ChurchEventReminderScheduler.isStillScheduled(applicationContext, userId, eventId, minutes)) {
            return Result.success()
        }
        val activeUserId = if (SupabaseClientProvider.isConfigured) {
            SupabaseClientProvider.client.auth.currentUserOrNull()?.id
        } else null
        if (activeUserId != userId) {
            ChurchEventReminderScheduler.clearDelivered(applicationContext, userId, eventId)
            return Result.success()
        }
        UnityHubNotificationManager.show(
            context = applicationContext,
            title = "Church event reminder",
            message = "$title starts $startLabel · ${ChurchEventReminderScheduler.labelFor(minutes)}",
            notificationId = "church-event-reminder:$userId:$eventId",
            organizationId = organizationId,
            eventId = eventId,
            channelId = UnityHubNotificationManager.EVENT_REMINDER_CHANNEL_ID,
            category = NotificationCompat.CATEGORY_EVENT
        )
        ChurchEventReminderScheduler.clearDelivered(applicationContext, userId, eventId)
        return Result.success()
    }

    companion object {
        private const val USER = "user_id"
        private const val ORG = "organization_id"
        private const val EVENT = "event_id"
        private const val TITLE = "title"
        private const val START = "start_label"
        private const val MINUTES = "minutes_before"
    }
}
