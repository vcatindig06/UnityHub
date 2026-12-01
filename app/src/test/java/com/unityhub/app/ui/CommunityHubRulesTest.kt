package com.unityhub.app.ui

import com.unityhub.app.data.MemberMinistryPositionDto
import org.junit.Assert.assertEquals
import org.junit.Test

class CommunityHubRulesTest {

    @Test
    fun coverageCountsOnlyActiveMembersAndPositions() {
        val assignments = listOf(
            MemberMinistryPositionDto("org", "member-1", "position-vocal"),
            MemberMinistryPositionDto("org", "member-2", "position-deleted"),
            MemberMinistryPositionDto("org", "member-removed", "position-keys"),
            MemberMinistryPositionDto("org", "member-1", "position-vocal")
        )

        val activeMembers = setOf("member-1", "member-2")
        val activePositions = setOf("position-vocal", "position-keys")

        assertEquals(
            setOf("member-1"),
            CommunityHubRules.coveredMemberIds(activeMembers, activePositions, assignments)
        )
        assertEquals(
            setOf("position-vocal"),
            CommunityHubRules.coveredPositionIds(activeMembers, activePositions, assignments)
        )
    }

    @Test
    fun coverageIsEmptyWhenThereAreNoActiveAssignments() {
        val assignments = listOf(
            MemberMinistryPositionDto("org", "old-member", "position-vocal"),
            MemberMinistryPositionDto("org", "member-1", "old-position")
        )

        assertEquals(
            emptySet<String>(),
            CommunityHubRules.coveredMemberIds(
                activeMemberIds = setOf("member-1"),
                activePositionIds = setOf("position-vocal"),
                assignments = assignments
            )
        )
        assertEquals(
            emptySet<String>(),
            CommunityHubRules.coveredPositionIds(
                activeMemberIds = setOf("member-1"),
                activePositionIds = setOf("position-vocal"),
                assignments = assignments
            )
        )
    }
}
