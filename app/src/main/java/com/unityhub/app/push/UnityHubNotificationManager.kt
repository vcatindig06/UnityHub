package com.unityhub.app.push

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.unityhub.app.MainActivity
import com.unityhub.app.R

data class UnityHubPushNavigation(
    val notificationId: String?,
    val servicePlanId: String?,
    val rehearsalId: String?,
    val teamMessageId: String? = null,
    val organizationId: String? = null,
    val conversationId: String? = null,
    val eventId: String? = null,
    val announcementId: String? = null,
    val leaveRequestId: String? = null
)

object UnityHubNotificationManager {
    const val CHANNEL_ID = "team_updates"
    const val REHEARSAL_REMINDER_CHANNEL_ID = "rehearsal_reminders"
    const val EXTRA_NOTIFICATION_ID = "unityhub.notification_id"
    const val EXTRA_SERVICE_PLAN_ID = "unityhub.service_plan_id"
    const val EXTRA_REHEARSAL_ID = "unityhub.rehearsal_id"
    const val EXTRA_TEAM_MESSAGE_ID = "unityhub.team_message_id"
    const val EXTRA_ORGANIZATION_ID = "unityhub.organization_id"
    const val EXTRA_CONVERSATION_ID = "unityhub.conversation_id"
    const val EXTRA_EVENT_ID = "unityhub.event_id"
    const val EXTRA_ANNOUNCEMENT_ID = "unityhub.announcement_id"
    const val EXTRA_LEAVE_REQUEST_ID = "unityhub.leave_request_id"
    const val EVENT_REMINDER_CHANNEL_ID = "event_reminders"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val teamChannel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notification_channel_description)
        }
        val rehearsalReminderChannel = NotificationChannel(
            REHEARSAL_REMINDER_CHANNEL_ID,
            context.getString(R.string.rehearsal_reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.rehearsal_reminder_channel_description)
        }
        val eventReminderChannel = NotificationChannel(
            EVENT_REMINDER_CHANNEL_ID,
            "Event reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Reminders for upcoming church events."
        }
        manager.createNotificationChannels(listOf(teamChannel, rehearsalReminderChannel, eventReminderChannel))
    }

    fun show(
        context: Context,
        title: String,
        message: String,
        notificationId: String? = null,
        servicePlanId: String? = null,
        rehearsalId: String? = null,
        teamMessageId: String? = null,
        organizationId: String? = null,
        conversationId: String? = null,
        eventId: String? = null,
        announcementId: String? = null,
        leaveRequestId: String? = null,
        channelId: String = CHANNEL_ID,
        category: String = NotificationCompat.CATEGORY_MESSAGE
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        createChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(EXTRA_SERVICE_PLAN_ID, servicePlanId)
            putExtra(EXTRA_REHEARSAL_ID, rehearsalId)
            putExtra(EXTRA_TEAM_MESSAGE_ID, teamMessageId)
            putExtra(EXTRA_ORGANIZATION_ID, organizationId)
            putExtra(EXTRA_CONVERSATION_ID, conversationId)
            putExtra(EXTRA_EVENT_ID, eventId)
            putExtra(EXTRA_ANNOUNCEMENT_ID, announcementId)
            putExtra(EXTRA_LEAVE_REQUEST_ID, leaveRequestId)
        }
        val identity = listOfNotNull(
            notificationId,
            teamMessageId,
            conversationId,
            servicePlanId,
            rehearsalId,
            eventId,
            announcementId,
            leaveRequestId
        ).joinToString(":").ifBlank { "$title:$message" }
        val requestCode = identity.hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_unityhub)
            .setContentTitle(title.ifBlank { "UnityHub" })
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(category)
            .build()

        val id = notificationId?.hashCode()
            ?: (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
        runCatching { NotificationManagerCompat.from(context).notify(id, notification) }
    }
}
