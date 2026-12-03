package com.unityhub.app.ui

/** Shared gate for gesture refreshes; callers also enforce screen-specific loading rules. */
internal object WorkspaceRefreshRules {
    fun canStart(isRefreshing: Boolean, isSaving: Boolean): Boolean =
        !isRefreshing && !isSaving
}
