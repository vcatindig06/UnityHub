package com.unityhub.app.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LeaveRequestMutationCoordinatorTest {
    @Test
    fun successfulLifecycleWritesInvalidateAfterGatewayAcknowledgement() = runBlocking {
        val trace = mutableListOf<String>()
        val coordinator = coordinator(FakeGateway(trace), trace)

        coordinator.createDraft(draft())
        coordinator.updateDraft(draft(requestId = "leave-1"))
        coordinator.submit("org-1", "leave-1", "user-1")
        coordinator.withdraw("org-1", "leave-1", "user-1")
        coordinator.review("org-1", "leave-2", "leader-1", "approved", "Confirmed")
        coordinator.deleteDraft("org-1", "leave-3", "user-1")

        assertEquals(
            listOf(
                "create:user-1", "invalidate:user-1:org-1",
                "update:leave-1", "invalidate:user-1:org-1",
                "submit:leave-1", "invalidate:user-1:org-1",
                "withdraw:leave-1", "invalidate:user-1:org-1",
                "review:leave-2:approved", "invalidate:user-2:org-1",
                "delete:leave-3", "invalidate:user-1:org-1"
            ), trace
        )
    }

    @Test
    fun failedOrUnaffectedMutationDoesNotInvalidateSnapshots() = runBlocking {
        val trace = mutableListOf<String>()
        val coordinator = coordinator(FakeGateway(trace, fail = true), trace)

        val failure = runCatching {
            coordinator.submit("org-1", "leave-1", "user-1")
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertEquals(listOf("submit:leave-1"), trace)
    }

    @Test
    fun invalidDraftAndTransitionInputsAreRejectedBeforeGateway() = runBlocking {
        val trace = mutableListOf<String>()
        val coordinator = coordinator(FakeGateway(trace), trace)

        val failures = listOf(
            runCatching { coordinator.createDraft(draft(organizationId = "")) }.exceptionOrNull(),
            runCatching { coordinator.createDraft(draft(reason = "", status = "pending")) }.exceptionOrNull(),
            runCatching {
                coordinator.createDraft(draft(partialStartTime = "15:00", partialEndTime = "14:00"))
            }.exceptionOrNull(),
            runCatching { coordinator.review("org-1", "leave-1", "leader-1", "pending", "") }.exceptionOrNull()
        )

        assertTrue(failures.all { it is IllegalArgumentException })
        assertTrue(trace.isEmpty())
    }

    private fun draft(
        organizationId: String = "org-1",
        requestId: String? = null,
        reason: String = "Family commitment",
        partialStartTime: String? = null,
        partialEndTime: String? = null,
        status: String = "draft"
    ) = LeaveRequestDraftMutation(
        organizationId = organizationId,
        userId = "user-1",
        requestId = requestId,
        leaveType = "personal",
        startsAt = "2026-12-10T09:00:00Z",
        endsAt = "2026-12-10T17:00:00Z",
        allDay = false,
        timeZone = "Asia/Manila",
        reason = reason,
        notes = "",
        handoffNotes = "",
        partialStartTime = partialStartTime,
        partialEndTime = partialEndTime,
        status = status
    )

    private fun coordinator(gateway: LeaveRequestMutationGateway, trace: MutableList<String>) =
        LeaveRequestMutationCoordinator(gateway) { userId, organizationId ->
            trace += "invalidate:$userId:$organizationId"
        }

    private class FakeGateway(
        private val trace: MutableList<String>,
        private val fail: Boolean = false
    ) : LeaveRequestMutationGateway {
        override suspend fun createDraft(mutation: LeaveRequestDraftMutation) =
            record("create:${mutation.userId}")
        override suspend fun updateDraft(mutation: LeaveRequestDraftMutation) =
            record("update:${mutation.requestId}")
        override suspend fun submit(organizationId: String, requestId: String, userId: String) =
            record("submit:$requestId")
        override suspend fun deleteDraft(organizationId: String, requestId: String, userId: String) =
            record("delete:$requestId")
        override suspend fun withdraw(organizationId: String, requestId: String, userId: String) =
            record("withdraw:$requestId")
        override suspend fun review(
            organizationId: String, requestId: String, reviewerId: String, status: String, reviewerNote: String
        ): String {
            record("review:$requestId:$status")
            return "user-2"
        }
        private fun record(operation: String) {
            trace += operation
            if (fail) throw IllegalStateException("write rejected or no rows affected")
        }
    }
}
