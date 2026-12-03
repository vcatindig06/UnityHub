package com.unityhub.app.ui

import org.junit.Assert.assertEquals
import org.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceScreenStateRulesTest {
    @Test
    fun screenStateIsScopedToUserOrganizationAndRole() {
        val adminScope = WorkspaceScreenStateRules.scopeKey("user-a", "church-a", "admin")
        val sameScope = WorkspaceScreenStateRules.scopeKey("user-a", "church-a", "admin")

        assertEquals(adminScope, sameScope)
        assertNotEquals(adminScope, WorkspaceScreenStateRules.scopeKey("user-b", "church-a", "admin"))
        assertNotEquals(adminScope, WorkspaceScreenStateRules.scopeKey("user-a", "church-b", "admin"))
        assertNotEquals(adminScope, WorkspaceScreenStateRules.scopeKey("user-a", "church-a", "team_member"))
    }

    @Test
    fun differentDestinationsNeverShareSaveableState() {
        val scope = WorkspaceScreenStateRules.scopeKey("user-a", "church-a", "admin")

        assertNotEquals(
            WorkspaceScreenStateRules.stateKey(scope, WorkspaceScreenStateRules.HOME),
            WorkspaceScreenStateRules.stateKey(scope, WorkspaceScreenStateRules.SONGS)
        )
        assertNotEquals(
            WorkspaceScreenStateRules.stateKey(scope, WorkspaceScreenStateRules.MY_CHURCH),
            WorkspaceScreenStateRules.stateKey(scope, WorkspaceScreenStateRules.EVENTS)
        )
    }

    @Test
    fun destinationPriorityMatchesTheWorkspaceContentRouter() {
        val settings = destination(showSettings = true, showNotifications = true)
        val profile = destination(showMemberProfile = true, showTeamManagement = true)
        val chat = destination(showTeamChat = true, showSharedFiles = true)
        val church = destination(communityFeature = "church", showCommunityHub = true)
        val events = destination(communityFeature = "events", showCommunityHub = true)
        val songs = destination(selectedTab = 1)
        val services = destination(selectedTab = 2)

        assertEquals(WorkspaceScreenStateRules.SETTINGS, settings)
        assertEquals(WorkspaceScreenStateRules.MEMBER_PROFILE, profile)
        assertEquals(WorkspaceScreenStateRules.TEAM_CHAT, chat)
        assertEquals(WorkspaceScreenStateRules.MY_CHURCH, church)
        assertEquals(WorkspaceScreenStateRules.EVENTS, events)
        assertEquals(WorkspaceScreenStateRules.SONGS, songs)
        assertEquals(WorkspaceScreenStateRules.SERVICES, services)
    }

    @Test
    fun allWorkspaceRoutesHaveARegisteredCleanupKey() {
        assertTrue(WorkspaceScreenStateRules.destinations.contains(WorkspaceScreenStateRules.HOME))
        assertTrue(WorkspaceScreenStateRules.destinations.contains(WorkspaceScreenStateRules.MEMBER_PROFILE))
        assertTrue(WorkspaceScreenStateRules.destinations.contains(WorkspaceScreenStateRules.MY_AVAILABILITY))
        assertTrue(WorkspaceScreenStateRules.destinations.contains(WorkspaceScreenStateRules.SETTINGS))
        assertEquals(
            WorkspaceScreenStateRules.destinations.size,
            WorkspaceScreenStateRules.destinations.toSet().size
        )
    }

    private fun destination(
        selectedTab: Int = 0,
        showSettings: Boolean = false,
        showNotifications: Boolean = false,
        showMemberProfile: Boolean = false,
        showPersonalProfile: Boolean = false,
        showTeamManagement: Boolean = false,
        showTeamChat: Boolean = false,
        showSharedFiles: Boolean = false,
        communityFeature: String? = null,
        showCommunityHub: Boolean = false
    ): String = WorkspaceScreenStateRules.destination(
        selectedTab = selectedTab,
        showSettings = showSettings,
        showNotifications = showNotifications,
        showMemberProfile = showMemberProfile,
        showPersonalProfile = showPersonalProfile,
        showTeamManagement = showTeamManagement,
        showTeamChat = showTeamChat,
        showSharedFiles = showSharedFiles,
        communityFeature = communityFeature,
        showCommunityHub = showCommunityHub
    )
}
