package com.unityhub.app.data

/**
 * Injectable boundary for ministry-position writes. Supabase remains the production
 * gateway; tests exercise commit ordering and cache invalidation without a backend.
 */
internal interface TeamMinistryPositionMutationGateway {
    suspend fun create(organizationId: String, name: String)
    suspend fun update(organizationId: String, positionId: String, name: String)
    suspend fun delete(organizationId: String, positionId: String)
}

internal class TeamMinistryPositionMutationCoordinator(
    private val gateway: TeamMinistryPositionMutationGateway,
    private val invalidateCommunity: (String) -> Unit
) {
    suspend fun create(organizationId: String, name: String) {
        require(organizationId.isNotBlank())
        gateway.create(organizationId, name)
        invalidateCommunity(organizationId)
    }

    suspend fun update(organizationId: String, positionId: String, name: String) {
        require(organizationId.isNotBlank() && positionId.isNotBlank())
        gateway.update(organizationId, positionId, name)
        invalidateCommunity(organizationId)
    }

    suspend fun delete(organizationId: String, positionId: String) {
        require(organizationId.isNotBlank() && positionId.isNotBlank())
        gateway.delete(organizationId, positionId)
        invalidateCommunity(organizationId)
    }
}
