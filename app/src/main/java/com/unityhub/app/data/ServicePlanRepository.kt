package com.unityhub.app.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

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
private data class NewServicePlan(
    @SerialName("organization_id") val organizationId: String,
    val title: String,
    @SerialName("service_date") val serviceDate: String?,
    @SerialName("start_time") val startTime: String?,
    val notes: String,
    @SerialName("created_by") val createdBy: String
)

@Serializable
private data class NewServicePlanItem(
    @SerialName("organization_id") val organizationId: String,
    @SerialName("service_plan_id") val servicePlanId: String,
    @SerialName("song_id") val songId: String?,
    val title: String,
    @SerialName("item_type") val itemType: String,
    @SerialName("chordpro_snapshot") val chordproSnapshot: String,
    @SerialName("item_order") val itemOrder: Int,
    @SerialName("duration_minutes") val durationMinutes: Int?,
    val notes: String
)

class ServicePlanRepository(private val client: SupabaseClient) {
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
        client.from("service_plans").insert(
            NewServicePlan(
                organizationId, normalizedTitle, normalizedDate,
                normalizedTime, normalizedNotes, userId
            )
        )

        // The current client API inserts without decoding a returned row.
        // Reload only this organization's plans and resolve the row just
        // created so the Setlist action can open its editor immediately.
        val createdPlan = loadPlans(organizationId)
            .filter { plan ->
                plan.createdBy == userId &&
                    plan.title == normalizedTitle &&
                    plan.serviceDate == normalizedDate &&
                    plan.startTime == normalizedTime &&
                    plan.notes == normalizedNotes
            }
            .maxByOrNull { it.createdAt }
            ?: throw IllegalStateException("The new service was saved but could not be opened. Refresh the service list.")
        invalidateServiceSnapshots(organizationId)
        return createdPlan
    }

    suspend fun updatePlan(
        planId: String, organizationId: String, title: String,
        serviceDate: String, startTime: String, notes: String
    ) {
        val normalizedTitle = ServicePlanRules.normalizeTitle(title)
        client.from("service_plans").update({
            set("title", normalizedTitle)
            set("service_date", ServicePlanRules.normalizeDate(serviceDate))
            set("start_time", ServicePlanRules.normalizeTime(startTime))
            set("notes", notes.trim())
        }) {
            filter {
                eq("id", planId)
                eq("organization_id", organizationId)
            }
        }
        invalidateServiceSnapshots(organizationId)
    }

    suspend fun updateStatus(planId: String, organizationId: String, status: String) {
        require(status in setOf("draft", "published", "completed", "cancelled"))
        client.from("service_plans").update({ set("status", status) }) {
            filter {
                eq("id", planId)
                eq("organization_id", organizationId)
            }
        }
        invalidateServiceSnapshots(organizationId)
    }

    suspend fun addSongToPlan(
        planId: String, organizationId: String, song: SongDto, itemOrder: Int
    ) {
        require(song.organizationId == organizationId) {
            "This song does not belong to the current worship team."
        }
        client.from("service_plan_items").insert(
            NewServicePlanItem(
                organizationId, planId, song.id, song.title, "song",
                song.chordpro, itemOrder, null, ""
            )
        )
        invalidateServiceSnapshots(organizationId)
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

        client.from("service_plan_items").insert(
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
        invalidateServiceSnapshots(organizationId)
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

        client.from("service_plan_items").insert(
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
        invalidateServiceSnapshots(organizationId)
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
        client.from("service_plan_items").insert(
            NewServicePlanItem(
                organizationId, planId, null, normalizedTitle, itemType,
                "", itemOrder, durationMinutes, ""
            )
        )
        invalidateServiceSnapshots(organizationId)
    }

    suspend fun updateItemNotes(
        itemId: String,
        planId: String,
        organizationId: String,
        notes: String
    ) {
        require(itemId.isNotBlank() && planId.isNotBlank() && organizationId.isNotBlank())
        val normalizedNotes = ServicePlanRules.normalizeItemNotes(notes)
        client.from("service_plan_items").update({
            set("notes", normalizedNotes)
        }) {
            filter {
                eq("id", itemId)
                eq("service_plan_id", planId)
                eq("organization_id", organizationId)
            }
        }
        invalidateServiceSnapshots(organizationId)
    }

    suspend fun updateItemDuration(
        itemId: String,
        planId: String,
        organizationId: String,
        durationMinutes: Int?
    ) {
        require(itemId.isNotBlank() && planId.isNotBlank() && organizationId.isNotBlank())
        val normalizedDuration = ServicePlanRules.normalizeDuration(durationMinutes)
        client.from("service_plan_items").update({
            set("duration_minutes", normalizedDuration)
        }) {
            filter {
                eq("id", itemId)
                eq("service_plan_id", planId)
                eq("organization_id", organizationId)
            }
        }
        invalidateServiceSnapshots(organizationId)
    }

    suspend fun removeItem(itemId: String, planId: String, organizationId: String) {
        client.from("service_plan_items").delete {
            filter {
                eq("id", itemId)
                eq("service_plan_id", planId)
                eq("organization_id", organizationId)
            }
        }
        invalidateServiceSnapshots(organizationId)
    }

    suspend fun moveItem(
        items: List<ServicePlanItemDto>, index: Int, direction: Int,
        planId: String, organizationId: String
    ) {
        val targetIndex = index + direction
        if (index !in items.indices || targetIndex !in items.indices) return
        val current = items[index]
        val target = items[targetIndex]
        updateItemOrder(current.id, planId, organizationId, target.itemOrder)
        updateItemOrder(target.id, planId, organizationId, current.itemOrder)
        invalidateServiceSnapshots(organizationId)
    }

    private fun invalidateServiceSnapshots(organizationId: String) {
        WorkspacePageMemoryCache.invalidateOrganizationPages(
            organizationId, "home-services", "service-planning", "community-overview"
        )
    }

    private suspend fun updateItemOrder(
        itemId: String, planId: String, organizationId: String, newOrder: Int
    ) {
        client.from("service_plan_items").update({ set("item_order", newOrder) }) {
            filter {
                eq("id", itemId)
                eq("service_plan_id", planId)
                eq("organization_id", organizationId)
            }
        }
    }

}
