package com.unityhub.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityAvailabilityInsightsTest {
    @Test
    fun conflictsUseOnlyTheSignedInMembersBlockingAvailability() {
        val commitment = commitment("service-1", "2026-12-03T10:00:00Z", "2026-12-03T11:00:00Z")
        val blocks = listOf(
            block("mine", "user-1", "busy", "2026-12-03T10:15:00Z", "2026-12-03T10:45:00Z", "Personal appointment"),
            block("other", "user-2", "unavailable", "2026-12-03T10:00:00Z", "2026-12-03T11:00:00Z", "Private block"),
            block("available", "user-1", "available", "2026-12-03T10:00:00Z", "2026-12-03T11:00:00Z", "Free")
        )

        val result = CommunityAvailabilityInsights.findConflicts(
            commitments = listOf(commitment),
            availabilityBlocks = blocks,
            leaveRequests = emptyList(),
            userId = "user-1"
        )

        assertEquals(1, result.size)
        assertEquals(listOf("Personal appointment"), result.single().conflictSources)
    }

    @Test
    fun halfOpenIntervalsThatOnlyTouchAtAnEndpointAreNotConflicts() {
        val commitment = commitment("rehearsal-1", "2026-12-03T11:00:00Z", "2026-12-03T12:00:00Z")
        val block = block(
            "busy-before",
            "user-1",
            "busy",
            "2026-12-03T10:00:00Z",
            "2026-12-03T11:00:00Z",
            "Appointment"
        )

        val result = CommunityAvailabilityInsights.findConflicts(
            commitments = listOf(commitment),
            availabilityBlocks = listOf(block),
            leaveRequests = emptyList(),
            userId = "user-1"
        )

        assertTrue(result.isEmpty())
    }

    @Test
    fun startOnlyServiceCommitmentConflictsWhenItsStartFallsInsideABlockingWindow() {
        val commitment = AvailabilityCommitmentWindow(
            id = "service-1",
            type = "Service",
            title = "Sunday service",
            startInclusive = java.time.Instant.parse("2026-12-03T10:30:00Z")
        )
        val block = block(
            "busy",
            "user-1",
            "unavailable",
            "2026-12-03T10:00:00Z",
            "2026-12-03T11:00:00Z",
            "Unavailable"
        )

        val result = CommunityAvailabilityInsights.findConflicts(
            commitments = listOf(commitment),
            availabilityBlocks = listOf(block),
            leaveRequests = emptyList(),
            userId = "user-1"
        )

        assertEquals(listOf("Unavailable"), result.single().conflictSources)
    }

    @Test
    fun pendingAndApprovedLeaveRequestsConflictWithoutExposingTheirReasons() {
        val commitment = commitment("event-1", "2026-12-03T10:00:00Z", "2026-12-03T11:00:00Z")
        val requests = listOf(
            leaveRequest("pending", "user-1", "pending", "2026-12-03T09:00:00Z", "2026-12-03T10:30:00Z"),
            leaveRequest("approved", "user-1", "approved", "2026-12-03T10:30:00Z", "2026-12-03T11:30:00Z"),
            leaveRequest("withdrawn", "user-1", "withdrawn", "2026-12-03T10:00:00Z", "2026-12-03T11:00:00Z"),
            leaveRequest("another-user", "user-2", "approved", "2026-12-03T10:00:00Z", "2026-12-03T11:00:00Z")
        )

        val result = CommunityAvailabilityInsights.findConflicts(
            commitments = listOf(commitment),
            availabilityBlocks = emptyList(),
            leaveRequests = requests,
            userId = "user-1"
        )

        assertEquals(1, result.size)
        assertEquals(setOf("Pending leave", "Approved leave"), result.single().conflictSources.toSet())
        assertTrue(result.single().conflictSources.none { it.contains("private") || it.contains("reason") })
    }

    @Test
    fun invalidOrReversedWindowsAreIgnored() {
        val commitment = AvailabilityCommitmentWindow(
            id = "bad",
            type = "Event",
            title = "Invalid event",
            startInclusive = java.time.Instant.parse("2026-12-03T11:00:00Z"),
            endExclusive = java.time.Instant.parse("2026-12-03T10:00:00Z")
        )
        val block = block(
            "invalid",
            "user-1",
            "busy",
            "2026-12-03T12:00:00Z",
            "2026-12-03T11:00:00Z",
            "Invalid block"
        )

        val result = CommunityAvailabilityInsights.findConflicts(
            commitments = listOf(commitment),
            availabilityBlocks = listOf(block),
            leaveRequests = emptyList(),
            userId = "user-1"
        )

        assertTrue(result.isEmpty())
    }

    @Test
    fun noConflictsAreReturnedForABlankUserId() {
        val result = CommunityAvailabilityInsights.findConflicts(
            commitments = listOf(commitment("service", "2026-12-03T10:00:00Z", null)),
            availabilityBlocks = listOf(
                block("busy", "user-1", "busy", "2026-12-03T09:00:00Z", "2026-12-03T11:00:00Z", "Busy")
            ),
            leaveRequests = emptyList(),
            userId = " "
        )
        assertTrue(result.isEmpty())
    }

    private fun commitment(id: String, start: String, end: String?) =
        AvailabilityCommitmentWindow(
            id = id,
            type = "Service",
            title = "Test commitment",
            startInclusive = java.time.Instant.parse(start),
            endExclusive = end?.let { java.time.Instant.parse(it) }
        )

    private fun block(
        id: String,
        userId: String,
        status: String,
        start: String,
        end: String,
        title: String
    ) = MemberAvailabilityBlockDto(
        id = id,
        organizationId = "org-1",
        userId = userId,
        title = title,
        status = status,
        startsAt = start,
        endsAt = end,
        isAllDay = false,
        timeZone = "Asia/Manila",
        visibility = "leaders"
    )

    private fun leaveRequest(
        id: String,
        userId: String,
        status: String,
        start: String,
        end: String
    ) = MemberLeaveRequestDto(
        id = id,
        organizationId = "org-1",
        userId = userId,
        leaveType = "personal",
        startsAt = start,
        endsAt = end,
        isAllDay = false,
        timeZone = "Asia/Manila",
        reason = "private reason must never appear",
        notes = "",
        handoffNotes = "",
        status = status,
        reviewerNote = "private reviewer note",
        createdAt = "2026-12-01T00:00:00Z"
    )
}
