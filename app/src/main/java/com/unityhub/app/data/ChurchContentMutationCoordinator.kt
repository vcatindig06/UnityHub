package com.unityhub.app.data

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

internal enum class ChurchContentCacheScope(val pageKeys: Set<String>) {
    PROFILE(setOf("home-church", "community-overview")),
    CONTACTS(setOf("home-church", "community-overview")),
    SCHEDULES(setOf("home-church", "home-services", "community-overview")),
    ANNOUNCEMENTS(setOf("home-church", "community-overview"))
}

internal data class ChurchProfileMutation(
    val organizationId: String,
    val userId: String,
    val exists: Boolean,
    val shortDescription: String,
    val bio: String,
    val vision: String,
    val mission: String,
    val address: String,
    val city: String,
    val region: String,
    val country: String,
    val phone: String,
    val email: String,
    val website: String,
    val facebook: String,
    val instagram: String,
    val youtube: String
)

internal data class ChurchContactMutation(
    val organizationId: String,
    val userId: String,
    val contactId: String?,
    val fullName: String,
    val roleLabel: String,
    val contactType: String,
    val contactValue: String,
    val visibility: String,
    val sortOrder: Int = 0
)

internal data class ChurchServiceScheduleMutation(
    val organizationId: String,
    val userId: String,
    val scheduleId: String?,
    val title: String,
    val serviceType: String,
    val dayOfWeek: Int,
    val startTime: String,
    val endTime: String?,
    val timeZone: String,
    val venue: String
)

internal data class ChurchAnnouncementMutation(
    val organizationId: String,
    val userId: String,
    val announcementId: String?,
    val title: String,
    val body: String,
    val audience: String,
    val status: String,
    val pinned: Boolean,
    val publishAt: String?,
    val expiresAt: String?,
    val attachmentPath: String?
)

/**
 * Repository-side gateway for My Church content writes. Each method returns the
 * number of rows acknowledged by PostgREST so a filtered zero-row mutation is
 * never treated as a successful edit.
 */
internal interface ChurchContentMutationGateway {
    suspend fun saveProfile(mutation: ChurchProfileMutation): Int
    suspend fun saveContact(mutation: ChurchContactMutation): Int
    suspend fun deleteContact(organizationId: String, contactId: String): Int
    suspend fun saveSchedule(mutation: ChurchServiceScheduleMutation): Int
    suspend fun deleteSchedule(organizationId: String, scheduleId: String): Int
    suspend fun saveAnnouncement(mutation: ChurchAnnouncementMutation): Int
}

/**
 * Validates My Church writes and invalidates the church snapshot and affected
 * workspace pages only after the backend acknowledges at least one row.
 * RLS and database policies remain the authorization boundary.
 */
internal class ChurchContentMutationCoordinator(
    private val gateway: ChurchContentMutationGateway,
    private val invalidateChurch: (organizationId: String, pageKeys: Set<String>) -> Unit
) {
    suspend fun saveProfile(mutation: ChurchProfileMutation) {
        requireIdentity(mutation.organizationId, mutation.userId)
        require(mutation.shortDescription.length <= 280 && mutation.bio.length <= 3_000)
        require(mutation.vision.length <= 3_000 && mutation.mission.length <= 3_000)
        require(mutation.address.length <= 240 && mutation.city.length <= 120)
        require(mutation.region.length <= 120 && mutation.country.length <= 120)
        require(mutation.phone.length <= 80 && mutation.email.length <= 254)
        require(mutation.website.length <= 500 && mutation.facebook.length <= 500)
        require(mutation.instagram.length <= 500 && mutation.youtube.length <= 500)
        val changed = gateway.saveProfile(mutation.copy(
            shortDescription = mutation.shortDescription.trim(),
            bio = mutation.bio.trim(),
            vision = mutation.vision.trim(),
            mission = mutation.mission.trim(),
            address = mutation.address.trim(),
            city = mutation.city.trim(),
            region = mutation.region.trim(),
            country = mutation.country.trim(),
            phone = mutation.phone.trim(),
            email = mutation.email.trim(),
            website = mutation.website.trim(),
            facebook = mutation.facebook.trim(),
            instagram = mutation.instagram.trim(),
            youtube = mutation.youtube.trim()
        ))
        requireAcknowledged(changed, "The church profile was not saved.")
        invalidateChurch(mutation.organizationId, ChurchContentCacheScope.PROFILE.pageKeys)
    }

    suspend fun saveContact(mutation: ChurchContactMutation) {
        requireIdentity(mutation.organizationId, mutation.userId)
        require(mutation.contactId.isNullOrBlank() || mutation.contactId.isNotBlank())
        require(mutation.fullName.trim().length in 2..120)
        require(mutation.roleLabel.length <= 100 && mutation.contactValue.trim().length in 1..320)
        require(mutation.contactType in setOf("email", "phone", "website"))
        require(mutation.visibility in setOf("members", "leaders"))
        val changed = gateway.saveContact(mutation.copy(
            fullName = mutation.fullName.trim(),
            roleLabel = mutation.roleLabel.trim(),
            contactValue = mutation.contactValue.trim()
        ))
        requireAcknowledged(changed, "The church contact was not saved.")
        invalidateChurch(mutation.organizationId, ChurchContentCacheScope.CONTACTS.pageKeys)
    }

    suspend fun deleteContact(organizationId: String, contactId: String) {
        requireIdentity(organizationId, contactId)
        val changed = gateway.deleteContact(organizationId, contactId)
        requireAcknowledged(changed, "This church contact no longer exists or cannot be removed.")
        invalidateChurch(organizationId, ChurchContentCacheScope.CONTACTS.pageKeys)
    }

    suspend fun saveSchedule(mutation: ChurchServiceScheduleMutation) {
        requireIdentity(mutation.organizationId, mutation.userId)
        require(mutation.title.trim().length in 2..120 && mutation.serviceType.length <= 60)
        require(mutation.dayOfWeek in 1..7 && mutation.venue.length <= 300)
        val start = LocalTime.parse(mutation.startTime)
        val finish = mutation.endTime?.takeIf(String::isNotBlank)?.let(LocalTime::parse)
        require(finish == null || finish.isAfter(start)) {
            "The service end time must be after its start."
        }
        ZoneId.of(mutation.timeZone)
        val changed = gateway.saveSchedule(mutation.copy(
            title = mutation.title.trim(),
            serviceType = mutation.serviceType.trim(),
            startTime = start.toString(),
            endTime = finish?.toString(),
            venue = mutation.venue.trim()
        ))
        requireAcknowledged(changed, "The church service schedule was not saved.")
        invalidateChurch(mutation.organizationId, ChurchContentCacheScope.SCHEDULES.pageKeys)
    }

    suspend fun deleteSchedule(organizationId: String, scheduleId: String) {
        requireIdentity(organizationId, scheduleId)
        val changed = gateway.deleteSchedule(organizationId, scheduleId)
        requireAcknowledged(changed, "This church service schedule no longer exists or cannot be removed.")
        invalidateChurch(organizationId, ChurchContentCacheScope.SCHEDULES.pageKeys)
    }

    suspend fun saveAnnouncement(mutation: ChurchAnnouncementMutation) {
        requireIdentity(mutation.organizationId, mutation.userId)
        require(mutation.title.trim().length in 2..180 && mutation.body.trim().isNotEmpty())
        require(mutation.body.length <= 8_000)
        require(mutation.audience in setOf("organization", "leaders"))
        require(mutation.status in setOf("draft", "published", "archived"))
        require(mutation.attachmentPath == null || mutation.attachmentPath.length <= 1_024)
        val publishAt = mutation.publishAt?.let { Instant.parse(it) }
        val expiresAt = mutation.expiresAt?.let { Instant.parse(it) }
        require(publishAt == null || expiresAt == null || expiresAt.isAfter(publishAt)) {
            "The announcement expiry must be after its publication time."
        }
        val changed = gateway.saveAnnouncement(mutation.copy(
            title = mutation.title.trim(),
            body = mutation.body.trim()
        ))
        requireAcknowledged(changed, "The church announcement was not saved.")
        invalidateChurch(mutation.organizationId, ChurchContentCacheScope.ANNOUNCEMENTS.pageKeys)
    }

    private fun requireIdentity(organizationId: String, ownerId: String) {
        require(organizationId.isNotBlank() && ownerId.isNotBlank()) {
            "Choose a valid church and account."
        }
    }

    private fun requireAcknowledged(affectedRows: Int, message: String) {
        check(affectedRows > 0) { message }
    }
}
