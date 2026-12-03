package com.unityhub.app.data

/**
 * Keeps cache storage details out of repositories while allowing a successful
 * remote mutation to invalidate exactly the snapshots it makes stale.
 */
class CommunityMutationCacheInvalidator(
    private val invalidateChurchSnapshots: (organizationId: String) -> Unit = {},
    private val invalidateEventSnapshots: (organizationId: String) -> Unit = {},
    private val invalidateAvailabilitySnapshots: (userId: String, organizationId: String) -> Unit = { _, _ -> }
) {
    fun churchChanged(organizationId: String) {
        if (organizationId.isNotBlank()) invalidateChurchSnapshots(organizationId)
    }

    fun eventsChanged(organizationId: String) {
        if (organizationId.isNotBlank()) invalidateEventSnapshots(organizationId)
    }

    fun availabilityChanged(userId: String, organizationId: String) {
        if (userId.isNotBlank() && organizationId.isNotBlank()) {
            invalidateAvailabilitySnapshots(userId, organizationId)
        }
    }
}

/** Run the remote operation first; cache invalidation is invoked only on success. */
internal suspend fun <T> runMutationAndInvalidate(
    mutation: suspend () -> T,
    afterSuccess: () -> Unit
): T {
    val result = mutation()
    afterSuccess()
    return result
}

/** SharedPreferences keys are stored as userId:organizationId_suffix. */
internal object CommunitySnapshotCacheKeyRules {
    fun belongsToOrganization(preferenceKey: String, organizationId: String): Boolean {
        if (organizationId.isBlank()) return false
        return preferenceKey.substringAfter(':', "").startsWith("${organizationId}_")
    }

    fun belongsToUserOrganization(
        preferenceKey: String,
        userId: String,
        organizationId: String
    ): Boolean {
        if (userId.isBlank() || organizationId.isBlank()) return false
        return preferenceKey.startsWith("$userId:$organizationId:")
    }
}

/**
 * A filtered Supabase mutation can complete without changing a row when RLS hides
 * the target or the record has already been removed. Treat that as a failed
 * mutation so callers do not report success or invalidate a still-valid cache.
 */
internal class CommunityMutationNotAppliedException(operation: String) : IllegalStateException(
    "The $operation was not applied because no matching authorized record was changed."
)

/** Invalidates only after PostgREST confirms that at least one row was changed. */
internal suspend fun runMutationAndInvalidateIfAffected(
    operation: String,
    mutation: suspend () -> Int,
    afterSuccess: () -> Unit
): Int {
    val affectedRows = mutation()
    if (affectedRows < 1) throw CommunityMutationNotAppliedException(operation)
    afterSuccess()
    return affectedRows
}

