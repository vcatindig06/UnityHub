package com.unityhub.app.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityMutationCacheInvalidatorTest {
    @Test
    fun organizationInvalidationMatchesOnlyThatOrganizationsSnapshots() {
        assertTrue(
            CommunitySnapshotCacheKeyRules.belongsToOrganization(
                "user-a:org-1_snapshot", "org-1"
            )
        )
        assertTrue(
            CommunitySnapshotCacheKeyRules.belongsToOrganization(
                "user-b:org-1_saved_at", "org-1"
            )
        )
        assertFalse(
            CommunitySnapshotCacheKeyRules.belongsToOrganization(
                "user-a:org-10_snapshot", "org-1"
            )
        )
        assertFalse(
            CommunitySnapshotCacheKeyRules.belongsToOrganization(
                "user-a:org-2_snapshot", "org-1"
            )
        )
    }

    @Test
    fun availabilityInvalidationMatchesOnlyTheExactUserAndOrganization() {
        assertTrue(
            CommunitySnapshotCacheKeyRules.belongsToUserOrganization(
                "user-a:org-1:2026-12_snapshot", "user-a", "org-1"
            )
        )
        assertFalse(
            CommunitySnapshotCacheKeyRules.belongsToUserOrganization(
                "user-b:org-1:2026-12_snapshot", "user-a", "org-1"
            )
        )
        assertFalse(
            CommunitySnapshotCacheKeyRules.belongsToUserOrganization(
                "user-a:org-10:2026-12_snapshot", "user-a", "org-1"
            )
        )
    }

    @Test
    fun invalidatorDispatchesOnlyNonBlankScopedChanges() {
        val churchOrganizations = mutableListOf<String>()
        val eventOrganizations = mutableListOf<String>()
        val availabilityScopes = mutableListOf<Pair<String, String>>()
        val invalidator = CommunityMutationCacheInvalidator(
            invalidateChurchSnapshots = churchOrganizations::add,
            invalidateEventSnapshots = eventOrganizations::add,
            invalidateAvailabilitySnapshots = { userId, organizationId ->
                availabilityScopes += userId to organizationId
            }
        )

        invalidator.churchChanged("org-1")
        invalidator.churchChanged(" ")
        invalidator.eventsChanged("org-2")
        invalidator.eventsChanged("")
        invalidator.availabilityChanged("user-a", "org-1")
        invalidator.availabilityChanged("", "org-1")
        invalidator.availabilityChanged("user-a", "")

        assertEquals(listOf("org-1"), churchOrganizations)
        assertEquals(listOf("org-2"), eventOrganizations)
        assertEquals(listOf("user-a" to "org-1"), availabilityScopes)
    }

    @Test
    fun invalidationRunsAfterTheFakeBackendWriteSucceeds() = runBlocking {
        val trace = mutableListOf<String>()
        val gateway = FakeMutationGateway(trace, shouldFail = false)

        val result = runMutationAndInvalidate(
            mutation = { gateway.save() },
            afterSuccess = { trace += "cache-invalidated" }
        )

        assertEquals("event-1", result)
        assertEquals(listOf("write-started", "write-committed", "cache-invalidated"), trace)
    }

    @Test
    fun failedFakeBackendWriteDoesNotInvalidateTheCache() = runBlocking {
        val trace = mutableListOf<String>()
        val gateway = FakeMutationGateway(trace, shouldFail = true)

        try {
            runMutationAndInvalidate(
                mutation = { gateway.save() },
                afterSuccess = { trace += "cache-invalidated" }
            )
            throw AssertionError("Expected the fake write to fail.")
        } catch (expected: IllegalStateException) {
            assertEquals("write rejected", expected.message)
        }

        assertEquals(listOf("write-started"), trace)
    }

    private class FakeMutationGateway(
        private val trace: MutableList<String>,
        private val shouldFail: Boolean
    ) {
        suspend fun save(): String {
            trace += "write-started"
            if (shouldFail) throw IllegalStateException("write rejected")
            trace += "write-committed"
            return "event-1"
        }
    }
}
