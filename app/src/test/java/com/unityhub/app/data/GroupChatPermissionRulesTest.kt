package com.unityhub.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GroupChatPermissionRulesTest {

    @Test
    fun onlyOwnersAndModeratorsCanAddGroupMembers() {
        assertTrue(GroupChatPermissionRules.canManageMembers("owner"))
        assertTrue(GroupChatPermissionRules.canManageMembers("moderator"))
        assertFalse(GroupChatPermissionRules.canManageMembers("member"))
        assertFalse(GroupChatPermissionRules.canManageMembers("guest"))
    }

    @Test
    fun moderatorsCanRemoveOnlyRegularMembers() {
        assertTrue(GroupChatPermissionRules.canRemoveMember("moderator", "member"))
        assertFalse(GroupChatPermissionRules.canRemoveMember("moderator", "moderator"))
        assertFalse(GroupChatPermissionRules.canRemoveMember("moderator", "owner"))
    }

    @Test
    fun ownersCanRemoveMembersAndModeratorsButNeverAnotherOwner() {
        assertTrue(GroupChatPermissionRules.canRemoveMember("owner", "member"))
        assertTrue(GroupChatPermissionRules.canRemoveMember("owner", "moderator"))
        assertFalse(GroupChatPermissionRules.canRemoveMember("owner", "owner"))
    }

    @Test
    fun onlyOwnersCanPromoteOrDemoteNonOwners() {
        assertTrue(GroupChatPermissionRules.canChangeMemberRole("owner", "member"))
        assertTrue(GroupChatPermissionRules.canChangeMemberRole("owner", "moderator"))
        assertFalse(GroupChatPermissionRules.canChangeMemberRole("owner", "owner"))
        assertFalse(GroupChatPermissionRules.canChangeMemberRole("moderator", "member"))
        assertFalse(GroupChatPermissionRules.canChangeMemberRole("member", "member"))
    }
}
