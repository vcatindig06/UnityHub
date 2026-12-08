package com.unityhub.app.ui

import com.unityhub.app.data.ChurchAnnouncementDto

/**
 * Applies the audience-safe publication and personal read-state filters.
 *
 * Members are always restricted to published posts by this client-side
 * projection as a usability guard; the same visibility boundary is enforced
 * independently by Supabase RLS.
 */
internal object ChurchAnnouncementListRules {
    fun filter(
        announcements: List<ChurchAnnouncementDto>,
        canManage: Boolean,
        publicationFilter: String,
        readFilter: String,
        readAnnouncementIds: Set<String>
    ): List<ChurchAnnouncementDto> = announcements.filter { announcement ->
        val status = announcement.status.trim().lowercase()
        val publicationMatches = if (!canManage) {
            status == "published"
        } else {
            when (publicationFilter) {
                "published" -> status == "published"
                "draft" -> status == "draft"
                "archived" -> status == "archived"
                else -> true
            }
        }
        val readMatches = when (readFilter) {
            "unread" -> status == "published" && announcement.id !in readAnnouncementIds
            "read" -> status == "published" && announcement.id in readAnnouncementIds
            else -> true
        }
        publicationMatches && readMatches
    }
}
