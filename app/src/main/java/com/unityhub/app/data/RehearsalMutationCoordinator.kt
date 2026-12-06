package com.unityhub.app.data

internal data class RehearsalUpdateMutation(
    val rehearsalId: String,
    val organizationId: String,
    val title: String,
    val rehearsalDate: String,
    val startTime: String,
    val endTime: String?,
    val location: String,
    val notes: String,
    val servicePlanId: String?
)

internal data class RehearsalAvailabilityResponseMutation(
    val assignmentId: String,
    val rehearsalId: String,
    val organizationId: String,
    val memberId: String,
    val response: String,
    val respondedAt: String
)

internal data class RehearsalAttendanceMutation(
    val assignmentId: String,
    val organizationId: String,
    val status: String,
    val note: String,
    val respondedAt: String
)

internal interface RehearsalMutationGateway {
    suspend fun createRehearsal(mutation: NewRehearsal): RehearsalDto?
    suspend fun updateRehearsal(mutation: RehearsalUpdateMutation): Int
    suspend fun updateStatus(rehearsalId: String, organizationId: String, status: String): Int
    suspend fun deleteRehearsal(rehearsalId: String, organizationId: String): Int
    suspend fun insertAssignments(assignments: List<NewRehearsalAssignment>): Int
    suspend fun deleteAssignment(assignmentId: String, organizationId: String): Int
    suspend fun updateAvailabilityResponse(mutation: RehearsalAvailabilityResponseMutation): RehearsalAssignmentDto?
    suspend fun markAttendance(mutation: RehearsalAttendanceMutation): RehearsalAssignmentDto?
}

/**
 * Rehearsal and roster mutations treat returned PostgREST rows as acknowledgement.
 * Cache invalidation is scoped to the active organization and never replaces RLS.
 */
internal class RehearsalMutationCoordinator(
    private val gateway: RehearsalMutationGateway,
    private val invalidateSnapshots: (String) -> Unit
) {
    suspend fun createRehearsal(
        mutation: NewRehearsal,
        memberIds: Set<String>
    ): RehearsalDto {
        validateNewRehearsal(mutation)
        val created = gateway.createRehearsal(mutation)
            ?: error("The rehearsal was not created. Check your permissions and try again.")
        verifyCreatedRehearsal(created, mutation)

        val selectedMembers = memberIds.filter(String::isNotBlank).distinct()
        if (selectedMembers.isNotEmpty()) {
            val assignments = selectedMembers.map { memberId ->
                NewRehearsalAssignment(
                    organizationId = mutation.organizationId,
                    rehearsalId = created.id,
                    memberId = memberId,
                    assignedBy = mutation.createdBy
                )
            }
            try {
                val inserted = gateway.insertAssignments(assignments)
                if (inserted != assignments.size) {
                    error("Only ${inserted} of ${assignments.size} rehearsal team members were assigned.")
                }
            } catch (failure: Throwable) {
                // Creation spans two PostgREST requests. Try to remove the parent
                // if roster creation is incomplete; if rollback is not confirmed,
                // clear cached rehearsal snapshots so the partial state is visible.
                val rolledBack = try {
                    gateway.deleteRehearsal(created.id, mutation.organizationId) > 0
                } catch (rollbackFailure: Throwable) {
                    failure.addSuppressed(rollbackFailure)
                    false
                }
                if (!rolledBack) invalidateSnapshots(mutation.organizationId)
                throw failure
            }
        }

        invalidateSnapshots(mutation.organizationId)
        return created
    }

    suspend fun updateRehearsal(
        mutation: RehearsalUpdateMutation,
        currentAssignments: List<RehearsalAssignmentDto>,
        selectedMemberIds: Set<String>,
        assignedBy: String
    ) {
        validateUpdate(mutation, assignedBy)
        val updated = gateway.updateRehearsal(mutation)
        requireAcknowledged(
            updated,
            "This rehearsal no longer exists or you do not have permission to edit it."
        )
        // The rehearsal row has committed. Invalidate even if roster sync later fails.
        invalidateSnapshots(mutation.organizationId)
        syncAssignments(
            rehearsalId = mutation.rehearsalId,
            organizationId = mutation.organizationId,
            assignedBy = assignedBy,
            currentAssignments = currentAssignments,
            selectedMemberIds = selectedMemberIds
        )
    }

    suspend fun updateStatus(rehearsalId: String, organizationId: String, status: String) {
        requireIdentity(rehearsalId, organizationId)
        val normalizedStatus = RehearsalRules.normalizeStatus(status)
        val changed = gateway.updateStatus(rehearsalId, organizationId, normalizedStatus)
        requireAcknowledged(
            changed,
            "This rehearsal no longer exists or its status could not be changed."
        )
        invalidateSnapshots(organizationId)
    }

    suspend fun deleteRehearsal(rehearsalId: String, organizationId: String) {
        requireIdentity(rehearsalId, organizationId)
        val deleted = gateway.deleteRehearsal(rehearsalId, organizationId)
        requireAcknowledged(
            deleted,
            "This rehearsal no longer exists or you do not have permission to delete it."
        )
        invalidateSnapshots(organizationId)
    }

    suspend fun respond(mutation: RehearsalAvailabilityResponseMutation): Boolean {
        require(
            mutation.assignmentId.isNotBlank() && mutation.rehearsalId.isNotBlank() &&
                mutation.organizationId.isNotBlank() && mutation.memberId.isNotBlank()
        ) { "Choose a valid rehearsal assignment." }
        require(RehearsalRules.isAvailabilityResponse(mutation.response)) {
            "Choose whether you are available or unable to attend."
        }
        val updated = gateway.updateAvailabilityResponse(mutation)
        val saved = updated?.let {
            it.id == mutation.assignmentId &&
                it.rehearsalId == mutation.rehearsalId &&
                it.organizationId == mutation.organizationId &&
                it.memberId == mutation.memberId &&
                it.responseStatus == mutation.response
        } == true
        if (saved) invalidateSnapshots(mutation.organizationId)
        return saved
    }

    suspend fun markAttendance(mutation: RehearsalAttendanceMutation) {
        require(mutation.assignmentId.isNotBlank() && mutation.organizationId.isNotBlank()) {
            "Choose a valid rehearsal assignment."
        }
        require(RehearsalRules.isAttendanceResult(mutation.status)) {
            "Choose attended or absent for the attendance result."
        }
        require(mutation.note.trim().length <= 500) {
            "Attendance notes must be 500 characters or fewer."
        }
        val normalized = mutation.copy(note = mutation.note.trim())
        val updated = gateway.markAttendance(normalized)
        check(
            updated?.id == normalized.assignmentId &&
                updated.organizationId == normalized.organizationId &&
                updated.responseStatus == normalized.status &&
                updated.responseNote == normalized.note
        ) { "Attendance was not saved. Refresh the rehearsal roster and try again." }
        invalidateSnapshots(normalized.organizationId)
    }

    private suspend fun syncAssignments(
        rehearsalId: String,
        organizationId: String,
        assignedBy: String,
        currentAssignments: List<RehearsalAssignmentDto>,
        selectedMemberIds: Set<String>
    ) {
        requireIdentity(rehearsalId, organizationId)
        require(assignedBy.isNotBlank()) { "Choose a valid assigning account." }
        require(currentAssignments.all {
            it.organizationId == organizationId && it.rehearsalId == rehearsalId
        }) { "The loaded rehearsal roster does not match this rehearsal." }

        val selected = selectedMemberIds.filter(String::isNotBlank).toSet()
        val currentByMember = currentAssignments.associateBy { it.memberId }
        var changedRows = 0
        try {
            currentAssignments.filter { it.memberId !in selected }.forEach { assignment ->
                val deleted = gateway.deleteAssignment(assignment.id, organizationId)
                requireAcknowledged(deleted, "A removed rehearsal member could not be unassigned.")
                changedRows += deleted
            }

            val additions = (selected - currentByMember.keys).map { memberId ->
                NewRehearsalAssignment(
                    organizationId = organizationId,
                    rehearsalId = rehearsalId,
                    memberId = memberId,
                    assignedBy = assignedBy
                )
            }
            if (additions.isNotEmpty()) {
                val inserted = gateway.insertAssignments(additions)
                changedRows += inserted
                check(inserted == additions.size) {
                    "Only $inserted of ${additions.size} new rehearsal team members were assigned."
                }
            }
        } catch (failure: Throwable) {
            if (changedRows > 0) invalidateSnapshots(organizationId)
            throw failure
        }

        if (changedRows > 0) invalidateSnapshots(organizationId)
    }

    private fun validateNewRehearsal(mutation: NewRehearsal) {
        require(mutation.organizationId.isNotBlank() && mutation.createdBy.isNotBlank()) {
            "Choose a valid worship team and creating account."
        }
        require(mutation.title == RehearsalRules.normalizeTitle(mutation.title))
        require(mutation.rehearsalDate == RehearsalRules.normalizeDate(mutation.rehearsalDate))
        require(mutation.startTime == RehearsalRules.normalizeTime(mutation.startTime))
        if (mutation.endTime != null) {
            require(mutation.endTime == RehearsalRules.normalizeEndTime(mutation.startTime, mutation.endTime))
        }
        require(mutation.location == RehearsalRules.normalizeLocation(mutation.location))
        require(mutation.notes == RehearsalRules.normalizeNotes(mutation.notes))
    }

    private fun validateUpdate(mutation: RehearsalUpdateMutation, assignedBy: String) {
        requireIdentity(mutation.rehearsalId, mutation.organizationId)
        require(assignedBy.isNotBlank())
        require(mutation.title == RehearsalRules.normalizeTitle(mutation.title))
        require(mutation.rehearsalDate == RehearsalRules.normalizeDate(mutation.rehearsalDate))
        require(mutation.startTime == RehearsalRules.normalizeTime(mutation.startTime))
        if (mutation.endTime != null) {
            require(mutation.endTime == RehearsalRules.normalizeEndTime(mutation.startTime, mutation.endTime))
        }
        require(mutation.location == RehearsalRules.normalizeLocation(mutation.location))
        require(mutation.notes == RehearsalRules.normalizeNotes(mutation.notes))
    }

    private fun verifyCreatedRehearsal(created: RehearsalDto, mutation: NewRehearsal) {
        check(
            created.id.isNotBlank() &&
                created.organizationId == mutation.organizationId &&
                created.createdBy == mutation.createdBy &&
                created.title == mutation.title &&
                created.rehearsalDate == mutation.rehearsalDate
        ) { "The created rehearsal could not be verified. Refresh the rehearsal list." }
    }

    private fun requireIdentity(rehearsalId: String, organizationId: String) {
        require(rehearsalId.isNotBlank() && organizationId.isNotBlank()) {
            "Choose a valid rehearsal and worship team."
        }
    }

    private fun requireAcknowledged(affectedRows: Int, message: String) {
        check(affectedRows > 0) { message }
    }
}
