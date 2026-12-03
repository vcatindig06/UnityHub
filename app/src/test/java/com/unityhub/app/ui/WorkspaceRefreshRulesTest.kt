package com.unityhub.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceRefreshRulesTest {
    @Test
    fun allowsRefreshWhenIdle() {
        assertTrue(WorkspaceRefreshRules.canStart(isRefreshing = false, isSaving = false))
    }

    @Test
    fun preventsDuplicateRefreshGestures() {
        assertFalse(WorkspaceRefreshRules.canStart(isRefreshing = true, isSaving = false))
    }

    @Test
    fun preventsRefreshWhileAWriteIsInProgress() {
        assertFalse(WorkspaceRefreshRules.canStart(isRefreshing = false, isSaving = true))
    }

    @Test
    fun preventsRefreshWhenRefreshingAndSaving() {
        assertFalse(WorkspaceRefreshRules.canStart(isRefreshing = true, isSaving = true))
    }
}
