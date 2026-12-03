package com.unityhub.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationRulesTest {
    private fun notification(readAt: String? = null) = NotificationDto(
        id = "notification-id",
        organizationId = "organization-id",
        recipientUserId = "user-id",
        notificationType = "assignment_created",
        title = "New service assignment",
        message = "You have been assigned as Electric Guitar.",
        servicePlanId = "service-id",
        assignmentId = "assignment-id",
        createdAt = "2026-11-04T04:00:00Z",
        readAt = readAt
    )

    @Test
    fun notificationsWithoutReadTimestampAreUnread() {
        assertTrue(NotificationRules.isUnread(notification()))
    }

    @Test
    fun notificationsWithReadTimestampAreNotUnread() {
        assertFalse(NotificationRules.isUnread(notification("2026-11-04T05:00:00Z")))
    }

    @Test
    fun unreadFilterIncludesOnlyNotificationsWithoutReadTimestamps() {
        val unread = notification()
        val read = notification("2026-11-04T05:00:00Z").copy(id = "read-notification")

        assertEquals(
            listOf(unread.id),
            NotificationRules.filterNotifications(listOf(unread, read), unreadOnly = true).map { it.id }
        )
    }

    @Test
    fun allFilterPreservesReadAndUnreadNotificationsInOriginalOrder() {
        val unread = notification()
        val read = notification("2026-11-04T05:00:00Z").copy(id = "read-notification")

        assertEquals(
            listOf(unread.id, read.id),
            NotificationRules.filterNotifications(listOf(unread, read), unreadOnly = false).map { it.id }
        )
    }

    @Test
    fun unreadCountCountsOnlyNotificationsWithoutReadTimestamps() {
        val unread = notification()
        val read = notification("2026-11-04T05:00:00Z").copy(id = "read-notification")

        assertEquals(1, NotificationRules.unreadCount(listOf(unread, read)))
        assertEquals(0, NotificationRules.unreadCount(listOf(read)))
    }

    @Test
    fun unreadConversationCountsAreScopedToOrganizationAndConversation() {
        val chatA = notification().copy(
            id = "chat-a",
            organizationId = "org-a",
            notificationType = "team_message",
            teamMessageId = "message-a",
            conversationId = "conversation-a"
        )
        val chatASecond = chatA.copy(id = "chat-a-2", teamMessageId = "message-a-2")
        val chatB = chatA.copy(
            id = "chat-b",
            organizationId = "org-a",
            conversationId = "conversation-b"
        )
        val otherOrganization = chatA.copy(
            id = "other-org",
            organizationId = "org-b",
            conversationId = "conversation-a"
        )
        val alreadyRead = chatA.copy(
            id = "read",
            readAt = "2026-11-04T05:00:00Z"
        )

        assertEquals(
            mapOf("conversation-a" to 2, "conversation-b" to 1),
            NotificationRules.unreadByConversation(
                listOf(chatA, chatASecond, chatB, otherOrganization, alreadyRead),
                "org-a"
            )
        )
    }

    @Test
    fun newestFirstOrdersNotificationsByCreatedTimestamp() {
        val older = notification().copy(id = "older")
        val newer = notification().copy(id = "newer", createdAt = "2026-11-05T04:00:00Z")

        assertEquals(
            listOf(newer.id, older.id),
            NotificationRules.newestFirst(listOf(older, newer)).map { it.id }
        )
    }

    @Test
    fun teamMessageNotificationsCanOpenTeamChat() {
        val chatNotification = notification().copy(
            notificationType = "team_message",
            teamMessageId = "team-message-id"
        )

        assertTrue(NotificationRules.hasTeamChatMessage(chatNotification))
        assertEquals("Team Chat message", NotificationRules.typeLabel(chatNotification.notificationType))
    }

    @Test
    fun teamMessageNotificationWithoutMessageReferenceCannotOpenChat() {
        val chatNotification = notification().copy(notificationType = "team_message")

        assertFalse(NotificationRules.hasTeamChatMessage(chatNotification))
    }

    @Test
    fun notificationsWithAServicePlanCanOpenThatService() {
        assertTrue(NotificationRules.hasServicePlan(notification()))
    }

    @Test
    fun notificationsWithoutAServicePlanCannotOpenAService() {
        assertFalse(NotificationRules.hasServicePlan(notification().copy(servicePlanId = null)))
    }

    @Test
    fun communityNotificationsExposeOnlyValidCommunityDestinations() {
        val announcement = notification().copy(
            notificationType = "church_announcement",
            announcementId = "announcement-id"
        )
        val leave = notification().copy(
            notificationType = "leave_request_decision",
            leaveRequestId = "leave-request-id"
        )

        assertTrue(NotificationRules.hasChurchAnnouncement(announcement))
        assertTrue(NotificationRules.hasLeaveRequest(leave))
        assertFalse(NotificationRules.hasChurchAnnouncement(announcement.copy(announcementId = null)))
        assertFalse(NotificationRules.hasLeaveRequest(leave.copy(leaveRequestId = null)))
    }

    @Test
    fun eachNotificationTypeHasAReadableLabel() {
        assertEquals("New assignment", NotificationRules.typeLabel("assignment_created"))
        assertEquals("Response reminder", NotificationRules.typeLabel("assignment_reminder"))
        assertEquals("Team response", NotificationRules.typeLabel("assignment_response"))
        assertEquals("Church announcement", NotificationRules.typeLabel("church_announcement"))
        assertEquals("Leave request review", NotificationRules.typeLabel("leave_request_submitted"))
        assertEquals("Leave request update", NotificationRules.typeLabel("leave_request_decision"))
        assertEquals("Leave request withdrawn", NotificationRules.typeLabel("leave_request_withdrawn"))
        assertEquals("Notification", NotificationRules.typeLabel("unknown"))
    }
}
