package com.unityhub.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceRehearsalPreparationRulesTest {
    @Test
    fun onlyReturnsRehearsalsLinkedToTheRequestedOrganizationAndService() {
        val rehearsals = listOf(
            rehearsal("same-service", "org-1", "service-1", "2026-12-06", "18:00"),
            rehearsal("other-service", "org-1", "service-2", "2026-12-05", "18:00"),
            rehearsal("other-org", "org-2", "service-1", "2026-12-04", "18:00")
        )

        val linked = ServiceRehearsalPreparationRules.linkedToService(
            rehearsals, "org-1", "service-1"
        )

        assertEquals(listOf("same-service"), linked.map { it.id })
    }

    @Test
    fun linkedRehearsalsAreSortedByDateThenStartTimeThenTitle() {
        val rehearsals = listOf(
            rehearsal("late", "org-1", "service-1", "2026-12-06", "19:00", "Evening"),
            rehearsal("next-date", "org-1", "service-1", "2026-12-07", "16:00", "Earlier date"),
            rehearsal("early", "org-1", "service-1", "2026-12-06", "17:00", "Z rehearsal"),
            rehearsal("title-a", "org-1", "service-1", "2026-12-06", "17:00", "A rehearsal"),
            rehearsal("title-b", "org-1", "service-1", "2026-12-06", "17:00", "B rehearsal")
        )

        val linked = ServiceRehearsalPreparationRules.linkedToService(
            rehearsals, "org-1", "service-1"
        )

        assertEquals(
            listOf("title-a", "title-b", "early", "late", "next-date"),
            linked.map { it.id }
        )
    }

    @Test
    fun rosterSummarySeparatesAvailabilityAttendanceAndAwaitingResponses() {
        val summary = ServiceRehearsalPreparationRules.summarizeRoster(
            listOf(
                assignment("available"),
                assignment("available"),
                assignment("unavailable"),
                assignment("attended"),
                assignment("absent"),
                assignment("pending"),
                assignment("unknown")
            )
        )

        assertEquals(7, summary.invited)
        assertEquals(2, summary.available)
        assertEquals(1, summary.unavailable)
        assertEquals(1, summary.attended)
        assertEquals(1, summary.absent)
        assertEquals(2, summary.awaiting)
    }

    private fun assignment(status: String) = RehearsalAssignmentDto(
        id = "assignment-$status",
        organizationId = "org-1",
        rehearsalId = "rehearsal-1",
        memberId = "member-$status",
        responseStatus = status,
        responseNote = "",
        assignedBy = "leader",
        respondedAt = null,
        createdAt = "2026-11-30T00:00:00Z"
    )

    @Test
    fun rejectsMissingOrganizationOrServiceIdentifiers() {
        assertTrue(runCatching {
            ServiceRehearsalPreparationRules.linkedToService(emptyList(), "", "service-1")
        }.isFailure)
        assertTrue(runCatching {
            ServiceRehearsalPreparationRules.linkedToService(emptyList(), "org-1", "")
        }.isFailure)
    }

    private fun rehearsal(
        id: String,
        organizationId: String,
        servicePlanId: String,
        date: String,
        start: String,
        title: String = "Team rehearsal"
    ) = RehearsalDto(
        id = id,
        organizationId = organizationId,
        title = title,
        rehearsalDate = date,
        startTime = start,
        servicePlanId = servicePlanId,
        createdBy = "leader",
        createdAt = "2026-11-30T00:00:00Z",
        updatedAt = "2026-11-30T00:00:00Z"
    )
}
