package com.unityhub.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class MemberAdministrationRulesTest {

    @Test
    fun allDatabaseSupportedAccessRolesAreAvailable() {
        assertEquals(
            listOf("admin", "song_editor", "team_member", "viewer", "worship_leader"),
            TeamAccessRules.availableRoles
        )
    }

    @Test
    fun roleNormalizationTrimsAndLowercases() {
        assertEquals("worship_leader", TeamAccessRules.normalizeRole("  WORSHIP_LEADER "))
    }

    @Test
    fun unsupportedRoleIsRejectedBeforeRpcCall() {
        assertThrows(IllegalArgumentException::class.java) {
            TeamAccessRules.normalizeRole("super_admin")
        }
    }

    @Test
    fun roleLabelsAreReadable() {
        assertEquals("Administrator", TeamAccessRules.roleLabel("admin"))
        assertEquals("Song Leader", TeamAccessRules.roleLabel("worship_leader"))
        assertEquals("Song Editor", TeamAccessRules.roleLabel("song_editor"))
        assertEquals("Guest", TeamAccessRules.roleLabel("viewer"))
    }

    @Test
    fun onlyTheFourWritableRolesCanParticipateInTeamConversationsAndFiles() {
        assertTrue(TeamAccessRules.canParticipate("admin"))
        assertTrue(TeamAccessRules.canParticipate("song_editor"))
        assertTrue(TeamAccessRules.canParticipate("team_member"))
        assertTrue(TeamAccessRules.canParticipate("worship_leader"))
        assertTrue(TeamAccessRules.canParticipate(" ADMIN "))
        assertTrue(TeamAccessRules.canParticipate("Song_Editor"))
        assertFalse(TeamAccessRules.canParticipate("viewer"))
        assertFalse(TeamAccessRules.canParticipate(null))
        assertFalse(TeamAccessRules.canParticipate("unknown"))
    }

    @Test
    fun guestIsExplicitlyReadOnly() {
        assertTrue(TeamAccessRules.isReadOnlyGuest("viewer"))
        assertFalse(TeamAccessRules.isReadOnlyGuest("team_member"))
        assertFalse(TeamAccessRules.isReadOnlyGuest("admin"))
    }

    @Test
    fun administratorsCanManageSharedFilesAndMembersCanManageOnlyTheirOwn() {
        assertTrue(TeamAccessRules.canManageSharedFile("admin", "uploader-1", "admin-1"))
        assertTrue(TeamAccessRules.canManageSharedFile("team_member", "member-1", "member-1"))
        assertTrue(TeamAccessRules.canManageSharedFile("song_editor", "editor-1", "editor-1"))
        assertFalse(TeamAccessRules.canManageSharedFile("team_member", "other-1", "member-1"))
        assertFalse(TeamAccessRules.canManageSharedFile("viewer", "guest-1", "guest-1"))
        assertFalse(TeamAccessRules.canManageSharedFile(null, "member-1", "member-1"))
    }

    @Test
    fun onlyAdminsCanManageOtherMembersWhoAreNotTheOwner() {
        assertTrue(
            TeamAccessRules.canManageMember(
                isAdmin = true,
                currentUserId = "admin-1",
                organizationOwnerId = "owner-1",
                targetUserId = "member-1"
            )
        )
        assertFalse(
            TeamAccessRules.canManageMember(
                isAdmin = false,
                currentUserId = "leader-1",
                organizationOwnerId = "owner-1",
                targetUserId = "member-1"
            )
        )
        assertFalse(
            TeamAccessRules.canManageMember(
                isAdmin = true,
                currentUserId = "admin-1",
                organizationOwnerId = "owner-1",
                targetUserId = "owner-1"
            )
        )
        assertFalse(
            TeamAccessRules.canManageMember(
                isAdmin = true,
                currentUserId = "admin-1",
                organizationOwnerId = "owner-1",
                targetUserId = "admin-1"
            )
        )
    }

    @Test
    fun onlyCurrentOwnerCanTransferToAnotherExistingUser() {
        assertTrue(
            TeamAccessRules.canTransferOwnership(
                currentUserId = "owner-1",
                organizationOwnerId = "owner-1",
                targetUserId = "member-1"
            )
        )
        assertFalse(
            TeamAccessRules.canTransferOwnership(
                currentUserId = "admin-1",
                organizationOwnerId = "owner-1",
                targetUserId = "member-1"
            )
        )
        assertFalse(
            TeamAccessRules.canTransferOwnership(
                currentUserId = "owner-1",
                organizationOwnerId = "owner-1",
                targetUserId = "owner-1"
            )
        )
    }
}
