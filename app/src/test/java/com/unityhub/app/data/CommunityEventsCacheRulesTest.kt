package com.unityhub.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityEventsCacheRulesTest {
    private val now = 1_800_000_000_000L

    @Test
    fun acceptsSnapshotForSameUserAndOrganization() {
        assertTrue(CommunityEventsCacheRules.isUsable("user-a", "user-a", "org-a", "org-a", now - 60_000L, now))
    }

    @Test
    fun rejectsDifferentUserOrOrganization() {
        assertFalse(CommunityEventsCacheRules.isUsable("user-a", "user-b", "org-a", "org-a", now, now))
        assertFalse(CommunityEventsCacheRules.isUsable("user-a", "user-a", "org-a", "org-b", now, now))
    }

    @Test
    fun rejectsExpiredAndInvalidTimestamps() {
        assertFalse(CommunityEventsCacheRules.isUsable(
            "user-a", "user-a", "org-a", "org-a",
            now - CommunityEventsCacheRules.MAX_AGE_MILLIS - 1L, now
        ))
        assertFalse(CommunityEventsCacheRules.isUsable("user-a", "user-a", "org-a", "org-a", 0L, now))
        assertFalse(CommunityEventsCacheRules.isUsable("user-a", "user-a", "org-a", "org-a", now + 600_000L, now))
    }

    @Test
    fun rejectsBlankIdentity() {
        assertFalse(CommunityEventsCacheRules.isUsable("", "user-a", "org-a", "org-a", now, now))
    }

    @Test
    fun cacheIncludesOnlyPublishedOrganizationWideEvents() {
        val publicEvent = event("published", "organization")
        val draft = event("draft", "organization")
        val restricted = event("published", "leaders")
        val cancelled = event("cancelled", "organization")
        val otherOrganization = publicEvent.copy(id = "other-org", organizationId = "org-b")

        assertEquals(
            listOf(publicEvent),
            CommunityEventsCacheRules.cacheableEvents(listOf(publicEvent, draft, restricted, cancelled, otherOrganization), "org-a")
        )
    }

    private fun event(status: String, audience: String) = ChurchEventDto(
        id = "$status-$audience",
        organizationId = "org-a",
        title = "Event",
        summary = "",
        description = "",
        category = "Church",
        startsAt = "2026-12-10T09:00:00Z",
        endsAt = "2026-12-10T12:00:00Z",
        timeZone = "UTC",
        venue = "",
        address = "",
        meetingUrl = "",
        audience = audience,
        status = status,
        organizerId = "user-a"
    )
}
