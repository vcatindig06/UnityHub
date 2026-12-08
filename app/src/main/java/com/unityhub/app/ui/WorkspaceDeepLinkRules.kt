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
 * IDs are trimmed and blank values are treated as absent. Organization-bound
 * Community targets are only opened inside their owning organization.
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
        val currentOrg = currentOrganizationId.trim()
        val targetOrg = organizationId.normalizedDeepLinkId()
        val notification = notificationId.normalizedDeepLinkId()
        val conversation = conversationId.normalizedDeepLinkId()
        val message = teamMessageId.normalizedDeepLinkId()
        val rehearsal = rehearsalId.normalizedDeepLinkId()
        val service = servicePlanId.normalizedDeepLinkId()
        val event = eventId.normalizedDeepLinkId()
        val announcement = announcementId.normalizedDeepLinkId()
        val leaveRequest = leaveRequestId.normalizedDeepLinkId()

        if (message != null) {
            return if (targetOrg == currentOrg && conversation != null) {
                WorkspaceDeepLinkTarget(
                    destination = WorkspaceDeepLinkDestination.CHAT_MESSAGE,
                    targetId = conversation,
                    secondaryId = message
                )
            } else WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.NOTIFICATIONS)
        }
        if (rehearsal != null) {
            return if (targetOrg == currentOrg) {
                WorkspaceDeepLinkTarget(
                    WorkspaceDeepLinkDestination.REHEARSAL,
                    targetId = rehearsal,
                    requestId = notification ?: rehearsal
                )
            } else WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.NOTIFICATIONS)
        }
        if (service != null) {
            return if (targetOrg == currentOrg) {
                WorkspaceDeepLinkTarget(
                    WorkspaceDeepLinkDestination.SERVICE_PLAN,
                    targetId = service,
                    requestId = notification ?: service
                )
            } else WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.NOTIFICATIONS)
        }
        if (event != null) {
            return if (targetOrg == currentOrg) {
                WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.CHURCH_EVENT, targetId = event)
            } else WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.NOTIFICATIONS)
        }
        if (announcement != null) {
            return if (targetOrg == currentOrg) {
                WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.CHURCH_ANNOUNCEMENT, targetId = announcement)
            } else WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.NOTIFICATIONS)
        }
        if (leaveRequest != null) {
            return if (targetOrg == currentOrg) {
                WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.LEAVE_REQUEST, targetId = leaveRequest)
            } else WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.NOTIFICATIONS)
        }
        return WorkspaceDeepLinkTarget(WorkspaceDeepLinkDestination.NOTIFICATIONS)
    }
}

private fun String?.normalizedDeepLinkId(): String? =
    this?.trim()?.takeIf { it.isNotEmpty() }
