package com.unityhub.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityCacheLifecycleRulesTest {
    @Test
    fun keepsSnapshotsWhenWorkspaceIsFirstResolved() {
        assertFalse(CommunityCacheLifecycleRules.shouldClearForWorkspaceChange(null, "org-a"))
    }

    @Test
    fun clearsSnapshotsWhenSwitchingOrganizations() {
        assertTrue(CommunityCacheLifecycleRules.shouldClearForWorkspaceChange("org-a", "org-b"))
    }

    @Test
    fun clearsSnapshotsWhenLeavingAnOrganization() {
        assertTrue(CommunityCacheLifecycleRules.shouldClearForWorkspaceChange("org-a", null))
    }

    @Test
    fun keepsSnapshotsWhenOrganizationDoesNotChange() {
        assertFalse(CommunityCacheLifecycleRules.shouldClearForWorkspaceChange("org-a", "org-a"))
    }
}
