package com.unityhub.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.setValue

/**
 * Stable screen-state identities for the workspace shell.
 *
 * Screens are still composed on demand. SaveableStateHolder retains only
 * rememberSaveable-backed UI state (for example filters, text drafts and lazy
 * list positions) while a destination is not composed.
 */
internal object WorkspaceScreenStateRules {
    const val HOME = "home"
    const val SONGS = "songs"
    const val SERVICES = "services"
    const val COMMUNITY = "community"
    const val NOTIFICATIONS = "notifications"
    const val TEAM_MANAGEMENT = "team-management"
    const val PERSONAL_PROFILE = "personal-profile"
    const val MEMBER_PROFILE = "member-profile"
    const val TEAM_CHAT = "team-chat"
    const val SHARED_FILES = "shared-files"
    const val MY_CHURCH = "my-church"
    const val MY_AVAILABILITY = "my-availability"
    const val EVENTS = "events"
    const val SETTINGS = "settings"

    val destinations = listOf(
        HOME, SONGS, SERVICES, COMMUNITY, NOTIFICATIONS, TEAM_MANAGEMENT,
        PERSONAL_PROFILE, MEMBER_PROFILE, TEAM_CHAT, SHARED_FILES,
        MY_CHURCH, MY_AVAILABILITY, EVENTS, SETTINGS
    )

    fun scopeKey(userId: String, organizationId: String, role: String?): String =
        "workspace|$userId|$organizationId|${role.orEmpty()}"

    fun stateKey(scopeKey: String, destination: String): String =
        "$scopeKey::$destination"

    fun destination(
        selectedTab: Int,
        showSettings: Boolean,
        showNotifications: Boolean,
        showMemberProfile: Boolean,
        showPersonalProfile: Boolean,
        showTeamManagement: Boolean,
        showTeamChat: Boolean,
        showSharedFiles: Boolean,
        communityFeature: String?,
        showCommunityHub: Boolean
    ): String = when {
        showSettings -> SETTINGS
        showNotifications -> NOTIFICATIONS
        showMemberProfile -> MEMBER_PROFILE
        showPersonalProfile -> PERSONAL_PROFILE
        showTeamManagement -> TEAM_MANAGEMENT
        showTeamChat -> TEAM_CHAT
        showSharedFiles -> SHARED_FILES
        communityFeature == "church" -> MY_CHURCH
        communityFeature == "availability" -> MY_AVAILABILITY
        communityFeature == "events" -> EVENTS
        showCommunityHub -> COMMUNITY
        selectedTab == 1 -> SONGS
        selectedTab == 2 -> SERVICES
        selectedTab == 3 -> COMMUNITY
        else -> HOME
    }
}

/**
 * Remove every saveable destination belonging to an identity that is no longer
 * active. This prevents a role downgrade or account/workspace switch from
 * restoring controls and drafts from the previous access scope.
 */
internal fun removeWorkspaceScreenStatesForScope(
    stateHolder: SaveableStateHolder,
    scopeKey: String
) {
    WorkspaceScreenStateRules.destinations.forEach { destination ->
        stateHolder.removeState(WorkspaceScreenStateRules.stateKey(scopeKey, destination))
    }
}

/** Track the previous scope without saving it, so Activity recreation retains the holder. */
@Composable
internal fun ClearStaleWorkspaceScreenStateOnScopeChange(
    stateHolder: SaveableStateHolder,
    scopeKey: String
) {
    var previousScopeKey by remember { mutableStateOf(scopeKey) }
    LaunchedEffect(scopeKey, stateHolder) {
        if (previousScopeKey != scopeKey) {
            removeWorkspaceScreenStatesForScope(stateHolder, previousScopeKey)
            previousScopeKey = scopeKey
        }
    }
}

@Composable
internal fun WorkspaceScreenStateProvider(
    stateHolder: SaveableStateHolder,
    key: String,
    content: @Composable () -> Unit
) {
    stateHolder.SaveableStateProvider(key, content)
}
