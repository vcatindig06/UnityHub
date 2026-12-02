package com.unityhub.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityAvailabilityCacheRulesTest {
    private val now = 1_800_000_000_000L

    @Test
    fun acceptsMatchingAccountOrganizationAndMonth() {
        assertTrue(CommunityAvailabilityCacheRules.isUsable(
            "user-a", "user-a", "org-a", "org-a", "2026-12", "2026-12", now - 1_000L, now
        ))
    }

    @Test
    fun rejectsMismatchedAccountOrganizationOrMonth() {
        assertFalse(CommunityAvailabilityCacheRules.isUsable(
            "user-a", "user-b", "org-a", "org-a", "2026-12", "2026-12", now, now
        ))
        assertFalse(CommunityAvailabilityCacheRules.isUsable(
            "user-a", "user-a", "org-a", "org-b", "2026-12", "2026-12", now, now
        ))
        assertFalse(CommunityAvailabilityCacheRules.isUsable(
            "user-a", "user-a", "org-a", "org-a", "2026-12", "2026-11", now, now
        ))
    }

    @Test
    fun rejectsExpiredOrInvalidTimestamp() {
        assertFalse(CommunityAvailabilityCacheRules.isUsable(
            "user-a", "user-a", "org-a", "org-a", "2026-12", "2026-12",
            now - CommunityAvailabilityCacheRules.MAX_AGE_MILLIS - 1L, now
        ))
        assertFalse(CommunityAvailabilityCacheRules.isUsable(
            "user-a", "user-a", "org-a", "org-a", "2026-12", "2026-12", 0L, now
        ))
        assertFalse(CommunityAvailabilityCacheRules.isUsable(
            "user-a", "user-a", "org-a", "org-a", "2026-12", "2026-12", now + 600_000L, now
        ))
    }

    @Test
    fun cacheIncludesOnlySignedInUsersOwnBlocks() {
        val mine = block("user-a")
        val anotherMember = block("user-b")
        val otherOrganization = block("user-a").copy(id = "foreign-org", organizationId = "org-b")
        assertEquals(listOf(mine), CommunityAvailabilityCacheRules.personalBlocks(listOf(mine, anotherMember, otherOrganization), "user-a", "org-a"))
    }

    private fun block(userId: String) = MemberAvailabilityBlockDto(
        id = userId,
        organizationId = "org-a",
        userId = userId,
        title = "Busy",
        status = "busy",
        startsAt = "2026-12-01T09:00:00Z",
        endsAt = "2026-12-01T17:00:00Z",
        isAllDay = false,
        timeZone = "UTC",
        visibility = "private"
    )
}
