package com.unityhub.app.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityEventMutationCoordinatorTest {
    @Test
    fun acknowledgedCreateInvalidatesOnlyTheTargetOrganization() = runBlocking {
        val gateway = FakeEventGateway()
        val invalidations = mutableListOf<String>()
        coordinator(gateway, invalidations).createEvent(eventMutation())

        assertEquals(listOf("create"), gateway.calls)
        assertEquals(listOf("org-1"), invalidations)
        assertEquals("Community concert", gateway.created?.title)
    }

    @Test
    fun zeroRowCreateFailsWithoutInvalidatingEventSnapshots() = runBlocking {
        val gateway = FakeEventGateway(affectedRows = 0)
        val invalidations = mutableListOf<String>()
        val failure = runCatching {
            coordinator(gateway, invalidations).createEvent(eventMutation())
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertEquals("The event was not created.", failure?.message)
        assertEquals(listOf("create"), gateway.calls)
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun updateAndStatusWritesRequireAcknowledgedRowsBeforeInvalidation() = runBlocking {
        val gateway = FakeEventGateway()
        val invalidations = mutableListOf<String>()
        val subject = coordinator(gateway, invalidations)

        subject.updateEvent(eventMutation(eventId = "event-1"))
        subject.updateStatus("org-1", "event-1", "published")

        assertEquals(listOf("update", "status:published"), gateway.calls)
        assertEquals(listOf("org-1", "org-1"), invalidations)
    }

    @Test
    fun zeroRowUpdateAndStatusWritesDoNotInvalidate() = runBlocking {
        val gateway = FakeEventGateway(affectedRows = 0)
        val invalidations = mutableListOf<String>()
        val subject = coordinator(gateway, invalidations)

        val updateFailure = runCatching {
            subject.updateEvent(eventMutation(eventId = "event-stale"))
        }.exceptionOrNull()
        val statusFailure = runCatching {
            subject.updateStatus("org-1", "event-stale", "cancelled")
        }.exceptionOrNull()

        assertTrue(updateFailure is IllegalStateException)
        assertTrue(statusFailure is IllegalStateException)
        assertEquals(listOf("update", "status:cancelled"), gateway.calls)
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun invalidIdentityStatusAudienceAndTimeRangeAreRejectedBeforeWrites() = runBlocking {
        val gateway = FakeEventGateway()
        val invalidations = mutableListOf<String>()
        val subject = coordinator(gateway, invalidations)

        val blankOrg = runCatching {
            subject.createEvent(eventMutation(organizationId = ""))
        }.exceptionOrNull()
        val invalidStatus = runCatching {
            subject.updateStatus("org-1", "event-1", "pending")
        }.exceptionOrNull()
        val invalidAudience = runCatching {
            subject.createEvent(eventMutation(audience = "public"))
        }.exceptionOrNull()
        val reversedTime = runCatching {
            subject.createEvent(eventMutation(endsAt = "2026-12-06T01:00:00Z"))
        }.exceptionOrNull()

        assertTrue(blankOrg is IllegalArgumentException)
        assertTrue(invalidStatus is IllegalArgumentException)
        assertTrue(invalidAudience is IllegalArgumentException)
        assertTrue(reversedTime is IllegalArgumentException)
        assertTrue(gateway.calls.isEmpty())
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun acknowledgedRsvpIsSavedWithTrimmedNoteAndDoesNotClearEventSnapshot() = runBlocking {
        val gateway = FakeEventGateway()
        val invalidations = mutableListOf<String>()
        coordinator(gateway, invalidations).saveRsvp(
            ChurchEventRsvpMutation(
                organizationId = "org-1",
                eventId = "event-1",
                userId = "member-1",
                response = "going",
                note = "  Bringing a guest  "
            )
        )

        assertEquals(listOf("rsvp:going"), gateway.calls)
        assertEquals("Bringing a guest", gateway.rsvp?.note)
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun zeroRowRsvpAndInvalidResponsesAreNotReportedAsSaved() = runBlocking {
        val gateway = FakeEventGateway(affectedRows = 0)
        val invalidations = mutableListOf<String>()
        val subject = coordinator(gateway, invalidations)

        val zeroRow = runCatching {
            subject.saveRsvp(rsvpMutation())
        }.exceptionOrNull()
        val invalidResponse = runCatching {
            subject.saveRsvp(rsvpMutation(response = "pending"))
        }.exceptionOrNull()
        val blankMember = runCatching {
            subject.saveRsvp(rsvpMutation(userId = ""))
        }.exceptionOrNull()

        assertTrue(zeroRow is IllegalStateException)
        assertTrue(invalidResponse is IllegalArgumentException)
        assertTrue(blankMember is IllegalArgumentException)
        assertEquals(listOf("rsvp:going"), gateway.calls)
        assertTrue(invalidations.isEmpty())
    }


    @Test
    fun ancillaryWaitlistAttendanceAndReminderWritesRequireAcknowledgements() = runBlocking {
        val gateway = FakeEventGateway()
        val invalidations = mutableListOf<String>()
        val subject = coordinator(gateway, invalidations)
        val waitlist = ChurchEventWaitlistMutation("org-1", "event-1", "member-1")
        val attendance = ChurchEventAttendanceMutation(
            organizationId = "org-1",
            eventId = "event-1",
            userId = "member-1",
            checkedInBy = "leader-1",
            note = "  Arrived at north entrance  "
        )
        val reminder = ChurchEventReminderMutation("org-1", "event-1", "member-1", 60)

        subject.joinWaitlist(waitlist)
        subject.acceptWaitlistOffer(waitlist)
        subject.leaveWaitlist(waitlist)
        subject.checkInAttendee(attendance)
        subject.removeAttendance(attendance)
        subject.setReminder(reminder)
        subject.removeReminder(reminder)

        assertEquals(
            listOf("waitlist:join", "waitlist:accept", "waitlist:leave", "attendance:check-in",
                "attendance:remove", "reminder:set:60", "reminder:remove:60"),
            gateway.calls
        )
        assertEquals("Arrived at north entrance", gateway.attendance?.note)
        assertEquals(waitlist, gateway.waitlist)
        assertEquals(reminder, gateway.reminder)
        assertTrue("Ancillary detail rows are not part of the event-list cache.", invalidations.isEmpty())
    }

    @Test
    fun zeroRowAncillaryWritesFailInsteadOfReportingSuccess() = runBlocking {
        val gateway = FakeEventGateway(affectedRows = 0)
        val invalidations = mutableListOf<String>()
        val subject = coordinator(gateway, invalidations)
        val waitlist = ChurchEventWaitlistMutation("org-1", "event-1", "member-1")
        val attendance = ChurchEventAttendanceMutation("org-1", "event-1", "member-1", "leader-1")
        val reminder = ChurchEventReminderMutation("org-1", "event-1", "member-1", 15)

        val failures = listOf(
            runCatching { subject.joinWaitlist(waitlist) }.exceptionOrNull(),
            runCatching { subject.acceptWaitlistOffer(waitlist) }.exceptionOrNull(),
            runCatching { subject.leaveWaitlist(waitlist) }.exceptionOrNull(),
            runCatching { subject.checkInAttendee(attendance) }.exceptionOrNull(),
            runCatching { subject.removeAttendance(attendance) }.exceptionOrNull(),
            runCatching { subject.setReminder(reminder) }.exceptionOrNull(),
            runCatching { subject.removeReminder(reminder) }.exceptionOrNull()
        )

        assertTrue(failures.all { it is IllegalStateException })
        assertEquals(7, gateway.calls.size)
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun invalidAncillaryIdentitiesNotesAndReminderOptionsAreRejectedBeforeWrites() = runBlocking {
        val gateway = FakeEventGateway()
        val invalidations = mutableListOf<String>()
        val subject = coordinator(gateway, invalidations)

        val blankWaitlistMember = runCatching {
            subject.joinWaitlist(ChurchEventWaitlistMutation("org-1", "event-1", " "))
        }.exceptionOrNull()
        val blankCheckInActor = runCatching {
            subject.checkInAttendee(ChurchEventAttendanceMutation("org-1", "event-1", "member-1", " "))
        }.exceptionOrNull()
        val oversizedNote = runCatching {
            subject.checkInAttendee(
                ChurchEventAttendanceMutation("org-1", "event-1", "member-1", "leader-1", "x".repeat(301))
            )
        }.exceptionOrNull()
        val unsupportedReminder = runCatching {
            subject.setReminder(ChurchEventReminderMutation("org-1", "event-1", "member-1", 7))
        }.exceptionOrNull()
        val blankReminderOwner = runCatching {
            subject.removeReminder(ChurchEventReminderMutation("org-1", "event-1", "", 15))
        }.exceptionOrNull()

        assertTrue(blankWaitlistMember is IllegalArgumentException)
        assertTrue(blankCheckInActor is IllegalArgumentException)
        assertTrue(oversizedNote is IllegalArgumentException)
        assertTrue(unsupportedReminder is IllegalArgumentException)
        assertTrue(blankReminderOwner is IllegalArgumentException)
        assertTrue(gateway.calls.isEmpty())
        assertTrue(invalidations.isEmpty())
    }

    private fun coordinator(
        gateway: FakeEventGateway,
        invalidations: MutableList<String>
    ) = CommunityEventMutationCoordinator(
        gateway = gateway,
        cacheInvalidator = CommunityMutationCacheInvalidator(
            invalidateEventSnapshots = invalidations::add
        )
    )

    private fun eventMutation(
        organizationId: String = "org-1",
        eventId: String? = null,
        audience: String = "organization",
        endsAt: String = "2026-12-06T03:00:00Z"
    ) = ChurchEventMutation(
        organizationId = organizationId,
        eventId = eventId,
        organizerId = if (eventId == null) "member-1" else null,
        title = "  Community concert  ",
        summary = "  An evening together  ",
        description = "  Music and fellowship  ",
        category = "  Church  ",
        startsAt = "2026-12-06T01:00:00Z",
        endsAt = endsAt,
        timeZone = "Asia/Manila",
        venue = "  Main hall  ",
        address = "",
        meetingUrl = "",
        audience = audience,
        capacity = 200,
        waitlistEnabled = true,
        recurrenceRule = null,
        bannerPath = null,
        linkedServicePlanId = null,
        linkedRehearsalId = null,
        ministryPositionId = null,
        linkedSharedFileId = null
    )

    private fun rsvpMutation(
        response: String = "going",
        userId: String = "member-1"
    ) = ChurchEventRsvpMutation(
        organizationId = "org-1",
        eventId = "event-1",
        userId = userId,
        response = response,
        note = ""
    )

    private class FakeEventGateway(
        private val affectedRows: Int = 1
    ) : CommunityEventMutationGateway {
        val calls = mutableListOf<String>()
        var created: ChurchEventMutation? = null
        var rsvp: ChurchEventRsvpMutation? = null

        override suspend fun createEvent(mutation: ChurchEventMutation): Int {
            calls += "create"
            created = mutation
            return affectedRows
        }

        override suspend fun updateEvent(mutation: ChurchEventMutation): Int {
            calls += "update"
            return affectedRows
        }

        override suspend fun updateStatus(
            organizationId: String,
            eventId: String,
            status: String
        ): Int {
            calls += "status:" + status
            return affectedRows
        }

        override suspend fun saveRsvp(mutation: ChurchEventRsvpMutation): Int {
            calls += "rsvp:" + mutation.response
            rsvp = mutation
            return affectedRows
        }

        var waitlist: ChurchEventWaitlistMutation? = null
        var attendance: ChurchEventAttendanceMutation? = null
        var reminder: ChurchEventReminderMutation? = null

        override suspend fun joinWaitlist(mutation: ChurchEventWaitlistMutation): Int {
            calls += "waitlist:join"
            waitlist = mutation
            return affectedRows
        }

        override suspend fun acceptWaitlistOffer(mutation: ChurchEventWaitlistMutation): Int {
            calls += "waitlist:accept"
            waitlist = mutation
            return affectedRows
        }

        override suspend fun leaveWaitlist(mutation: ChurchEventWaitlistMutation): Int {
            calls += "waitlist:leave"
            waitlist = mutation
            return affectedRows
        }

        override suspend fun checkInAttendee(mutation: ChurchEventAttendanceMutation): Int {
            calls += "attendance:check-in"
            attendance = mutation
            return affectedRows
        }

        var removedAttendance: ChurchEventAttendanceMutation? = null

        override suspend fun removeAttendance(mutation: ChurchEventAttendanceMutation): Int {
            calls += "attendance:remove"
            removedAttendance = mutation
            return affectedRows
        }

        override suspend fun setReminder(mutation: ChurchEventReminderMutation): Int {
            calls += "reminder:set:" + mutation.minutesBefore
            reminder = mutation
            return affectedRows
        }

        override suspend fun removeReminder(mutation: ChurchEventReminderMutation): Int {
            calls += "reminder:remove:" + mutation.minutesBefore
            reminder = mutation
            return affectedRows
        }
    }
}
