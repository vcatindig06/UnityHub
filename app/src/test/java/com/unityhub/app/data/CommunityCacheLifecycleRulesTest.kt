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

    @Test
    fun keepsSnapshotsDuringFirstAccountAndWorkspaceResolution() {
        assertFalse(
            CommunityCacheLifecycleRules.shouldClearForAccountOrWorkspaceChange(
                previousUserId = null,
                activeUserId = "user-a",
                previousOrganizationId = null,
                activeOrganizationId = "org-a"
            )
        )
    }

    @Test
    fun clearsSnapshotsWhenAccountChangesEvenIfOrganizationIsTheSame() {
        assertTrue(
            CommunityCacheLifecycleRules.shouldClearForAccountOrWorkspaceChange(
                previousUserId = "user-a",
                activeUserId = "user-b",
                previousOrganizationId = "org-a",
                activeOrganizationId = "org-a"
            )
        )
    }

    @Test
    fun clearsSnapshotsWhenOrganizationChangesForTheSameAccount() {
        assertTrue(
            CommunityCacheLifecycleRules.shouldClearForAccountOrWorkspaceChange(
                previousUserId = "user-a",
                activeUserId = "user-a",
                previousOrganizationId = "org-a",
                activeOrganizationId = "org-b"
            )
        )
    }

    @Test
    fun clearsSnapshotsWhenLeavingAnOrganizationForTheSameAccount() {
        assertTrue(
            CommunityCacheLifecycleRules.shouldClearForAccountOrWorkspaceChange(
                previousUserId = "user-a",
                activeUserId = "user-a",
                previousOrganizationId = "org-a",
                activeOrganizationId = null
            )
        )
    }

    @Test
    fun keepsSnapshotsWhenBothAccountAndOrganizationAreUnchanged() {
        assertFalse(
            CommunityCacheLifecycleRules.shouldClearForAccountOrWorkspaceChange(
                previousUserId = "user-a",
                activeUserId = "user-a",
                previousOrganizationId = "org-a",
                activeOrganizationId = "org-a"
            )
        )
    }
}
