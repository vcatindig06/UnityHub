package com.unityhub.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityChurchCacheRulesTest {
    private val now = 1_800_000_000_000L

    @Test
    fun acceptsSnapshotForSameUserAndOrganization() {
        assertTrue(
            CommunityChurchCacheRules.isUsable(
                "user-a", "user-a", "org-a", "org-a", now - 60_000L, now
            )
        )
    }

    @Test
    fun rejectsSnapshotFromAnotherAccount() {
        assertFalse(
            CommunityChurchCacheRules.isUsable(
                "user-a", "user-b", "org-a", "org-a", now - 60_000L, now
            )
        )
    }

    @Test
    fun rejectsSnapshotFromAnotherOrganization() {
        assertFalse(
            CommunityChurchCacheRules.isUsable(
                "user-a", "user-a", "org-a", "org-b", now - 60_000L, now
            )
        )
    }

    @Test
    fun rejectsExpiredSnapshot() {
        assertFalse(
            CommunityChurchCacheRules.isUsable(
                "user-a", "user-a", "org-a", "org-a",
                now - CommunityChurchCacheRules.MAX_AGE_MILLIS - 1L, now
            )
        )
    }

    @Test
    fun rejectsInvalidAndImplausibleFutureTimestamps() {
        assertFalse(
            CommunityChurchCacheRules.isUsable("user-a", "user-a", "org-a", "org-a", 0L, now)
        )
        assertFalse(
            CommunityChurchCacheRules.isUsable(
                "user-a", "user-a", "org-a", "org-a", now + 10 * 60_000L, now
            )
        )
    }

    @Test
    fun rejectsBlankIdentity() {
        assertFalse(
            CommunityChurchCacheRules.isUsable("", "user-a", "org-a", "org-a", now, now)
        )
    }
}
