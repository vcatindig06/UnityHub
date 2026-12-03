package com.unityhub.app.data

/**
 * Coordinates persisted Community snapshots so account and workspace cleanup
 * cannot accidentally omit one of the local stores.
 */
class CommunitySnapshotCacheLifecycle(
    private val events: CommunityEventsCache,
    private val availability: CommunityAvailabilityCache,
    private val church: CommunityChurchCache
) {
    fun clearAll() {
        events.clearAll()
        availability.clearAll()
        church.clearAll()
    }

    /**
     * Clear persisted Community snapshots after a real account or organization
     * transition. First workspace resolution is intentionally retained so an
     * offline snapshot can be restored while the server workspace is resolving.
     */
    fun clearIfScopeChanged(
        previousUserId: String?,
        activeUserId: String,
        previousOrganizationId: String?,
        activeOrganizationId: String?
    ): Boolean {
        if (!CommunityCacheLifecycleRules.shouldClearForAccountOrWorkspaceChange(
                previousUserId = previousUserId,
                activeUserId = activeUserId,
                previousOrganizationId = previousOrganizationId,
                activeOrganizationId = activeOrganizationId
            )
        ) return false

        clearAll()
        return true
    }
}
