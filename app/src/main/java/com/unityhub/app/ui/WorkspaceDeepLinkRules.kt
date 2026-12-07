package com.unityhub.app.ui

/** Destination selected for an incoming notification/deep-link request. */
internal enum class WorkspaceDeepLinkDestination {
    CHAT_MESSAGE,
    REHEARSAL,
    SERVICE_PLAN,
    CHURCH_EVENT,
    CHURCH_ANNOUNCEMENT,
    LEAVE_REQUEST,
    NOTIFICATIONS
}

internal data class WorkspaceDeepLinkTarget(
    val destination: WorkspaceDeepLinkDestination,
    val targetId: String? = null,
    val secondaryId: String? = null,
    val requestId: String? = null
)

/**
 * Resolves push targets in the same priority order used by the workspace.
 * Organization-bound Community targets are only opened inside their owning
 * organization. Invalid high-priority chat targets fall back to Notifications
 * rather than silently opening a different target from the same payload.
 */
internal object WorkspaceDeepLinkRules {
    fun resolve(
        currentOrganizationId: String,
        organizationId: String?,
        notificationId: String?,
        conversationId: String?,
        teamMessageId: String?,
        rehearsalId: String?,
        servicePlanId: String?,
        eventId: String?,
        announcementId: String?,
        leaveRequestId: String?
    ): WorkspaceDeepLinkTarget {
        if (!teamMessageId.isNullOrBlank()) {
            return if (organizationId == currentOrganizationId && !conversationId.isNullOrBlank()) {
                WorkspaceDeepLinkTarget(
                    destination = WorkspaceDeepLinkDestination.CHAT_MESSAGE,
                    targetId = conversationId,
                    secondaryId = teamMessageId
                )
            } else WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.NOTIFICATIONS)
        }
        if (!rehearsalId.isNullOrBlank()) {
            return WorkspaceDeepLinkTarget(
                WorkspaceDeepLinkDestination.REHEARSAL,
                targetId = rehearsalId,
                requestId = notificationId ?: rehearsalId
            )
        }
        if (!servicePlanId.isNullOrBlank()) {
            return WorkspaceDeepLinkTarget(
                WorkspaceDeepLinkDestination.SERVICE_PLAN,
                targetId = servicePlanId,
                requestId = notificationId ?: servicePlanId
            )
        }
        if (!eventId.isNullOrBlank()) {
            return if (organizationId == currentOrganizationId) {
                WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.CHURCH_EVENT, targetId = eventId)
            } else WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.NOTIFICATIONS)
        }
        if (!announcementId.isNullOrBlank()) {
            return if (organizationId == currentOrganizationId) {
                WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.CHURCH_ANNOUNCEMENT, targetId = announcementId)
            } else WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.NOTIFICATIONS)
        }
        if (!leaveRequestId.isNullOrBlank()) {
            return if (organizationId == currentOrganizationId) {
                WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.LEAVE_REQUEST, targetId = leaveRequestId)
            } else WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.NOTIFICATIONS)
        }
        return WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.NOTIFICATIONS)
    }
}
