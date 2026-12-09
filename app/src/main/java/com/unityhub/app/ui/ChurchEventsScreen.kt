package com.unityhub.app.ui

import com.unityhub.app.ui.components.unityHubSmoothFlingBehavior

import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Divider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.unityhub.app.data.ChurchEventDto
import com.unityhub.app.data.ChurchEventRsvpDto
import com.unityhub.app.data.ChurchEventAttendanceDto
import com.unityhub.app.data.ChurchEventWaitlistDto
import com.unityhub.app.data.ServicePlanDto
import com.unityhub.app.data.RehearsalDto
import com.unityhub.app.data.ServicePlanRepository
import com.unityhub.app.data.RehearsalRepository
import com.unityhub.app.data.ServiceAssignmentRepository
import com.unityhub.app.data.CommunityAssetRepository
import com.unityhub.app.data.SongSetlistRepository
import com.unityhub.app.data.CommunityFeatureRepository
import com.unityhub.app.data.CommunityEventsCache
import com.unityhub.app.data.CommunityMutationCacheInvalidator
import com.unityhub.app.data.CommunityEventsSnapshot
import com.unityhub.app.data.SupabaseClientProvider
import com.unityhub.app.data.TeamAccessRules
import com.unityhub.app.ui.components.UnityHubEmptyState
import com.unityhub.app.ui.components.UnityHubFeedbackTone
import com.unityhub.app.ui.components.UnityHubInlineFeedback
import com.unityhub.app.ui.components.UnityHubLoadingState
import com.unityhub.app.ui.components.UnityHubSectionHeader
import com.unityhub.app.ui.components.UnityHubStatusChip
import com.unityhub.app.ui.components.UnityHubSurfaceCard
import com.unityhub.app.ui.components.UnityHubMonthCalendarGrid
import com.unityhub.app.ui.components.unityHubMonthGridDates
import com.unityhub.app.ui.components.CommunityFullScreenEditor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import com.unityhub.app.sync.ChurchEventReminderScheduler
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChurchEventsScreen(
    organizationId: String,
    userId: String,
    role: String?,
    openEventId: String? = null,
    onEventOpened: () -> Unit = {},
    onOpenSharedFiles: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val eventsCache = remember(context) { CommunityEventsCache(context) }
    val mutationCacheInvalidator = remember(eventsCache) {
        CommunityMutationCacheInvalidator(
            invalidateEventSnapshots = eventsCache::invalidateOrganization
        )
    }
    val repository = remember(mutationCacheInvalidator) {
        CommunityFeatureRepository(SupabaseClientProvider.client, mutationCacheInvalidator)
    }
    val assets = remember { CommunityAssetRepository(SupabaseClientProvider.client) }
    val serviceRepository = remember { ServicePlanRepository(SupabaseClientProvider.client) }
    val rehearsalRepository = remember { RehearsalRepository(SupabaseClientProvider.client) }
    val teamRepository = remember { ServiceAssignmentRepository(SupabaseClientProvider.client) }
    val zone = remember { ZoneId.systemDefault() }
    val canManage = role == "admin" || role == "worship_leader"
    val canRespond = TeamAccessRules.canParticipate(role)

    var events by remember(organizationId, userId) { mutableStateOf<List<ChurchEventDto>>(emptyList()) }
    val myRsvps = remember(organizationId, userId) { mutableStateMapOf<String, String>() }
    var loading by remember(organizationId, userId) { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var showingCachedEvents by remember(organizationId, userId) { mutableStateOf(false) }
    var cachedEventsAtMillis by remember(organizationId, userId) { mutableStateOf<Long?>(null) }
    var filter by rememberSaveable(organizationId) { mutableStateOf("upcoming") }
    var viewMode by rememberSaveable(organizationId) { mutableStateOf("list") }
    var search by rememberSaveable(organizationId) { mutableStateOf("") }
    var categoryFilter by rememberSaveable(organizationId) { mutableStateOf("all") }
    var dateRangeStartIso by rememberSaveable(organizationId) { mutableStateOf("") }
    var dateRangeEndIso by rememberSaveable(organizationId) { mutableStateOf("") }
    var filterDialogOpen by rememberSaveable(organizationId) { mutableStateOf(false) }
    var displayedMonth by rememberSaveable { mutableStateOf(YearMonth.now()) }
    var selectedDate by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var eventDetail by remember { mutableStateOf<ChurchEventDto?>(null) }
    var detailRsvps by remember { mutableStateOf<List<ChurchEventRsvpDto>>(emptyList()) }
    var detailWaitlist by remember { mutableStateOf<List<ChurchEventWaitlistDto>>(emptyList()) }
    var detailAttendance by remember { mutableStateOf<List<ChurchEventAttendanceDto>>(emptyList()) }
    var detailReminders by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var eventMembers by remember { mutableStateOf<List<com.unityhub.app.data.ServiceMemberOption>>(emptyList()) }
    var servicePlans by remember { mutableStateOf<List<ServicePlanDto>>(emptyList()) }
    var rehearsals by remember { mutableStateOf<List<RehearsalDto>>(emptyList()) }
    var createDialogOpen by rememberSaveable { mutableStateOf(false) }
    var editingEventId by remember { mutableStateOf<String?>(null) }

    var title by rememberSaveable { mutableStateOf("") }
    var summary by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Church") }
    var startDate by rememberSaveable { mutableStateOf(LocalDate.now().plusDays(7)) }
    var endDate by rememberSaveable { mutableStateOf(LocalDate.now().plusDays(7)) }
    var startTime by rememberSaveable { mutableStateOf("09:00") }
    var endTime by rememberSaveable { mutableStateOf("12:00") }
    var venue by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var meetingUrl by rememberSaveable { mutableStateOf("") }
    var audience by rememberSaveable { mutableStateOf("organization") }
    var capacityText by rememberSaveable { mutableStateOf("") }
    var waitlistEnabled by rememberSaveable { mutableStateOf(false) }
    var recurrenceWeekly by rememberSaveable { mutableStateOf(false) }
    var recurrenceUntil by rememberSaveable { mutableStateOf(LocalDate.now().plusMonths(3)) }
    var eventEditorTimeZoneId by rememberSaveable(organizationId) { mutableStateOf(zone.id) }
    var bannerPath by rememberSaveable { mutableStateOf<String?>(null) }
    var linkedServicePlanId by rememberSaveable { mutableStateOf("") }
    var linkedRehearsalId by rememberSaveable { mutableStateOf("") }
    var linkedMinistryPositionId by rememberSaveable { mutableStateOf("") }
    var linkedSharedFileId by rememberSaveable { mutableStateOf("") }
    var uploadingBanner by remember { mutableStateOf(false) }
    var bannerUrl by remember(eventDetail?.id, bannerPath) { mutableStateOf<String?>(null) }
    var showAttendance by rememberSaveable { mutableStateOf(false) }
    var detailLoading by remember { mutableStateOf(false) }
    var serviceAndRehearsalLoadError by remember { mutableStateOf("") }

    fun reload() {
        scope.launch {
            loading = true
            error = ""
            if (events.isEmpty() && !showingCachedEvents) {
                eventsCache.load(userId, organizationId)?.let { snapshot ->
                    events = snapshot.events
                    cachedEventsAtMillis = snapshot.savedAtMillis
                    showingCachedEvents = true
                }
            }
            try {
                val loadedEvents = repository.loadEvents(organizationId)
                val loadedRsvps = repository.loadMyEventRsvps(organizationId, userId)
                servicePlans = serviceRepository.loadPlans(organizationId)
                rehearsals = rehearsalRepository.loadRehearsals(organizationId)
                eventMembers = teamRepository.loadTeamMembers(organizationId)
                events = loadedEvents
                val savedAt = System.currentTimeMillis()
                eventsCache.saveScoped(
                    userId,
                    organizationId,
                    CommunityEventsSnapshot(loadedEvents.filter { it.status == "published" && it.audience == "organization" }, savedAt)
                )
                cachedEventsAtMillis = savedAt
                showingCachedEvents = false
                myRsvps.clear()
                loadedRsvps.forEach { myRsvps[it.eventId] = it.response }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = if (showingCachedEvents) {
                    "Showing saved church events. Connect to refresh the list."
                } else {
                    failure.message ?: "Events could not be loaded. Check your connection and retry."
                }
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(organizationId, userId) { reload() }

    LaunchedEffect(openEventId, events) {
        val requested = openEventId ?: return@LaunchedEffect
        val target = events.firstOrNull { it.id == requested }
        if (target != null) {
            eventDetail = target
            onEventOpened()
        }
    }

    LaunchedEffect(eventDetail?.id, eventDetail?.startsAt) {
        val selected = eventDetail ?: return@LaunchedEffect
        detailLoading = true
        try {
            detailRsvps = repository.loadEventRsvps(organizationId, selected.id)
            detailWaitlist = repository.loadEventWaitlist(organizationId, selected.id)
            detailAttendance = repository.loadEventAttendance(organizationId, selected.id)
            detailReminders = repository.loadEventReminders(organizationId, selected.id, userId)
                .map { it.minutesBefore }.toSet()
            bannerUrl = selected.bannerPath?.let {
                runCatching { assets.createSignedUrl(organizationId, it) }.getOrNull()
            }
        } catch (failure: Exception) {
            error = failure.message ?: "Event details could not be loaded."
        } finally {
            detailLoading = false
        }
    }

    val eventBannerPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                uploadingBanner = true
                error = ""
                try {
                    val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            val output = ByteArrayOutputStream()
                            val buffer = ByteArray(16 * 1024)
                            var total = 0
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= CommunityAssetRepository.MAX_ASSET_BYTES) {
                                    "Choose an event image smaller than 10 MB."
                                }
                                output.write(buffer, 0, count)
                            }
                            output.toByteArray()
                        } ?: error("The selected image could not be opened.")
                    }
                    bannerPath = assets.uploadEventBanner(
                        organizationId, editingEventId ?: "drafts",
                        uri.lastPathSegment.orEmpty(), mime, bytes
                    )
                    eventDetail?.let { selected ->
                        bannerUrl = runCatching { assets.createSignedUrl(organizationId, bannerPath!!) }.getOrNull()
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    error = failure.message ?: "The event banner could not be uploaded."
                } finally {
                    uploadingBanner = false
                }
            }
        }
    }

    fun pickDate(initial: LocalDate, onChosen: (LocalDate) -> Unit) {
        DatePickerDialog(
            context,
            { _, year, month, day -> onChosen(LocalDate.of(year, month + 1, day)) },
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth
        ).show()
    }

    fun toInstant(date: LocalDate, time: String, originalInstant: String? = null): String =
        churchEventEditorInstant(date, time, eventEditorTimeZoneId, originalInstant)

    fun resetEventEditor() {
        editingEventId = null
        title = ""
        summary = ""
        description = ""
        category = "Church"
        startDate = LocalDate.now().plusDays(7)
        endDate = startDate
        startTime = "09:00"
        endTime = "12:00"
        venue = ""
        address = ""
        meetingUrl = ""
        audience = "organization"
        capacityText = ""
        waitlistEnabled = false
        recurrenceWeekly = false
        recurrenceUntil = LocalDate.now().plusMonths(3)
        eventEditorTimeZoneId = zone.id
        bannerPath = null
        linkedServicePlanId = ""
        linkedRehearsalId = ""
        linkedMinistryPositionId = ""
        linkedSharedFileId = ""
    }

    fun editEvent(event: ChurchEventDto) {
        val schedule = churchEventEditorSchedule(event.startsAt, event.endsAt, event.timeZone)
        if (schedule == null) {
            error = "This event has an invalid schedule and cannot be edited safely."
            return
        }
        editingEventId = event.id
        eventEditorTimeZoneId = schedule.timeZoneId
        title = event.title
        summary = event.summary
        description = event.description
        category = event.category
        startDate = schedule.startDate
        endDate = schedule.endDate
        startTime = schedule.startTime
        endTime = schedule.endTime
        venue = event.venue
        address = event.address
        meetingUrl = event.meetingUrl
        audience = event.audience
        capacityText = event.capacity?.toString().orEmpty()
        waitlistEnabled = event.waitlistEnabled
        recurrenceWeekly = event.recurrenceRule?.contains("FREQ=WEEKLY") == true
        recurrenceUntil = event.recurrenceRule?.split(';')?.firstOrNull { it.startsWith("UNTIL=") }
            ?.substringAfter("UNTIL=")
            ?.let { runCatching { LocalDate.parse(it, DateTimeFormatter.BASIC_ISO_DATE) }.getOrNull() }
            ?: LocalDate.now().plusMonths(3)
        bannerPath = event.bannerPath
        linkedServicePlanId = event.linkedServicePlanId.orEmpty()
        linkedRehearsalId = event.linkedRehearsalId.orEmpty()
        linkedMinistryPositionId = event.ministryPositionId.orEmpty()
        linkedSharedFileId = event.linkedSharedFileId.orEmpty()
        createDialogOpen = true
    }

    fun saveEvent() {
        if (title.trim().isEmpty()) {
            error = "Enter an event title."
            return
        }
        if (endDate.isBefore(startDate) || (endDate == startDate &&
                runCatching { LocalTime.parse(endTime).isAfter(LocalTime.parse(startTime)) }.getOrDefault(false).not()
            )
        ) {
            error = "Choose an end date and time after the start."
            return
        }
        val capacity = capacityText.takeIf(String::isNotBlank)?.toIntOrNull()
        if (capacityText.isNotBlank() && (capacity == null || capacity !in 1..100_000)) {
            error = "Enter a valid event capacity."
            return
        }
        val recurrence = if (recurrenceWeekly) {
            "FREQ=WEEKLY;UNTIL=${recurrenceUntil.format(DateTimeFormatter.BASIC_ISO_DATE)}"
        } else null
        scope.launch {
            saving = true
            error = ""
            try {
                val existingId = editingEventId
                if (existingId == null) {
                    repository.createEvent(
                        organizationId = organizationId,
                        userId = userId,
                        title = title,
                        summary = summary,
                        description = description,
                        category = category,
                        startsAt = toInstant(startDate, startTime),
                        endsAt = toInstant(endDate, endTime),
                        timeZone = eventEditorTimeZoneId,
                        venue = venue,
                        address = address,
                        meetingUrl = meetingUrl,
                        audience = audience,
                        capacity = capacity,
                        waitlistEnabled = waitlistEnabled,
                        recurrenceRule = recurrence,
                        bannerPath = bannerPath,
                        linkedServicePlanId = linkedServicePlanId.ifBlank { null },
                        linkedRehearsalId = linkedRehearsalId.ifBlank { null },
                        ministryPositionId = linkedMinistryPositionId.ifBlank { null },
                        linkedSharedFileId = linkedSharedFileId.ifBlank { null }
                    )
                } else {
                    val existingEvent = events.firstOrNull { it.id == existingId }
                    repository.updateEvent(
                        organizationId, existingId, title, summary, description, category,
                        toInstant(startDate, startTime, existingEvent?.startsAt),
                        toInstant(endDate, endTime, existingEvent?.endsAt), eventEditorTimeZoneId,
                        venue, address, meetingUrl, audience, capacity, waitlistEnabled,
                        recurrence, bannerPath, linkedServicePlanId.ifBlank { null },
                        linkedRehearsalId.ifBlank { null }, linkedMinistryPositionId.ifBlank { null },
                        linkedSharedFileId.ifBlank { null }
                    )
                }
                createDialogOpen = false
                resetEventEditor()
                reload()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = failure.message ?: "Event draft could not be saved."
            } finally {
                saving = false
            }
        }
    }

    fun changeStatus(event: ChurchEventDto, status: String) {
        scope.launch {
            saving = true
            error = ""
            try {
                repository.updateEventStatus(organizationId, event.id, status)
                reload()
            } catch (failure: Exception) {
                error = failure.message ?: "Event status could not be updated."
            } finally {
                saving = false
            }
        }
    }

    suspend fun acceptActiveWaitlistOffer(event: ChurchEventDto) {
        if (event.status != "published") return
        val offer = repository.loadEventWaitlist(organizationId, event.id)
            .firstOrNull { row ->
                row.userId == userId && row.status == "offered" &&
                    (row.offerExpiresAt?.let { runCatching { Instant.parse(it).isAfter(Instant.now()) }.getOrDefault(false) } == true)
            } ?: return
        repository.acceptEventWaitlistOffer(organizationId, event.id, userId)
        detailWaitlist = repository.loadEventWaitlist(organizationId, event.id)
        detailRsvps = repository.loadEventRsvps(organizationId, event.id)
    }

    fun saveRsvp(event: ChurchEventDto, response: String) {
        scope.launch {
            saving = true
            error = ""
            try {
                repository.saveEventRsvp(organizationId, event.id, userId, response)
                myRsvps[event.id] = response
                if (response == "going") acceptActiveWaitlistOffer(event)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                // A network interruption can happen after the server committed the RSVP.
                // Re-read this user's row before telling them the action failed.
                val confirmedResponse = try {
                    repository.loadMyEventRsvps(organizationId, userId)
                        .firstOrNull { it.eventId == event.id }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
                if (confirmedResponse?.response == response) {
                    myRsvps[event.id] = response
                    if (response == "going") runCatching { acceptActiveWaitlistOffer(event) }
                    error = "Your response was saved and has been checked with the server."
                } else {
                    error = failure.message ?: "Your RSVP could not be confirmed. Your previous response is unchanged."
                }
            } finally {
                saving = false
            }
        }
    }

    fun openEventDetails(event: ChurchEventDto) {
        eventDetail = event
    }

    fun setReminder(minutesBefore: Int) {
        val selected = eventDetail ?: return
        scope.launch {
            saving = true
            try {
                detailReminders.forEach { old ->
                    repository.removeEventReminder(organizationId, selected.id, userId, old)
                }
                detailReminders = emptySet()
                ChurchEventReminderScheduler.cancel(context, userId, selected.id)
                repository.setEventReminder(organizationId, selected.id, userId, minutesBefore)
                val scheduled = ChurchEventReminderScheduler.schedule(
                    context, userId, organizationId, selected, minutesBefore, zone = zone
                )
                if (scheduled) {
                    detailReminders = setOf(minutesBefore)
                } else {
                    repository.removeEventReminder(organizationId, selected.id, userId, minutesBefore)
                    detailReminders = emptySet()
                    error = "The event is too close for that reminder. Choose an earlier reminder time."
                }
            } catch (failure: Exception) {
                error = failure.message ?: "The event reminder could not be scheduled."
            } finally {
                saving = false
            }
        }
    }

    fun clearReminder() {
        val selected = eventDetail ?: return
        scope.launch {
            saving = true
            try {
                detailReminders.forEach { old ->
                    repository.removeEventReminder(organizationId, selected.id, userId, old)
                }
                ChurchEventReminderScheduler.cancel(context, userId, selected.id)
                detailReminders = emptySet()
            } catch (failure: Exception) {
                error = failure.message ?: "The event reminder could not be removed."
            } finally {
                saving = false
            }
        }
    }

    fun joinWaitlist(event: ChurchEventDto) {
        scope.launch {
            saving = true
            try {
                repository.joinEventWaitlist(organizationId, event.id, userId)
                detailWaitlist = repository.loadEventWaitlist(organizationId, event.id)
            } catch (failure: Exception) {
                error = failure.message ?: "You could not be added to the event waitlist."
            } finally {
                saving = false
            }
        }
    }

    fun leaveWaitlist(event: ChurchEventDto) {
        scope.launch {
            saving = true
            try {
                repository.leaveEventWaitlist(organizationId, event.id, userId)
                detailWaitlist = repository.loadEventWaitlist(organizationId, event.id)
            } catch (failure: Exception) {
                error = failure.message ?: "Your waitlist position could not be cancelled."
            } finally {
                saving = false
            }
        }
    }

    fun checkInAttendee(event: ChurchEventDto, attendeeId: String) {
        scope.launch {
            saving = true
            try {
                repository.checkInEventAttendee(organizationId, event.id, attendeeId, userId)
                detailAttendance = repository.loadEventAttendance(organizationId, event.id)
            } catch (failure: Exception) {
                error = failure.message ?: "The attendee could not be checked in."
            } finally {
                saving = false
            }
        }
    }

    fun undoCheckIn(event: ChurchEventDto, attendeeId: String) {
        scope.launch {
            saving = true
            try {
                repository.removeEventAttendance(organizationId, event.id, attendeeId)
                detailAttendance = repository.loadEventAttendance(organizationId, event.id)
            } catch (failure: Exception) {
                error = failure.message ?: "The check-in could not be undone."
            } finally {
                saving = false
            }
        }
    }

    val today = LocalDate.now(zone)
    val dateRangeStart = dateRangeStartIso.takeIf(String::isNotBlank)?.let { LocalDate.parse(it) }
    val dateRangeEnd = dateRangeEndIso.takeIf(String::isNotBlank)?.let { LocalDate.parse(it) }
    val dateRangeActive = dateRangeStart != null && dateRangeEnd != null
    // Upcoming and Past remain time-correct when a custom range spans both
    // sides of today. Drafts and cancelled events use the full chosen range.
    val dateRangeWindowStart = if (!dateRangeActive) null else when (filter) {
        "upcoming" -> maxOf(dateRangeStart!!, today)
        else -> dateRangeStart
    }
    val dateRangeWindowEnd = if (!dateRangeActive) null else when (filter) {
        "past" -> minOf(dateRangeEnd!!, today.minusDays(1))
        else -> dateRangeEnd
    }
    val dateRangeWindowValid = dateRangeWindowStart != null &&
        dateRangeWindowEnd != null &&
        !dateRangeWindowEnd.isBefore(dateRangeWindowStart)
    val categories = events.map { it.category }.filter(String::isNotBlank).distinct().sorted()
    val filtered = events.filter { event ->
        val matchesStatus = when (filter) {
            "past" -> churchEventIsPast(event, today, zone) && event.status == "published"
            "draft" -> canManage && event.status == "draft"
            "cancelled" -> event.status == "cancelled"
            else -> if (dateRangeActive) {
                event.status == "published" && churchEventHasUpcomingOccurrenceInDateRange(
                    event,
                    dateRangeStart!!,
                    dateRangeEnd!!,
                    today,
                    zone
                )
            } else {
                churchEventHasUpcomingOccurrence(event, today, zone) && event.status == "published"
            }
        }
        val matchesDateRange = if (dateRangeActive) {
            dateRangeWindowValid && churchEventHasOccurrenceInDateRange(
                event,
                dateRangeWindowStart!!,
                dateRangeWindowEnd!!,
                zone
            )
        } else {
            true
        }
        matchesStatus &&
            matchesDateRange &&
            (search.isBlank() || listOf(event.title, event.summary, event.description, event.venue)
                .any { it.contains(search.trim(), ignoreCase = true) }) &&
            (categoryFilter == "all" || event.category == categoryFilter)
    }
    val calendarDates = remember(displayedMonth) { unityHubMonthGridDates(displayedMonth) }
    val monthWindowStart = dateRangeWindowStart?.let { maxOf(calendarDates.first(), it) } ?: calendarDates.first()
    val monthWindowEnd = dateRangeWindowEnd?.let { minOf(calendarDates.last(), it) } ?: calendarDates.last()
    val monthEvents = if (monthWindowEnd.isBefore(monthWindowStart)) {
        emptyList()
    } else {
        expandChurchEventOccurrences(filtered, monthWindowStart, monthWindowEnd, zone)
    }
    val monthEventCounts = remember(monthEvents, calendarDates, zone) {
        calendarDates.associateWith { date ->
            monthEvents.count { event -> churchEventOverlapsLocalDate(event, date, zone) }
        }
    }
    val agendaWindowStart = dateRangeWindowStart?.let { maxOf(selectedDate, it) } ?: selectedDate
    val agendaWindowEnd = dateRangeWindowEnd?.let { minOf(selectedDate.plusDays(13), it) } ?: selectedDate.plusDays(13)
    val agendaEvents = if (agendaWindowEnd.isBefore(agendaWindowStart)) {
        emptyList()
    } else {
        expandChurchEventOccurrences(filtered, agendaWindowStart, agendaWindowEnd, zone)
    }
    val listEvents = if (dateRangeActive && dateRangeWindowValid) {
        expandChurchEventOccurrences(filtered, dateRangeWindowStart!!, dateRangeWindowEnd!!, zone)
    } else if (dateRangeActive) {
        emptyList()
    } else {
        filtered
    }
    val displayEvents = when (viewMode) {
        "month" -> monthEvents
        "agenda" -> agendaEvents
        else -> listEvents
    }

    PullToRefreshBox(
        isRefreshing = loading && events.isNotEmpty(),
        onRefresh = { reload() },
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
        flingBehavior = unityHubSmoothFlingBehavior(),
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            UnityHubSectionHeader(
                title = "Events",
                supportingText = "Discover church events and manage your responses.",
                actionLabel = if (canManage && events.isNotEmpty()) "Create" else null,
                onAction = { resetEventEditor(); createDialogOpen = true }
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                IconButton(onClick = { filterDialogOpen = true }) {
                    Icon(Icons.Default.FilterList, contentDescription = "Event filters")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(selected = viewMode == "agenda", onClick = { viewMode = "agenda" }, label = { Text("Agenda") })
                    FilterChip(selected = viewMode == "month", onClick = { viewMode = "month" }, label = { Text("Month") })
                    FilterChip(selected = viewMode == "list", onClick = { viewMode = "list" }, label = { Text("List") })
                }
            }
        }
        if (viewMode == "month") {
            item {
                UnityHubSurfaceCard(contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { displayedMonth = displayedMonth.minusMonths(1) }) {
                                Icon(Icons.Default.Event, contentDescription = "Previous month")
                            }
                            Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                                Text(
                                    displayedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                TextButton(onClick = {
                                    displayedMonth = YearMonth.now()
                                    selectedDate = LocalDate.now(zone)
                                }) { Text("Today") }
                            }
                            TextButton(onClick = { displayedMonth = displayedMonth.plusMonths(1) }) {
                                Icon(Icons.Default.Event, contentDescription = "Next month")
                            }
                        }
                        UnityHubMonthCalendarGrid(
                            displayedMonth = displayedMonth,
                            selectedDate = selectedDate,
                            onDateSelected = { date ->
                                selectedDate = date
                                displayedMonth = YearMonth.from(date)
                            },
                            dayDescription = { calendarDay ->
                                val count = monthEventCounts[calendarDay.date] ?: 0
                                when (count) {
                                    0 -> "No events"
                                    1 -> "1 event"
                                    else -> "$count events"
                                }
                            },
                            dayContent = { calendarDay ->
                                val count = monthEventCounts[calendarDay.date] ?: 0
                                if (count > 0) {
                                    Text(
                                        if (count > 9) "9+" else count.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (calendarDay.isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                } else {
                                    androidx.compose.foundation.layout.Box(Modifier.size(12.dp))
                                }
                            }
                        )
                        Text(
                            "Selected · ${selectedDate.format(DateTimeFormatter.ofPattern("MM-dd-yyyy", Locale.US))}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
        if (showingCachedEvents && cachedEventsAtMillis != null) {
            item {
                Text(
                    "Offline copy · last updated " + java.text.DateFormat.getDateTimeInstance()
                        .format(java.util.Date(cachedEventsAtMillis!!)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (error.isNotBlank()) {
            item {
                UnityHubInlineFeedback(
                    message = error,
                    tone = if (error.startsWith("Your response was saved")) UnityHubFeedbackTone.Success else UnityHubFeedbackTone.Error,
                    actionLabel = "Retry",
                    onAction = ::reload
                )
            }
        }
        if (loading && !showingCachedEvents) {
            item { UnityHubLoadingState(label = "Loading events") }
        } else if (displayEvents.isEmpty() && error.isBlank()) {
            item {
                UnityHubEmptyState(
                    title = if (events.isEmpty()) "No events yet" else "No matching events",
                    description = if (events.isEmpty()) {
                        if (canManage) "Create a church event to share it with members and coordinate attendance."
                        else "Church events will appear here when a leader publishes them."
                    } else {
                        "No events match the current status, date range, category or search. Clear the filters to see the full event list."
                    },
                    actionLabel = when {
                        events.isEmpty() && canManage -> "Create event"
                        events.isNotEmpty() -> "Clear filters"
                        else -> null
                    },
                    onAction = when {
                        events.isEmpty() && canManage -> ({
                            resetEventEditor()
                            createDialogOpen = true
                        })
                        events.isNotEmpty() -> ({
                            filter = "upcoming"
                            search = ""
                            categoryFilter = "all"
                            dateRangeStartIso = ""
                            dateRangeEndIso = ""
                            viewMode = "list"
                            selectedDate = LocalDate.now(zone)
                            displayedMonth = YearMonth.now()
                        })
                        else -> null
                    }
                )
            }
        } else {
            items(displayEvents, key = { "${it.id}-${it.startsAt}" }) { event ->
                UnityHubSurfaceCard(contentPadding = PaddingValues(15.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    event.title,
                                    modifier = Modifier.clickable { openEventDetails(event) },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(event.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            UnityHubStatusChip(
                                label = event.status.replaceFirstChar(Char::uppercase),
                                tone = when (event.status) {
                                    "published" -> UnityHubFeedbackTone.Success
                                    "completed" -> UnityHubFeedbackTone.Warning
                                    "cancelled", "archived" -> UnityHubFeedbackTone.Error
                                    else -> UnityHubFeedbackTone.Neutral
                                }
                            )
                        }
                        Text(
                            formatChurchEventDateRange(event.startsAt, event.endsAt, event.timeZone),
                            style = MaterialTheme.typography.bodySmall
                        )
                        val organizerName = eventMembers.firstOrNull { it.userId == event.organizerId }?.displayName
                        Text(
                            "Organized by " + organizerName?.takeIf(String::isNotBlank).orEmpty()
                                .ifBlank { "Not available" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (event.venue.isNotBlank()) Text(event.venue, style = MaterialTheme.typography.bodySmall)
                        if (event.address.isNotBlank()) Text(event.address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (event.summary.isNotBlank()) Text(event.summary, style = MaterialTheme.typography.bodySmall)
                        if (event.description.isNotBlank()) Text(event.description, style = MaterialTheme.typography.bodySmall)
                        if (event.meetingUrl.isNotBlank()) Text(event.meetingUrl, style = MaterialTheme.typography.labelSmall)
                        if (event.capacity != null) {
                            Text("Capacity · ${event.capacity}", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (event.recurrenceRule?.contains("FREQ=WEEKLY") == true) {
                            Text("Repeats weekly", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { openEventDetails(event) }) { Text("Details and attendees") }
                            if (canManage) TextButton(onClick = { editEvent(event) }) { Text("Edit") }
                        }

                        if (canManage) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (event.status == "draft") {
                                    TextButton(onClick = { changeStatus(event, "published") }, enabled = !saving) { Text("Publish") }
                                } else if (event.status == "published") {
                                    TextButton(onClick = { changeStatus(event, "cancelled") }, enabled = !saving) { Text("Cancel event") }
                                } else if (event.status == "cancelled") {
                                    TextButton(onClick = { changeStatus(event, "published") }, enabled = !saving) { Text("Republish") }
                                }
                                TextButton(onClick = { changeStatus(event, "archived") }, enabled = !saving) { Text("Archive") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (filterDialogOpen) {
        AlertDialog(
            onDismissRequest = { filterDialogOpen = false },
            title = { Text("Event filters") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Search events") },
                        singleLine = true
                    )
                    Text("Status", style = MaterialTheme.typography.labelLarge)
                    listOf("upcoming", "past", "cancelled").plus(if (canManage) listOf("draft") else emptyList()).forEach { key ->
                        FilterChip(
                            selected = filter == key,
                            onClick = { filter = key },
                            label = { Text(key.replaceFirstChar(Char::uppercase)) }
                        )
                    }
                    ChurchEventDateRangeFilterControls(
                        startLabel = dateRangeStart?.let {
                            "From · " + it.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
                        } ?: "From · Select date",
                        endLabel = dateRangeEnd?.let {
                            "Through · " + it.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
                        } ?: "Through · Select date",
                        hasRange = dateRangeActive,
                        onPickStart = {
                            pickDate(dateRangeStart ?: today) { chosen ->
                                val end = dateRangeEnd
                                dateRangeStartIso = chosen.toString()
                                dateRangeEndIso = if (end == null || end.isBefore(chosen)) chosen.toString() else end.toString()
                            }
                        },
                        onPickEnd = {
                            pickDate(dateRangeEnd ?: dateRangeStart ?: today) { chosen ->
                                val start = dateRangeStart
                                dateRangeEndIso = chosen.toString()
                                dateRangeStartIso = if (start == null || start.isAfter(chosen)) chosen.toString() else start.toString()
                            }
                        },
                        onClear = {
                            dateRangeStartIso = ""
                            dateRangeEndIso = ""
                        }
                    )
                    Text("Category", style = MaterialTheme.typography.labelLarge)
                    FilterChip(
                        selected = categoryFilter == "all",
                        onClick = { categoryFilter = "all" },
                        label = { Text("All categories") }
                    )
                    categories.forEach { value ->
                        FilterChip(
                            selected = categoryFilter == value,
                            onClick = { categoryFilter = if (categoryFilter == value) "all" else value },
                            label = { Text(value) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    dateRangeStart?.let {
                        selectedDate = it
                        displayedMonth = YearMonth.from(it)
                    }
                    filterDialogOpen = false
                }) { Text("Done") }
            },
            dismissButton = {
                TextButton(onClick = {
                    filter = "upcoming"
                    search = ""
                    categoryFilter = "all"
                    dateRangeStartIso = ""
                    dateRangeEndIso = ""
                }) { Text("Clear") }
            }
        )
    }

    if (eventDetail != null) {
        val selected = eventDetail!!
        val goingCount = detailRsvps.count { it.response == "going" }
        val maybeCount = detailRsvps.count { it.response == "maybe" }
        val checkedInUsers = detailAttendance.map { it.userId }.toSet()
        val myWaitlistEntry = detailWaitlist.firstOrNull {
            it.userId == userId && it.status in setOf("waiting", "offered")
        }
        val activeWaitlistOffer = myWaitlistEntry?.status == "offered" &&
            myWaitlistEntry.offerExpiresAt?.let {
                runCatching { Instant.parse(it).isAfter(Instant.now()) }.getOrDefault(false)
            } == true
        val isFull = selected.capacity != null && goingCount >= selected.capacity
        ChurchEventDetailsEditor(
            title = selected.title,
            subtitle = "${selected.category.ifBlank { "Church event" }} · ${selected.status.replace("_", " ").replaceFirstChar(Char::uppercase)}",
            canEdit = canManage,
            saving = saving,
            onClose = { eventDetail = null },
            onEdit = { editEvent(selected) }
        ) {
            Text("Event information", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            if (bannerUrl != null) {
                AsyncImage(
                    model = bannerUrl,
                    contentDescription = "Event banner",
                    modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            }
            Text(
                formatChurchEventDateRange(selected.startsAt, selected.endsAt, selected.timeZone),
                style = MaterialTheme.typography.bodyMedium
            )
            val detailOrganizerName = eventMembers.firstOrNull { it.userId == selected.organizerId }?.displayName
            Text(
                "Organized by " + detailOrganizerName?.takeIf(String::isNotBlank).orEmpty()
                    .ifBlank { "Not available" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (selected.venue.isNotBlank()) Text(selected.venue, style = MaterialTheme.typography.bodySmall)
            if (selected.address.isNotBlank()) Text(selected.address, style = MaterialTheme.typography.bodySmall)
            if (selected.summary.isNotBlank()) Text(selected.summary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            if (selected.description.isNotBlank()) Text(selected.description, style = MaterialTheme.typography.bodyMedium)
            if (selected.meetingUrl.isNotBlank()) Text("Meeting: " + selected.meetingUrl, style = MaterialTheme.typography.labelSmall)
            selected.linkedServicePlanId?.let { id ->
                servicePlans.firstOrNull { it.id == id }?.let { Text("Linked service · ${it.title}", style = MaterialTheme.typography.labelSmall) }
            }
            selected.linkedRehearsalId?.let { id ->
                rehearsals.firstOrNull { it.id == id }?.let { Text("Linked rehearsal · ${it.title}", style = MaterialTheme.typography.labelSmall) }
            }
            selected.ministryPositionId?.let {
                Text("Linked ministry position · $it", style = MaterialTheme.typography.labelSmall)
            }
            selected.linkedSharedFileId?.let {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("Shared resource linked", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                    TextButton(onClick = onOpenSharedFiles) { Text("Open files") }
                }
            }
            Divider()
            if (detailLoading) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(Modifier.size(20.dp))
                    Text("Loading responses and attendance", style = MaterialTheme.typography.bodySmall)
                }
            } else {
                Text("Responses", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("$goingCount going", style = MaterialTheme.typography.labelMedium)
                    Text("$maybeCount maybe", style = MaterialTheme.typography.labelMedium)
                    Text("${detailRsvps.size} total", style = MaterialTheme.typography.labelMedium)
                }
                if (selected.status == "published" && canRespond) {
                    Text("Your response", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("going", "maybe", "not_going").forEach { response ->
                            val canChoose = response != "going" || !isFull ||
                                myRsvps[selected.id] == "going" || activeWaitlistOffer
                            FilterChip(
                                selected = myRsvps[selected.id] == response,
                                onClick = { saveRsvp(selected, response) },
                                enabled = !saving && canChoose,
                                label = { Text(response.replace("_", " ").replaceFirstChar(Char::uppercase)) }
                            )
                        }
                    }
                    if (isFull && myRsvps[selected.id] != "going" && !activeWaitlistOffer) {
                        Text(
                            "This event is full. You can still change to Maybe or Not going, or join the waitlist.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (selected.capacity != null) {
                    Text(
                        "Capacity · $goingCount / ${selected.capacity}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isFull) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (canManage || selected.audience == "organization") {
                    Text("Attendees", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    if (detailRsvps.isEmpty()) {
                        Text("No responses yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    detailRsvps.forEach { rsvp ->
                        val member = eventMembers.firstOrNull { it.userId == rsvp.userId }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(member?.displayName ?: if (rsvp.userId == userId) "You" else "Member",
                                    style = MaterialTheme.typography.bodySmall)
                                Text(rsvp.response.replace("_", " ").replaceFirstChar(Char::uppercase),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (canManage && rsvp.response == "going") {
                                if (rsvp.userId in checkedInUsers) {
                                    TextButton(onClick = { undoCheckIn(selected, rsvp.userId) }, enabled = !saving) { Text("Undo check-in") }
                                } else {
                                    TextButton(onClick = { checkInAttendee(selected, rsvp.userId) }, enabled = !saving) { Text("Check in") }
                                }
                            } else if (rsvp.userId in checkedInUsers) {
                                UnityHubStatusChip(label = "Checked in", tone = UnityHubFeedbackTone.Success)
                            }
                        }
                    }
                }
                if (detailWaitlist.isNotEmpty()) {
                    Divider()
                    Text("Waitlist · ${detailWaitlist.count { it.status == "waiting" }} waiting",
                        style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    detailWaitlist.forEach { row ->
                        val member = eventMembers.firstOrNull { it.userId == row.userId }
                        Text((member?.displayName ?: if (row.userId == userId) "You" else "Member") +
                            " · " + row.status.replaceFirstChar(Char::uppercase),
                            style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (selected.status == "published" && canRespond && selected.waitlistEnabled) {
                    if (activeWaitlistOffer) {
                        Text("A place is being held for you until ${myWaitlistEntry?.offerExpiresAt}.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        Button(
                            onClick = { saveRsvp(selected, "going") },
                            enabled = !saving
                        ) { Text("Accept place") }
                        TextButton(onClick = { leaveWaitlist(selected) }, enabled = !saving) { Text("Decline offer") }
                    } else if (isFull && myWaitlistEntry == null) {
                        Button(onClick = { joinWaitlist(selected) }, enabled = !saving) { Text("Join waitlist") }
                    } else if (myWaitlistEntry != null) {
                        Text(
                            if (myWaitlistEntry.status == "offered") "Your waitlist offer has expired."
                            else "You are on the waitlist.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        TextButton(onClick = { leaveWaitlist(selected) }, enabled = !saving) { Text("Leave waitlist") }
                    }
                }
                if (selected.status == "published" && canRespond) {
                    Divider()
                    Text("Reminder", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(15, 60, 1440).forEach { minutes ->
                            FilterChip(
                                selected = minutes in detailReminders,
                                onClick = { setReminder(minutes) },
                                enabled = !saving,
                                label = { Text(ChurchEventReminderScheduler.labelFor(minutes)) }
                            )
                        }
                    }
                    if (detailReminders.isNotEmpty()) {
                        TextButton(onClick = ::clearReminder, enabled = !saving) { Text("Remove reminder") }
                    }
                }
                Text(
                    "${detailAttendance.size} attendee check-ins recorded.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (createDialogOpen) {
        CommunityFullScreenEditor(
            title = if (editingEventId == null) "Create event" else "Edit event",
            subtitle = if (editingEventId == null) {
                "New events are saved as drafts until you publish them."
            } else {
                "Changes keep the event's current publication state."
            },
            confirmLabel = if (saving) "Saving…" else if (editingEventId == null) "Save draft" else "Save changes",
            confirmEnabled = !saving && !uploadingBanner && title.isNotBlank(),
            dismissEnabled = !saving && !uploadingBanner,
            onDismiss = { createDialogOpen = false; resetEventEditor() },
            onConfirm = ::saveEvent
        ) {
            if (error.isNotBlank()) {
                UnityHubInlineFeedback(
                    message = error,
                    tone = UnityHubFeedbackTone.Error
                )
            }

            EventEditorSection(title = "Event details")
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(180) },
                label = { Text("Event title *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = category,
                onValueChange = { category = it.take(80) },
                label = { Text("Category") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = summary,
                onValueChange = { summary = it.take(280) },
                label = { Text("Short summary") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(8_000) },
                label = { Text("Description") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )

            EventEditorSection(title = "Date and location")
            OutlinedButton(
                onClick = { pickDate(startDate) { startDate = it; if (endDate.isBefore(it)) endDate = it } },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Start date · " + startDate)
            }
            OutlinedTextField(
                value = startTime,
                onValueChange = { startTime = it },
                label = { Text("Start time (HH:mm)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = { pickDate(endDate) { endDate = it } },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("End date · " + endDate)
            }
            OutlinedTextField(
                value = endTime,
                onValueChange = { endTime = it },
                label = { Text("End time (HH:mm)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = venue,
                onValueChange = { venue = it.take(250) },
                label = { Text("Venue") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = address,
                onValueChange = { address = it.take(400) },
                label = { Text("Address") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = meetingUrl,
                onValueChange = { meetingUrl = it.take(500) },
                label = { Text("Online meeting URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "Time zone · " + formatChurchEventTimeZoneLabel(eventEditorTimeZoneId),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            EventEditorSection(title = "Capacity and recurrence")
            OutlinedTextField(
                value = capacityText,
                onValueChange = { capacityText = it.filter(Char::isDigit).take(6) },
                label = { Text("Capacity (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Checkbox(checked = waitlistEnabled, onCheckedChange = { waitlistEnabled = it })
                Text("Enable waitlist when capacity is reached")
            }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Checkbox(checked = recurrenceWeekly, onCheckedChange = { recurrenceWeekly = it })
                Text("Repeat weekly")
            }
            if (recurrenceWeekly) {
                OutlinedButton(
                    onClick = { pickDate(recurrenceUntil) { recurrenceUntil = it } },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Repeat until · $recurrenceUntil")
                }
            }

            EventEditorSection(title = "Event banner")
            OutlinedButton(
                onClick = { eventBannerPicker.launch(arrayOf("image/jpeg", "image/png", "image/webp")) },
                enabled = !uploadingBanner,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Image, contentDescription = null)
                Text(if (bannerPath == null) "Add event banner" else "Replace event banner")
            }
            if (uploadingBanner) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(Modifier.size(18.dp))
                    Text("Uploading banner…", style = MaterialTheme.typography.bodySmall)
                }
            }
            if (bannerPath != null) {
                Text(
                    "Event banner is stored privately for church members.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            EventEditorSection(title = "Related services and rehearsals")
            Text("Link a service", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = linkedServicePlanId.isBlank(),
                    onClick = { linkedServicePlanId = "" },
                    label = { Text("None") }
                )
                servicePlans.take(4).forEach { plan ->
                    FilterChip(
                        selected = linkedServicePlanId == plan.id,
                        onClick = { linkedServicePlanId = if (linkedServicePlanId == plan.id) "" else plan.id },
                        label = { Text(plan.title.take(16)) }
                    )
                }
            }
            Text("Link a rehearsal", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = linkedRehearsalId.isBlank(),
                    onClick = { linkedRehearsalId = "" },
                    label = { Text("None") }
                )
                rehearsals.take(4).forEach { rehearsal ->
                    FilterChip(
                        selected = linkedRehearsalId == rehearsal.id,
                        onClick = { linkedRehearsalId = if (linkedRehearsalId == rehearsal.id) "" else rehearsal.id },
                        label = { Text(rehearsal.title.take(16)) }
                    )
                }
            }
            OutlinedTextField(
                value = linkedMinistryPositionId,
                onValueChange = { linkedMinistryPositionId = it.take(64) },
                label = { Text("Ministry position ID (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = linkedSharedFileId,
                onValueChange = { linkedSharedFileId = it.take(64) },
                label = { Text("Shared file ID (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            EventEditorSection(title = "Audience")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = audience == "organization",
                    onClick = { audience = "organization" },
                    label = { Text("Everyone") }
                )
                FilterChip(
                    selected = audience == "leaders",
                    onClick = { audience = "leaders" },
                    label = { Text("Leaders") }
                )
            }
        }
    }
}

}

@Composable
private fun EventEditorSection(title: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Divider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

