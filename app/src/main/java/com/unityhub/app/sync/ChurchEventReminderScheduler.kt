package com.unityhub.app.sync

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.unityhub.app.data.ChurchEventDto
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

object ChurchEventReminderScheduler {
    private const val PREFS = "unityhub_event_reminders"
    private const val USER = "user_id"
    private const val ORG = "organization_id"
    private const val EVENT = "event_id"
    private const val TITLE = "title"
    private const val START = "start_label"
    private const val MINUTES = "minutes_before"

    private fun uniqueName(userId: String, eventId: String) = "unityhub-event-reminder:$userId:$eventId"
    private fun userTag(userId: String) = "unityhub-event-reminder-user:$userId"
    private fun key(userId: String, eventId: String) = "$userId:$eventId:minutes_before"

    fun supportedOptions() = setOf(5, 10, 15, 30, 60, 120, 1440)

    fun labelFor(minutes: Int): String = when (minutes) {
        5 -> "5 minutes before"
        10 -> "10 minutes before"
        15 -> "15 minutes before"
        30 -> "30 minutes before"
        60 -> "1 hour before"
        120 -> "2 hours before"
        1440 -> "1 day before"
        else -> "Reminder"
    }

    fun getMinutesBefore(context: Context, userId: String, eventId: String): Int? =
        if (userId.isBlank() || eventId.isBlank()) null
        else prefs(context).getInt(key(userId, eventId), -1).takeIf { it in supportedOptions() }

    fun schedule(
        context: Context,
        userId: String,
        organizationId: String,
        event: ChurchEventDto,
        minutesBefore: Int,
        now: Instant = Instant.now(),
        zone: ZoneId = runCatching { ZoneId.of(event.timeZone) }.getOrDefault(ZoneId.systemDefault())
    ): Boolean {
        require(userId.isNotBlank() && organizationId.isNotBlank())
        require(event.organizationId == organizationId && event.id.isNotBlank())
        require(event.status == "published") { "Only published events can have reminders." }
        require(minutesBefore in supportedOptions())
        val startsAt = Instant.parse(event.startsAt)
        val reminderAt = startsAt.minusSeconds(minutesBefore.toLong() * 60L)
        val delay = Duration.between(now, reminderAt).toMillis()
        if (delay <= 0L) {
            cancel(context, userId, event.id)
            return false
        }
        val startLabel = startsAt.atZone(zone).format(
            DateTimeFormatter.ofPattern("EEE, MMM d · h:mm a", Locale.getDefault())
        )
        val input = workDataOf(
            USER to userId,
            ORG to organizationId,
            EVENT to event.id,
            TITLE to event.title,
            START to startLabel,
            MINUTES to minutesBefore
        )
        val request = OneTimeWorkRequestBuilder<ChurchEventReminderWorker>()
            .setInputData(input)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .addTag(userTag(userId))
            .addTag(uniqueName(userId, event.id))
            .build()
        prefs(context).edit().putInt(key(userId, event.id), minutesBefore).apply()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            uniqueName(userId, event.id),
            ExistingWorkPolicy.REPLACE,
            request
        )
        return true
    }

    fun cancel(context: Context, userId: String, eventId: String) {
        if (userId.isBlank() || eventId.isBlank()) return
        prefs(context).edit().remove(key(userId, eventId)).apply()
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(uniqueName(userId, eventId))
    }

    fun isStillScheduled(context: Context, userId: String, eventId: String, minutes: Int): Boolean =
        getMinutesBefore(context, userId, eventId) == minutes

    fun clearDelivered(context: Context, userId: String, eventId: String) {
        prefs(context).edit().remove(key(userId, eventId)).apply()
    }

    fun cancelAllForUser(context: Context, userId: String) {
        if (userId.isBlank()) return
        val prefix = "$userId:"
        val preferences = prefs(context)
        val editor = preferences.edit()
        preferences.all.keys.filter { it.startsWith(prefix) }.forEach(editor::remove)
        editor.apply()
        WorkManager.getInstance(context.applicationContext).cancelAllWorkByTag(userTag(userId))
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
