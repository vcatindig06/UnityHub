package com.unityhub.app.data

import java.time.ZoneId

internal data class ChurchEventMutation(
    val organizationId: String,
    val eventId: String? = null,
    val organizerId: String? = null,
    val title: String,
    val summary: String,
    val description: String,
    val category: String,
    val startsAt: String,
    val endsAt: String,
    val timeZone: String,
    val venue: String,
    val address: String,
    val meetingUrl: String,
    val audience: String,
    val capacity: Int?,
    val waitlistEnabled: Boolean,
    val recurrenceRule: String?,
    val bannerPath: String?,
    val linkedServicePlanId: String?,
    val linkedRehearsalId: String?,
    val ministryPositionId: String?,
    val linkedSharedFileId: String?
)

internal data class ChurchEventRsvpMutation(
    val organizationId: String,
    val eventId: String,
    val userId: String,
    val response: String,
    val note: String
)

internal data class ChurchEventWaitlistMutation(
    val organizationId: String,
    val eventId: String,
    val userId: String
)

internal data class ChurchEventAttendanceMutation(
    val organizationId: String,
    val eventId: String,
    val userId: String,
    val checkedInBy: String,
    val note: String = ""
)

internal data class ChurchEventReminderMutation(
    val organizationId: String,
    val eventId: String,
    val userId: String,
    val minutesBefore: Int
)

/** Repository gateway returns the number of rows PostgREST acknowledged for each write. */
internal interface CommunityEventMutationGateway {
    suspend fun createEvent(mutation: ChurchEventMutation): Int
    suspend fun updateEvent(mutation: ChurchEventMutation): Int
    suspend fun updateStatus(organizationId: String, eventId: String, status: String): Int
    suspend fun saveRsvp(mutation: ChurchEventRsvpMutation): Int
    suspend fun joinWaitlist(mutation: ChurchEventWaitlistMutation): Int
    suspend fun acceptWaitlistOffer(mutation: ChurchEventWaitlistMutation): Int
    suspend fun leaveWaitlist(mutation: ChurchEventWaitlistMutation): Int
    suspend fun checkInAttendee(mutation: ChurchEventAttendanceMutation): Int
    suspend fun removeAttendance(mutation: ChurchEventAttendanceMutation): Int
    suspend fun setReminder(mutation: ChurchEventReminderMutation): Int
    suspend fun removeReminder(mutation: ChurchEventReminderMutation): Int
}

/**
 * Validates event writes and treats filtered zero-row responses as failures.
 * Event snapshots are invalidated only after acknowledged event changes.
 * RLS remains the authorization boundary for every operation.
 */
internal class CommunityEventMutationCoordinator(
    private val gateway: CommunityEventMutationGateway,
    private val cacheInvalidator: CommunityMutationCacheInvalidator
) {
    suspend fun createEvent(mutation: ChurchEventMutation) {
        validateEvent(mutation, creating = true)
        val changed = gateway.createEvent(mutation.normalized())
        requireAcknowledged(changed, "The event was not created.")
        cacheInvalidator.eventsChanged(mutation.organizationId)
    }

    suspend fun updateEvent(mutation: ChurchEventMutation) {
        validateEvent(mutation, creating = false)
        val changed = gateway.updateEvent(mutation.normalized())
        requireAcknowledged(
            changed,
            "This event no longer exists or you do not have permission to edit it."
        )
        cacheInvalidator.eventsChanged(mutation.organizationId)
    }

    suspend fun updateStatus(organizationId: String, eventId: String, status: String) {
        requireIdentity(organizationId, eventId)
        require(status in EVENT_STATUSES) { "Choose a valid event status." }
        val changed = gateway.updateStatus(organizationId, eventId, status)
        requireAcknowledged(
            changed,
            "This event no longer exists or its status could not be changed."
        )
        cacheInvalidator.eventsChanged(organizationId)
    }

    suspend fun saveRsvp(mutation: ChurchEventRsvpMutation) {
        requireIdentity(mutation.organizationId, mutation.eventId)
        require(mutation.userId.isNotBlank()) { "Choose a valid member account." }
        require(mutation.response in RSVP_RESPONSES) { "Choose a valid event response." }
        require(mutation.note.length <= 300) { "Your RSVP note must be 300 characters or fewer." }
        val changed = gateway.saveRsvp(mutation.copy(note = mutation.note.trim()))
        requireAcknowledged(changed, "Your event response was not saved.")
    }

    suspend fun joinWaitlist(mutation: ChurchEventWaitlistMutation) {
        validateWaitlist(mutation)
        requireAcknowledged(
            gateway.joinWaitlist(mutation),
            "You could not be added to the waitlist."
        )
    }

    suspend fun acceptWaitlistOffer(mutation: ChurchEventWaitlistMutation) {
        validateWaitlist(mutation)
        requireAcknowledged(
            gateway.acceptWaitlistOffer(mutation),
            "This waitlist offer is no longer available."
        )
    }

    suspend fun leaveWaitlist(mutation: ChurchEventWaitlistMutation) {
        validateWaitlist(mutation)
        requireAcknowledged(
            gateway.leaveWaitlist(mutation),
            "Your waitlist entry could not be cancelled."
        )
    }

    suspend fun checkInAttendee(mutation: ChurchEventAttendanceMutation) {
        requireIdentity(mutation.organizationId, mutation.eventId)
        require(mutation.userId.isNotBlank() && mutation.checkedInBy.isNotBlank()) {
            "Choose a valid attendee and check-in account."
        }
        require(mutation.note.length <= 300) { "The check-in note must be 300 characters or fewer." }
        requireAcknowledged(
            gateway.checkInAttendee(mutation.copy(note = mutation.note.trim())),
            "The attendee could not be checked in."
        )
    }

    suspend fun removeAttendance(mutation: ChurchEventAttendanceMutation) {
        requireIdentity(mutation.organizationId, mutation.eventId)
        require(mutation.userId.isNotBlank()) { "Choose a valid attendee." }
        requireAcknowledged(
            gateway.removeAttendance(mutation),
            "The check-in could not be undone."
        )
    }

    suspend fun setReminder(mutation: ChurchEventReminderMutation) {
        validateReminder(mutation)
        requireAcknowledged(
            gateway.setReminder(mutation),
            "The event reminder could not be saved."
        )
    }

    suspend fun removeReminder(mutation: ChurchEventReminderMutation) {
        validateReminder(mutation)
        requireAcknowledged(
            gateway.removeReminder(mutation),
            "The event reminder could not be removed."
        )
    }

    private fun validateEvent(mutation: ChurchEventMutation, creating: Boolean) {
        require(mutation.organizationId.isNotBlank()) { "Choose a valid church." }
        if (creating) {
            require(mutation.organizerId?.isNotBlank() == true) { "Choose a valid event organizer." }
        } else {
            require(mutation.eventId?.isNotBlank() == true) { "Choose an event to update." }
        }
        require(mutation.title.trim().length in 2..180) { "Event titles must be 2–180 characters." }
        require(mutation.summary.length <= 280) { "Event summaries must be 280 characters or fewer." }
        require(mutation.description.length <= 8_000) { "Event descriptions must be 8,000 characters or fewer." }
        require(mutation.category.length <= 80) { "Event categories must be 80 characters or fewer." }
        require(mutation.capacity == null || mutation.capacity in 1..100_000) {
            "Enter a valid event capacity."
        }
        require(mutation.audience in EVENT_AUDIENCES) { "Choose a valid event audience." }
        require(CommunityCalendarRules.isValidInstantRange(mutation.startsAt, mutation.endsAt)) {
            "Enter valid event times. The end must be after the start."
        }
        ZoneId.of(mutation.timeZone)
    }

    private fun validateWaitlist(mutation: ChurchEventWaitlistMutation) {
        requireIdentity(mutation.organizationId, mutation.eventId)
        require(mutation.userId.isNotBlank()) { "Choose a valid member account." }
    }

    private fun validateReminder(mutation: ChurchEventReminderMutation) {
        requireIdentity(mutation.organizationId, mutation.eventId)
        require(mutation.userId.isNotBlank()) { "Choose a valid member account." }
        require(mutation.minutesBefore in REMINDER_OPTIONS) { "Choose a supported event reminder time." }
    }

    private fun ChurchEventMutation.normalized() = copy(
        title = title.trim(),
        summary = summary.trim(),
        description = description.trim(),
        category = category.trim(),
        venue = venue.trim(),
        address = address.trim(),
        meetingUrl = meetingUrl.trim(),
        recurrenceRule = recurrenceRule?.trim()?.takeIf(String::isNotBlank)
    )

    private fun requireIdentity(organizationId: String, recordId: String) {
        require(organizationId.isNotBlank() && recordId.isNotBlank()) {
            "Choose a valid church and event."
        }
    }

    private fun requireAcknowledged(affectedRows: Int, message: String) {
        check(affectedRows > 0) { message }
    }

    private companion object {
        val EVENT_STATUSES = setOf("draft", "published", "completed", "cancelled", "archived")
        val EVENT_AUDIENCES = setOf("organization", "leaders")
        val RSVP_RESPONSES = setOf("going", "maybe", "not_going")
        val REMINDER_OPTIONS = setOf(5, 10, 15, 30, 60, 120, 1440)
    }
}
