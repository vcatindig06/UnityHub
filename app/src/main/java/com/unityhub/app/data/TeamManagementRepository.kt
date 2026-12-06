package com.unityhub.app.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MemberMinistryPositionDto(
    @SerialName("organization_id") val organizationId: String,
    @SerialName("member_id") val memberId: String,
    @SerialName("position_id") val positionId: String,
    @SerialName("assigned_by") val assignedBy: String? = null
)

@Serializable
private data class NewMinistryPosition(
    @SerialName("organization_id") val organizationId: String,
    val name: String
)

@Serializable
private data class NewMemberMinistryPosition(
    @SerialName("organization_id") val organizationId: String,
    @SerialName("member_id") val memberId: String,
    @SerialName("position_id") val positionId: String,
    @SerialName("assigned_by") val assignedBy: String
)

@Serializable
private data class ChangeMemberRoleParams(
    @SerialName("p_member_id") val memberId: String,
    @SerialName("p_new_role") val newRole: String
)

@Serializable
private data class RemoveMemberParams(
    @SerialName("p_member_id") val memberId: String
)

@Serializable
private data class TransferOrganizationOwnershipParams(
    @SerialName("p_organization_id") val organizationId: String,
    @SerialName("p_new_owner_user_id") val newOwnerUserId: String
)

internal object TeamAccessRules {
    // Keep the legacy worship_leader and viewer database values so existing
    // organizations continue to work while the user-facing role is called Guest.
    val availableRoles = listOf("worship_leader", "song_editor", "team_member", "viewer", "admin")
    val joinRequestRoles = listOf("song_editor", "team_member", "viewer")

    fun normalizeRole(value: String): String {
        val normalized = value.trim().lowercase()
        require(normalized in availableRoles) { "Choose a valid team access role." }
        return normalized
    }

    /**
     * A signup preference may request a non-administrator role only. The
     * organization administrator makes the final assignment after review.
     */
    fun normalizeRequestedRole(value: String): String =
        value.trim().lowercase().takeIf { it in joinRequestRoles } ?: "team_member"

    fun roleLabel(role: String): String = when (role) {
        "admin" -> "Administrator"
        "worship_leader" -> "Worship Leader"
        "song_editor" -> "Song Editor"
        "viewer", "guest" -> "Guest"
        else -> "Team Member"
    }

    fun roleDescription(role: String): String = when (role) {
        "admin" -> "Full workspace access, including team and permission management."
        "song_editor" -> "Create and update songs, lyrics, chords and setlists."
        "viewer", "guest" -> "Read-only access to shared songs, setlists and team information."
        "worship_leader" -> "Existing leadership access retained for established teams."
        else -> "Participate in team chat, services, rehearsals and assignments."
    }

    private val collaborativeRoles = setOf(
        "admin", "worship_leader", "song_editor", "team_member"
    )

    fun canParticipate(role: String?): Boolean =
        role?.trim()?.lowercase()?.let { it in collaborativeRoles } == true

    fun isReadOnlyGuest(role: String?): Boolean =
        role?.trim()?.lowercase() == "viewer" || role?.trim()?.lowercase() == "guest"

    fun canManageSharedFile(
        role: String?,
        uploaderUserId: String,
        currentUserId: String
    ): Boolean =
        role?.trim()?.lowercase() == "admin" ||
            (canParticipate(role) && uploaderUserId.isNotBlank() &&
                uploaderUserId == currentUserId)

    fun canParticipateInChat(role: String?): Boolean = canParticipate(role)

    fun canManageSharedFiles(role: String?): Boolean = canParticipate(role)

    fun canManageMember(
        isAdmin: Boolean,
        currentUserId: String,
        organizationOwnerId: String,
        targetUserId: String
    ): Boolean = isAdmin && targetUserId.isNotBlank() &&
        targetUserId != currentUserId && targetUserId != organizationOwnerId

    fun canTransferOwnership(
        currentUserId: String,
        organizationOwnerId: String,
        targetUserId: String
    ): Boolean = currentUserId.isNotBlank() &&
        currentUserId == organizationOwnerId &&
        targetUserId.isNotBlank() && targetUserId != currentUserId
}

internal object TeamManagementRules {
    fun normalizePositionName(value: String): String {
        val normalized = value.trim()
        require(normalized.length in 2..60) {
            "A ministry position name must contain 2–60 characters."
        }
        return normalized
    }

    fun nameAlreadyExists(candidate: String, existingNames: Collection<String>): Boolean =
        existingNames.any { it.trim().equals(candidate.trim(), ignoreCase = true) }

    fun positionsToAdd(current: Set<String>, selected: Set<String>): Set<String> =
        selected - current

    fun positionsToRemove(current: Set<String>, selected: Set<String>): Set<String> =
        current - selected
}

internal object TeamDirectoryRules {
    fun filterMembers(
        members: List<ServiceMemberOption>,
        assignedPositionsByMember: Map<String, List<String>>,
        searchQuery: String,
        selectedPosition: String,
        selectedRole: String = ""
    ): List<ServiceMemberOption> {
        val query = searchQuery.trim()

        return members.filter { member ->
            val assignedPositions = assignedPositionsByMember[member.memberId].orEmpty()
            val searchableRoles = listOf(
                member.teamRole.replace('_', ' '),
                TeamAccessRules.roleLabel(member.teamRole)
            )

            val matchesSearch = query.isBlank() ||
                member.displayName.contains(query, ignoreCase = true) ||
                searchableRoles.any { it.contains(query, ignoreCase = true) } ||
                assignedPositions.any { it.contains(query, ignoreCase = true) }

            val matchesPosition = selectedPosition.isBlank() ||
                assignedPositions.any { it.equals(selectedPosition, ignoreCase = true) }
            val matchesRole = selectedRole.isBlank() ||
                member.teamRole.equals(selectedRole, ignoreCase = true)

            matchesSearch && matchesPosition && matchesRole
        }.sortedWith(
            compareBy<ServiceMemberOption> { it.displayName.lowercase() }
                .thenBy { it.memberId }
        )
    }

    /**
     * My Church uses a compact leadership/member group instead of the exact
     * access-role filter shown in Team Management. Keep its grouping semantics
     * while sharing the same searchable name, role, and ministry-position fields.
     */
    fun filterChurchMembers(
        members: List<ServiceMemberOption>,
        assignedPositionsByMember: Map<String, List<String>>,
        searchQuery: String,
        selectedGroup: String,
        selectedPosition: String
    ): List<ServiceMemberOption> =
        filterMembers(
            members = members,
            assignedPositionsByMember = assignedPositionsByMember,
            searchQuery = searchQuery,
            selectedPosition = selectedPosition
        ).filter { member ->
            when (selectedGroup) {
                "leaders" -> member.teamRole in setOf("admin", "worship_leader")
                "members" -> member.teamRole !in setOf("admin", "worship_leader")
                else -> true
            }
        }

    /** Stable two-character fallback for directory avatars without a saved photo. */
    fun memberInitials(displayName: String): String {
        val parts = displayName.trim().split(Regex("\\s+")).filter(String::isNotBlank)
        return when {
            parts.isEmpty() -> ""
            parts.size == 1 -> parts.first().take(2).uppercase()
            else -> parts.take(2).mapNotNull { it.firstOrNull()?.toString() }
                .joinToString("").uppercase()
        }
    }
}

class TeamManagementRepository(private val client: SupabaseClient) {
    private val accessMutations = TeamAccessMutationCoordinator(
        gateway = object : TeamAccessMutationGateway {
            override suspend fun changeMemberRole(memberId: String, newRole: String) {
                client.postgrest.rpc(
                    "change_member_role",
                    ChangeMemberRoleParams(memberId, newRole)
                )
            }

            override suspend fun removeMember(memberId: String) {
                client.postgrest.rpc("remove_member", RemoveMemberParams(memberId))
            }

            override suspend fun transferOwnership(organizationId: String, newOwnerUserId: String) {
                client.postgrest.rpc(
                    "transfer_organization_ownership",
                    TransferOrganizationOwnershipParams(organizationId, newOwnerUserId)
                )
            }

            override suspend fun assignPosition(
                organizationId: String,
                memberId: String,
                positionId: String,
                assignedBy: String
            ) {
                client.from("member_positions").insert(
                    NewMemberMinistryPosition(organizationId, memberId, positionId, assignedBy)
                )
            }

            override suspend fun removePosition(
                organizationId: String,
                memberId: String,
                positionId: String
            ) {
                val deleted = client.from("member_positions").delete {
                    select()
                    filter {
                        eq("organization_id", organizationId)
                        eq("member_id", memberId)
                        eq("position_id", positionId)
                    }
                }.decodeList<MemberMinistryPositionDto>()
                require(deleted.isNotEmpty()) {
                    "That ministry assignment no longer exists or you do not have permission to remove it."
                }
            }
        },
        invalidateCommunity = { organizationId ->
            WorkspacePageMemoryCache.invalidateOrganizationPages(organizationId, "community-overview")
        },
        invalidateAccess = { organizationId ->
            SharedFilesPageCacheInvalidator.organizationAccessChanged(organizationId)
        },
        invalidateOwnership = { organizationId ->
            WorkspacePageMemoryCache.invalidateOrganizationPages(
                organizationId, "community-overview", "home-church"
            )
        }
    )
    private val ministryPositionMutations = TeamMinistryPositionMutationCoordinator(
        gateway = object : TeamMinistryPositionMutationGateway {
            override suspend fun create(organizationId: String, name: String) {
                client.from("ministry_positions").insert(
                    NewMinistryPosition(organizationId = organizationId, name = name)
                )
            }

            override suspend fun update(organizationId: String, positionId: String, name: String) {
                val updated = client.from("ministry_positions").update({
                    set("name", name)
                }) {
                    select()
                    filter {
                        eq("id", positionId)
                        eq("organization_id", organizationId)
                    }
                }.decodeList<MinistryPositionDto>()
                require(updated.isNotEmpty()) {
                    "That ministry position no longer exists. Refresh the Team screen and try again."
                }
            }

            override suspend fun delete(organizationId: String, positionId: String) {
                val deleted = client.from("ministry_positions").delete {
                    select()
                    filter {
                        eq("id", positionId)
                        eq("organization_id", organizationId)
                    }
                }.decodeList<MinistryPositionDto>()
                require(deleted.isNotEmpty()) {
                    "That ministry position no longer exists. Refresh the Team screen and try again."
                }
            }
        },
        invalidateCommunity = { organizationId ->
            WorkspacePageMemoryCache.invalidateOrganizationPages(organizationId, "community-overview")
        }
    )

    suspend fun changeMemberRole(organizationId: String, memberId: String, newRole: String) =
        accessMutations.changeMemberRole(
            organizationId, memberId, TeamAccessRules.normalizeRole(newRole)
        )

    suspend fun removeMember(organizationId: String, memberId: String) =
        accessMutations.removeMember(organizationId, memberId)

    suspend fun transferOrganizationOwnership(organizationId: String, newOwnerUserId: String) =
        accessMutations.transferOwnership(organizationId, newOwnerUserId)

    suspend fun loadMinistryPositions(organizationId: String): List<MinistryPositionDto> =
        client.from("ministry_positions").select {
            filter { eq("organization_id", organizationId) }
        }.decodeList<MinistryPositionDto>()
            .sortedBy { it.name.lowercase() }

    suspend fun loadMemberPositions(organizationId: String): List<MemberMinistryPositionDto> =
        client.from("member_positions").select {
            filter { eq("organization_id", organizationId) }
        }.decodeList<MemberMinistryPositionDto>()

    suspend fun createMinistryPosition(organizationId: String, name: String) {
        require(organizationId.isNotBlank()) { "Choose a valid organization." }
        val normalizedName = TeamManagementRules.normalizePositionName(name)
        val existingNames = loadMinistryPositions(organizationId).map { it.name }
        require(!TeamManagementRules.nameAlreadyExists(normalizedName, existingNames)) {
            "That ministry position already exists."
        }

        ministryPositionMutations.create(organizationId, normalizedName)
    }

    suspend fun updateMinistryPosition(
        organizationId: String,
        positionId: String,
        name: String
    ) {
        require(organizationId.isNotBlank() && positionId.isNotBlank()) {
            "Choose a valid ministry position."
        }
        val normalizedName = TeamManagementRules.normalizePositionName(name)
        val existingNames = loadMinistryPositions(organizationId)
            .filterNot { it.id == positionId }
            .map { it.name }
        require(!TeamManagementRules.nameAlreadyExists(normalizedName, existingNames)) {
            "That ministry position already exists."
        }

        ministryPositionMutations.update(organizationId, positionId, normalizedName)
    }

    suspend fun deleteMinistryPosition(organizationId: String, positionId: String) {
        require(organizationId.isNotBlank() && positionId.isNotBlank()) {
            "Choose a valid ministry position."
        }
        ministryPositionMutations.delete(organizationId, positionId)
    }

    suspend fun assignPosition(
        organizationId: String,
        memberId: String,
        positionId: String,
        assignedBy: String
    ) {
        accessMutations.assignPosition(organizationId, memberId, positionId, assignedBy)
    }

    suspend fun removePosition(
        organizationId: String,
        memberId: String,
        positionId: String
    ) {
        accessMutations.removePosition(organizationId, memberId, positionId)
    }
}
