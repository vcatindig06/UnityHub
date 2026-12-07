package com.unityhub.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class WorkspaceBackNavigationRulesTest {
    private fun resolve(
        communityFeature: Boolean = false,
        memberProfile: Boolean = false,
        teamChat: Boolean = false,
        sharedFiles: Boolean = false,
        communityHub: Boolean = false,
        settings: Boolean = false,
        personalProfile: Boolean = false,
        teamManagement: Boolean = false,
        notifications: Boolean = false,
        tabHistory: Boolean = false,
        selectedTab: Int = 0
    ) = WorkspaceBackNavigationRules.resolve(
        communityFeature, memberProfile, teamChat, sharedFiles, communityHub,
        settings, personalProfile, teamManagement, notifications, tabHistory,
        selectedTab, 0
    )

    @Test
    fun nestedDestinationsResolveInExpectedTopmostOrder() {
        assertEquals(WorkspaceBackAction.COMMUNITY_FEATURE, resolve(communityFeature = true, communityHub = true))
        assertEquals(WorkspaceBackAction.MEMBER_PROFILE, resolve(memberProfile = true, teamChat = true))
        assertEquals(WorkspaceBackAction.TEAM_CHAT, resolve(teamChat = true, notifications = true))
        assertEquals(WorkspaceBackAction.SHARED_FILES, resolve(sharedFiles = true, communityHub = true))
        assertEquals(WorkspaceBackAction.COMMUNITY_HUB, resolve(communityHub = true, settings = true))
        assertEquals(WorkspaceBackAction.SETTINGS, resolve(settings = true, personalProfile = true))
        assertEquals(WorkspaceBackAction.PERSONAL_PROFILE, resolve(personalProfile = true, teamManagement = true))
        assertEquals(WorkspaceBackAction.TEAM_MANAGEMENT, resolve(teamManagement = true, notifications = true))
        assertEquals(WorkspaceBackAction.NOTIFICATIONS, resolve(notifications = true))
    }

    @Test
    fun rootBackUsesTabHistoryOrHomeFallback() {
        assertEquals(WorkspaceBackAction.PREVIOUS_TAB, resolve(tabHistory = true))
        assertEquals(WorkspaceBackAction.PREVIOUS_TAB, resolve(selectedTab = 2))
        assertEquals(WorkspaceBackAction.NONE, resolve())
    }
}
