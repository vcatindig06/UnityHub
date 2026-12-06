package com.unityhub.app.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
data class RehearsalDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    val title: String,
    @SerialName("rehearsal_date") val rehearsalDate: String,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String? = null,
    val location: String = "",
    val notes: String = "",
    val status: String = "scheduled",
    @SerialName("service_plan_id") val servicePlanId: String? = null,
    @SerialName("created_by") val createdBy: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String
)

@Serializable
data class RehearsalAssignmentDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("rehearsal_id") val rehearsalId: String,
    @SerialName("member_id") val memberId: String,
    @SerialName("response_status") val responseStatus: String,
    @SerialName("response_note") val responseNote: String = "",
    @SerialName("assigned_by") val assignedBy: String,
    @SerialName("responded_at") val respondedAt: String? = null,
    @SerialName("created_at") val createdAt: String
)

data class RehearsalAttendanceSnapshot(
    val rehearsal: RehearsalDto,
    val assignments: List<RehearsalAssignmentDto>
)

@Serializable
internal data class NewRehearsal(
    @SerialName("organization_id") val organizationId: String,
    val title: String,
    @SerialName("rehearsal_date") val rehearsalDate: String,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String?,
    val location: String,
    val notes: String,
    @SerialName("service_plan_id") val servicePlanId: String?,
    @SerialName("created_by") val createdBy: String
)

@Serializable
internal data class NewRehearsalAssignment(
    @SerialName("organization_id") val organizationId: String,
    @SerialName("rehearsal_id") val rehearsalId: String,
    @SerialName("member_id") val memberId: String,
    @SerialName("assigned_by") val assignedBy: String
)

class RehearsalRepository(private val client: SupabaseClient) {

    private val teamRepository = ServiceAssignmentRepository(client)

    private val mutationCoordinator = RehearsalMutationCoordinator(
        gateway = object : RehearsalMutationGateway {
            override suspend fun createRehearsal(mutation: NewRehearsal): RehearsalDto? =
                client.from("rehearsals").insert(mutation) { select() }
                    .decodeList<RehearsalDto>().singleOrNull()

            override suspend fun updateRehearsal(mutation: RehearsalUpdateMutation): Int =
                client.from("rehearsals").update({
                    set("title", mutation.title)
                    set("rehearsal_date", mutation.rehearsalDate)
                    set("start_time", mutation.startTime)
                    set("end_time", mutation.endTime)
                    set("location", mutation.location)
                    set("notes", mutation.notes)
                    set("service_plan_id", mutation.servicePlanId)
                    set("updated_at", Instant.now().toString())
                }) {
                    select()
                    filter {
                        eq("id", mutation.rehearsalId)
                        eq("organization_id", mutation.organizationId)
                    }
                }.decodeList<RehearsalDto>().size

            override suspend fun updateStatus(
                rehearsalId: String,
                organizationId: String,
                status: String
            ): Int =
                client.from("rehearsals").update({
                    set("status", status)
                    set("updated_at", Instant.now().toString())
                }) {
                    select()
                    filter {
                        eq("id", rehearsalId)
                        eq("organization_id", organizationId)
                    }
                }.decodeList<RehearsalDto>().size

            override suspend fun deleteRehearsal(rehearsalId: String, organizationId: String): Int =
                client.from("rehearsals").delete {
                    select()
                    filter {
                        eq("id", rehearsalId)
                        eq("organization_id", organizationId)
                    }
                }.decodeList<RehearsalDto>().size

            override suspend fun insertAssignments(assignments: List<NewRehearsalAssignment>): Int =
                client.from("rehearsal_assignments").insert(assignments) { select() }
                    .decodeList<RehearsalAssignmentDto>().size

            override suspend fun deleteAssignment(assignmentId: String, organizationId: String): Int =
                client.from("rehearsal_assignments").delete {
                    select()
                    filter {
                        eq("id", assignmentId)
                        eq("organization_id", organizationId)
                    }
                }.decodeList<RehearsalAssignmentDto>().size

            override suspend fun updateAvailabilityResponse(
                mutation: RehearsalAvailabilityResponseMutation
            ): RehearsalAssignmentDto? =
                client.from("rehearsal_assignments").update({
                    set("response_status", mutation.response)
                    set("response_note", "")
                    set("responded_at", mutation.respondedAt)
                }) {
                    select()
                    filter {
                        eq("id", mutation.assignmentId)
                        eq("rehearsal_id", mutation.rehearsalId)
                        eq("organization_id", mutation.organizationId)
                        eq("member_id", mutation.memberId)
                    }
                }.decodeList<RehearsalAssignmentDto>().singleOrNull()

            override suspend fun markAttendance(
                mutation: RehearsalAttendanceMutation
            ): RehearsalAssignmentDto? =
                client.from("rehearsal_assignments").update({
                    set("response_status", mutation.status)
                    set("response_note", mutation.note)
                    set("responded_at", mutation.respondedAt)
                }) {
                    select()
                    filter {
                        eq("id", mutation.assignmentId)
                        eq("organization_id", mutation.organizationId)
                    }
                }.decodeList<RehearsalAssignmentDto>().singleOrNull()
        },
        invalidateSnapshots = ::invalidateRehearsalSnapshots
    )


    suspend fun loadRehearsals(organizationId: String): List<RehearsalDto> {
        require(organizationId.isNotBlank())
        return client.from("rehearsals").select {
            filter { eq("organization_id", organizationId) }
        }.decodeList<RehearsalDto>()
            .sortedWith(compareBy<RehearsalDto> { it.rehearsalDate }
                .thenBy { it.startTime }
                .thenBy { it.title.lowercase() })
    }

    suspend fun loadAssignments(
        rehearsalId: String,
        organizationId: String
    ): List<RehearsalAssignmentDto> =
        client.from("rehearsal_assignments").select {
            filter {
                eq("rehearsal_id", rehearsalId)
                eq("organization_id", organizationId)
            }
        }.decodeList<RehearsalAssignmentDto>()
            .sortedBy { it.createdAt }

    suspend fun loadAssignmentsForOrganization(
        organizationId: String
    ): List<RehearsalAssignmentDto> {
        require(organizationId.isNotBlank())
        return client.from("rehearsal_assignments").select {
            filter { eq("organization_id", organizationId) }
        }.decodeList<RehearsalAssignmentDto>()
            .sortedBy { it.createdAt }
    }

    /**
     * Loads attendance rosters for completed rehearsals in one organization-scoped
     * assignment query. Availability responses remain in the roster as unrecorded
     * attendance until a leader marks the member attended or absent.
     */
    suspend fun loadCompletedAttendance(
        organizationId: String
    ): List<RehearsalAttendanceSnapshot> {
        require(organizationId.isNotBlank())

        val completedRehearsals = loadRehearsals(organizationId)
            .filter { it.status == "completed" }
            .sortedWith(
                compareByDescending<RehearsalDto> { it.rehearsalDate }
                    .thenByDescending { it.startTime }
            )
        if (completedRehearsals.isEmpty()) return emptyList()

        val completedIds = completedRehearsals.map { it.id }.toSet()
        val assignmentsByRehearsal = client.from("rehearsal_assignments").select {
            filter { eq("organization_id", organizationId) }
        }.decodeList<RehearsalAssignmentDto>()
            .filter { it.rehearsalId in completedIds }
            .groupBy { it.rehearsalId }

        return completedRehearsals.map { rehearsal ->
            RehearsalAttendanceSnapshot(
                rehearsal = rehearsal,
                assignments = assignmentsByRehearsal[rehearsal.id].orEmpty()
            )
        }
    }

    suspend fun loadTeamMembers(organizationId: String): List<ServiceMemberOption> =
        teamRepository.loadTeamMembers(organizationId)

    suspend fun loadServicePlans(organizationId: String): List<ServicePlanDto> =
        ServicePlanRepository(client).loadPlans(organizationId)

    suspend fun loadServicePlanItems(planId: String, organizationId: String): List<ServicePlanItemDto> {
        require(planId.isNotBlank() && organizationId.isNotBlank())
        return ServicePlanRepository(client).loadPlanItems(planId, organizationId)
    }

    suspend fun createRehearsal(
        organizationId: String,
        userId: String,
        title: String,
        date: String,
        startTime: String,
        endTime: String,
        location: String,
        notes: String,
        servicePlanId: String?,
        memberIds: Set<String>
    ): RehearsalDto {
        val normalizedStart = RehearsalRules.normalizeTime(startTime)
        val mutation = NewRehearsal(
            organizationId = organizationId,
            title = RehearsalRules.normalizeTitle(title),
            rehearsalDate = RehearsalRules.normalizeDate(date),
            startTime = normalizedStart,
            endTime = RehearsalRules.normalizeEndTime(normalizedStart, endTime),
            location = RehearsalRules.normalizeLocation(location),
            notes = RehearsalRules.normalizeNotes(notes),
            servicePlanId = servicePlanId?.takeIf(String::isNotBlank),
            createdBy = userId
        )
        return mutationCoordinator.createRehearsal(mutation, memberIds)
    }

    suspend fun updateRehearsal(
        rehearsalId: String,
        organizationId: String,
        userId: String,
        title: String,
        date: String,
        startTime: String,
        endTime: String,
        location: String,
        notes: String,
        servicePlanId: String?,
        memberIds: Set<String>
    ) {
        val normalizedStart = RehearsalRules.normalizeTime(startTime)
        val mutation = RehearsalUpdateMutation(
            rehearsalId = rehearsalId,
            organizationId = organizationId,
            title = RehearsalRules.normalizeTitle(title),
            rehearsalDate = RehearsalRules.normalizeDate(date),
            startTime = normalizedStart,
            endTime = RehearsalRules.normalizeEndTime(normalizedStart, endTime),
            location = RehearsalRules.normalizeLocation(location),
            notes = RehearsalRules.normalizeNotes(notes),
            servicePlanId = servicePlanId?.takeIf(String::isNotBlank)
        )
        val currentAssignments = loadAssignments(rehearsalId, organizationId)
        mutationCoordinator.updateRehearsal(
            mutation = mutation,
            currentAssignments = currentAssignments,
            selectedMemberIds = memberIds,
            assignedBy = userId
        )
    }

    suspend fun updateStatus(rehearsalId: String, organizationId: String, status: String) {
        mutationCoordinator.updateStatus(rehearsalId, organizationId, status)
    }

    suspend fun deleteRehearsal(rehearsalId: String, organizationId: String) {
        mutationCoordinator.deleteRehearsal(rehearsalId, organizationId)
    }

    suspend fun respond(
        assignmentId: String,
        rehearsalId: String,
        organizationId: String,
        memberId: String,
        response: String
    ): Boolean = mutationCoordinator.respond(
        RehearsalAvailabilityResponseMutation(
            assignmentId = assignmentId,
            rehearsalId = rehearsalId,
            organizationId = organizationId,
            memberId = memberId,
            response = response,
            respondedAt = Instant.now().toString()
        )
    )

    suspend fun markAttendance(
        assignmentId: String,
        organizationId: String,
        status: String,
        note: String = ""
    ) {
        mutationCoordinator.markAttendance(
            RehearsalAttendanceMutation(
                assignmentId = assignmentId,
                organizationId = organizationId,
                status = status,
                note = note,
                respondedAt = Instant.now().toString()
            )
        )
    }

}


private fun invalidateRehearsalSnapshots(organizationId: String) {
    WorkspacePageMemoryCache.invalidateOrganizationPages(
        organizationId,
        "home-services",
        "service-planning",
        "community-overview"
    )
}
