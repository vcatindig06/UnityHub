package com.unityhub.app.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
data class ChurchProfileDto(
    @SerialName("organization_id") val organizationId: String,
    @SerialName("short_description") val shortDescription: String = "",
    val bio: String = "",
    val vision: String = "",
    val mission: String = "",
    @SerialName("logo_path") val logoPath: String? = null,
    val address: String = "",
    val city: String = "",
    val region: String = "",
    val country: String = "",
    val phone: String = "",
    @SerialName("public_email") val publicEmail: String = "",
    @SerialName("website_url") val websiteUrl: String = "",
    @SerialName("facebook_url") val facebookUrl: String = "",
    @SerialName("instagram_url") val instagramUrl: String = "",
    @SerialName("youtube_url") val youtubeUrl: String = "",
    @SerialName("cover_path") val coverPath: String? = null,
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class ChurchServiceScheduleDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    val title: String,
    @SerialName("service_type") val serviceType: String,
    @SerialName("day_of_week") val dayOfWeek: Int,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String? = null,
    @SerialName("time_zone") val timeZone: String,
    val venue: String,
    @SerialName("is_active") val isActive: Boolean
)

@Serializable
data class ChurchAnnouncementDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    val title: String,
    val body: String,
    val audience: String,
    val status: String,
    @SerialName("is_pinned") val isPinned: Boolean,
    @SerialName("publish_at") val publishAt: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("attachment_path") val attachmentPath: String? = null,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class MemberAvailabilityBlockDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("user_id") val userId: String,
    val title: String,
    val status: String,
    @SerialName("starts_at") val startsAt: String,
    @SerialName("ends_at") val endsAt: String,
    @SerialName("is_all_day") val isAllDay: Boolean,
    @SerialName("time_zone") val timeZone: String,
    val visibility: String,
    @SerialName("recurrence_rule") val recurrenceRule: String? = null
)

@Serializable
data class MemberLeaveRequestDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("leave_type") val leaveType: String,
    @SerialName("starts_at") val startsAt: String,
    @SerialName("ends_at") val endsAt: String,
    @SerialName("is_all_day") val isAllDay: Boolean,
    @SerialName("time_zone") val timeZone: String,
    val reason: String,
    val notes: String,
    @SerialName("handoff_notes") val handoffNotes: String,
    val status: String,
    @SerialName("reviewer_note") val reviewerNote: String = "",
    @SerialName("reviewed_at") val reviewedAt: String? = null,
    @SerialName("partial_start_time") val partialStartTime: String? = null,
    @SerialName("partial_end_time") val partialEndTime: String? = null,
    @SerialName("affected_commitment_ids") val affectedCommitmentIds: List<String> = emptyList(),
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class ChurchEventDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    val title: String,
    val summary: String,
    val description: String,
    val category: String,
    @SerialName("starts_at") val startsAt: String,
    @SerialName("ends_at") val endsAt: String,
    @SerialName("time_zone") val timeZone: String,
    val venue: String,
    val address: String,
    @SerialName("meeting_url") val meetingUrl: String,
    val audience: String,
    val status: String,
    @SerialName("organizer_id") val organizerId: String,
    val capacity: Int? = null,
    @SerialName("waitlist_enabled") val waitlistEnabled: Boolean = false,
    @SerialName("recurrence_rule") val recurrenceRule: String? = null,
    @SerialName("banner_path") val bannerPath: String? = null,
    @SerialName("linked_service_plan_id") val linkedServicePlanId: String? = null,
    @SerialName("linked_rehearsal_id") val linkedRehearsalId: String? = null,
    @SerialName("ministry_position_id") val ministryPositionId: String? = null,
    @SerialName("linked_shared_file_id") val linkedSharedFileId: String? = null
)

@Serializable
data class ChurchEventRsvpDto(
    val id: String,
    @SerialName("event_id") val eventId: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("user_id") val userId: String,
    val response: String,
    val note: String = ""
)

@Serializable
private data class NewAvailabilityBlock(
    @SerialName("organization_id") val organizationId: String,
    @SerialName("user_id") val userId: String,
    val title: String,
    val status: String,
    @SerialName("starts_at") val startsAt: String,
    @SerialName("ends_at") val endsAt: String,
    @SerialName("is_all_day") val isAllDay: Boolean,
    @SerialName("time_zone") val timeZone: String,
    val visibility: String,
    @SerialName("recurrence_rule") val recurrenceRule: String? = null
)

@Serializable
private data class NewLeaveRequest(
    @SerialName("organization_id") val organizationId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("leave_type") val leaveType: String,
    @SerialName("starts_at") val startsAt: String,
    @SerialName("ends_at") val endsAt: String,
    @SerialName("is_all_day") val isAllDay: Boolean,
    @SerialName("time_zone") val timeZone: String,
    val reason: String,
    val notes: String,
    @SerialName("handoff_notes") val handoffNotes: String,
    val status: String = "pending",
    @SerialName("partial_start_time") val partialStartTime: String? = null,
    @SerialName("partial_end_time") val partialEndTime: String? = null,
    @SerialName("affected_commitment_ids") val affectedCommitmentIds: List<String> = emptyList()
)

@Serializable
private data class NewChurchEvent(
    @SerialName("organization_id") val organizationId: String,
    val title: String,
    val summary: String,
    val description: String,
    val category: String,
    @SerialName("starts_at") val startsAt: String,
    @SerialName("ends_at") val endsAt: String,
    @SerialName("time_zone") val timeZone: String,
    val venue: String,
    val address: String,
    @SerialName("meeting_url") val meetingUrl: String,
    val audience: String,
    @SerialName("organizer_id") val organizerId: String,
    val capacity: Int? = null,
    @SerialName("waitlist_enabled") val waitlistEnabled: Boolean = false,
    @SerialName("recurrence_rule") val recurrenceRule: String? = null,
    @SerialName("banner_path") val bannerPath: String? = null,
    @SerialName("linked_service_plan_id") val linkedServicePlanId: String? = null,
    @SerialName("linked_rehearsal_id") val linkedRehearsalId: String? = null,
    @SerialName("ministry_position_id") val ministryPositionId: String? = null,
    @SerialName("linked_shared_file_id") val linkedSharedFileId: String? = null
)

@Serializable
private data class NewChurchEventRsvp(
    @SerialName("event_id") val eventId: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("user_id") val userId: String,
    val response: String,
    val note: String
)

@Serializable
private data class NewChurchProfile(
    @SerialName("organization_id") val organizationId: String,
    @SerialName("short_description") val shortDescription: String,
    val bio: String,
    val vision: String,
    val mission: String,
    val address: String,
    val city: String,
    val region: String,
    val country: String,
    val phone: String,
    @SerialName("public_email") val publicEmail: String,
    @SerialName("website_url") val websiteUrl: String,
    @SerialName("facebook_url") val facebookUrl: String,
    @SerialName("instagram_url") val instagramUrl: String,
    @SerialName("youtube_url") val youtubeUrl: String,
    @SerialName("created_by") val createdBy: String,
    @SerialName("updated_by") val updatedBy: String
)

@Serializable
data class ChurchContactDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("role_label") val roleLabel: String,
    @SerialName("contact_type") val contactType: String,
    @SerialName("contact_value") val contactValue: String,
    val visibility: String,
    @SerialName("sort_order") val sortOrder: Int,
    @SerialName("is_active") val isActive: Boolean
)

@Serializable
data class MemberAvailabilityExceptionDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("availability_block_id") val availabilityBlockId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("exception_date") val exceptionDate: String,
    @SerialName("exception_type") val exceptionType: String,
    @SerialName("replacement_starts_at") val replacementStartsAt: String? = null,
    @SerialName("replacement_ends_at") val replacementEndsAt: String? = null,
    val note: String = ""
)

@Serializable
data class ChurchEventWaitlistDto(
    val id: String,
    @SerialName("event_id") val eventId: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("user_id") val userId: String,
    val status: String,
    @SerialName("offered_at") val offeredAt: String? = null,
    @SerialName("offer_expires_at") val offerExpiresAt: String? = null,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class ChurchEventAttendanceDto(
    val id: String,
    @SerialName("event_id") val eventId: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("checked_in_by") val checkedInBy: String,
    @SerialName("checked_in_at") val checkedInAt: String,
    val note: String
)

@Serializable
private data class AnnouncementReadDto(
    @SerialName("announcement_id") val announcementId: String
)

@Serializable
data class ChurchEventReminderDto(
    val id: String,
    @SerialName("event_id") val eventId: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("minutes_before") val minutesBefore: Int
)

@Serializable
private data class NewChurchContact(
    @SerialName("organization_id") val organizationId: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("role_label") val roleLabel: String,
    @SerialName("contact_type") val contactType: String,
    @SerialName("contact_value") val contactValue: String,
    val visibility: String,
    @SerialName("sort_order") val sortOrder: Int,
    @SerialName("created_by") val createdBy: String
)

@Serializable
private data class NewServiceSchedule(
    @SerialName("organization_id") val organizationId: String,
    val title: String,
    @SerialName("service_type") val serviceType: String,
    @SerialName("day_of_week") val dayOfWeek: Int,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String?,
    @SerialName("time_zone") val timeZone: String,
    val venue: String,
    @SerialName("created_by") val createdBy: String
)

@Serializable
private data class NewChurchAnnouncement(
    @SerialName("organization_id") val organizationId: String,
    val title: String,
    val body: String,
    val audience: String,
    val status: String,
    @SerialName("is_pinned") val isPinned: Boolean,
    @SerialName("publish_at") val publishAt: String?,
    @SerialName("expires_at") val expiresAt: String?,
    @SerialName("attachment_path") val attachmentPath: String?,
    @SerialName("created_by") val createdBy: String,
    @SerialName("updated_by") val updatedBy: String
)

class CommunityFeatureRepository(
    private val client: SupabaseClient,
    private val mutationCacheInvalidator: CommunityMutationCacheInvalidator = CommunityMutationCacheInvalidator()
) {
    private val eventMutationCoordinator = CommunityEventMutationCoordinator(
        gateway = object : CommunityEventMutationGateway {
            override suspend fun createEvent(mutation: ChurchEventMutation): Int =
                client.from("church_events").insert(
                    NewChurchEvent(
                        organizationId = mutation.organizationId,
                        title = mutation.title,
                        summary = mutation.summary,
                        description = mutation.description,
                        category = mutation.category,
                        startsAt = mutation.startsAt,
                        endsAt = mutation.endsAt,
                        timeZone = mutation.timeZone,
                        venue = mutation.venue,
                        address = mutation.address,
                        meetingUrl = mutation.meetingUrl,
                        audience = mutation.audience,
                        organizerId = mutation.organizerId!!,
                        capacity = mutation.capacity,
                        waitlistEnabled = mutation.waitlistEnabled,
                        recurrenceRule = mutation.recurrenceRule,
                        bannerPath = mutation.bannerPath,
                        linkedServicePlanId = mutation.linkedServicePlanId,
                        linkedRehearsalId = mutation.linkedRehearsalId,
                        ministryPositionId = mutation.ministryPositionId,
                        linkedSharedFileId = mutation.linkedSharedFileId
                    )
                ) { select() }.decodeList<ChurchEventDto>().size

            override suspend fun updateEvent(mutation: ChurchEventMutation): Int =
                client.from("church_events").update({
                    set("title", mutation.title)
                    set("summary", mutation.summary)
                    set("description", mutation.description)
                    set("category", mutation.category)
                    set("starts_at", mutation.startsAt)
                    set("ends_at", mutation.endsAt)
                    set("time_zone", mutation.timeZone)
                    set("venue", mutation.venue)
                    set("address", mutation.address)
                    set("meeting_url", mutation.meetingUrl)
                    set("audience", mutation.audience)
                    set("capacity", mutation.capacity)
                    set("waitlist_enabled", mutation.waitlistEnabled)
                    set("recurrence_rule", mutation.recurrenceRule)
                    set("banner_path", mutation.bannerPath)
                    set("linked_service_plan_id", mutation.linkedServicePlanId)
                    set("linked_rehearsal_id", mutation.linkedRehearsalId)
                    set("ministry_position_id", mutation.ministryPositionId)
                    set("linked_shared_file_id", mutation.linkedSharedFileId)
                    set("updated_at", Instant.now().toString())
                }) {
                    select()
                    filter {
                        eq("id", mutation.eventId!!)
                        eq("organization_id", mutation.organizationId)
                    }
                }.decodeList<ChurchEventDto>().size

            override suspend fun updateStatus(
                organizationId: String,
                eventId: String,
                status: String
            ): Int =
                client.from("church_events").update({
                    set("status", status)
                    set("updated_at", Instant.now().toString())
                }) {
                    select()
                    filter {
                        eq("id", eventId)
                        eq("organization_id", organizationId)
                    }
                }.decodeList<ChurchEventDto>().size

            override suspend fun saveRsvp(mutation: ChurchEventRsvpMutation): Int {
                val existing = client.from("church_event_rsvps").select {
                    filter {
                        eq("event_id", mutation.eventId)
                        eq("organization_id", mutation.organizationId)
                        eq("user_id", mutation.userId)
                    }
                }.decodeList<ChurchEventRsvpDto>().firstOrNull()

                return if (existing == null) {
                    client.from("church_event_rsvps").insert(
                        NewChurchEventRsvp(
                            mutation.eventId,
                            mutation.organizationId,
                            mutation.userId,
                            mutation.response,
                            mutation.note
                        )
                    ) { select() }.decodeList<ChurchEventRsvpDto>().size
                } else {
                    client.from("church_event_rsvps").update({
                        set("response", mutation.response)
                        set("note", mutation.note)
                        set("updated_at", Instant.now().toString())
                    }) {
                        select()
                        filter {
                            eq("id", existing.id)
                            eq("event_id", mutation.eventId)
                            eq("organization_id", mutation.organizationId)
                            eq("user_id", mutation.userId)
                        }
                    }.decodeList<ChurchEventRsvpDto>().size
                }
            }

            override suspend fun joinWaitlist(mutation: ChurchEventWaitlistMutation): Int =
                client.from("church_event_waitlist").insert(mapOf(
                    "organization_id" to mutation.organizationId,
                    "event_id" to mutation.eventId,
                    "user_id" to mutation.userId,
                    "status" to "waiting"
                )) { select() }.decodeList<ChurchEventWaitlistDto>().size

            override suspend fun acceptWaitlistOffer(mutation: ChurchEventWaitlistMutation): Int =
                client.from("church_event_waitlist").update({
                    set("status", "accepted")
                    set("updated_at", Instant.now().toString())
                }) {
                    select()
                    filter {
                        eq("organization_id", mutation.organizationId)
                        eq("event_id", mutation.eventId)
                        eq("user_id", mutation.userId)
                        eq("status", "offered")
                        gt("offer_expires_at", Instant.now().toString())
                    }
                }.decodeList<ChurchEventWaitlistDto>().size

            override suspend fun leaveWaitlist(mutation: ChurchEventWaitlistMutation): Int =
                client.from("church_event_waitlist").update({
                    set("status", "cancelled")
                    set("updated_at", Instant.now().toString())
                }) {
                    select()
                    filter {
                        eq("organization_id", mutation.organizationId)
                        eq("event_id", mutation.eventId)
                        eq("user_id", mutation.userId)
                    }
                }.decodeList<ChurchEventWaitlistDto>().size

            override suspend fun checkInAttendee(mutation: ChurchEventAttendanceMutation): Int =
                client.from("church_event_attendance").insert(mapOf(
                    "organization_id" to mutation.organizationId,
                    "event_id" to mutation.eventId,
                    "user_id" to mutation.userId,
                    "checked_in_by" to mutation.checkedInBy,
                    "note" to mutation.note
                )) { select() }.decodeList<ChurchEventAttendanceDto>().size

            override suspend fun removeAttendance(mutation: ChurchEventAttendanceMutation): Int =
                client.from("church_event_attendance").delete {
                    select()
                    filter {
                        eq("organization_id", mutation.organizationId)
                        eq("event_id", mutation.eventId)
                        eq("user_id", mutation.userId)
                    }
                }.decodeList<ChurchEventAttendanceDto>().size

            override suspend fun setReminder(mutation: ChurchEventReminderMutation): Int =
                client.from("church_event_reminders").insert(mapOf(
                    "organization_id" to mutation.organizationId,
                    "event_id" to mutation.eventId,
                    "user_id" to mutation.userId,
                    "minutes_before" to mutation.minutesBefore
                )) { select() }.decodeList<ChurchEventReminderDto>().size

            override suspend fun removeReminder(mutation: ChurchEventReminderMutation): Int =
                client.from("church_event_reminders").delete {
                    select()
                    filter {
                        eq("organization_id", mutation.organizationId)
                        eq("event_id", mutation.eventId)
                        eq("user_id", mutation.userId)
                        eq("minutes_before", mutation.minutesBefore)
                    }
                }.decodeList<ChurchEventReminderDto>().size
        },
        cacheInvalidator = mutationCacheInvalidator
    )
    private val availabilityMutationCoordinator = CommunityAvailabilityMutationCoordinator(
        gateway = object : CommunityAvailabilityMutationGateway {
            override suspend fun createBlock(mutation: AvailabilityBlockMutation) {
                val created = client.from("member_availability_blocks").insert(
                    NewAvailabilityBlock(
                        mutation.organizationId, mutation.userId, mutation.title.trim(),
                        mutation.status, mutation.startsAt, mutation.endsAt, mutation.allDay,
                        mutation.timeZone, mutation.visibility,
                        mutation.recurrenceRule?.takeIf(String::isNotBlank)
                    )
                ) { select() }.decodeList<MemberAvailabilityBlockDto>()
                require(created.isNotEmpty()) { "The availability block was not created." }
            }

            override suspend fun updateBlock(mutation: AvailabilityBlockMutation) {
                val updated = client.from("member_availability_blocks").update({
                    set("title", mutation.title.trim().take(120))
                    set("status", mutation.status)
                    set("starts_at", mutation.startsAt)
                    set("ends_at", mutation.endsAt)
                    set("is_all_day", mutation.allDay)
                    set("time_zone", mutation.timeZone)
                    set("visibility", mutation.visibility)
                    set("recurrence_rule", mutation.recurrenceRule?.takeIf(String::isNotBlank))
                    set("updated_at", Instant.now().toString())
                }) {
                    select()
                    filter {
                        eq("id", mutation.blockId!!)
                        eq("organization_id", mutation.organizationId)
                        eq("user_id", mutation.userId)
                    }
                }.decodeList<MemberAvailabilityBlockDto>()
                require(updated.isNotEmpty()) {
                    "That availability block no longer exists or you do not have permission to update it."
                }
            }

            override suspend fun deleteBlock(organizationId: String, blockId: String, userId: String) {
                val deleted = client.from("member_availability_blocks").delete {
                    select()
                    filter {
                        eq("id", blockId)
                        eq("organization_id", organizationId)
                        eq("user_id", userId)
                    }
                }.decodeList<MemberAvailabilityBlockDto>()
                require(deleted.isNotEmpty()) {
                    "That availability block no longer exists or you do not have permission to delete it."
                }
            }

            override suspend fun saveException(mutation: AvailabilityExceptionMutation) {
                val created = client.from("member_availability_exceptions").insert(mapOf(
                    "organization_id" to mutation.organizationId,
                    "availability_block_id" to mutation.blockId,
                    "user_id" to mutation.userId,
                    "exception_date" to mutation.exceptionDate,
                    "exception_type" to mutation.exceptionType,
                    "replacement_starts_at" to mutation.replacementStartsAt,
                    "replacement_ends_at" to mutation.replacementEndsAt,
                    "note" to mutation.note.trim().take(240)
                )) { select() }.decodeList<MemberAvailabilityExceptionDto>()
                require(created.isNotEmpty()) { "The recurrence exception was not saved." }
            }
        },
        invalidateAvailability = { userId, organizationId ->
            mutationCacheInvalidator.availabilityChanged(userId, organizationId)
        }
    )
    private val leaveRequestMutations = LeaveRequestMutationCoordinator(
        gateway = object : LeaveRequestMutationGateway {
            override suspend fun createDraft(mutation: LeaveRequestDraftMutation) {
                val created = client.from("member_leave_requests").insert(
                    NewLeaveRequest(
                        mutation.organizationId, mutation.userId, mutation.leaveType,
                        mutation.startsAt, mutation.endsAt, mutation.allDay, mutation.timeZone,
                        mutation.reason.trim(), mutation.notes.trim(), mutation.handoffNotes.trim(),
                        mutation.status, mutation.partialStartTime, mutation.partialEndTime,
                        mutation.affectedCommitmentIds.distinct()
                    )
                ) { select() }.decodeList<MemberLeaveRequestDto>()
                require(created.isNotEmpty()) { "The leave request was not created." }
            }

            override suspend fun updateDraft(mutation: LeaveRequestDraftMutation) {
                val updated = client.from("member_leave_requests").update({
                    set("leave_type", mutation.leaveType)
                    set("starts_at", mutation.startsAt)
                    set("ends_at", mutation.endsAt)
                    set("is_all_day", mutation.allDay)
                    set("time_zone", mutation.timeZone)
                    set("reason", mutation.reason.trim())
                    set("notes", mutation.notes.trim())
                    set("handoff_notes", mutation.handoffNotes.trim())
                    set("partial_start_time", mutation.partialStartTime)
                    set("partial_end_time", mutation.partialEndTime)
                    set("affected_commitment_ids", mutation.affectedCommitmentIds.distinct())
                    set("updated_at", Instant.now().toString())
                }) {
                    select()
                    filter {
                        eq("id", mutation.requestId!!)
                        eq("organization_id", mutation.organizationId)
                        eq("user_id", mutation.userId)
                        eq("status", "draft")
                    }
                }.decodeList<MemberLeaveRequestDto>()
                require(updated.isNotEmpty()) {
                    "This draft no longer exists or you do not have permission to edit it."
                }
            }

            override suspend fun submit(organizationId: String, requestId: String, userId: String) {
                val updated = client.from("member_leave_requests").update({
                    set("status", "pending")
                    set("updated_at", Instant.now().toString())
                }) {
                    select()
                    filter {
                        eq("id", requestId)
                        eq("organization_id", organizationId)
                        eq("user_id", userId)
                        eq("status", "draft")
                    }
                }.decodeList<MemberLeaveRequestDto>()
                require(updated.isNotEmpty()) { "Only an existing draft can be submitted." }
            }

            override suspend fun deleteDraft(organizationId: String, requestId: String, userId: String) {
                val deleted = client.from("member_leave_requests").delete {
                    select()
                    filter {
                        eq("id", requestId)
                        eq("organization_id", organizationId)
                        eq("user_id", userId)
                        eq("status", "draft")
                    }
                }.decodeList<MemberLeaveRequestDto>()
                require(deleted.isNotEmpty()) { "Only an existing draft can be deleted." }
            }

            override suspend fun withdraw(organizationId: String, requestId: String, userId: String) {
                val updated = client.from("member_leave_requests").update({
                    set("status", "withdrawn")
                    set("updated_at", Instant.now().toString())
                }) {
                    select()
                    filter {
                        eq("id", requestId)
                        eq("organization_id", organizationId)
                        eq("user_id", userId)
                        eq("status", "pending")
                    }
                }.decodeList<MemberLeaveRequestDto>()
                require(updated.isNotEmpty()) { "Only a pending request can be withdrawn." }
            }

            override suspend fun review(
                organizationId: String, requestId: String, reviewerId: String,
                status: String, reviewerNote: String
            ): String {
                val updated = client.from("member_leave_requests").update({
                    set("status", status)
                    set("reviewer_id", reviewerId)
                    set("reviewer_note", reviewerNote)
                    set("reviewed_at", Instant.now().toString())
                    set("updated_at", Instant.now().toString())
                }) {
                    select()
                    filter {
                        eq("id", requestId)
                        eq("organization_id", organizationId)
                        eq("status", "pending")
                    }
                }.decodeList<MemberLeaveRequestDto>()
                require(updated.isNotEmpty()) { "This request is no longer pending or cannot be reviewed." }
                return updated.first().userId
            }
        },
        invalidateOwnerSnapshot = { userId, organizationId ->
            mutationCacheInvalidator.availabilityChanged(userId, organizationId)
        }
    )

    private val churchContentMutations = ChurchContentMutationCoordinator(
        gateway = object : ChurchContentMutationGateway {
            override suspend fun saveProfile(mutation: ChurchProfileMutation): Int {
                if (!mutation.exists) {
                    return client.from("church_profiles").insert(
                        NewChurchProfile(
                            organizationId = mutation.organizationId,
                            shortDescription = mutation.shortDescription,
                            bio = mutation.bio,
                            vision = mutation.vision,
                            mission = mutation.mission,
                            address = mutation.address,
                            city = mutation.city,
                            region = mutation.region,
                            country = mutation.country,
                            phone = mutation.phone,
                            publicEmail = mutation.email,
                            websiteUrl = mutation.website,
                            facebookUrl = mutation.facebook,
                            instagramUrl = mutation.instagram,
                            youtubeUrl = mutation.youtube,
                            createdBy = mutation.userId,
                            updatedBy = mutation.userId
                        )
                    ) { select() }.decodeList<ChurchProfileDto>().size
                }

                return client.from("church_profiles").update({
                    set("short_description", mutation.shortDescription)
                    set("bio", mutation.bio)
                    set("vision", mutation.vision)
                    set("mission", mutation.mission)
                    set("address", mutation.address)
                    set("city", mutation.city)
                    set("region", mutation.region)
                    set("country", mutation.country)
                    set("phone", mutation.phone)
                    set("public_email", mutation.email)
                    set("website_url", mutation.website)
                    set("facebook_url", mutation.facebook)
                    set("instagram_url", mutation.instagram)
                    set("youtube_url", mutation.youtube)
                    set("updated_by", mutation.userId)
                    set("updated_at", Instant.now().toString())
                }) {
                    select()
                    filter { eq("organization_id", mutation.organizationId) }
                }.decodeList<ChurchProfileDto>().size
            }

            override suspend fun saveContact(mutation: ChurchContactMutation): Int {
                if (mutation.contactId.isNullOrBlank()) {
                    return client.from("church_contacts").insert(
                        NewChurchContact(
                            organizationId = mutation.organizationId,
                            fullName = mutation.fullName,
                            roleLabel = mutation.roleLabel,
                            contactType = mutation.contactType,
                            contactValue = mutation.contactValue,
                            visibility = mutation.visibility,
                            sortOrder = mutation.sortOrder,
                            createdBy = mutation.userId
                        )
                    ) { select() }.decodeList<ChurchContactDto>().size
                }

                return client.from("church_contacts").update({
                    set("full_name", mutation.fullName)
                    set("role_label", mutation.roleLabel)
                    set("contact_type", mutation.contactType)
                    set("contact_value", mutation.contactValue)
                    set("visibility", mutation.visibility)
                    set("sort_order", mutation.sortOrder)
                    set("is_active", true)
                    set("updated_at", Instant.now().toString())
                }) {
                    select()
                    filter {
                        eq("id", mutation.contactId!!)
                        eq("organization_id", mutation.organizationId)
                    }
                }.decodeList<ChurchContactDto>().size
            }

            override suspend fun deleteContact(organizationId: String, contactId: String): Int =
                client.from("church_contacts").update({
                    set("is_active", false)
                    set("updated_at", Instant.now().toString())
                }) {
                    select()
                    filter {
                        eq("id", contactId)
                        eq("organization_id", organizationId)
                        eq("is_active", true)
                    }
                }.decodeList<ChurchContactDto>().size

            override suspend fun saveSchedule(mutation: ChurchServiceScheduleMutation): Int {
                if (mutation.scheduleId.isNullOrBlank()) {
                    return client.from("church_service_schedules").insert(
                        NewServiceSchedule(
                            organizationId = mutation.organizationId,
                            title = mutation.title,
                            serviceType = mutation.serviceType.take(60),
                            dayOfWeek = mutation.dayOfWeek,
                            startTime = mutation.startTime,
                            endTime = mutation.endTime,
                            timeZone = mutation.timeZone,
                            venue = mutation.venue,
                            createdBy = mutation.userId
                        )
                    ) { select() }.decodeList<ChurchServiceScheduleDto>().size
                }

                return client.from("church_service_schedules").update({
                    set("title", mutation.title)
                    set("service_type", mutation.serviceType.take(60))
                    set("day_of_week", mutation.dayOfWeek)
                    set("start_time", mutation.startTime)
                    set("end_time", mutation.endTime)
                    set("time_zone", mutation.timeZone)
                    set("venue", mutation.venue)
                    set("is_active", true)
                    set("updated_at", Instant.now().toString())
                }) {
                    select()
                    filter {
                        eq("id", mutation.scheduleId!!)
                        eq("organization_id", mutation.organizationId)
                    }
                }.decodeList<ChurchServiceScheduleDto>().size
            }

            override suspend fun deleteSchedule(organizationId: String, scheduleId: String): Int =
                client.from("church_service_schedules").update({
                    set("is_active", false)
                    set("updated_at", Instant.now().toString())
                }) {
                    select()
                    filter {
                        eq("id", scheduleId)
                        eq("organization_id", organizationId)
                        eq("is_active", true)
                    }
                }.decodeList<ChurchServiceScheduleDto>().size

            override suspend fun saveAnnouncement(mutation: ChurchAnnouncementMutation): Int {
                if (mutation.announcementId.isNullOrBlank()) {
                    return client.from("church_announcements").insert(
                        NewChurchAnnouncement(
                            organizationId = mutation.organizationId,
                            title = mutation.title,
                            body = mutation.body,
                            audience = mutation.audience,
                            status = mutation.status,
                            isPinned = mutation.pinned,
                            publishAt = mutation.publishAt,
                            expiresAt = mutation.expiresAt,
                            attachmentPath = mutation.attachmentPath,
                            createdBy = mutation.userId,
                            updatedBy = mutation.userId
                        )
                    ) { select() }.decodeList<ChurchAnnouncementDto>().size
                }

                return client.from("church_announcements").update({
                    set("title", mutation.title)
                    set("body", mutation.body)
                    set("audience", mutation.audience)
                    set("status", mutation.status)
                    set("is_pinned", mutation.pinned)
                    set("publish_at", mutation.publishAt)
                    set("expires_at", mutation.expiresAt)
                    set("attachment_path", mutation.attachmentPath)
                    set("updated_by", mutation.userId)
                    set("updated_at", Instant.now().toString())
                }) {
                    select()
                    filter {
                        eq("id", mutation.announcementId!!)
                        eq("organization_id", mutation.organizationId)
                    }
                }.decodeList<ChurchAnnouncementDto>().size
            }
        },
        invalidateChurch = { organizationId, pageKeys ->
            mutationCacheInvalidator.churchChanged(organizationId)
            WorkspacePageMemoryCache.invalidateOrganizationPages(
                organizationId, *pageKeys.toTypedArray()
            )
        }
    )

    suspend fun loadChurchProfile(organizationId: String): ChurchProfileDto? {
        require(organizationId.isNotBlank())
        return client.from("church_profiles").select {
            filter { eq("organization_id", organizationId) }
        }.decodeList<ChurchProfileDto>().firstOrNull()
    }

    suspend fun saveChurchProfile(
        current: ChurchProfileDto?,
        organizationId: String,
        userId: String,
        shortDescription: String,
        bio: String,
        vision: String,
        mission: String,
        address: String,
        city: String,
        region: String,
        country: String,
        phone: String,
        email: String,
        website: String,
        facebook: String,
        instagram: String,
        youtube: String
    ) = churchContentMutations.saveProfile(
        ChurchProfileMutation(
            organizationId = organizationId,
            userId = userId,
            exists = current != null,
            shortDescription = shortDescription,
            bio = bio,
            vision = vision,
            mission = mission,
            address = address,
            city = city,
            region = region,
            country = country,
            phone = phone,
            email = email,
            website = website,
            facebook = facebook,
            instagram = instagram,
            youtube = youtube
        )
    )

    suspend fun loadServiceSchedules(organizationId: String): List<ChurchServiceScheduleDto> =
        client.from("church_service_schedules").select {
            filter { eq("organization_id", organizationId); eq("is_active", true) }
        }.decodeList<ChurchServiceScheduleDto>()
            .sortedWith(compareBy<ChurchServiceScheduleDto> { it.dayOfWeek }.thenBy { it.startTime })

    suspend fun loadAnnouncements(
        organizationId: String,
        includeDrafts: Boolean = false
    ): List<ChurchAnnouncementDto> =
        client.from("church_announcements").select {
            filter {
                eq("organization_id", organizationId)
                if (!includeDrafts) eq("status", "published")
            }
        }.decodeList<ChurchAnnouncementDto>()
            .sortedWith(compareByDescending<ChurchAnnouncementDto> { it.isPinned }
                .thenByDescending { it.publishAt ?: it.createdAt })

    suspend fun loadChurchContacts(organizationId: String): List<ChurchContactDto> =
        client.from("church_contacts").select {
            filter { eq("organization_id", organizationId); eq("is_active", true) }
        }.decodeList<ChurchContactDto>()
            .sortedWith(compareBy<ChurchContactDto> { it.sortOrder }.thenBy { it.fullName.lowercase() })

    suspend fun saveChurchContact(
        organizationId: String,
        userId: String,
        existingId: String?,
        fullName: String,
        roleLabel: String,
        contactType: String,
        contactValue: String,
        visibility: String,
        sortOrder: Int = 0
    ) = churchContentMutations.saveContact(
        ChurchContactMutation(
            organizationId = organizationId,
            userId = userId,
            contactId = existingId,
            fullName = fullName,
            roleLabel = roleLabel,
            contactType = contactType,
            contactValue = contactValue,
            visibility = visibility,
            sortOrder = sortOrder
        )
    )

    suspend fun deleteChurchContact(organizationId: String, contactId: String) =
        churchContentMutations.deleteContact(organizationId, contactId)

    suspend fun saveServiceSchedule(
        organizationId: String,
        userId: String,
        scheduleId: String?,
        title: String,
        serviceType: String,
        dayOfWeek: Int,
        startTime: String,
        endTime: String?,
        timeZone: String,
        venue: String
    ) = churchContentMutations.saveSchedule(
        ChurchServiceScheduleMutation(
            organizationId = organizationId,
            userId = userId,
            scheduleId = scheduleId,
            title = title,
            serviceType = serviceType,
            dayOfWeek = dayOfWeek,
            startTime = startTime,
            endTime = endTime,
            timeZone = timeZone,
            venue = venue
        )
    )

    suspend fun deleteServiceSchedule(organizationId: String, scheduleId: String) =
        churchContentMutations.deleteSchedule(organizationId, scheduleId)

    suspend fun saveAnnouncement(
        organizationId: String,
        userId: String,
        announcementId: String?,
        title: String,
        body: String,
        audience: String,
        status: String,
        pinned: Boolean,
        publishAt: String?,
        expiresAt: String?,
        attachmentPath: String?
    ) = churchContentMutations.saveAnnouncement(
        ChurchAnnouncementMutation(
            organizationId = organizationId,
            userId = userId,
            announcementId = announcementId,
            title = title,
            body = body,
            audience = audience,
            status = status,
            pinned = pinned,
            publishAt = publishAt,
            expiresAt = expiresAt,
            attachmentPath = attachmentPath
        )
    )

    suspend fun loadAvailabilityBlocks(
        organizationId: String,
        startInclusive: String,
        endExclusive: String
    ): List<MemberAvailabilityBlockDto> =
        client.from("member_availability_blocks").select {
            // RLS applies the current viewer's organization/privacy visibility.
            // Recurring series can start months earlier than the displayed
            // interval, so load visible series as well as the interval snapshot.
            filter { eq("organization_id", organizationId) }
        }.decodeList<MemberAvailabilityBlockDto>()
            .filter { block ->
                if (block.recurrenceRule?.contains("FREQ=WEEKLY") == true) {
                    true
                } else {
                    val blockStart = runCatching { Instant.parse(block.startsAt) }.getOrNull()
                    val blockEnd = runCatching { Instant.parse(block.endsAt) }.getOrNull()
                    val visibleStart = runCatching { Instant.parse(startInclusive) }.getOrNull()
                    val visibleEnd = runCatching { Instant.parse(endExclusive) }.getOrNull()
                    blockStart != null && blockEnd != null && visibleStart != null && visibleEnd != null &&
                        blockStart.isBefore(visibleEnd) && blockEnd.isAfter(visibleStart)
                }
            }
            .sortedBy { it.startsAt }

    suspend fun createAvailabilityBlock(
        organizationId: String,
        userId: String,
        title: String,
        status: String,
        startsAt: String,
        endsAt: String,
        allDay: Boolean,
        timeZone: String,
        visibility: String,
        recurrenceRule: String? = null
    ) {
        availabilityMutationCoordinator.createBlock(
            AvailabilityBlockMutation(
                organizationId, userId, title = title, status = status, startsAt = startsAt,
                endsAt = endsAt, allDay = allDay, timeZone = timeZone, visibility = visibility,
                recurrenceRule = recurrenceRule
            )
        )
    }

    suspend fun updateAvailabilityBlock(
        organizationId: String,
        blockId: String,
        userId: String,
        title: String,
        status: String,
        startsAt: String,
        endsAt: String,
        allDay: Boolean,
        timeZone: String,
        visibility: String,
        recurrenceRule: String?
    ) {
        availabilityMutationCoordinator.updateBlock(
            AvailabilityBlockMutation(
                organizationId, userId, blockId, title, status, startsAt, endsAt,
                allDay, timeZone, visibility, recurrenceRule
            )
        )
    }

    suspend fun saveAvailabilityException(
        organizationId: String,
        blockId: String,
        userId: String,
        exceptionDate: String,
        exceptionType: String,
        replacementStartsAt: String? = null,
        replacementEndsAt: String? = null,
        note: String = ""
    ) {
        availabilityMutationCoordinator.saveException(
            AvailabilityExceptionMutation(
                organizationId, userId, blockId, exceptionDate, exceptionType,
                replacementStartsAt, replacementEndsAt, note
            )
        )
    }

    suspend fun loadAvailabilityExceptions(
        organizationId: String,
        userId: String,
        startDate: String,
        endDate: String
    ): List<MemberAvailabilityExceptionDto> =
        client.from("member_availability_exceptions").select {
            filter {
                eq("organization_id", organizationId)
                gte("exception_date", startDate)
                lt("exception_date", endDate)
            }
        }.decodeList<MemberAvailabilityExceptionDto>()

    suspend fun deleteAvailabilityBlock(organizationId: String, blockId: String, userId: String) {
        availabilityMutationCoordinator.deleteBlock(organizationId, blockId, userId)
    }

    suspend fun createLeaveRequest(
        organizationId: String, userId: String, leaveType: String, startsAt: String, endsAt: String,
        allDay: Boolean, timeZone: String, reason: String, notes: String, handoffNotes: String,
        partialStartTime: String? = null, partialEndTime: String? = null,
        affectedCommitmentIds: List<String> = emptyList(), status: String = "pending"
    ) {
        leaveRequestMutations.createDraft(
            LeaveRequestDraftMutation(
                organizationId, userId, leaveType = leaveType, startsAt = startsAt, endsAt = endsAt,
                allDay = allDay, timeZone = timeZone, reason = reason, notes = notes,
                handoffNotes = handoffNotes, partialStartTime = partialStartTime,
                partialEndTime = partialEndTime, affectedCommitmentIds = affectedCommitmentIds,
                status = status
            )
        )
    }

    suspend fun loadLeaveRequests(organizationId: String, userId: String, leaderView: Boolean): List<MemberLeaveRequestDto> =
        client.from("member_leave_requests").select {
            filter {
                eq("organization_id", organizationId)
                if (!leaderView) eq("user_id", userId)
            }
        }.decodeList<MemberLeaveRequestDto>()
            .sortedByDescending { it.createdAt }

    suspend fun updateLeaveDraft(
        organizationId: String, requestId: String, userId: String, leaveType: String,
        startsAt: String, endsAt: String, allDay: Boolean, timeZone: String, reason: String,
        notes: String, handoffNotes: String, partialStartTime: String? = null,
        partialEndTime: String? = null, affectedCommitmentIds: List<String> = emptyList()
    ) {
        leaveRequestMutations.updateDraft(
            LeaveRequestDraftMutation(
                organizationId, userId, requestId, leaveType, startsAt, endsAt, allDay, timeZone,
                reason, notes, handoffNotes, partialStartTime, partialEndTime, affectedCommitmentIds
            )
        )
    }

    suspend fun submitLeaveDraft(organizationId: String, requestId: String, userId: String) =
        leaveRequestMutations.submit(organizationId, requestId, userId)

    suspend fun deleteLeaveDraft(organizationId: String, requestId: String, userId: String) =
        leaveRequestMutations.deleteDraft(organizationId, requestId, userId)

    suspend fun withdrawLeaveRequest(organizationId: String, requestId: String, userId: String) =
        leaveRequestMutations.withdraw(organizationId, requestId, userId)

    suspend fun reviewLeaveRequest(
        organizationId: String, requestId: String, reviewerId: String, status: String, reviewerNote: String
    ) = leaveRequestMutations.review(organizationId, requestId, reviewerId, status, reviewerNote)


    suspend fun loadMyEventRsvps(organizationId: String, userId: String): List<ChurchEventRsvpDto> =
        client.from("church_event_rsvps").select {
            filter {
                eq("organization_id", organizationId)
                eq("user_id", userId)
            }
        }.decodeList<ChurchEventRsvpDto>()

    suspend fun createEvent(
        organizationId: String,
        userId: String,
        title: String,
        summary: String,
        description: String,
        category: String,
        startsAt: String,
        endsAt: String,
        timeZone: String,
        venue: String,
        address: String,
        meetingUrl: String,
        audience: String,
        capacity: Int? = null,
        waitlistEnabled: Boolean = false,
        recurrenceRule: String? = null,
        bannerPath: String? = null,
        linkedServicePlanId: String? = null,
        linkedRehearsalId: String? = null,
        ministryPositionId: String? = null,
        linkedSharedFileId: String? = null
    ) {
        eventMutationCoordinator.createEvent(
            ChurchEventMutation(
                organizationId = organizationId,
                organizerId = userId,
                title = title,
                summary = summary,
                description = description,
                category = category,
                startsAt = startsAt,
                endsAt = endsAt,
                timeZone = timeZone,
                venue = venue,
                address = address,
                meetingUrl = meetingUrl,
                audience = audience,
                capacity = capacity,
                waitlistEnabled = waitlistEnabled,
                recurrenceRule = recurrenceRule,
                bannerPath = bannerPath,
                linkedServicePlanId = linkedServicePlanId,
                linkedRehearsalId = linkedRehearsalId,
                ministryPositionId = ministryPositionId,
                linkedSharedFileId = linkedSharedFileId
            )
        )
    }

    suspend fun updateEvent(
        organizationId: String,
        eventId: String,
        title: String,
        summary: String,
        description: String,
        category: String,
        startsAt: String,
        endsAt: String,
        timeZone: String,
        venue: String,
        address: String,
        meetingUrl: String,
        audience: String,
        capacity: Int?,
        waitlistEnabled: Boolean,
        recurrenceRule: String?,
        bannerPath: String?,
        linkedServicePlanId: String?,
        linkedRehearsalId: String?,
        ministryPositionId: String?,
        linkedSharedFileId: String?
    ) {
        eventMutationCoordinator.updateEvent(
            ChurchEventMutation(
                organizationId = organizationId,
                eventId = eventId,
                title = title,
                summary = summary,
                description = description,
                category = category,
                startsAt = startsAt,
                endsAt = endsAt,
                timeZone = timeZone,
                venue = venue,
                address = address,
                meetingUrl = meetingUrl,
                audience = audience,
                capacity = capacity,
                waitlistEnabled = waitlistEnabled,
                recurrenceRule = recurrenceRule,
                bannerPath = bannerPath,
                linkedServicePlanId = linkedServicePlanId,
                linkedRehearsalId = linkedRehearsalId,
                ministryPositionId = ministryPositionId,
                linkedSharedFileId = linkedSharedFileId
            )
        )
    }

    suspend fun updateEventStatus(organizationId: String, eventId: String, status: String) {
        eventMutationCoordinator.updateStatus(organizationId, eventId, status)
    }

    suspend fun loadEvents(organizationId: String): List<ChurchEventDto> =
        client.from("church_events").select {
            filter { eq("organization_id", organizationId) }
        }.decodeList<ChurchEventDto>()
            .sortedBy { it.startsAt }

    suspend fun loadEventRsvps(organizationId: String, eventId: String): List<ChurchEventRsvpDto> =
        client.from("church_event_rsvps").select {
            filter {
                eq("organization_id", organizationId)
                eq("event_id", eventId)
            }
        }.decodeList<ChurchEventRsvpDto>()

    suspend fun loadEventWaitlist(organizationId: String, eventId: String): List<ChurchEventWaitlistDto> =
        client.from("church_event_waitlist").select {
            filter { eq("organization_id", organizationId); eq("event_id", eventId) }
        }.decodeList<ChurchEventWaitlistDto>().sortedBy { it.createdAt }

    suspend fun joinEventWaitlist(organizationId: String, eventId: String, userId: String) {
        eventMutationCoordinator.joinWaitlist(ChurchEventWaitlistMutation(organizationId, eventId, userId))
    }

    suspend fun acceptEventWaitlistOffer(organizationId: String, eventId: String, userId: String) {
        eventMutationCoordinator.acceptWaitlistOffer(ChurchEventWaitlistMutation(organizationId, eventId, userId))
    }

    suspend fun leaveEventWaitlist(organizationId: String, eventId: String, userId: String) {
        eventMutationCoordinator.leaveWaitlist(ChurchEventWaitlistMutation(organizationId, eventId, userId))
    }

    suspend fun loadEventAttendance(organizationId: String, eventId: String): List<ChurchEventAttendanceDto> =
        client.from("church_event_attendance").select {
            filter { eq("organization_id", organizationId); eq("event_id", eventId) }
        }.decodeList<ChurchEventAttendanceDto>().sortedByDescending { it.checkedInAt }

    suspend fun checkInEventAttendee(
        organizationId: String,
        eventId: String,
        userId: String,
        checkedInBy: String,
        note: String = ""
    ) {
        eventMutationCoordinator.checkInAttendee(
            ChurchEventAttendanceMutation(organizationId, eventId, userId, checkedInBy, note)
        )
    }

    suspend fun removeEventAttendance(organizationId: String, eventId: String, userId: String) {
        eventMutationCoordinator.removeAttendance(
            ChurchEventAttendanceMutation(organizationId, eventId, userId, checkedInBy = userId)
        )
    }

    suspend fun loadEventReminders(
        organizationId: String,
        eventId: String,
        userId: String
    ): List<ChurchEventReminderDto> =
        client.from("church_event_reminders").select {
            filter {
                eq("organization_id", organizationId)
                eq("event_id", eventId)
                eq("user_id", userId)
            }
        }.decodeList<ChurchEventReminderDto>()

    suspend fun setEventReminder(organizationId: String, eventId: String, userId: String, minutesBefore: Int) {
        val current = loadEventReminders(organizationId, eventId, userId)
        if (current.none { it.minutesBefore == minutesBefore }) {
            eventMutationCoordinator.setReminder(
                ChurchEventReminderMutation(organizationId, eventId, userId, minutesBefore)
            )
        }
    }

    suspend fun removeEventReminder(organizationId: String, eventId: String, userId: String, minutesBefore: Int) {
        eventMutationCoordinator.removeReminder(
            ChurchEventReminderMutation(organizationId, eventId, userId, minutesBefore)
        )
    }

    /**
     * Returns only the signed-in member's read receipts. RLS on
     * church_announcement_reads independently restricts rows to auth.uid();
     * this explicit user filter keeps the client query narrow as well.
     */
    suspend fun loadReadAnnouncementIds(
        organizationId: String,
        userId: String
    ): Set<String> = client.from("church_announcement_reads").select {
        filter {
            eq("organization_id", organizationId)
            eq("user_id", userId)
        }
    }.decodeList<AnnouncementReadDto>()
        .mapTo(linkedSetOf()) { it.announcementId }

    suspend fun markAnnouncementRead(organizationId: String, announcementId: String, userId: String) {
        val existing = client.from("church_announcement_reads").select {
            filter {
                eq("organization_id", organizationId)
                eq("announcement_id", announcementId)
                eq("user_id", userId)
            }
        }.decodeList<AnnouncementReadDto>()
        if (existing.isEmpty()) {
            client.from("church_announcement_reads").insert(mapOf(
                "organization_id" to organizationId,
                "announcement_id" to announcementId,
                "user_id" to userId
            ))
        }
    }

    suspend fun saveEventRsvp(
        organizationId: String,
        eventId: String,
        userId: String,
        response: String,
        note: String = ""
    ) {
        eventMutationCoordinator.saveRsvp(
            ChurchEventRsvpMutation(
                organizationId = organizationId,
                eventId = eventId,
                userId = userId,
                response = response,
                note = note
            )
        )
    }
}
