package com.unityhub.app.data

/**
 * Narrow write boundary for event status changes. The repository owns the Supabase
 * implementation; tests can provide a deterministic gateway without a live backend.
 */
internal fun interface CommunityEventStatusGateway {
    /** Returns the number of rows actually changed by the scoped update. */
    suspend fun updateStatus(organizationId: String, eventId: String, status: String): Int
}

/** Reject a successful HTTP response that changed no authorized row. */
internal fun requireCommunityMutationApplied(affectedRows: Int, failureMessage: String) {
    check(affectedRows > 0) { failureMessage }
}

/** Applies the same validation and cache consistency contract for every event status write. */
internal class CommunityEventMutationCoordinator(
    private val gateway: CommunityEventStatusGateway,
    private val cacheInvalidator: CommunityMutationCacheInvalidator
) {
    suspend fun updateStatus(organizationId: String, eventId: String, status: String) {
        require(status in setOf("draft", "published", "completed", "cancelled", "archived"))
        val affectedRows = gateway.updateStatus(organizationId, eventId, status)
        requireCommunityMutationApplied(
            affectedRows,
            "This event could not be updated. It may no longer exist or you may not have permission."
        )
        cacheInvalidator.eventsChanged(organizationId)
    }
}
