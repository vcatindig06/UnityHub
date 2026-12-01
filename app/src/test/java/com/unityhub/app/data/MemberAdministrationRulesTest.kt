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
            listOf("worship_leader", "song_editor", "team_member", "viewer", "admin"),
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
        assertEquals("Worship Leader", TeamAccessRules.roleLabel("worship_leader"))
        assertEquals("Song Editor", TeamAccessRules.roleLabel("song_editor"))
        assertEquals("Guest", TeamAccessRules.roleLabel("viewer"))
        assertEquals("Guest", TeamAccessRules.roleLabel("guest"))
    }

    @Test
    fun joinRequestsCanOnlyAskForSongEditorTeamMemberOrGuest() {
        assertEquals(
            listOf("song_editor", "team_member", "viewer"),
            TeamAccessRules.joinRequestRoles
        )
        assertEquals("song_editor", TeamAccessRules.normalizeRequestedRole(" SONG_EDITOR "))
        assertEquals("viewer", TeamAccessRules.normalizeRequestedRole("viewer"))
        assertEquals("team_member", TeamAccessRules.normalizeRequestedRole("admin"))
        assertEquals("team_member", TeamAccessRules.normalizeRequestedRole("unknown"))
    }

    @Test
    fun signupRoleDescriptionsExplainTheFourCoreRoles() {
        assertTrue(TeamAccessRules.roleDescription("admin").contains("Full workspace access"))
        assertTrue(TeamAccessRules.roleDescription("song_editor").contains("songs"))
        assertTrue(TeamAccessRules.roleDescription("team_member").contains("rehearsals"))
        assertTrue(TeamAccessRules.roleDescription("viewer").contains("Read-only"))
    }

    @Test
    fun guestHasReadOnlyChatAndSharedFileAccess() {
        assertFalse(TeamAccessRules.canParticipateInChat("viewer"))
        assertFalse(TeamAccessRules.canManageSharedFiles("guest"))
        assertTrue(TeamAccessRules.canParticipateInChat("team_member"))
        assertTrue(TeamAccessRules.canParticipateInChat("song_editor"))
        assertTrue(TeamAccessRules.canManageSharedFiles("admin"))
        assertTrue(TeamAccessRules.canManageSharedFiles("worship_leader"))
    }

    @Test
    fun collaborativeRolesAreAllowedToSubmitAssignmentResponses() {
        listOf("admin", "worship_leader", "song_editor", "team_member").forEach { role ->
            assertTrue("Expected $role to participate", TeamAccessRules.canParticipate(role))
        }
        assertFalse(TeamAccessRules.canParticipate("viewer"))
        assertFalse(TeamAccessRules.canParticipate("guest"))
        assertFalse(TeamAccessRules.canParticipate(null))
        assertFalse(TeamAccessRules.canParticipate("unknown"))
    }

    @Test
    fun sharedFileManagementIsLimitedToAdminsOrTheUploader() {
        assertTrue(TeamAccessRules.canManageSharedFile("admin", "someone-else", "current-user"))
        assertTrue(TeamAccessRules.canManageSharedFile("team_member", "current-user", "current-user"))
        assertTrue(TeamAccessRules.canManageSharedFile("song_editor", "current-user", "current-user"))
        assertTrue(TeamAccessRules.canManageSharedFile("worship_leader", "current-user", "current-user"))

        assertFalse(TeamAccessRules.canManageSharedFile("team_member", "someone-else", "current-user"))
        assertFalse(TeamAccessRules.canManageSharedFile("song_editor", "", "current-user"))
        assertFalse(TeamAccessRules.canManageSharedFile("viewer", "current-user", "current-user"))
        assertFalse(TeamAccessRules.canManageSharedFile("guest", "current-user", "current-user"))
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
