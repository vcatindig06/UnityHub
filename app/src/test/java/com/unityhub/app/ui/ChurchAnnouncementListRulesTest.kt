package com.unityhub.app.ui

import com.unityhub.app.data.ChurchAnnouncementDto
import org.junit.Assert.assertEquals
import org.junit.Test

class ChurchAnnouncementListRulesTest {
    private fun announcement(id: String, status: String) = ChurchAnnouncementDto(
        id = id,
        organizationId = "organization-1",
        title = id,
        body = "Announcement body",
        audience = "organization",
        status = status,
        isPinned = false,
        publishAt = null,
        expiresAt = null,
        attachmentPath = null,
        createdAt = "2026-12-08T00:00:00Z"
    )

    private val announcements = listOf(
        announcement("published-unread", "published"),
        announcement("published-read", "published"),
        announcement("draft", "draft"),
        announcement("archived", "archived")
    )

    @Test
    fun membersOnlyReceivePublishedAnnouncementsRegardlessOfRequestedStatusFilter() {
        val result = ChurchAnnouncementListRules.filter(
            announcements = announcements,
            canManage = false,
            publicationFilter = "all",
            readFilter = "all",
            readAnnouncementIds = setOf("published-read")
        )

        assertEquals(listOf("published-unread", "published-read"), result.map { it.id })
    }

    @Test
    fun leadersCanFilterDraftsAndArchivedAnnouncements() {
        val drafts = ChurchAnnouncementListRules.filter(
            announcements, true, "draft", "all", emptySet()
        )
        val archived = ChurchAnnouncementListRules.filter(
            announcements, true, "archived", "all", emptySet()
        )

        assertEquals(listOf("draft"), drafts.map { it.id })
        assertEquals(listOf("archived"), archived.map { it.id })
    }

    @Test
    fun unreadAndReadFiltersOnlyApplyToPublishedAnnouncements() {
        val unread = ChurchAnnouncementListRules.filter(
            announcements, true, "all", "unread", setOf("published-read")
        )
        val read = ChurchAnnouncementListRules.filter(
            announcements, true, "all", "read", setOf("published-read")
        )

        assertEquals(listOf("published-unread"), unread.map { it.id })
        assertEquals(listOf("published-read"), read.map { it.id })
    }

    @Test
    fun publicationAndReadFiltersAreCombinedWithoutChangingSourceOrder() {
        val result = ChurchAnnouncementListRules.filter(
            announcements, true, "published", "unread", setOf("published-read")
        )

        assertEquals(listOf("published-unread"), result.map { it.id })
    }
}
