package com.unityhub.app.ui

import com.unityhub.app.data.MemberMinistryPositionDto

internal object CommunityHubRules {
    fun coveredMemberIds(
        activeMemberIds: Set<String>,
        activePositionIds: Set<String>,
        assignments: Collection<MemberMinistryPositionDto>
    ): Set<String> = assignments.asSequence()
        .filter { it.memberId in activeMemberIds && it.positionId in activePositionIds }
        .map { it.memberId }
        .toSet()

    fun coveredPositionIds(
        activeMemberIds: Set<String>,
        activePositionIds: Set<String>,
        assignments: Collection<MemberMinistryPositionDto>
    ): Set<String> = assignments.asSequence()
        .filter { it.memberId in activeMemberIds && it.positionId in activePositionIds }
        .map { it.positionId }
        .toSet()
}
