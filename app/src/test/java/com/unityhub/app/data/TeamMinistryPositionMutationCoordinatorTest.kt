package com.unityhub.app.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TeamMinistryPositionMutationCoordinatorTest {

    @Test
    fun createUpdateAndDeleteInvalidateOnlyAfterEachSuccessfulWrite() = runBlocking {
        val trace = mutableListOf<String>()
        val invalidated = mutableListOf<String>()
        val gateway = FakeGateway(trace)
        val coordinator = TeamMinistryPositionMutationCoordinator(gateway) { organizationId ->
            trace += "invalidate:$organizationId"
            invalidated += organizationId
        }

        coordinator.create("org-a", "Vocalist")
        coordinator.update("org-a", "position-1", "Lead Vocalist")
        coordinator.delete("org-a", "position-1")

        assertEquals(
            listOf(
                "create:org-a:Vocalist", "invalidate:org-a",
                "update:org-a:position-1:Lead Vocalist", "invalidate:org-a",
                "delete:org-a:position-1", "invalidate:org-a"
            ),
            trace
        )
        assertEquals(listOf("org-a", "org-a", "org-a"), invalidated)
    }

    @Test
    fun failedWritePropagatesWithoutInvalidatingCommunitySnapshot() = runBlocking {
        val trace = mutableListOf<String>()
        val invalidated = mutableListOf<String>()
        val coordinator = TeamMinistryPositionMutationCoordinator(
            FakeGateway(trace, failOn = "update")
        ) { invalidated += it }

        val failure = runCatching {
            coordinator.update("org-a", "position-1", "Keys")
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertEquals("write rejected", failure?.message)
        assertEquals(listOf("update:org-a:position-1:Keys"), trace)
        assertTrue(invalidated.isEmpty())
    }

    @Test
    fun blankOrganizationIsRejectedBeforeGatewayOrInvalidation() = runBlocking {
        val trace = mutableListOf<String>()
        val invalidated = mutableListOf<String>()
        val coordinator = TeamMinistryPositionMutationCoordinator(FakeGateway(trace)) {
            invalidated += it
        }

        val failure = runCatching {
            coordinator.create(" ", "Vocalist")
        }.exceptionOrNull()

        assertTrue(failure is IllegalArgumentException)
        assertTrue(trace.isEmpty())
        assertTrue(invalidated.isEmpty())
    }

    @Test
    fun blankPositionIdIsRejectedBeforeUpdateOrDelete() = runBlocking {
        val trace = mutableListOf<String>()
        val invalidated = mutableListOf<String>()
        val coordinator = TeamMinistryPositionMutationCoordinator(FakeGateway(trace)) {
            invalidated += it
        }

        val updateFailure = runCatching {
            coordinator.update("org-a", " ", "Keys")
        }.exceptionOrNull()
        val deleteFailure = runCatching {
            coordinator.delete("org-a", "",)
        }.exceptionOrNull()

        assertTrue(updateFailure is IllegalArgumentException)
        assertTrue(deleteFailure is IllegalArgumentException)
        assertTrue(trace.isEmpty())
        assertTrue(invalidated.isEmpty())
    }

    private class FakeGateway(
        private val trace: MutableList<String>,
        private val failOn: String? = null
    ) : TeamMinistryPositionMutationGateway {
        override suspend fun create(organizationId: String, name: String) {
            record("create:$organizationId:$name", "create")
        }

        override suspend fun update(organizationId: String, positionId: String, name: String) {
            record("update:$organizationId:$positionId:$name", "update")
        }

        override suspend fun delete(organizationId: String, positionId: String) {
            record("delete:$organizationId:$positionId", "delete")
        }

        private fun record(value: String, operation: String) {
            trace += value
            if (failOn == operation) throw IllegalStateException("write rejected")
        }
    }
}
