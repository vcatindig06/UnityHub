package com.unityhub.app.data

internal data class ServiceRehearsalRosterSummary(
    val invited: Int,
    val available: Int,
    val unavailable: Int,
    val attended: Int,
    val absent: Int,
    val awaiting: Int
)

internal object ServiceRehearsalPreparationRules {
    fun summarizeRoster(assignments: List<RehearsalAssignmentDto>): ServiceRehearsalRosterSummary {
        val available = assignments.count { it.responseStatus == "available" }
        val unavailable = assignments.count { it.responseStatus == "unavailable" }
        val attended = assignments.count { it.responseStatus == "attended" }
        val absent = assignments.count { it.responseStatus == "absent" }
        val awaiting = assignments.size - available - unavailable - attended - absent
        return ServiceRehearsalRosterSummary(
            invited = assignments.size,
            available = available,
            unavailable = unavailable,
            attended = attended,
            absent = absent,
            awaiting = awaiting
        )
    }

    fun linkedToService(
        rehearsals: List<RehearsalDto>,
        organizationId: String,
        servicePlanId: String
    ): List<RehearsalDto> {
        require(organizationId.isNotBlank() && servicePlanId.isNotBlank())
        return rehearsals
            .filter {
                it.organizationId == organizationId && it.servicePlanId == servicePlanId
            }
            .sortedWith(
                compareBy<RehearsalDto> { it.rehearsalDate }
                    .thenBy { it.startTime }
                    .thenBy { it.title.lowercase() }
            )
    }
}
