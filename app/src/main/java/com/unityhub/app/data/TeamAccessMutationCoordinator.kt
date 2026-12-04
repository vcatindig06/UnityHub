package com.unityhub.app.data

/**
 * Mutation boundary for Team Management operations that affect membership,
 * ownership, and member-to-ministry assignments. Authorization remains enforced
 * by the existing Supabase RPCs and RLS policies.
 */
internal interface TeamAccessMutationGateway {
    suspend fun changeMemberRole(memberId: String, newRole: String)
    suspend fun removeMember(memberId: String)
    suspend fun transferOwnership(organizationId: String, newOwnerUserId: String)
    suspend fun assignPosition(
        organizationId: String,
        memberId: String,
        positionId: String,
        assignedBy: String
    )
    suspend fun removePosition(organizationId: String, memberId: String, positionId: String)
}

internal class TeamAccessMutationCoordinator(
    private val gateway: TeamAccessMutationGateway,
    private val invalidateCommunity: (String) -> Unit,
    private val invalidateAccess: (String) -> Unit,
    private val invalidateOwnership: (String) -> Unit
) {
    suspend fun changeMemberRole(organizationId: String, memberId: String, newRole: String) {
        require(organizationId.isNotBlank()) { "Choose a valid organization." }
        require(memberId.isNotBlank()) { "A team member must be selected." }
        gateway.changeMemberRole(memberId, newRole)
        invalidateCommunity(organizationId)
        invalidateAccess(organizationId)
    }

    suspend fun removeMember(organizationId: String, memberId: String) {
        require(organizationId.isNotBlank()) { "Choose a valid organization." }
        require(memberId.isNotBlank()) { "A team member must be selected." }
        gateway.removeMember(memberId)
        invalidateCommunity(organizationId)
        invalidateAccess(organizationId)
    }

    suspend fun transferOwnership(organizationId: String, newOwnerUserId: String) {
        require(organizationId.isNotBlank() && newOwnerUserId.isNotBlank()) {
            "Choose a valid organization member."
        }
        gateway.transferOwnership(organizationId, newOwnerUserId)
        invalidateOwnership(organizationId)
        invalidateAccess(organizationId)
    }

    suspend fun assignPosition(
        organizationId: String,
        memberId: String,
        positionId: String,
        assignedBy: String
    ) {
        require(
            organizationId.isNotBlank() && memberId.isNotBlank() &&
                positionId.isNotBlank() && assignedBy.isNotBlank()
        ) { "Choose a valid member and ministry position." }
        gateway.assignPosition(organizationId, memberId, positionId, assignedBy)
        invalidateCommunity(organizationId)
    }

    suspend fun removePosition(organizationId: String, memberId: String, positionId: String) {
        require(
            organizationId.isNotBlank() && memberId.isNotBlank() && positionId.isNotBlank()
        ) { "Choose a valid member and ministry position." }
        gateway.removePosition(organizationId, memberId, positionId)
        invalidateCommunity(organizationId)
    }
}
