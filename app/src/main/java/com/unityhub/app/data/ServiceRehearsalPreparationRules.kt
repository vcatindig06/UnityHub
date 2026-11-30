package com.unityhub.app.data

internal object ServiceRehearsalPreparationRules {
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
