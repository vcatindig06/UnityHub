package com.unityhub.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class WorkspaceDeepLinkRulesTest {
    private fun resolve(
        organizationId: String? = "org-1",
        conversationId: String? = null,
        teamMessageId: String? = null,
        rehearsalId: String? = null,
        servicePlanId: String? = null,
        eventId: String? = null,
        announcementId: String? = null,
        leaveRequestId: String? = null,
        notificationId: String? = "notification-1"
    ) = WorkspaceDeepLinkRules.resolve(
        currentOrganizationId = "org-1",
        organizationId = organizationId,
        notificationId = notificationId,
        conversationId = conversationId,
        teamMessageId = teamMessageId,
        rehearsalId = rehearsalId,
        servicePlanId = servicePlanId,
        eventId = eventId,
        announcementId = announcementId,
        leaveRequestId = leaveRequestId
    )

    @Test
    fun resolvesEverySupportedTarget() {
        assertEquals(WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.CHAT_MESSAGE, "chat-1", "message-1"),
            resolve(conversationId = "chat-1", teamMessageId = "message-1"))
        assertEquals(WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.REHEARSAL, "rehearsal-1", requestId = "notification-1"),
            resolve(rehearsalId = "rehearsal-1"))
        assertEquals(WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.SERVICE_PLAN, "service-1", requestId = "notification-1"),
            resolve(servicePlanId = "service-1"))
        assertEquals(WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.CHURCH_EVENT, "event-1"),
            resolve(eventId = "event-1"))
        assertEquals(WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.CHURCH_ANNOUNCEMENT, "announcement-1"),
            resolve(announcementId = "announcement-1"))
        assertEquals(WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.LEAVE_REQUEST, "leave-1"),
            resolve(leaveRequestId = "leave-1"))
    }

    @Test
    fun preservesPriorityWhenPayloadContainsMultipleTargets() {
        assertEquals(WorkspaceDeepLinkDestination.CHAT_MESSAGE,
            resolve(conversationId = "chat-1", teamMessageId = "message-1", eventId = "event-1").destination)
        assertEquals(WorkspaceDeepLinkDestination.REHEARSAL,
            resolve(rehearsalId = "rehearsal-1", servicePlanId = "service-1").destination)
    }

    @Test
    fun rejectsCrossOrganizationTargetsAndMalformedChatTargets() {
        assertEquals(WorkspaceDeepLinkDestination.NOTIFICATIONS,
            resolve(organizationId = "org-2", eventId = "event-1").destination)
        assertEquals(WorkspaceDeepLinkDestination.NOTIFICATIONS,
            resolve(organizationId = "org-2", announcementId = "announcement-1").destination)
        assertEquals(WorkspaceDeepLinkDestination.NOTIFICATIONS,
            resolve(organizationId = "org-2", leaveRequestId = "leave-1").destination)
        assertEquals(WorkspaceDeepLinkDestination.NOTIFICATIONS,
            resolve(organizationId = "org-2", conversationId = "chat-1", teamMessageId = "message-1").destination)
        assertEquals(WorkspaceDeepLinkDestination.NOTIFICATIONS,
            resolve(conversationId = null, teamMessageId = "message-1", eventId = "event-1").destination)
    }

    @Test
    fun rejectsCrossOrganizationServiceAndRehearsalTargets() {
        assertEquals(
            WorkspaceDeepLinkDestination.NOTIFICATIONS,
            resolve(organizationId = "org-2", rehearsalId = "rehearsal-1").destination
        )
        assertEquals(
            WorkspaceDeepLinkDestination.NOTIFICATIONS,
            resolve(organizationId = "org-2", servicePlanId = "service-1").destination
        )
        assertEquals(
            WorkspaceDeepLinkDestination.NOTIFICATIONS,
            resolve(organizationId = null, rehearsalId = "rehearsal-1").destination
        )
        assertEquals(
            WorkspaceDeepLinkDestination.NOTIFICATIONS,
            resolve(organizationId = null, servicePlanId = "service-1").destination
        )
    }

    @Test
    fun missingOrBlankTargetsFallBackToNotifications() {
        assertEquals(WorkspaceDeepLinkDestination.NOTIFICATIONS, resolve().destination)
        assertEquals(WorkspaceDeepLinkDestination.NOTIFICATIONS,
            resolve(eventId = "  ", announcementId = "").destination)
    }

    @Test
    fun requestIdsFallBackWhenNotificationIdIsMissingOrBlank() {
        assertEquals("rehearsal-1", resolve(rehearsalId = "rehearsal-1", notificationId = null).requestId)
        assertEquals("service-1", resolve(servicePlanId = "service-1", notificationId = "").requestId)
        assertEquals("rehearsal-1", resolve(rehearsalId = "rehearsal-1", notificationId = "   ").requestId)
    }

    @Test
    fun trimsIncomingIdsAndOrganizationIdentifiers() {
        assertEquals(
            WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.CHAT_MESSAGE, "chat-1", "message-1"),
            resolve(
                organizationId = " org-1 ",
                conversationId = " chat-1 ",
                teamMessageId = " message-1 "
            )
        )
        assertEquals(
            WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.CHURCH_EVENT, "event-1"),
            resolve(organizationId = " org-1 ", eventId = " event-1 ")
        )
    }
}
