package com.unityhub.app.data

/**
 * Mutation payloads are kept separate from Supabase transport so write acknowledgement
 * behavior can be tested without a live backend.
 */
internal data class ServicePlanUpdateMutation(
    val planId: String,
    val organizationId: String,
    val title: String,
    val serviceDate: String?,
    val startTime: String?,
    val notes: String
)

internal data class ServicePlanItemMutationIdentity(
    val itemId: String,
    val planId: String,
    val organizationId: String
)

internal data class ServiceAssignmentResponseMutation(
    val assignmentId: String,
    val organizationId: String,
    val memberId: String,
    val response: String,
    val responseNote: String,
    val respondedAt: String
)

internal interface ServicePlanMutationGateway {
    suspend fun createPlan(mutation: NewServicePlan): ServicePlanDto?
    suspend fun updatePlan(mutation: ServicePlanUpdateMutation): Int
    suspend fun updateStatus(planId: String, organizationId: String, status: String): Int
    suspend fun insertItems(items: List<NewServicePlanItem>): Int
    suspend fun updateItemNotes(identity: ServicePlanItemMutationIdentity, notes: String): Int
    suspend fun updateItemDuration(identity: ServicePlanItemMutationIdentity, durationMinutes: Int?): Int
    suspend fun deleteItem(identity: ServicePlanItemMutationIdentity): Int
    suspend fun updateItemOrder(identity: ServicePlanItemMutationIdentity, itemOrder: Int): Int
}

/**
 * Service plan/run-sheet snapshots are invalidated only after PostgREST acknowledges
 * the affected rows. RLS remains the authorization boundary for every write.
 */
internal class ServicePlanMutationCoordinator(
    private val gateway: ServicePlanMutationGateway,
    private val invalidateSnapshots: (String) -> Unit
) {
    suspend fun createPlan(mutation: NewServicePlan): ServicePlanDto {
        require(mutation.organizationId.isNotBlank() && mutation.createdBy.isNotBlank())
        require(mutation.title.isNotBlank())
        val created = gateway.createPlan(mutation)
            ?: error("The service was not created. Check your permissions and try again.")
        check(
            created.id.isNotBlank() &&
                created.organizationId == mutation.organizationId &&
                created.createdBy == mutation.createdBy
        ) { "The created service could not be verified. Refresh the service list." }
        invalidateSnapshots(mutation.organizationId)
        return created
    }

    suspend fun updatePlan(mutation: ServicePlanUpdateMutation) {
        requireIdentity(mutation.organizationId, mutation.planId)
        val changed = gateway.updatePlan(mutation)
        requireAcknowledged(
            changed,
            "This service no longer exists or you do not have permission to edit it."
        )
        invalidateSnapshots(mutation.organizationId)
    }

    suspend fun updateStatus(planId: String, organizationId: String, status: String) {
        requireIdentity(organizationId, planId)
        require(status in SERVICE_STATUSES) { "Choose a valid service status." }
        val changed = gateway.updateStatus(planId, organizationId, status)
        requireAcknowledged(
            changed,
            "This service no longer exists or its status could not be changed."
        )
        invalidateSnapshots(organizationId)
    }

    suspend fun insertItems(
        organizationId: String,
        planId: String,
        items: List<NewServicePlanItem>
    ) {
        requireIdentity(organizationId, planId)
        require(items.isNotEmpty()) { "There are no run-sheet items to add." }
        require(items.all { it.organizationId == organizationId && it.servicePlanId == planId }) {
            "Run-sheet items must belong to the selected service and worship team."
        }
        val changed = gateway.insertItems(items)
        if (changed > 0) invalidateSnapshots(organizationId)
        check(changed == items.size) {
            "Only ${changed} of ${items.size} run-sheet items were saved. Refresh the service before continuing."
        }
    }

    suspend fun updateItemNotes(identity: ServicePlanItemMutationIdentity, notes: String) {
        validateItemIdentity(identity)
        val changed = gateway.updateItemNotes(identity, notes)
        requireAcknowledged(changed, "This run-sheet item no longer exists or cannot be edited.")
        invalidateSnapshots(identity.organizationId)
    }

    suspend fun updateItemDuration(
        identity: ServicePlanItemMutationIdentity,
        durationMinutes: Int?
    ) {
        validateItemIdentity(identity)
        val changed = gateway.updateItemDuration(identity, durationMinutes)
        requireAcknowledged(changed, "This run-sheet item no longer exists or cannot be edited.")
        invalidateSnapshots(identity.organizationId)
    }

    suspend fun removeItem(identity: ServicePlanItemMutationIdentity) {
        validateItemIdentity(identity)
        val changed = gateway.deleteItem(identity)
        requireAcknowledged(changed, "This run-sheet item no longer exists or cannot be removed.")
        invalidateSnapshots(identity.organizationId)
    }

    suspend fun updateItemOrder(identity: ServicePlanItemMutationIdentity, itemOrder: Int) {
        validateItemIdentity(identity)
        require(itemOrder >= 0) { "Choose a valid run-sheet position." }
        val changed = gateway.updateItemOrder(identity, itemOrder)
        requireAcknowledged(changed, "This run-sheet item could not be restored to its previous position.")
        invalidateSnapshots(identity.organizationId)
    }

    suspend fun moveItems(
        current: ServicePlanItemDto,
        target: ServicePlanItemDto,
        planId: String,
        organizationId: String
    ) {
        requireIdentity(organizationId, planId)
        require(current.id.isNotBlank() && target.id.isNotBlank() && current.id != target.id)
        require(
            current.organizationId == organizationId && target.organizationId == organizationId &&
                current.servicePlanId == planId && target.servicePlanId == planId
        ) { "Run-sheet items must belong to the selected service and worship team." }

        val currentIdentity = ServicePlanItemMutationIdentity(current.id, planId, organizationId)
        val targetIdentity = ServicePlanItemMutationIdentity(target.id, planId, organizationId)
        var firstWriteAcknowledged = false
        try {
            requireAcknowledged(
                gateway.updateItemOrder(currentIdentity, target.itemOrder),
                "The first run-sheet item could not be moved."
            )
            firstWriteAcknowledged = true
            requireAcknowledged(
                gateway.updateItemOrder(targetIdentity, current.itemOrder),
                "The second run-sheet item could not be moved."
            )
        } catch (failure: Throwable) {
            // The first order update may already be committed. Clear the local
            // snapshot before propagating a failed second update.
            if (firstWriteAcknowledged) invalidateSnapshots(organizationId)
            throw failure
        }
        invalidateSnapshots(organizationId)
    }

    private fun validateItemIdentity(identity: ServicePlanItemMutationIdentity) {
        require(
            identity.organizationId.isNotBlank() && identity.planId.isNotBlank() &&
                identity.itemId.isNotBlank()
        ) { "Choose a valid service and run-sheet item." }
    }

    private fun requireIdentity(organizationId: String, planId: String) {
        require(organizationId.isNotBlank() && planId.isNotBlank()) {
            "Choose a valid worship team and service."
        }
    }

    private fun requireAcknowledged(affectedRows: Int, message: String) {
        check(affectedRows > 0) { message }
    }

    private companion object {
        val SERVICE_STATUSES = setOf("draft", "published", "completed", "cancelled")
    }
}

internal interface ServiceAssignmentMutationGateway {
    suspend fun assignMember(mutation: NewServiceAssignment): ServiceAssignmentDto?
    suspend fun respond(mutation: ServiceAssignmentResponseMutation): ServiceAssignmentDto?
    suspend fun removeAssignment(assignmentId: String, organizationId: String): Int
}

/**
 * Assignment writes use returned rows as proof that RLS allowed the operation.
 * Assignment changes also invalidate service-planning snapshots, not just Home.
 */
internal class ServiceAssignmentMutationCoordinator(
    private val gateway: ServiceAssignmentMutationGateway,
    private val invalidateSnapshots: (String) -> Unit
) {
    suspend fun assignMember(mutation: NewServiceAssignment) {
        require(
            mutation.organizationId.isNotBlank() && mutation.servicePlanId.isNotBlank() &&
                mutation.memberId.isNotBlank() && mutation.assignedBy.isNotBlank()
        ) { "Choose a valid service, member, and assigning account." }
        val normalized = mutation.copy(
            roleLabel = ServiceAssignmentRules.normalizeRoleLabel(mutation.roleLabel)
        )
        val created = gateway.assignMember(normalized)
            ?: error("The assignment was not saved. Check your permissions and try again.")
        check(
            created.id.isNotBlank() &&
                created.organizationId == normalized.organizationId &&
                created.servicePlanId == normalized.servicePlanId &&
                created.memberId == normalized.memberId &&
                created.roleLabel == normalized.roleLabel &&
                created.assignedBy == normalized.assignedBy
        ) { "The new assignment could not be verified. Refresh the service." }
        invalidateSnapshots(normalized.organizationId)
    }

    suspend fun respond(mutation: ServiceAssignmentResponseMutation): Boolean {
        require(
            mutation.assignmentId.isNotBlank() && mutation.organizationId.isNotBlank() &&
                mutation.memberId.isNotBlank()
        ) { "Choose a valid service assignment." }
        require(ServiceAssignmentRules.isValidResponse(mutation.response)) {
            "Choose a valid assignment response."
        }
        val normalizedNote = if (mutation.response == "declined") {
            ServiceAssignmentRules.normalizeResponseNote(mutation.responseNote)
        } else {
            ""
        }
        val updated = gateway.respond(mutation.copy(responseNote = normalizedNote))
        val saved = updated?.let {
            it.id == mutation.assignmentId &&
                it.organizationId == mutation.organizationId &&
                it.memberId == mutation.memberId &&
                it.responseStatus == mutation.response &&
                it.responseNote == normalizedNote
        } == true
        if (saved) invalidateSnapshots(mutation.organizationId)
        return saved
    }

    suspend fun removeAssignment(assignmentId: String, organizationId: String) {
        require(assignmentId.isNotBlank() && organizationId.isNotBlank()) {
            "Choose a valid service assignment."
        }
        val changed = gateway.removeAssignment(assignmentId, organizationId)
        check(changed > 0) {
            "This assignment no longer exists or you do not have permission to remove it."
        }
        invalidateSnapshots(organizationId)
    }
}
