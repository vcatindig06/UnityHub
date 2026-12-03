package com.unityhub.app.data

/**
 * Narrow write boundary for event status changes. The repository owns the Supabase
 * implementation; tests can provide a deterministic gateway without a live backend.
 */
internal fun interface CommunityEventStatusGateway {
    suspend fun updateStatus(organizationId: String, eventId: String, status: String)
}

/** Applies the same validation and cache consistency contract for every event status write. */
internal class CommunityEventMutationCoordinator(
    private val gateway: CommunityEventStatusGateway,
    private val cacheInvalidator: CommunityMutationCacheInvalidator
) {
    suspend fun updateStatus(organizationId: String, eventId: String, status: String) {
        require(status in setOf("draft", "published", "completed", "cancelled", "archived"))
        gateway.updateStatus(organizationId, eventId, status)
        cacheInvalidator.eventsChanged(organizationId)
    }
}
