package com.unityhub.app.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChurchContentMutationCoordinatorTest {
    @Test
    fun allMyChurchWritesInvalidateOnlyAfterTheGatewayAcknowledgesRows() = runBlocking {
        val gateway = FakeChurchContentGateway()
        val invalidations = mutableListOf<Pair<String, Set<String>>>()
        val coordinator = coordinator(gateway, invalidations)

        coordinator.saveProfile(profileMutation())
        coordinator.saveContact(contactMutation())
        coordinator.deleteContact("org-1", "contact-1")
        coordinator.saveSchedule(scheduleMutation())
        coordinator.deleteSchedule("org-1", "schedule-1")
        coordinator.saveAnnouncement(announcementMutation())

        assertEquals(
            listOf("profile", "save-contact", "delete-contact", "save-schedule",
                "delete-schedule", "announcement"),
            gateway.calls
        )
        assertEquals(6, invalidations.size)
        assertTrue(invalidations.all { it.first == "org-1" })
        assertEquals(
            ChurchContentCacheScope.PROFILE.pageKeys,
            invalidations[0].second
        )
        assertEquals(
            ChurchContentCacheScope.CONTACTS.pageKeys,
            invalidations[1].second
        )
        assertEquals(
            ChurchContentCacheScope.CONTACTS.pageKeys,
            invalidations[2].second
        )
        assertEquals(
            ChurchContentCacheScope.SCHEDULES.pageKeys,
            invalidations[3].second
        )
        assertEquals(
            ChurchContentCacheScope.SCHEDULES.pageKeys,
            invalidations[4].second
        )
        assertEquals(
            ChurchContentCacheScope.ANNOUNCEMENTS.pageKeys,
            invalidations[5].second
        )
    }

    @Test
    fun zeroAffectedRowsAreFailuresAndDoNotInvalidateSnapshots() = runBlocking {
        val gateway = FakeChurchContentGateway(affectedRows = 0)
        val invalidations = mutableListOf<Pair<String, Set<String>>>()
        val coordinator = coordinator(gateway, invalidations)

        val failure = runCatching {
            coordinator.saveContact(contactMutation(contactId = "contact-stale"))
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertTrue(failure?.message?.contains("not saved") == true)
        assertEquals(listOf("save-contact"), gateway.calls)
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun backendFailurePropagatesWithoutInvalidatingChurchCaches() = runBlocking {
        val gateway = FakeChurchContentGateway(
            failure = IllegalStateException("RLS rejected the write")
        )
        val invalidations = mutableListOf<Pair<String, Set<String>>>()
        val coordinator = coordinator(gateway, invalidations)

        val failure = runCatching {
            coordinator.deleteSchedule("org-1", "schedule-1")
        }.exceptionOrNull()

        assertEquals("RLS rejected the write", failure?.message)
        assertEquals(listOf("delete-schedule"), gateway.calls)
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun invalidScheduleAndAnnouncementRangesAreRejectedBeforeGatewayWrites() = runBlocking {
        val gateway = FakeChurchContentGateway()
        val invalidations = mutableListOf<Pair<String, Set<String>>>()
        val coordinator = coordinator(gateway, invalidations)

        val scheduleFailure = runCatching {
            coordinator.saveSchedule(scheduleMutation(endTime = "09:30"))
        }.exceptionOrNull()
        val announcementFailure = runCatching {
            coordinator.saveAnnouncement(
                announcementMutation(
                    publishAt = "2026-12-05T00:00:00Z",
                    expiresAt = "2026-12-04T00:00:00Z"
                )
            )
        }.exceptionOrNull()
        val invalidExpiry = runCatching {
            coordinator.saveAnnouncement(
                announcementMutation(
                    publishAt = "2026-12-05T00:00:00Z",
                    expiresAt = "2026-12-05T00:00:00Z"
                )
            )
        }.exceptionOrNull()

        assertTrue(scheduleFailure is IllegalArgumentException)
        assertTrue(announcementFailure is IllegalArgumentException)
        assertTrue(invalidExpiry is IllegalArgumentException)
        assertTrue(gateway.calls.isEmpty())
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun blankOrganizationOrOwnerIsRejectedBeforeAnyWrite() = runBlocking {
        val gateway = FakeChurchContentGateway()
        val invalidations = mutableListOf<Pair<String, Set<String>>>()
        val coordinator = coordinator(gateway, invalidations)

        val profileFailure = runCatching {
            coordinator.saveProfile(profileMutation(organizationId = ""))
        }.exceptionOrNull()
        val deleteFailure = runCatching {
            coordinator.deleteContact("org-1", "")
        }.exceptionOrNull()

        assertTrue(profileFailure is IllegalArgumentException)
        assertTrue(deleteFailure is IllegalArgumentException)
        assertTrue(gateway.calls.isEmpty())
        assertTrue(invalidations.isEmpty())
    }

    private fun coordinator(
        gateway: FakeChurchContentGateway,
        invalidations: MutableList<Pair<String, Set<String>>>
    ) = ChurchContentMutationCoordinator(
        gateway = gateway,
        invalidateChurch = { organizationId, pageKeys ->
            invalidations += organizationId to pageKeys
        }
    )

    private fun profileMutation(organizationId: String = "org-1") = ChurchProfileMutation(
        organizationId = organizationId,
        userId = "user-1",
        exists = false,
        shortDescription = "A local church",
        bio = "A church community",
        vision = "",
        mission = "",
        address = "",
        city = "",
        region = "",
        country = "",
        phone = "",
        email = "",
        website = "",
        facebook = "",
        instagram = "",
        youtube = ""
    )

    private fun contactMutation(contactId: String? = null) = ChurchContactMutation(
        organizationId = "org-1",
        userId = "user-1",
        contactId = contactId,
        fullName = "Church Office",
        roleLabel = "Office",
        contactType = "email",
        contactValue = "office@example.org",
        visibility = "members"
    )

    private fun scheduleMutation(endTime: String? = "12:00") = ChurchServiceScheduleMutation(
        organizationId = "org-1",
        userId = "user-1",
        scheduleId = null,
        title = "Sunday Worship",
        serviceType = "Sunday service",
        dayOfWeek = 7,
        startTime = "10:00",
        endTime = endTime,
        timeZone = "Asia/Manila",
        venue = "Main hall"
    )

    private fun announcementMutation(
        publishAt: String? = "2026-12-04T00:00:00Z",
        expiresAt: String? = null
    ) = ChurchAnnouncementMutation(
        organizationId = "org-1",
        userId = "user-1",
        announcementId = null,
        title = "Church notice",
        body = "The church notice body",
        audience = "organization",
        status = "published",
        pinned = false,
        publishAt = publishAt,
        expiresAt = expiresAt,
        attachmentPath = null
    )

    private class FakeChurchContentGateway(
        private val affectedRows: Int = 1,
        private val failure: Exception? = null
    ) : ChurchContentMutationGateway {
        val calls = mutableListOf<String>()

        private fun record(name: String): Int {
            calls += name
            failure?.let { throw it }
            return affectedRows
        }

        override suspend fun saveProfile(mutation: ChurchProfileMutation) = record("profile")
        override suspend fun saveContact(mutation: ChurchContactMutation) = record("save-contact")
        override suspend fun deleteContact(organizationId: String, contactId: String) =
            record("delete-contact")
        override suspend fun saveSchedule(mutation: ChurchServiceScheduleMutation) =
            record("save-schedule")
        override suspend fun deleteSchedule(organizationId: String, scheduleId: String) =
            record("delete-schedule")
        override suspend fun saveAnnouncement(mutation: ChurchAnnouncementMutation) =
            record("announcement")
    }
}
