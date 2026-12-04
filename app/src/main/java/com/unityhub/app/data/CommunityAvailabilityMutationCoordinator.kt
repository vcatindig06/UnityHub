package com.unityhub.app.data

internal data class AvailabilityBlockMutation(
    val organizationId: String,
    val userId: String,
    val blockId: String? = null,
    val title: String,
    val status: String,
    val startsAt: String,
    val endsAt: String,
    val allDay: Boolean,
    val timeZone: String,
    val visibility: String,
    val recurrenceRule: String? = null
)

internal data class AvailabilityExceptionMutation(
    val organizationId: String,
    val userId: String,
    val blockId: String,
    val exceptionDate: String,
    val exceptionType: String,
    val replacementStartsAt: String? = null,
    val replacementEndsAt: String? = null,
    val note: String = ""
)

internal interface CommunityAvailabilityMutationGateway {
    suspend fun createBlock(mutation: AvailabilityBlockMutation)
    suspend fun updateBlock(mutation: AvailabilityBlockMutation)
    suspend fun deleteBlock(organizationId: String, blockId: String, userId: String)
    suspend fun saveException(mutation: AvailabilityExceptionMutation)
}

/**
 * Keeps personal availability writes behind one testable boundary.
 * Server-side RLS remains authoritative; cache invalidation follows a confirmed write.
 */
internal class CommunityAvailabilityMutationCoordinator(
    private val gateway: CommunityAvailabilityMutationGateway,
    private val invalidateAvailability: (userId: String, organizationId: String) -> Unit
) {
    suspend fun createBlock(mutation: AvailabilityBlockMutation) {
        validateBlock(mutation)
        gateway.createBlock(mutation)
        invalidateAvailability(mutation.userId, mutation.organizationId)
    }

    suspend fun updateBlock(mutation: AvailabilityBlockMutation) {
        validateBlock(mutation)
        require(!mutation.blockId.isNullOrBlank()) { "Choose an availability block to update." }
        gateway.updateBlock(mutation)
        invalidateAvailability(mutation.userId, mutation.organizationId)
    }

    suspend fun deleteBlock(organizationId: String, blockId: String, userId: String) {
        require(organizationId.isNotBlank() && blockId.isNotBlank() && userId.isNotBlank()) {
            "Choose a valid availability block."
        }
        gateway.deleteBlock(organizationId, blockId, userId)
        invalidateAvailability(userId, organizationId)
    }

    suspend fun saveException(mutation: AvailabilityExceptionMutation) {
        require(
            mutation.organizationId.isNotBlank() && mutation.userId.isNotBlank() &&
                mutation.blockId.isNotBlank() && mutation.exceptionDate.isNotBlank()
        ) { "Choose a valid recurring availability block and date." }
        require(mutation.exceptionType in setOf("skip", "replace"))
        if (mutation.exceptionType == "replace") {
            require(
                mutation.replacementStartsAt != null && mutation.replacementEndsAt != null &&
                    CommunityCalendarRules.isValidInstantRange(
                        mutation.replacementStartsAt, mutation.replacementEndsAt
                    )
            ) { "Enter a valid replacement time range." }
        }
        gateway.saveException(mutation)
        invalidateAvailability(mutation.userId, mutation.organizationId)
    }

    private fun validateBlock(mutation: AvailabilityBlockMutation) {
        require(mutation.organizationId.isNotBlank() && mutation.userId.isNotBlank()) {
            "Choose a valid organization and member."
        }
        require(mutation.status in setOf("available", "busy", "unavailable", "tentative"))
        require(mutation.visibility in setOf("private", "leaders", "organization"))
        require(CommunityCalendarRules.isValidInstantRange(mutation.startsAt, mutation.endsAt)) {
            "Enter valid start and end times. The end must be after the start."
        }
        require(mutation.title.trim().length <= 120)
    }
}
