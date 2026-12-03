package com.unityhub.app.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.realtime.selectAsFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant

@Serializable
data class NotificationDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("recipient_user_id") val recipientUserId: String,
    @SerialName("notification_type") val notificationType: String,
    val title: String,
    val message: String,
    @SerialName("service_plan_id") val servicePlanId: String? = null,
    @SerialName("assignment_id") val assignmentId: String? = null,
    @SerialName("rehearsal_id") val rehearsalId: String? = null,
    @SerialName("rehearsal_assignment_id") val rehearsalAssignmentId: String? = null,
    @SerialName("team_message_id") val teamMessageId: String? = null,
    @SerialName("conversation_id") val conversationId: String? = null,
    @SerialName("announcement_id") val announcementId: String? = null,
    @SerialName("leave_request_id") val leaveRequestId: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("read_at") val readAt: String? = null
)

internal object NotificationRules {
    fun isUnread(notification: NotificationDto): Boolean = notification.readAt == null

    fun hasServicePlan(notification: NotificationDto): Boolean =
        !notification.servicePlanId.isNullOrBlank()

    fun hasRehearsal(notification: NotificationDto): Boolean =
        !notification.rehearsalId.isNullOrBlank()

    fun hasTeamChatMessage(notification: NotificationDto): Boolean =
        notification.notificationType == "team_message" &&
            !notification.teamMessageId.isNullOrBlank()

    fun hasChurchAnnouncement(notification: NotificationDto): Boolean =
        notification.notificationType == "church_announcement" &&
            !notification.announcementId.isNullOrBlank()

    fun hasLeaveRequest(notification: NotificationDto): Boolean =
        notification.notificationType in setOf(
            "leave_request_submitted",
            "leave_request_decision",
            "leave_request_withdrawn"
        ) && !notification.leaveRequestId.isNullOrBlank()

    fun filterNotifications(
        notifications: List<NotificationDto>,
        unreadOnly: Boolean
    ): List<NotificationDto> =
        if (unreadOnly) notifications.filter(::isUnread) else notifications

    fun unreadCount(notifications: List<NotificationDto>): Int =
        notifications.count(::isUnread)

    fun unreadByConversation(
        notifications: List<NotificationDto>,
        organizationId: String
    ): Map<String, Int> =
        notifications.asSequence()
            .filter { notification ->
                notification.organizationId == organizationId &&
                    notification.notificationType == "team_message" &&
                    isUnread(notification) &&
                    !notification.conversationId.isNullOrBlank()
            }
            .groupingBy { it.conversationId!! }
            .eachCount()

    fun newestFirst(notifications: List<NotificationDto>): List<NotificationDto> =
        notifications.sortedByDescending { it.createdAt }

    fun typeLabel(type: String): String = when (type) {
        "assignment_created" -> "New assignment"
        "assignment_reminder" -> "Response reminder"
        "assignment_response" -> "Team response"
        "rehearsal_assigned" -> "Rehearsal invitation"
        "rehearsal_response" -> "Rehearsal response"
        "team_message" -> "Team Chat message"
        "church_announcement" -> "Church announcement"
        "leave_request_submitted" -> "Leave request review"
        "leave_request_decision" -> "Leave request update"
        "leave_request_withdrawn" -> "Leave request withdrawn"
        else -> "Notification"
    }

    fun formatCreatedAt(value: String): String {
        val instant = runCatching { Instant.parse(value) }.getOrNull() ?: return value
        val formatter = java.time.format.DateTimeFormatter
            .ofPattern("MMM d, yyyy · h:mm a", java.util.Locale.getDefault())
            .withZone(java.time.ZoneId.systemDefault())
        return formatter.format(instant)
    }
}

class NotificationsRepository(private val client: SupabaseClient) {

    @OptIn(SupabaseExperimental::class)
    fun observeNotifications(userId: String): Flow<List<NotificationDto>> {
        require(userId.isNotBlank()) { "No signed-in user was found." }
        return client.from("notifications").selectAsFlow(
            NotificationDto::id,
            filter = { eq("recipient_user_id", userId) }
        ).map(NotificationRules::newestFirst)
    }

    suspend fun loadNotifications(userId: String): List<NotificationDto> {
        require(userId.isNotBlank()) { "No signed-in user was found." }
        return client.from("notifications").select {
            filter { eq("recipient_user_id", userId) }
        }.decodeList<NotificationDto>()
            .let(NotificationRules::newestFirst)
    }

    suspend fun markAsRead(notificationId: String, userId: String) {
        require(notificationId.isNotBlank() && userId.isNotBlank())
        client.from("notifications").update({
            set("read_at", Instant.now().toString())
        }) {
            filter {
                eq("id", notificationId)
                eq("recipient_user_id", userId)
            }
        }
    }

    suspend fun markAllAsRead(notificationIds: List<String>, userId: String) {
        require(userId.isNotBlank()) { "No signed-in user was found." }
        val ids = notificationIds.asSequence()
            .filter(String::isNotBlank)
            .distinct()
            .toList()
        if (ids.isEmpty()) return

        val readAt = Instant.now().toString()
        for (notificationId in ids) {
            client.from("notifications").update({
                set("read_at", readAt)
            }) {
                filter {
                    eq("id", notificationId)
                    eq("recipient_user_id", userId)
                }
            }
        }
    }
    /**
     * Clear this member's Team Chat notifications through the persisted
     * read cursor. The database scopes the update to the authenticated
     * recipient and the same organization.
     */
    suspend fun markTeamChatNotificationsReadThrough(
        organizationId: String,
        throughMessageId: String,
        userId: String
    ) {
        require(
            organizationId.isNotBlank() &&
                throughMessageId.isNotBlank() &&
                userId.isNotBlank()
        ) { "A signed-in user, organization, and read-cursor message are required." }

        client.postgrest.rpc(
            "mark_team_chat_notifications_read_through",
            buildJsonObject {
                put("p_organization_id", organizationId)
                put("p_through_message_id", throughMessageId)
            }
        )
    }

}
