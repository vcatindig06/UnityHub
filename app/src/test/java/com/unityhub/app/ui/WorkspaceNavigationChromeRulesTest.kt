package com.unityhub.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceNavigationChromeRulesTest {
    private fun topActions(
        communityFeature: String? = null,
        notifications: Boolean = false,
        memberProfile: Boolean = false,
        team: Boolean = false,
        chat: Boolean = false,
        files: Boolean = false,
        communityHub: Boolean = false,
        profile: Boolean = false,
        settings: Boolean = false
    ) = WorkspaceNavigationChromeRules.showTopActions(
        communityFeature, notifications, memberProfile, team, chat, files,
        communityHub, profile, settings
    )

    private fun bottomNavigation(
        selectedTab: Int = 0,
        communityFeature: String? = null,
        notifications: Boolean = false,
        memberProfile: Boolean = false,
        team: Boolean = false,
        chat: Boolean = false,
        files: Boolean = false,
        communityHub: Boolean = false,
        profile: Boolean = false,
        settings: Boolean = false
    ) = WorkspaceNavigationChromeRules.showBottomNavigation(
        selectedTab, 3, communityFeature, notifications, memberProfile, team,
        chat, files, communityHub, profile, settings
    )

    @Test
    fun rootDestinationsShowTopActionsAndBottomNavigation() {
        assertTrue(topActions())
        assertTrue(bottomNavigation())
        assertTrue(bottomNavigation(selectedTab = 3, communityHub = true))
    }

    @Test
    fun everyNestedDestinationHidesRootTopActionsAndBottomNavigation() {
        assertFalse(topActions(memberProfile = true))
        assertFalse(bottomNavigation(memberProfile = true))
        assertFalse(topActions(communityFeature = "church"))
        assertFalse(bottomNavigation(communityFeature = "church"))
        assertFalse(topActions(notifications = true))
        assertFalse(bottomNavigation(notifications = true))
        assertFalse(topActions(team = true))
        assertFalse(bottomNavigation(team = true))
        assertFalse(topActions(chat = true))
        assertFalse(bottomNavigation(chat = true))
        assertFalse(topActions(files = true))
        assertFalse(bottomNavigation(files = true))
        assertFalse(topActions(profile = true))
        assertFalse(bottomNavigation(profile = true))
        assertFalse(topActions(settings = true))
        assertFalse(bottomNavigation(settings = true))
    }

    @Test
    fun communityHubRetainsBottomNavigationOnlyOnCommunityTab() {
        assertFalse(topActions(communityHub = true))
        assertTrue(bottomNavigation(selectedTab = 3, communityHub = true))
        assertFalse(bottomNavigation(selectedTab = 0, communityHub = true))
    }
}
