package com.unityhub.app.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServicePlanningMutationCoordinatorTest {
    @Test
    fun acknowledgedServiceCreateReturnsExactRowAndInvalidatesOrganizationSnapshots() = runBlocking {
        val gateway = FakeServicePlanGateway()
        val invalidations = mutableListOf<String>()
        val created = servicePlanCoordinator(gateway, invalidations).createPlan(newService())

        assertEquals("service-1", created.id)
        assertEquals(listOf("create"), gateway.calls)
        assertEquals(listOf("org-1"), invalidations)
    }

    @Test
    fun serviceCreateWithoutReturnedRowFailsWithoutInvalidation() = runBlocking {
        val gateway = FakeServicePlanGateway().apply { createResult = null }
        val invalidations = mutableListOf<String>()
        val failure = runCatching {
            servicePlanCoordinator(gateway, invalidations).createPlan(newService())
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertEquals(listOf("create"), gateway.calls)
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun serviceUpdateAndStatusRequireAcknowledgedRows() = runBlocking {
        val gateway = FakeServicePlanGateway()
        val invalidations = mutableListOf<String>()
        val subject = servicePlanCoordinator(gateway, invalidations)

        subject.updatePlan(planUpdate())
        subject.updateStatus("service-1", "org-1", "published")

        assertEquals(listOf("update", "status:published"), gateway.calls)
        assertEquals(listOf("org-1", "org-1"), invalidations)
    }

    @Test
    fun zeroRowServiceUpdateOrStatusDoesNotInvalidate() = runBlocking {
        val gateway = FakeServicePlanGateway().apply { affectedRows = 0 }
        val invalidations = mutableListOf<String>()
        val subject = servicePlanCoordinator(gateway, invalidations)

        val updateFailure = runCatching { subject.updatePlan(planUpdate()) }.exceptionOrNull()
        val statusFailure = runCatching {
            subject.updateStatus("service-1", "org-1", "cancelled")
        }.exceptionOrNull()

        assertTrue(updateFailure is IllegalStateException)
        assertTrue(statusFailure is IllegalStateException)
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun batchRunSheetInsertRequiresEveryExpectedRowAndInvalidatesOnPartialCommit() = runBlocking {
        val gateway = FakeServicePlanGateway().apply { batchRows = 1 }
        val invalidations = mutableListOf<String>()
        val failure = runCatching {
            servicePlanCoordinator(gateway, invalidations).insertItems(
                "org-1", "service-1", listOf(newItem("one"), newItem("two"))
            )
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertEquals(listOf("insert:2"), gateway.calls)
        assertEquals(listOf("org-1"), invalidations)
    }

    @Test
    fun zeroRowRunSheetInsertDoesNotInvalidateAndRejectsCrossOrganizationItems() = runBlocking {
        val gateway = FakeServicePlanGateway().apply { batchRows = 0 }
        val invalidations = mutableListOf<String>()
        val subject = servicePlanCoordinator(gateway, invalidations)

        val zeroRows = runCatching {
            subject.insertItems("org-1", "service-1", listOf(newItem("one")))
        }.exceptionOrNull()
        val foreign = runCatching {
            subject.insertItems(
                "org-1", "service-1",
                listOf(newItem("foreign").copy(organizationId = "org-2"))
            )
        }.exceptionOrNull()

        assertTrue(zeroRows is IllegalStateException)
        assertTrue(foreign is IllegalArgumentException)
        assertEquals(listOf("insert:1"), gateway.calls)
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun itemNotesDurationAndDeleteInvalidateOnlyAfterAcknowledgement() = runBlocking {
        val gateway = FakeServicePlanGateway()
        val invalidations = mutableListOf<String>()
        val subject = servicePlanCoordinator(gateway, invalidations)
        val identity = itemIdentity()

        subject.updateItemNotes(identity, "Updated notes")
        subject.updateItemDuration(identity, 4)
        subject.removeItem(identity)

        assertEquals(listOf("notes", "duration:4", "delete"), gateway.calls)
        assertEquals(listOf("org-1", "org-1", "org-1"), invalidations)
    }

    @Test
    fun itemUpdateOrDeleteWithZeroRowsDoesNotInvalidate() = runBlocking {
        val gateway = FakeServicePlanGateway().apply { affectedRows = 0 }
        val invalidations = mutableListOf<String>()
        val subject = servicePlanCoordinator(gateway, invalidations)
        val identity = itemIdentity()

        val notesFailure = runCatching {
            subject.updateItemNotes(identity, "Notes")
        }.exceptionOrNull()
        val durationFailure = runCatching {
            subject.updateItemDuration(identity, null)
        }.exceptionOrNull()
        val deleteFailure = runCatching { subject.removeItem(identity) }.exceptionOrNull()

        assertTrue(notesFailure is IllegalStateException)
        assertTrue(durationFailure is IllegalStateException)
        assertTrue(deleteFailure is IllegalStateException)
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun successfulReorderAcknowledgesBothWritesBeforeInvalidation() = runBlocking {
        val gateway = FakeServicePlanGateway()
        val invalidations = mutableListOf<String>()
        servicePlanCoordinator(gateway, invalidations).moveItems(
            serviceItem("item-1", 0),
            serviceItem("item-2", 1),
            "service-1",
            "org-1"
        )

        assertEquals(listOf("order:item-1:1", "order:item-2:0"), gateway.calls)
        assertEquals(listOf("org-1"), invalidations)
    }

    @Test
    fun failedSecondReorderWriteInvalidatesPartialChangeBeforeFailing() = runBlocking {
        val gateway = FakeServicePlanGateway().apply {
            orderResults = ArrayDeque(listOf(1, 0))
        }
        val invalidations = mutableListOf<String>()
        val failure = runCatching {
            servicePlanCoordinator(gateway, invalidations).moveItems(
                serviceItem("item-1", 0),
                serviceItem("item-2", 1),
                "service-1",
                "org-1"
            )
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertEquals(listOf("order:item-1:1", "order:item-2:0"), gateway.calls)
        assertEquals(listOf("org-1"), invalidations)
    }

    @Test
    fun failedFirstReorderWriteDoesNotInvalidate() = runBlocking {
        val gateway = FakeServicePlanGateway().apply {
            orderResults = ArrayDeque(listOf(0, 1))
        }
        val invalidations = mutableListOf<String>()
        val failure = runCatching {
            servicePlanCoordinator(gateway, invalidations).moveItems(
                serviceItem("item-1", 0),
                serviceItem("item-2", 1),
                "service-1",
                "org-1"
            )
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertEquals(listOf("order:item-1:1"), gateway.calls)
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun assignmentCreateRequiresAValidReturnedRow() = runBlocking {
        val gateway = FakeAssignmentGateway()
        val invalidations = mutableListOf<String>()
        assignmentCoordinator(gateway, invalidations).assignMember(newAssignment())

        assertEquals(listOf("assign"), gateway.calls)
        assertEquals("Electric Guitar", gateway.assignmentResult?.roleLabel)
        assertEquals(listOf("org-1"), invalidations)
    }

    @Test
    fun assignmentCreateWithoutReturnedRowFailsWithoutInvalidation() = runBlocking {
        val gateway = FakeAssignmentGateway().apply { assignmentResult = null }
        val invalidations = mutableListOf<String>()
        val failure = runCatching {
            assignmentCoordinator(gateway, invalidations).assignMember(newAssignment())
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun assignmentResponseNormalizesNotesAndInvalidatesAfterMatchingReturnedRow() = runBlocking {
        val gateway = FakeAssignmentGateway()
        val invalidations = mutableListOf<String>()
        val saved = assignmentCoordinator(gateway, invalidations).respond(
            responseMutation(note = "  I have a schedule conflict.  ")
        )

        assertTrue(saved)
        assertEquals("I have a schedule conflict.", gateway.responseMutation?.responseNote)
        assertEquals(listOf("org-1"), invalidations)
    }

    @Test
    fun unmatchedAssignmentResponseReturnsFalseWithoutInvalidation() = runBlocking {
        val gateway = FakeAssignmentGateway().apply {
            responseResult = assignment().copy(responseStatus = "pending")
        }
        val invalidations = mutableListOf<String>()
        val saved = assignmentCoordinator(gateway, invalidations).respond(responseMutation())

        assertFalse(saved)
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun assignmentRemovalRequiresAnAcknowledgedRow() = runBlocking {
        val gateway = FakeAssignmentGateway().apply { removeRows = 0 }
        val invalidations = mutableListOf<String>()
        val failure = runCatching {
            assignmentCoordinator(gateway, invalidations).removeAssignment("assignment-1", "org-1")
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertTrue(invalidations.isEmpty())
    }

    private fun servicePlanCoordinator(
        gateway: FakeServicePlanGateway,
        invalidations: MutableList<String>
    ) = ServicePlanMutationCoordinator(gateway, invalidations::add)

    private fun assignmentCoordinator(
        gateway: FakeAssignmentGateway,
        invalidations: MutableList<String>
    ) = ServiceAssignmentMutationCoordinator(gateway, invalidations::add)

    private fun newService() = NewServicePlan(
        organizationId = "org-1",
        title = "Sunday Worship",
        serviceDate = "2026-12-13",
        startTime = "09:00:00",
        notes = "",
        createdBy = "user-1"
    )

    private fun planUpdate() = ServicePlanUpdateMutation(
        planId = "service-1",
        organizationId = "org-1",
        title = "Sunday Worship",
        serviceDate = "2026-12-13",
        startTime = "09:00:00",
        notes = ""
    )

    private fun newItem(id: String) = NewServicePlanItem(
        organizationId = "org-1",
        servicePlanId = "service-1",
        songId = id,
        title = "Song $id",
        itemType = "song",
        chordproSnapshot = "[G]Worthy",
        itemOrder = 0,
        durationMinutes = null,
        notes = ""
    )

    private fun itemIdentity() = ServicePlanItemMutationIdentity(
        itemId = "item-1",
        planId = "service-1",
        organizationId = "org-1"
    )

    private fun serviceItem(id: String, order: Int) = ServicePlanItemDto(
        id = id,
        organizationId = "org-1",
        servicePlanId = "service-1",
        songId = null,
        title = id,
        itemType = "song",
        chordproSnapshot = "",
        itemOrder = order,
        durationMinutes = null,
        notes = "",
        createdAt = "2026-12-01T00:00:00Z"
    )

    private fun newAssignment() = NewServiceAssignment(
        organizationId = "org-1",
        servicePlanId = "service-1",
        memberId = "member-1",
        roleLabel = "  Electric Guitar  ",
        assignedBy = "user-1"
    )

    private fun assignment() = ServiceAssignmentDto(
        id = "assignment-1",
        organizationId = "org-1",
        servicePlanId = "service-1",
        memberId = "member-1",
        roleLabel = "Electric Guitar",
        responseStatus = "declined",
        responseNote = "I have a schedule conflict.",
        assignedBy = "user-1",
        respondedAt = "2026-12-06T00:00:00Z",
        createdAt = "2026-12-01T00:00:00Z"
    )

    private fun responseMutation(note: String = "I have a schedule conflict.") =
        ServiceAssignmentResponseMutation(
            assignmentId = "assignment-1",
            organizationId = "org-1",
            memberId = "member-1",
            response = "declined",
            responseNote = note,
            respondedAt = "2026-12-06T00:00:00Z"
        )

    private class FakeServicePlanGateway : ServicePlanMutationGateway {
        val calls = mutableListOf<String>()
        var affectedRows = 1
        var batchRows = 2
        var createResult: ServicePlanDto? = servicePlan()
        var orderResults = ArrayDeque(listOf(1, 1))

        override suspend fun createPlan(mutation: NewServicePlan): ServicePlanDto? {
            calls += "create"
            return createResult
        }

        override suspend fun updatePlan(mutation: ServicePlanUpdateMutation): Int {
            calls += "update"
            return affectedRows
        }

        override suspend fun updateStatus(planId: String, organizationId: String, status: String): Int {
            calls += "status:$status"
            return affectedRows
        }

        override suspend fun insertItems(items: List<NewServicePlanItem>): Int {
            calls += "insert:${items.size}"
            return batchRows
        }

        override suspend fun updateItemNotes(identity: ServicePlanItemMutationIdentity, notes: String): Int {
            calls += "notes"
            return affectedRows
        }

        override suspend fun updateItemDuration(
            identity: ServicePlanItemMutationIdentity,
            durationMinutes: Int?
        ): Int {
            calls += "duration:$durationMinutes"
            return affectedRows
        }

        override suspend fun deleteItem(identity: ServicePlanItemMutationIdentity): Int {
            calls += "delete"
            return affectedRows
        }

        override suspend fun updateItemOrder(
            identity: ServicePlanItemMutationIdentity,
            itemOrder: Int
        ): Int {
            calls += "order:${identity.itemId}:$itemOrder"
            return if (orderResults.isEmpty()) 1 else orderResults.removeFirst()
        }

        private fun servicePlan() = ServicePlanDto(
            id = "service-1",
            organizationId = "org-1",
            title = "Sunday Worship",
            serviceDate = "2026-12-13",
            startTime = "09:00:00",
            notes = "",
            status = "draft",
            createdBy = "user-1",
            createdAt = "2026-12-01T00:00:00Z",
            updatedAt = "2026-12-01T00:00:00Z"
        )
    }

    private class FakeAssignmentGateway : ServiceAssignmentMutationGateway {
        val calls = mutableListOf<String>()
        var assignmentResult: ServiceAssignmentDto? = assignmentDto()
        var responseResult: ServiceAssignmentDto? = assignmentDto()
        var responseMutation: ServiceAssignmentResponseMutation? = null
        var removeRows = 1

        private fun assignmentDto() = ServiceAssignmentDto(
            id = "assignment-1",
            organizationId = "org-1",
            servicePlanId = "service-1",
            memberId = "member-1",
            roleLabel = "Electric Guitar",
            responseStatus = "declined",
            responseNote = "I have a schedule conflict.",
            assignedBy = "user-1",
            respondedAt = "2026-12-06T00:00:00Z",
            createdAt = "2026-12-01T00:00:00Z"
        )

        override suspend fun assignMember(mutation: NewServiceAssignment): ServiceAssignmentDto? {
            calls += "assign"
            return assignmentResult
        }

        override suspend fun respond(mutation: ServiceAssignmentResponseMutation): ServiceAssignmentDto? {
            calls += "respond"
            responseMutation = mutation
            return responseResult
        }

        override suspend fun removeAssignment(assignmentId: String, organizationId: String): Int {
            calls += "remove"
            return removeRows
        }
    }
}
