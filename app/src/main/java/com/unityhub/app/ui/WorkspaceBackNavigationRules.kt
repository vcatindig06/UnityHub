package com.unityhub.app.ui

/** A single source of truth for toolbar and Android system Back behavior. */
internal enum class WorkspaceBackAction {
    COMMUNITY_FEATURE,
    MEMBER_PROFILE,
    TEAM_CHAT,
    SHARED_FILES,
    COMMUNITY_HUB,
    SETTINGS,
    PERSONAL_PROFILE,
    TEAM_MANAGEMENT,
    NOTIFICATIONS,
    PREVIOUS_TAB,
    NONE
}

internal object WorkspaceBackNavigationRules {
    fun resolve(
        hasCommunityFeature: Boolean,
        showMemberProfile: Boolean,
        showTeamChat: Boolean,
        showSharedFiles: Boolean,
        showCommunityHub: Boolean,
        showSettings: Boolean,
        showPersonalProfile: Boolean,
        showTeamManagement: Boolean,
        showNotifications: Boolean,
        hasTabHistory: Boolean,
        selectedTab: Int,
        homeTab: Int
    ): WorkspaceBackAction = when {
        hasCommunityFeature -> WorkspaceBackAction.COMMUNITY_FEATURE
        showMemberProfile -> WorkspaceBackAction.MEMBER_PROFILE
        showTeamChat -> WorkspaceBackAction.TEAM_CHAT
        showSharedFiles -> WorkspaceBackAction.SHARED_FILES
        showCommunityHub -> WorkspaceBackAction.COMMUNITY_HUB
        showSettings -> WorkspaceBackAction.SETTINGS
        showPersonalProfile -> WorkspaceBackAction.PERSONAL_PROFILE
        showTeamManagement -> WorkspaceBackAction.TEAM_MANAGEMENT
        showNotifications -> WorkspaceBackAction.NOTIFICATIONS
        hasTabHistory || selectedTab != homeTab -> WorkspaceBackAction.PREVIOUS_TAB
        else -> WorkspaceBackAction.NONE
    }
}
