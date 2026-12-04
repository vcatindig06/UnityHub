package com.unityhub.app.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TeamAccessMutationCoordinatorTest {
    @Test
    fun roleChangeAndMemberRemovalInvalidateCommunityAndAccessAfterSuccess() = runBlocking {
        val trace = mutableListOf<String>()
        val coordinator = coordinator(FakeGateway(trace), trace)

        coordinator.changeMemberRole("org-1", "member-1", "song_editor")
        coordinator.removeMember("org-1", "member-2")

        assertEquals(
            listOf(
                "role:member-1:song_editor", "community:org-1", "access:org-1",
                "remove:member-2", "community:org-1", "access:org-1"
            ),
            trace
        )
    }

    @Test
    fun ownershipTransferInvalidatesOwnershipAndAccessOnlyAfterSuccess() = runBlocking {
        val trace = mutableListOf<String>()
        val coordinator = coordinator(FakeGateway(trace), trace)

        coordinator.transferOwnership("org-1", "user-2")

        assertEquals(
            listOf("transfer:org-1:user-2", "ownership:org-1", "access:org-1"),
            trace
        )
    }

    @Test
    fun positionAssignmentAndRemovalInvalidateOnlyAfterGatewaySuccess() = runBlocking {
        val trace = mutableListOf<String>()
        val coordinator = coordinator(FakeGateway(trace), trace)

        coordinator.assignPosition("org-1", "member-1", "position-1", "user-1")
        coordinator.removePosition("org-1", "member-1", "position-1")

        assertEquals(
            listOf(
                "assign:org-1:member-1:position-1:user-1", "community:org-1",
                "unassign:org-1:member-1:position-1", "community:org-1"
            ),
            trace
        )
    }

    @Test
    fun failedWriteDoesNotInvalidateAnySnapshotOrPermissionCache() = runBlocking {
        val trace = mutableListOf<String>()
        val coordinator = coordinator(FakeGateway(trace, fail = true), trace)

        val failure = runCatching {
            coordinator.changeMemberRole("org-1", "member-1", "team_member")
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertEquals(listOf("role:member-1:team_member"), trace)
    }

    @Test
    fun invalidIdentityIsRejectedBeforeGatewayOrInvalidation() = runBlocking {
        val trace = mutableListOf<String>()
        val coordinator = coordinator(FakeGateway(trace), trace)

        val failures = listOf(
            runCatching { coordinator.changeMemberRole("", "member-1", "team_member") }.exceptionOrNull(),
            runCatching { coordinator.removeMember("org-1", " ") }.exceptionOrNull(),
            runCatching { coordinator.transferOwnership("org-1", " ") }.exceptionOrNull(),
            runCatching { coordinator.assignPosition("org-1", "member-1", "", "user-1") }.exceptionOrNull(),
            runCatching { coordinator.removePosition("org-1", "", "position-1") }.exceptionOrNull()
        )

        assertTrue(failures.all { it is IllegalArgumentException })
        assertTrue(trace.isEmpty())
    }

    private fun coordinator(
        gateway: TeamAccessMutationGateway,
        trace: MutableList<String>
    ) = TeamAccessMutationCoordinator(
        gateway = gateway,
        invalidateCommunity = { trace += "community:$it" },
        invalidateAccess = { trace += "access:$it" },
        invalidateOwnership = { trace += "ownership:$it" }
    )

    private class FakeGateway(
        private val trace: MutableList<String>,
        private val fail: Boolean = false
    ) : TeamAccessMutationGateway {
        override suspend fun changeMemberRole(memberId: String, newRole: String) =
            record("role:$memberId:$newRole")

        override suspend fun removeMember(memberId: String) = record("remove:$memberId")

        override suspend fun transferOwnership(organizationId: String, newOwnerUserId: String) =
            record("transfer:$organizationId:$newOwnerUserId")

        override suspend fun assignPosition(
            organizationId: String,
            memberId: String,
            positionId: String,
            assignedBy: String
        ) = record("assign:$organizationId:$memberId:$positionId:$assignedBy")

        override suspend fun removePosition(
            organizationId: String,
            memberId: String,
            positionId: String
        ) = record("unassign:$organizationId:$memberId:$positionId")

        private fun record(operation: String) {
            trace += operation
            if (fail) throw IllegalStateException("write rejected")
        }
    }
}
