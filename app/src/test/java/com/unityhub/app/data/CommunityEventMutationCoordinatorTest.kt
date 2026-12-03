package com.unityhub.app.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityEventMutationCoordinatorTest {
    @Test
    fun successfulStatusWriteInvalidatesOnlyTheTargetOrganizationAfterCommit() = runBlocking {
        val trace = mutableListOf<String>()
        val invalidatedOrganizations = mutableListOf<String>()
        val gateway = FakeEventStatusGateway(trace, shouldFail = false)
        val coordinator = CommunityEventMutationCoordinator(
            gateway = gateway,
            cacheInvalidator = CommunityMutationCacheInvalidator(
                invalidateEventSnapshots = invalidatedOrganizations::add
            )
        )

        coordinator.updateStatus("org-1", "event-7", "published")

        assertEquals(listOf(Triple("org-1", "event-7", "published")), gateway.calls)
        assertEquals(listOf("write-started", "write-finished"), trace)
        assertEquals(listOf("org-1"), invalidatedOrganizations)
    }

    @Test
    fun failedStatusWritePropagatesAndDoesNotInvalidateSnapshots() = runBlocking {
        val trace = mutableListOf<String>()
        val invalidatedOrganizations = mutableListOf<String>()
        val gateway = FakeEventStatusGateway(trace, shouldFail = true)
        val coordinator = CommunityEventMutationCoordinator(
            gateway = gateway,
            cacheInvalidator = CommunityMutationCacheInvalidator(
                invalidateEventSnapshots = invalidatedOrganizations::add
            )
        )

        val failure = runCatching {
            coordinator.updateStatus("org-1", "event-7", "cancelled")
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertEquals("write rejected", failure?.message)
        assertEquals(listOf("write-started"), trace)
        assertTrue(invalidatedOrganizations.isEmpty())
    }

    @Test
    fun zeroRowStatusWriteIsRejectedAndDoesNotInvalidateSnapshots() = runBlocking {
        val trace = mutableListOf<String>()
        val invalidatedOrganizations = mutableListOf<String>()
        val coordinator = CommunityEventMutationCoordinator(
            gateway = FakeEventStatusGateway(
                trace = trace,
                shouldFail = false,
                affectedRows = 0
            ),
            cacheInvalidator = CommunityMutationCacheInvalidator(
                invalidateEventSnapshots = invalidatedOrganizations::add
            )
        )

        val failure = runCatching {
            coordinator.updateStatus("org-1", "event-7", "published")
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertTrue(failure?.message.orEmpty().contains("could not be updated"))
        assertEquals(listOf("write-started", "write-finished"), trace)
        assertTrue(invalidatedOrganizations.isEmpty())
    }

    @Test
    fun invalidStatusIsRejectedBeforeCallingGatewayOrInvalidating() = runBlocking {
        val trace = mutableListOf<String>()
        val invalidatedOrganizations = mutableListOf<String>()
        val coordinator = CommunityEventMutationCoordinator(
            gateway = FakeEventStatusGateway(trace, shouldFail = false),
            cacheInvalidator = CommunityMutationCacheInvalidator(
                invalidateEventSnapshots = invalidatedOrganizations::add
            )
        )

        val failure = runCatching {
            coordinator.updateStatus("org-1", "event-7", "pending")
        }.exceptionOrNull()

        assertTrue(failure is IllegalArgumentException)
        assertTrue(trace.isEmpty())
        assertTrue(invalidatedOrganizations.isEmpty())
    }

    @Test
    fun blankOrganizationDoesNotClearAnotherOrganizationSnapshot() = runBlocking {
        val trace = mutableListOf<String>()
        val invalidatedOrganizations = mutableListOf<String>()
        val coordinator = CommunityEventMutationCoordinator(
            gateway = FakeEventStatusGateway(trace, shouldFail = false),
            cacheInvalidator = CommunityMutationCacheInvalidator(
                invalidateEventSnapshots = invalidatedOrganizations::add
            )
        )

        coordinator.updateStatus("", "event-7", "completed")

        assertEquals(listOf("write-started", "write-committed"), trace)
        assertFalse(invalidatedOrganizations.contains(""))
    }

    private class FakeEventStatusGateway(
        private val trace: MutableList<String>,
        private val shouldFail: Boolean,
        private val affectedRows: Int = 1
    ) : CommunityEventStatusGateway {
        val calls = mutableListOf<Triple<String, String, String>>()

        override suspend fun updateStatus(organizationId: String, eventId: String, status: String): Int {
            calls += Triple(organizationId, eventId, status)
            trace += "write-started"
            if (shouldFail) throw IllegalStateException("write rejected")
            trace += "write-finished"
            return affectedRows
        }
    }
}
