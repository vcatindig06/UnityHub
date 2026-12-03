package com.unityhub.app.data

/**
 * Narrow write boundary for event status changes. The repository owns the Supabase
 * implementation; tests can provide a deterministic gateway without a live backend.
 */
internal fun interface CommunityEventStatusGateway {
    /** Returns the number of visible rows returned by the mutation's select modifier. */
    suspend fun updateStatus(organizationId: String, eventId: String, status: String): Int
}

/** Applies validation, affected-row acknowledgement, and cache consistency to event status writes. */
internal class CommunityEventMutationCoordinator(
    private val gateway: CommunityEventStatusGateway,
    private val cacheInvalidator: CommunityMutationCacheInvalidator
) {
    suspend fun updateStatus(organizationId: String, eventId: String, status: String) {
        require(status in setOf("draft", "published", "completed", "cancelled", "archived"))
        runMutationAndInvalidateIfAffected(
            operation = "update event status",
            mutation = { gateway.updateStatus(organizationId, eventId, status) },
            afterSuccess = { cacheInvalidator.eventsChanged(organizationId) }
        )
    }
}
