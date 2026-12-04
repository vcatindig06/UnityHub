package com.unityhub.app.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityAvailabilityMutationCoordinatorTest {
    @Test
    fun successfulBlockAndExceptionWritesInvalidateOnlyAfterCommit() = runBlocking {
        val trace = mutableListOf<String>()
        val coordinator = coordinator(FakeGateway(trace), trace)

        coordinator.createBlock(blockMutation())
        coordinator.updateBlock(blockMutation(blockId = "block-1"))
        coordinator.saveException(AvailabilityExceptionMutation(
            "org-1", "user-1", "block-1", "2026-12-10", "skip"
        ))
        coordinator.deleteBlock("org-1", "block-1", "user-1")

        assertEquals(listOf(
            "create:org-1:user-1", "invalidate:user-1:org-1",
            "update:org-1:block-1:user-1", "invalidate:user-1:org-1",
            "exception:org-1:block-1:skip", "invalidate:user-1:org-1",
            "delete:org-1:block-1:user-1", "invalidate:user-1:org-1"
        ), trace)
    }

    @Test
    fun createAndExceptionZeroRowAcknowledgementsDoNotInvalidate() = runBlocking {
        for (operation in listOf("create", "exception")) {
            val trace = mutableListOf<String>()
            val coordinator = coordinator(FakeGateway(trace, failOperation = operation), trace)
            val failure = runCatching {
                if (operation == "create") coordinator.createBlock(blockMutation())
                else coordinator.saveException(
                    AvailabilityExceptionMutation("org-1", "user-1", "block-1", "2026-12-10", "skip")
                )
            }.exceptionOrNull()
            assertTrue(failure is IllegalStateException)
            assertEquals(1, trace.size)
            assertTrue(trace.single().startsWith(if (operation == "create") "create:" else "exception:"))
        }
    }

    @Test
    fun failedOrZeroRowUpdateDoesNotInvalidateAvailabilitySnapshot() = runBlocking {
        val trace = mutableListOf<String>()
        val coordinator = coordinator(FakeGateway(trace, failOperation = "update"), trace)
        val failure = runCatching {
            coordinator.updateBlock(blockMutation(blockId = "block-1"))
        }.exceptionOrNull()
        assertTrue(failure is IllegalStateException)
        assertEquals(listOf("update:org-1:block-1:user-1"), trace)
    }

    @Test
    fun invalidIdentityAndReplacementRangeAreRejectedBeforeGateway() = runBlocking {
        val trace = mutableListOf<String>()
        val coordinator = coordinator(FakeGateway(trace), trace)
        val failures = listOf(
            runCatching { coordinator.createBlock(blockMutation(organizationId = "")) }.exceptionOrNull(),
            runCatching { coordinator.deleteBlock("org-1", "", "user-1") }.exceptionOrNull(),
            runCatching {
                coordinator.saveException(AvailabilityExceptionMutation(
                    "org-1", "user-1", "block-1", "2026-12-10", "replace",
                    "2026-12-10T12:00:00Z", "2026-12-10T11:00:00Z"
                ))
            }.exceptionOrNull()
        )
        assertTrue(failures.all { it is IllegalArgumentException })
        assertTrue(trace.isEmpty())
    }

    private fun blockMutation(organizationId: String = "org-1", blockId: String? = null) =
        AvailabilityBlockMutation(
            organizationId = organizationId, userId = "user-1", blockId = blockId,
            title = "Unavailable", status = "unavailable",
            startsAt = "2026-12-10T09:00:00Z", endsAt = "2026-12-10T10:00:00Z",
            allDay = false, timeZone = "Asia/Manila", visibility = "private"
        )

    private fun coordinator(gateway: CommunityAvailabilityMutationGateway, trace: MutableList<String>) =
        CommunityAvailabilityMutationCoordinator(gateway) { userId, organizationId ->
            trace += "invalidate:$userId:$organizationId"
        }

    private class FakeGateway(
        private val trace: MutableList<String>,
        private val failOperation: String? = null
    ) : CommunityAvailabilityMutationGateway {
        override suspend fun createBlock(mutation: AvailabilityBlockMutation) =
            record("create:${mutation.organizationId}:${mutation.userId}", "create")
        override suspend fun updateBlock(mutation: AvailabilityBlockMutation) =
            record("update:${mutation.organizationId}:${mutation.blockId}:${mutation.userId}", "update")
        override suspend fun deleteBlock(organizationId: String, blockId: String, userId: String) =
            record("delete:$organizationId:$blockId:$userId", "delete")
        override suspend fun saveException(mutation: AvailabilityExceptionMutation) =
            record("exception:${mutation.organizationId}:${mutation.blockId}:${mutation.exceptionType}", "exception")
        private fun record(value: String, operation: String) {
            trace += value
            if (failOperation == operation) throw IllegalStateException("backend returned no affected rows")
        }
    }
}