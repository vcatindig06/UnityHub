package com.unityhub.app.ui

/**
 * Central visibility rules for workspace-level navigation chrome.
 *
 * Nested destinations must not expose tab navigation or root actions that
 * could accidentally replace the current task. The Community hub is the one
 * root overlay that intentionally retains bottom navigation when Community
 * is the selected destination.
 */
internal object WorkspaceNavigationChromeRules {
    fun showTopActions(
        communityFeature: String?,
        showNotifications: Boolean,
        showMemberProfile: Boolean,
        showTeamManagement: Boolean,
        showTeamChat: Boolean,
        showSharedFiles: Boolean,
        showCommunityHub: Boolean,
        showPersonalProfile: Boolean,
        showSettings: Boolean
    ): Boolean = communityFeature == null &&
        !showNotifications &&
        !showMemberProfile &&
        !showTeamManagement &&
        !showTeamChat &&
        !showSharedFiles &&
        !showCommunityHub &&
        !showPersonalProfile &&
        !showSettings

    fun showBottomNavigation(
        selectedTab: Int,
        communityTab: Int,
        communityFeature: String?,
        showNotifications: Boolean,
        showMemberProfile: Boolean,
        showTeamManagement: Boolean,
        showTeamChat: Boolean,
        showSharedFiles: Boolean,
        showCommunityHub: Boolean,
        showPersonalProfile: Boolean,
        showSettings: Boolean
    ): Boolean = communityFeature == null &&
        !showNotifications &&
        !showMemberProfile &&
        !showTeamManagement &&
        !showTeamChat &&
        !showSharedFiles &&
        (!showCommunityHub || selectedTab == communityTab) &&
        !showPersonalProfile &&
        !showSettings
}
