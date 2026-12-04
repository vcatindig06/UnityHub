package com.unityhub.app.data

/**
 * Validates leave-request transitions and invalidates only the request owner's
 * Community snapshot after the backend confirms an affected row.
 */
internal data class LeaveRequestDraftMutation(
    val organizationId: String,
    val userId: String,
    val requestId: String? = null,
    val leaveType: String,
    val startsAt: String,
    val endsAt: String,
    val allDay: Boolean,
    val timeZone: String,
    val reason: String,
    val notes: String,
    val handoffNotes: String,
    val partialStartTime: String? = null,
    val partialEndTime: String? = null,
    val affectedCommitmentIds: List<String> = emptyList(),
    val status: String = "draft"
)

internal interface LeaveRequestMutationGateway {
    suspend fun createDraft(mutation: LeaveRequestDraftMutation)
    suspend fun updateDraft(mutation: LeaveRequestDraftMutation)
    suspend fun submit(organizationId: String, requestId: String, userId: String)
    suspend fun deleteDraft(organizationId: String, requestId: String, userId: String)
    suspend fun withdraw(organizationId: String, requestId: String, userId: String)
    suspend fun review(
        organizationId: String,
        requestId: String,
        reviewerId: String,
        status: String,
        reviewerNote: String
    ): String
}

internal class LeaveRequestMutationCoordinator(
    private val gateway: LeaveRequestMutationGateway,
    private val invalidateOwnerSnapshot: (userId: String, organizationId: String) -> Unit
) {
    suspend fun createDraft(mutation: LeaveRequestDraftMutation) {
        validateDraft(mutation, allowEmptyReason = true)
        require(mutation.requestId.isNullOrBlank())
        require(mutation.status == "draft" || mutation.status == "pending")
        if (mutation.status == "pending") require(mutation.reason.isNotBlank())
        gateway.createDraft(mutation)
        invalidateOwnerSnapshot(mutation.userId, mutation.organizationId)
    }

    suspend fun updateDraft(mutation: LeaveRequestDraftMutation) {
        validateDraft(mutation, allowEmptyReason = true)
        require(!mutation.requestId.isNullOrBlank())
        gateway.updateDraft(mutation)
        invalidateOwnerSnapshot(mutation.userId, mutation.organizationId)
    }

    suspend fun submit(organizationId: String, requestId: String, userId: String) {
        validateIdentity(organizationId, requestId, userId)
        gateway.submit(organizationId, requestId, userId)
        invalidateOwnerSnapshot(userId, organizationId)
    }

    suspend fun deleteDraft(organizationId: String, requestId: String, userId: String) {
        validateIdentity(organizationId, requestId, userId)
        gateway.deleteDraft(organizationId, requestId, userId)
        invalidateOwnerSnapshot(userId, organizationId)
    }

    suspend fun withdraw(organizationId: String, requestId: String, userId: String) {
        validateIdentity(organizationId, requestId, userId)
        gateway.withdraw(organizationId, requestId, userId)
        invalidateOwnerSnapshot(userId, organizationId)
    }

    suspend fun review(
        organizationId: String,
        requestId: String,
        reviewerId: String,
        status: String,
        reviewerNote: String
    ) {
        validateIdentity(organizationId, requestId, reviewerId)
        require(status in setOf("approved", "declined", "cancelled"))
        require(reviewerNote.length <= 1_000)
        val ownerId = gateway.review(organizationId, requestId, reviewerId, status, reviewerNote.trim())
        require(ownerId.isNotBlank()) { "The reviewed leave request did not return its owner." }
        invalidateOwnerSnapshot(ownerId, organizationId)
    }

    private fun validateDraft(mutation: LeaveRequestDraftMutation, allowEmptyReason: Boolean) {
        require(mutation.organizationId.isNotBlank() && mutation.userId.isNotBlank())
        require(mutation.leaveType in setOf("personal", "sick", "family", "travel", "emergency", "other"))
        require(CommunityCalendarRules.isValidInstantRange(mutation.startsAt, mutation.endsAt))
        require((mutation.partialStartTime == null) == (mutation.partialEndTime == null))
        if (mutation.partialStartTime != null && mutation.partialEndTime != null) {
            require(java.time.LocalTime.parse(mutation.partialEndTime)
                .isAfter(java.time.LocalTime.parse(mutation.partialStartTime)))
        }
        require(mutation.reason.length <= 1_000 && mutation.notes.length <= 2_000)
        require(mutation.handoffNotes.length <= 1_000)
        if (!allowEmptyReason) require(mutation.reason.isNotBlank())
    }

    private fun validateIdentity(organizationId: String, requestId: String, userId: String) {
        require(organizationId.isNotBlank() && requestId.isNotBlank() && userId.isNotBlank()) {
            "Choose a valid leave request."
        }
    }
}
