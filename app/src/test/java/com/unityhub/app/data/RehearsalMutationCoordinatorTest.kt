package com.unityhub.app.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RehearsalMutationCoordinatorTest {
    @Test
    fun createdRehearsalAndRosterAreAcknowledgedBeforeInvalidation() = runBlocking {
        val gateway = FakeRehearsalGateway()
        val invalidations = mutableListOf<String>()
        val created = coordinator(gateway, invalidations).createRehearsal(
            newRehearsal(),
            setOf("member-1", " ", "member-2")
        )

        assertEquals("rehearsal-1", created.id)
        assertEquals(listOf("create", "insert:2"), gateway.calls)
        assertEquals(listOf("member-1", "member-2"), gateway.insertedAssignments.map { it.memberId })
        assertEquals(listOf("org-1"), invalidations)
    }

    @Test
    fun createWithoutReturnedRehearsalRowFailsWithoutInvalidation() = runBlocking {
        val gateway = FakeRehearsalGateway().apply { createResult = null }
        val invalidations = mutableListOf<String>()
        val failure = runCatching {
            coordinator(gateway, invalidations).createRehearsal(newRehearsal(), emptySet())
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertEquals(listOf("create"), gateway.calls)
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun partialCreateRosterInsertAttemptsParentRollback() = runBlocking {
        val gateway = FakeRehearsalGateway().apply { insertedRows = 1 }
        val invalidations = mutableListOf<String>()
        val failure = runCatching {
            coordinator(gateway, invalidations).createRehearsal(
                newRehearsal(),
                setOf("member-1", "member-2")
            )
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertEquals(listOf("create", "insert:2", "delete-rehearsal"), gateway.calls)
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun failedCreateRollbackInvalidatesPotentiallyPartialRehearsal() = runBlocking {
        val gateway = FakeRehearsalGateway().apply {
            insertedRows = 0
            rehearsalDeleteRows = 0
        }
        val invalidations = mutableListOf<String>()
        val failure = runCatching {
            coordinator(gateway, invalidations).createRehearsal(
                newRehearsal(),
                setOf("member-1")
            )
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertEquals(listOf("org-1"), invalidations)
    }

    @Test
    fun updateAcknowledgesRehearsalAndSynchronizesOnlyRosterDifferences() = runBlocking {
        val gateway = FakeRehearsalGateway()
        val invalidations = mutableListOf<String>()
        coordinator(gateway, invalidations).updateRehearsal(
            updateMutation(),
            currentAssignments = listOf(assignment(memberId = "old-member")),
            selectedMemberIds = setOf("new-member"),
            assignedBy = "user-1"
        )

        assertEquals(
            listOf("update", "delete-assignment:assignment-old", "insert:1"),
            gateway.calls
        )
        assertEquals("new-member", gateway.insertedAssignments.single().memberId)
        assertEquals(listOf("org-1"), invalidations)
    }

    @Test
    fun zeroRowRehearsalUpdateDoesNotMutateRosterOrInvalidate() = runBlocking {
        val gateway = FakeRehearsalGateway().apply { updateRows = 0 }
        val invalidations = mutableListOf<String>()
        val failure = runCatching {
            coordinator(gateway, invalidations).updateRehearsal(
                updateMutation(),
                currentAssignments = listOf(assignment(memberId = "old-member")),
                selectedMemberIds = setOf("new-member"),
                assignedBy = "user-1"
            )
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertEquals(listOf("update"), gateway.calls)
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun partialRosterSyncAfterAcknowledgedUpdateKeepsSnapshotsInvalidated() = runBlocking {
        val gateway = FakeRehearsalGateway().apply { insertedRows = 0 }
        val invalidations = mutableListOf<String>()
        val failure = runCatching {
            coordinator(gateway, invalidations).updateRehearsal(
                updateMutation(),
                currentAssignments = emptyList(),
                selectedMemberIds = setOf("new-member"),
                assignedBy = "user-1"
            )
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertEquals(listOf("update", "insert:1"), gateway.calls)
        assertEquals(listOf("org-1"), invalidations)
    }

    @Test
    fun zeroRowRosterRemovalFailsAfterInvalidatingCommittedRehearsalUpdate() = runBlocking {
        val gateway = FakeRehearsalGateway().apply { assignmentDeleteRows = 0 }
        val invalidations = mutableListOf<String>()
        val failure = runCatching {
            coordinator(gateway, invalidations).updateRehearsal(
                updateMutation(),
                currentAssignments = listOf(assignment(memberId = "old-member")),
                selectedMemberIds = emptySet(),
                assignedBy = "user-1"
            )
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertEquals(listOf("update", "delete-assignment:assignment-old"), gateway.calls)
        assertEquals(listOf("org-1"), invalidations)
    }

    @Test
    fun acknowledgedStatusAndDeleteInvalidateOrganizationSnapshots() = runBlocking {
        val gateway = FakeRehearsalGateway()
        val invalidations = mutableListOf<String>()
        val subject = coordinator(gateway, invalidations)

        subject.updateStatus("rehearsal-1", "org-1", " CANCELLED ")
        subject.deleteRehearsal("rehearsal-1", "org-1")

        assertEquals(listOf("status:cancelled", "delete-rehearsal"), gateway.calls)
        assertEquals(listOf("org-1", "org-1"), invalidations)
    }

    @Test
    fun zeroRowStatusAndDeleteAreFailuresWithoutInvalidation() = runBlocking {
        val gateway = FakeRehearsalGateway().apply {
            statusRows = 0
            rehearsalDeleteRows = 0
        }
        val invalidations = mutableListOf<String>()
        val subject = coordinator(gateway, invalidations)

        val statusFailure = runCatching {
            subject.updateStatus("rehearsal-1", "org-1", "completed")
        }.exceptionOrNull()
        val deleteFailure = runCatching {
            subject.deleteRehearsal("rehearsal-1", "org-1")
        }.exceptionOrNull()

        assertTrue(statusFailure is IllegalStateException)
        assertTrue(deleteFailure is IllegalStateException)
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun availabilityResponseRequiresMatchingReturnedAssignment() = runBlocking {
        val gateway = FakeRehearsalGateway()
        val invalidations = mutableListOf<String>()
        val saved = coordinator(gateway, invalidations).respond(responseMutation())

        assertTrue(saved)
        assertEquals(listOf("respond:available"), gateway.calls)
        assertEquals(listOf("org-1"), invalidations)
    }

    @Test
    fun zeroOrMismatchedAvailabilityResponseIsNotReportedAsSaved() = runBlocking {
        val gateway = FakeRehearsalGateway().apply {
            responseResult = assignment().copy(responseStatus = "unavailable")
        }
        val invalidations = mutableListOf<String>()
        val saved = coordinator(gateway, invalidations).respond(responseMutation())

        assertFalse(saved)
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun attendanceNoteIsTrimmedAndReturnedRowMustMatch() = runBlocking {
        val gateway = FakeRehearsalGateway()
        val invalidations = mutableListOf<String>()
        coordinator(gateway, invalidations).markAttendance(
            attendanceMutation(note = "  Arrived before sound check.  ")
        )

        assertEquals("Arrived before sound check.", gateway.attendanceMutation?.note)
        assertEquals(listOf("attendance:attended"), gateway.calls)
        assertEquals(listOf("org-1"), invalidations)
    }

    @Test
    fun attendanceZeroRowOrMismatchedResultFailsWithoutInvalidation() = runBlocking {
        val gateway = FakeRehearsalGateway().apply {
            attendanceResult = assignment().copy(responseStatus = "absent")
        }
        val invalidations = mutableListOf<String>()
        val failure = runCatching {
            coordinator(gateway, invalidations).markAttendance(attendanceMutation())
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertTrue(invalidations.isEmpty())
    }

    private fun coordinator(
        gateway: FakeRehearsalGateway,
        invalidations: MutableList<String>
    ) = RehearsalMutationCoordinator(gateway, invalidations::add)

    private fun newRehearsal() = NewRehearsal(
        organizationId = "org-1",
        title = "Sunday rehearsal",
        rehearsalDate = "2026-12-13",
        startTime = "18:30:00",
        endTime = "20:00:00",
        location = "Main hall",
        notes = "Bring charts",
        servicePlanId = "service-1",
        createdBy = "user-1"
    )

    private fun updateMutation() = RehearsalUpdateMutation(
        rehearsalId = "rehearsal-1",
        organizationId = "org-1",
        title = "Sunday rehearsal",
        rehearsalDate = "2026-12-13",
        startTime = "18:30:00",
        endTime = "20:00:00",
        location = "Main hall",
        notes = "Bring charts",
        servicePlanId = "service-1"
    )

    private fun rehearsal() = RehearsalDto(
        id = "rehearsal-1",
        organizationId = "org-1",
        title = "Sunday rehearsal",
        rehearsalDate = "2026-12-13",
        startTime = "18:30:00",
        endTime = "20:00:00",
        location = "Main hall",
        notes = "Bring charts",
        status = "scheduled",
        servicePlanId = "service-1",
        createdBy = "user-1",
        createdAt = "2026-12-01T00:00:00Z",
        updatedAt = "2026-12-01T00:00:00Z"
    )

    private fun assignment(memberId: String = "member-1") = RehearsalAssignmentDto(
        id = if (memberId == "old-member") "assignment-old" else "assignment-1",
        organizationId = "org-1",
        rehearsalId = "rehearsal-1",
        memberId = memberId,
        responseStatus = "available",
        responseNote = "",
        assignedBy = "user-1",
        respondedAt = "2026-12-01T00:00:00Z",
        createdAt = "2026-12-01T00:00:00Z"
    )

    private fun responseMutation() = RehearsalAvailabilityResponseMutation(
        assignmentId = "assignment-1",
        rehearsalId = "rehearsal-1",
        organizationId = "org-1",
        memberId = "member-1",
        response = "available",
        respondedAt = "2026-12-06T00:00:00Z"
    )

    private fun attendanceMutation(note: String = "") = RehearsalAttendanceMutation(
        assignmentId = "assignment-1",
        organizationId = "org-1",
        status = "attended",
        note = note,
        respondedAt = "2026-12-06T00:00:00Z"
    )

    private inner class FakeRehearsalGateway : RehearsalMutationGateway {
        val calls = mutableListOf<String>()
        val insertedAssignments = mutableListOf<NewRehearsalAssignment>()
        var createResult: RehearsalDto? = rehearsal()
        var updateRows = 1
        var statusRows = 1
        var rehearsalDeleteRows = 1
        var insertedRows: Int? = null
        var assignmentDeleteRows = 1
        var responseResult: RehearsalAssignmentDto? = assignment()
        var attendanceResult: RehearsalAssignmentDto? = assignment().copy(
            responseStatus = "attended",
            responseNote = ""
        )
        var attendanceMutation: RehearsalAttendanceMutation? = null

        override suspend fun createRehearsal(mutation: NewRehearsal): RehearsalDto? {
            calls += "create"
            return createResult
        }

        override suspend fun updateRehearsal(mutation: RehearsalUpdateMutation): Int {
            calls += "update"
            return updateRows
        }

        override suspend fun updateStatus(
            rehearsalId: String,
            organizationId: String,
            status: String
        ): Int {
            calls += "status:$status"
            return statusRows
        }

        override suspend fun deleteRehearsal(rehearsalId: String, organizationId: String): Int {
            calls += "delete-rehearsal"
            return rehearsalDeleteRows
        }

        override suspend fun insertAssignments(assignments: List<NewRehearsalAssignment>): Int {
            calls += "insert:${assignments.size}"
            insertedAssignments += assignments
            return insertedRows ?: assignments.size
        }

        override suspend fun deleteAssignment(assignmentId: String, organizationId: String): Int {
            calls += "delete-assignment:$assignmentId"
            return assignmentDeleteRows
        }

        override suspend fun updateAvailabilityResponse(
            mutation: RehearsalAvailabilityResponseMutation
        ): RehearsalAssignmentDto? {
            calls += "respond:${mutation.response}"
            return responseResult
        }

        override suspend fun markAttendance(
            mutation: RehearsalAttendanceMutation
        ): RehearsalAssignmentDto? {
            calls += "attendance:${mutation.status}"
            attendanceMutation = mutation
            return attendanceResult?.copy(responseNote = mutation.note)
        }
    }
}
