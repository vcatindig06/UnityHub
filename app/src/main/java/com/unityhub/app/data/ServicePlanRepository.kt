package com.unityhub.app.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class ServicePlanDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    val title: String,
    @SerialName("service_date") val serviceDate: String? = null,
    @SerialName("start_time") val startTime: String? = null,
    val notes: String = "",
    val status: String = "draft",
    @SerialName("created_by") val createdBy: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String
)

@Serializable
data class ServicePlanItemDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("service_plan_id") val servicePlanId: String,
    @SerialName("song_id") val songId: String? = null,
    val title: String,
    @SerialName("item_type") val itemType: String,
    @SerialName("chordpro_snapshot") val chordproSnapshot: String = "",
    @SerialName("item_order") val itemOrder: Int,
    @SerialName("duration_minutes") val durationMinutes: Int? = null,
    val notes: String = "",
    @SerialName("created_at") val createdAt: String
)

@Serializable
internal data class NewServicePlan(
    @SerialName("organization_id") val organizationId: String,
    val title: String,
    @SerialName("service_date") val serviceDate: String?,
    @SerialName("start_time") val startTime: String?,
    val notes: String,
    @SerialName("created_by") val createdBy: String
)

@Serializable
internal data class NewServicePlanItem(
    @SerialName("organization_id") val organizationId: String,
    @SerialName("service_plan_id") val servicePlanId: String,
    @SerialName("song_id") val songId: String?,
    val title: String,
    @SerialName("item_type") val itemType: String,
    @SerialName("chordpro_snapshot") val chordproSnapshot: String,
    @SerialName("item_order") val itemOrder: Int,
    @SerialName("duration_minutes") val durationMinutes: Int?,
    val notes: String,
    val id: String = UUID.randomUUID().toString()
)

class ServicePlanRepository(private val client: SupabaseClient) {
    private val mutationCoordinator = ServicePlanMutationCoordinator(
        gateway = object : ServicePlanMutationGateway {
            override suspend fun createPlan(mutation: NewServicePlan): ServicePlanDto? =
                client.from("service_plans").insert(mutation) { select() }
                    .decodeList<ServicePlanDto>().singleOrNull()

            override suspend fun updatePlan(mutation: ServicePlanUpdateMutation): Int =
                client.from("service_plans").update({
                    set("title", mutation.title)
                    set("service_date", mutation.serviceDate)
                    set("start_time", mutation.startTime)
                    set("notes", mutation.notes)
                }) {
                    select()
                    filter {
                        eq("id", mutation.planId)
                        eq("organization_id", mutation.organizationId)
                    }
                }.decodeList<ServicePlanDto>().size

            override suspend fun updateStatus(
                planId: String,
                organizationId: String,
                status: String
            ): Int =
                client.from("service_plans").update({ set("status", status) }) {
                    select()
                    filter {
                        eq("id", planId)
                        eq("organization_id", organizationId)
                    }
                }.decodeList<ServicePlanDto>().size

            override suspend fun insertItems(items: List<NewServicePlanItem>): Int =
                client.from("service_plan_items").insert(items) { select() }
                    .decodeList<ServicePlanItemDto>().size

            override suspend fun updateItemNotes(
                identity: ServicePlanItemMutationIdentity,
                notes: String
            ): Int =
                client.from("service_plan_items").update({ set("notes", notes) }) {
                    select()
                    filter {
                        eq("id", identity.itemId)
                        eq("service_plan_id", identity.planId)
                        eq("organization_id", identity.organizationId)
                    }
                }.decodeList<ServicePlanItemDto>().size

            override suspend fun updateItemDuration(
                identity: ServicePlanItemMutationIdentity,
                durationMinutes: Int?
            ): Int =
                client.from("service_plan_items").update({
                    set("duration_minutes", durationMinutes)
                }) {
                    select()
                    filter {
                        eq("id", identity.itemId)
                        eq("service_plan_id", identity.planId)
                        eq("organization_id", identity.organizationId)
                    }
                }.decodeList<ServicePlanItemDto>().size

            override suspend fun deleteItem(identity: ServicePlanItemMutationIdentity): Int =
                client.from("service_plan_items").delete {
                    select()
                    filter {
                        eq("id", identity.itemId)
                        eq("service_plan_id", identity.planId)
                        eq("organization_id", identity.organizationId)
                    }
                }.decodeList<ServicePlanItemDto>().size

            override suspend fun updateItemOrder(
                identity: ServicePlanItemMutationIdentity,
                itemOrder: Int
            ): Int =
                client.from("service_plan_items").update({ set("item_order", itemOrder) }) {
                    select()
                    filter {
                        eq("id", identity.itemId)
                        eq("service_plan_id", identity.planId)
                        eq("organization_id", identity.organizationId)
                    }
                }.decodeList<ServicePlanItemDto>().size
        },
        invalidateSnapshots = { organizationId -> invalidateServiceSnapshots(organizationId) }
    )

    suspend fun loadPlans(organizationId: String): List<ServicePlanDto> =
        client.from("service_plans").select {
            filter { eq("organization_id", organizationId) }
        }.decodeList<ServicePlanDto>()
            .sortedWith(compareBy<ServicePlanDto> { it.serviceDate ?: "9999-12-31" }
                .thenBy { it.startTime.orEmpty() }
                .thenBy { it.title.lowercase() })

    suspend fun loadPlanItems(planId: String, organizationId: String): List<ServicePlanItemDto> =
        client.from("service_plan_items").select {
            filter {
                eq("service_plan_id", planId)
                eq("organization_id", organizationId)
            }
        }.decodeList<ServicePlanItemDto>().sortedBy { it.itemOrder }

    suspend fun loadSongs(organizationId: String): List<SongDto> =
        client.from("songs").select {
            filter { eq("organization_id", organizationId) }
        }.decodeList<SongDto>().sortedBy { it.title.lowercase() }

    suspend fun createPlan(
        organizationId: String, userId: String, title: String,
        serviceDate: String, startTime: String, notes: String
    ): ServicePlanDto {
        val normalizedTitle = ServicePlanRules.normalizeTitle(title)
        val normalizedDate = ServicePlanRules.normalizeDate(serviceDate)
        val normalizedTime = ServicePlanRules.normalizeTime(startTime)
        val normalizedNotes = notes.trim()
        return mutationCoordinator.createPlan(
            NewServicePlan(
                organizationId, normalizedTitle, normalizedDate,
                normalizedTime, normalizedNotes, userId
            )
        )
    }

    suspend fun updatePlan(
        planId: String, organizationId: String, title: String,
        serviceDate: String, startTime: String, notes: String
    ) {
        mutationCoordinator.updatePlan(
            ServicePlanUpdateMutation(
                planId = planId,
                organizationId = organizationId,
                title = ServicePlanRules.normalizeTitle(title),
                serviceDate = ServicePlanRules.normalizeDate(serviceDate),
                startTime = ServicePlanRules.normalizeTime(startTime),
                notes = notes.trim()
            )
        )
    }

    suspend fun updateStatus(planId: String, organizationId: String, status: String) {
        mutationCoordinator.updateStatus(planId, organizationId, status)
    }

    suspend fun addSongToPlan(
        planId: String, organizationId: String, song: SongDto, itemOrder: Int
    ) {
        require(song.organizationId == organizationId) {
            "This song does not belong to the current worship team."
        }
        mutationCoordinator.insertItems(
            organizationId,
            planId,
            listOf(
                NewServicePlanItem(
                    organizationId, planId, song.id, song.title, "song",
                    song.chordpro, itemOrder, null, ""
                )
            )
        )
    }

    suspend fun addSongSetlistToPlan(
        planId: String,
        organizationId: String,
        songSetlistId: String
    ): Int {
        require(planId.isNotBlank() && organizationId.isNotBlank() && songSetlistId.isNotBlank())
        val plan = loadPlans(organizationId).firstOrNull { it.id == planId }
            ?: error("The destination service could not be found.")
        require(plan.status != "completed" && plan.status != "cancelled") {
            "A completed or cancelled service cannot be changed."
        }

        val setlists = SongSetlistRepository(client)
        val sourceSetlist = setlists.loadSetlists(organizationId)
            .firstOrNull { it.id == songSetlistId }
            ?: error("The selected saved song setlist could not be found.")
        val sourceItems = setlists.loadItems(songSetlistId, organizationId)
        val destinationItems = loadPlanItems(planId, organizationId)
        val preparedItems = ServicePlanCopyRules.prepareSongSetlistImport(
            sourceSetlist = sourceSetlist,
            sourceItems = sourceItems,
            destinationItems = destinationItems,
            organizationId = organizationId,
            targetPlanId = planId
        )

        mutationCoordinator.insertItems(
            organizationId,
            planId,
            preparedItems.map { item ->
                NewServicePlanItem(
                    organizationId = item.organizationId,
                    servicePlanId = item.servicePlanId,
                    songId = item.songId,
                    title = item.title,
                    itemType = item.itemType,
                    chordproSnapshot = item.chordproSnapshot,
                    itemOrder = item.itemOrder,
                    durationMinutes = item.durationMinutes,
                    notes = item.notes
                )
            }
        )
        return preparedItems.size
    }

    suspend fun copySetlist(
        sourcePlanId: String,
        targetPlanId: String,
        organizationId: String
    ): Int {
        require(sourcePlanId.isNotBlank() && targetPlanId.isNotBlank() && organizationId.isNotBlank())
        require(sourcePlanId != targetPlanId) {
            "Choose a different service to copy the setlist from."
        }

        val organizationPlans = loadPlans(organizationId)
        val sourcePlan = organizationPlans.firstOrNull { it.id == sourcePlanId }
            ?: throw IllegalArgumentException("The source service does not belong to this worship team.")
        val targetPlan = organizationPlans.firstOrNull { it.id == targetPlanId }
            ?: throw IllegalArgumentException("The destination service does not belong to this worship team.")
        require(targetPlan.status != "completed" && targetPlan.status != "cancelled") {
            "A completed or cancelled service cannot be changed."
        }

        val sourceItems = loadPlanItems(sourcePlan.id, organizationId)
        val existingItems = loadPlanItems(targetPlan.id, organizationId)
        val preparedItems = ServicePlanCopyRules.prepareCopy(
            sourceItems = sourceItems,
            destinationItems = existingItems,
            organizationId = organizationId,
            targetPlanId = targetPlan.id
        )

        mutationCoordinator.insertItems(
            organizationId,
            targetPlanId,
            preparedItems.map { item ->
                NewServicePlanItem(
                    organizationId = item.organizationId,
                    servicePlanId = item.servicePlanId,
                    songId = item.songId,
                    title = item.title,
                    itemType = item.itemType,
                    chordproSnapshot = item.chordproSnapshot,
                    itemOrder = item.itemOrder,
                    durationMinutes = item.durationMinutes,
                    notes = item.notes
                )
            }
        )
        return preparedItems.size
    }

    suspend fun addCustomItem(
        planId: String, organizationId: String, title: String,
        itemType: String, durationMinutes: Int?, itemOrder: Int
    ) {
        val normalizedTitle = title.trim()
        require(normalizedTitle.length in 1..200) {
            "Enter an item title between 1 and 200 characters."
        }
        require(itemType in setOf("prayer", "reading", "announcement", "other"))
        require(durationMinutes == null || durationMinutes in 0..600) {
            "Duration must be between 0 and 600 minutes."
        }
        mutationCoordinator.insertItems(
            organizationId,
            planId,
            listOf(
                NewServicePlanItem(
                    organizationId, planId, null, normalizedTitle, itemType,
                    "", itemOrder, durationMinutes, ""
                )
            )
        )
    }

    suspend fun updateItemNotes(
        itemId: String,
        planId: String,
        organizationId: String,
        notes: String
    ) {
        val normalizedNotes = ServicePlanRules.normalizeItemNotes(notes)
        mutationCoordinator.updateItemNotes(
            ServicePlanItemMutationIdentity(itemId, planId, organizationId),
            normalizedNotes
        )
    }

    suspend fun updateItemNotesIfUnchanged(
        itemId: String,
        planId: String,
        organizationId: String,
        expectedNotes: String,
        notes: String
    ) {
        val current = loadPlanItems(planId, organizationId).firstOrNull { it.id == itemId }
            ?: error("This run-sheet item is no longer available.")
        check(current.notes == expectedNotes) {
            "These arrangement notes changed elsewhere. Refresh before applying this edit."
        }
        updateItemNotes(itemId, planId, organizationId, notes)
    }

    suspend fun updateItemDuration(
        itemId: String,
        planId: String,
        organizationId: String,
        durationMinutes: Int?
    ) {
        val normalizedDuration = ServicePlanRules.normalizeDuration(durationMinutes)
        mutationCoordinator.updateItemDuration(
            ServicePlanItemMutationIdentity(itemId, planId, organizationId),
            normalizedDuration
        )
    }

    suspend fun updateItemDurationIfUnchanged(
        itemId: String,
        planId: String,
        organizationId: String,
        expectedDurationMinutes: Int?,
        durationMinutes: Int?
    ) {
        val current = loadPlanItems(planId, organizationId).firstOrNull { it.id == itemId }
            ?: error("This run-sheet item is no longer available.")
        check(current.durationMinutes == expectedDurationMinutes) {
            "This item duration changed elsewhere. Refresh before applying this edit."
        }
        updateItemDuration(itemId, planId, organizationId, durationMinutes)
    }

    suspend fun removeItem(itemId: String, planId: String, organizationId: String) {
        mutationCoordinator.removeItem(
            ServicePlanItemMutationIdentity(itemId, planId, organizationId)
        )
    }

    suspend fun removeItemIfUnchanged(item: ServicePlanItemDto) {
        val current = loadPlanItems(item.servicePlanId, item.organizationId)
            .firstOrNull { it.id == item.id }
            ?: error("This run-sheet item is no longer available.")
        check(
            current.title == item.title &&
                current.itemType == item.itemType &&
                current.songId == item.songId &&
                current.chordproSnapshot == item.chordproSnapshot &&
                current.itemOrder == item.itemOrder &&
                current.durationMinutes == item.durationMinutes &&
                current.notes == item.notes
        ) {
            "This run-sheet item changed elsewhere. Refresh before removing or restoring it."
        }
        removeItem(item.id, item.servicePlanId, item.organizationId)
    }

    /**
     * Restore a previously removed run-sheet item using its original ID and
     * position. The item's data is revalidated by the existing mutation layer.
     */
    suspend fun restoreItem(item: ServicePlanItemDto) {
        require(item.id.isNotBlank() && item.servicePlanId.isNotBlank() && item.organizationId.isNotBlank())
        val loaded = loadPlanItems(item.servicePlanId, item.organizationId)
        val currentWithoutRestoredRow = loaded.filterNot { it.id == item.id }
        val targetIndex = item.itemOrder.coerceIn(0, currentWithoutRestoredRow.size)

        // The insert may already be committed if the client lost its response.
        // Reuse that row on retry instead of creating a duplicate item.
        if (loaded.none { it.id == item.id }) {
            mutationCoordinator.insertItems(
                organizationId = item.organizationId,
                planId = item.servicePlanId,
                items = listOf(
                    NewServicePlanItem(
                        organizationId = item.organizationId,
                        servicePlanId = item.servicePlanId,
                        songId = item.songId,
                        title = item.title,
                        itemType = item.itemType,
                        chordproSnapshot = item.chordproSnapshot,
                        itemOrder = loaded.size,
                        durationMinutes = item.durationMinutes,
                        notes = item.notes,
                        id = item.id
                    )
                )
            )
        }
        val desiredOrder = currentWithoutRestoredRow.map { it.id }.toMutableList().apply {
            add(targetIndex, item.id)
        }
        reorderItems(item.servicePlanId, item.organizationId, desiredOrder)
    }

    /**
     * Apply a complete order snapshot idempotently. Repeating after a partial
     * response converges on the same target order instead of swapping twice.
     */
    suspend fun reorderItems(
        planId: String,
        organizationId: String,
        orderedItemIds: List<String>,
        expectedCurrentOrder: List<String>? = null
    ) {
        val current = loadPlanItems(planId, organizationId)
        require(
            orderedItemIds.size == current.size &&
                orderedItemIds.toSet() == current.map { it.id }.toSet()
        ) { "The service order changed. Refresh and try again." }
        if (expectedCurrentOrder != null) {
            check(current.map { it.id } == expectedCurrentOrder) {
                "This service order was changed elsewhere. Refresh before undoing this change."
            }
        }
        val currentById = current.associateBy { it.id }
        orderedItemIds.forEachIndexed { index, id ->
            val item = currentById[id] ?: return@forEachIndexed
            if (item.itemOrder != index) {
                mutationCoordinator.updateItemOrder(
                    ServicePlanItemMutationIdentity(item.id, planId, organizationId),
                    index
                )
            }
        }
    }

    /** Swap two currently existing items; invoking the same pair again reverses the move. */
    suspend fun swapItems(
        firstItemId: String,
        secondItemId: String,
        planId: String,
        organizationId: String
    ) {
        val current = loadPlanItems(planId, organizationId)
        val first = current.firstOrNull { it.id == firstItemId }
            ?: error("The first run-sheet item is no longer available.")
        val second = current.firstOrNull { it.id == secondItemId }
            ?: error("The second run-sheet item is no longer available.")
        mutationCoordinator.moveItems(first, second, planId, organizationId)
    }

    suspend fun moveItem(
        items: List<ServicePlanItemDto>, index: Int, direction: Int,
        planId: String, organizationId: String
    ) {
        val targetIndex = index + direction
        if (index !in items.indices || targetIndex !in items.indices) return
        mutationCoordinator.moveItems(
            current = items[index],
            target = items[targetIndex],
            planId = planId,
            organizationId = organizationId
        )
    }

    private fun invalidateServiceSnapshots(organizationId: String) {
        WorkspacePageMemoryCache.invalidateOrganizationPages(
            organizationId, "home-services", "service-planning", "community-overview"
        )
    }

}
