package com.unityhub.app.ui

import com.unityhub.app.ui.components.unityHubSmoothFlingBehavior

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.unityhub.app.data.AvailabilityCalendarProjection
import com.unityhub.app.data.CommunityCalendarRules
import com.unityhub.app.data.CommunityAvailabilityCache
import com.unityhub.app.data.CommunityMutationCacheInvalidator
import com.unityhub.app.data.CommunityFeatureRepository
import com.unityhub.app.data.MemberAvailabilityBlockDto
import com.unityhub.app.data.MemberLeaveRequestDto
import com.unityhub.app.data.MemberAvailabilityExceptionDto
import com.unityhub.app.data.ChurchEventDto
import com.unityhub.app.data.ChurchEventRsvpDto
import com.unityhub.app.data.MyServiceAssignment
import com.unityhub.app.data.CommunityAvailabilityInsights
import com.unityhub.app.data.AvailabilityCoverageRules
import com.unityhub.app.data.AvailabilityCommitmentWindow
import com.unityhub.app.data.LeaveRequestImpactCandidate
import com.unityhub.app.data.LeaveRequestImpactRules
import com.unityhub.app.data.RehearsalDto
import com.unityhub.app.data.RehearsalRepository
import com.unityhub.app.data.ServiceAssignmentRepository
import com.unityhub.app.data.TeamManagementRepository
import com.unityhub.app.data.MemberMinistryPositionDto
import com.unityhub.app.data.MinistryPositionDto
import com.unityhub.app.data.ServiceMemberOption
import com.unityhub.app.data.TeamAccessRules
import com.unityhub.app.data.SupabaseClientProvider
import com.unityhub.app.ui.components.UnityHubAvailabilityChip
import com.unityhub.app.ui.components.UnityHubAvailabilityState
import com.unityhub.app.ui.components.UnityHubEmptyState
import com.unityhub.app.ui.components.UnityHubFeedbackTone
import com.unityhub.app.ui.components.UnityHubInlineFeedback
import com.unityhub.app.ui.components.UnityHubLoadingState
import com.unityhub.app.ui.components.UnityHubSectionHeader
import com.unityhub.app.ui.components.UnityHubStatusChip
import com.unityhub.app.ui.components.UnityHubSurfaceCard
import com.unityhub.app.ui.components.UnityHubMonthCalendarGrid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyAvailabilityScreen(
    organizationId: String,
    userId: String,
    role: String?,
    openLeaveRequestId: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val availabilityCache = remember(context) { CommunityAvailabilityCache(context) }
    val mutationCacheInvalidator = remember(availabilityCache) {
        CommunityMutationCacheInvalidator(
            invalidateAvailabilitySnapshots = availabilityCache::invalidateUserOrganization
        )
    }
    val repository = remember(mutationCacheInvalidator) {
        CommunityFeatureRepository(SupabaseClientProvider.client, mutationCacheInvalidator)
    }
    val teamRepository = remember { ServiceAssignmentRepository(SupabaseClientProvider.client) }
    val managementRepository = remember { TeamManagementRepository(SupabaseClientProvider.client) }
    val rehearsalRepository = remember { RehearsalRepository(SupabaseClientProvider.client) }
    val canRespond = TeamAccessRules.canParticipate(role)
    val zone = remember { ZoneId.systemDefault() }
    val leaderView = role == "admin" || role == "worship_leader"

    var displayedMonth by rememberSaveable { mutableStateOf(YearMonth.now()) }
    var selectedDate by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var calendarView by rememberSaveable(organizationId) { mutableStateOf("month") }
    val visibleDateWindow = remember(displayedMonth, selectedDate, calendarView) {
        when (calendarView) {
            "week" -> {
                val start = selectedDate.minusDays((selectedDate.dayOfWeek.value - 1).toLong())
                start to start.plusDays(7)
            }
            "agenda" -> selectedDate to selectedDate.plusDays(14)
            else -> {
                val first = displayedMonth.atDay(1)
                val start = first.minusDays((first.dayOfWeek.value - 1).toLong())
                start to start.plusDays(42)
            }
        }
    }
    val visibleWindowStart = visibleDateWindow.first
    val visibleWindowEndExclusive = visibleDateWindow.second
    val visibleWindowKey = "${visibleWindowStart}_${visibleWindowEndExclusive}"
    var blocks by remember(organizationId, userId, visibleWindowKey) { mutableStateOf<List<MemberAvailabilityBlockDto>>(emptyList()) }
    var exceptions by remember(organizationId, userId, visibleWindowKey) { mutableStateOf<List<MemberAvailabilityExceptionDto>>(emptyList()) }
    var leaveRequests by remember(organizationId, userId, leaderView) { mutableStateOf<List<MemberLeaveRequestDto>>(emptyList()) }
    var members by remember(organizationId, userId, leaderView) { mutableStateOf<List<ServiceMemberOption>>(emptyList()) }
    var ministryPositions by remember(organizationId) { mutableStateOf<List<MinistryPositionDto>>(emptyList()) }
    var memberMinistryAssignments by remember(organizationId) { mutableStateOf<List<MemberMinistryPositionDto>>(emptyList()) }
    var rehearsals by remember(organizationId) { mutableStateOf<List<RehearsalDto>>(emptyList()) }
    var events by remember(organizationId) { mutableStateOf<List<ChurchEventDto>>(emptyList()) }
    var myServiceAssignments by remember(organizationId, userId) { mutableStateOf<List<MyServiceAssignment>>(emptyList()) }
    var myRehearsalIds by remember(organizationId, userId) { mutableStateOf<Set<String>>(emptySet()) }
    var myEventRsvps by remember(organizationId, userId) { mutableStateOf<List<ChurchEventRsvpDto>>(emptyList()) }
    var memberFilter by rememberSaveable(organizationId) { mutableStateOf("all") }
    var ministryFilterId by rememberSaveable(organizationId) { mutableStateOf("all") }
    var statusFilter by rememberSaveable(organizationId) { mutableStateOf("all") }
    var memberSearch by rememberSaveable(organizationId) { mutableStateOf("") }
    var availabilityFiltersDialogOpen by rememberSaveable { mutableStateOf(false) }
    var loading by remember(organizationId, userId, visibleWindowKey) { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var showingCachedAvailability by remember(organizationId, userId, visibleWindowKey) { mutableStateOf(false) }
    var cachedAvailabilityAtMillis by remember(organizationId, userId, visibleWindowKey) { mutableStateOf<Long?>(null) }
    var availabilityDialogOpen by rememberSaveable { mutableStateOf(false) }
    var editingBlock by remember { mutableStateOf<MemberAvailabilityBlockDto?>(null) }
    var blockRepeatWeekly by rememberSaveable { mutableStateOf(false) }
    var blockRepeatUntil by rememberSaveable { mutableStateOf(LocalDate.now().plusMonths(3)) }
    var leaveDialogOpen by rememberSaveable(organizationId, userId) { mutableStateOf(false) }
    var editingLeaveDraft by remember(organizationId, userId) { mutableStateOf<MemberLeaveRequestDto?>(null) }

    var blockTitle by rememberSaveable { mutableStateOf("") }
    var blockStatus by rememberSaveable { mutableStateOf("busy") }
    var blockStart by rememberSaveable { mutableStateOf("09:00") }
    var blockEnd by rememberSaveable { mutableStateOf("17:00") }
    var blockAllDay by rememberSaveable { mutableStateOf(false) }
    var blockVisibility by rememberSaveable { mutableStateOf("leaders") }

    var leaveAllDay by rememberSaveable(organizationId, userId) { mutableStateOf(true) }
    var leaveStartTime by rememberSaveable(organizationId, userId) { mutableStateOf("09:00") }
    var leaveEndTime by rememberSaveable(organizationId, userId) { mutableStateOf("17:00") }
    var affectedCommitmentIds by rememberSaveable(organizationId, userId) { mutableStateOf<Set<String>>(emptySet()) }
    var leaveHistoryFilter by rememberSaveable(organizationId, userId) { mutableStateOf("all") }
    var reviewNote by rememberSaveable(organizationId, userId) { mutableStateOf("") }
    var leaveType by rememberSaveable(organizationId, userId) { mutableStateOf("personal") }
    var leaveStart by rememberSaveable(organizationId, userId) { mutableStateOf(LocalDate.now()) }
    var leaveEnd by rememberSaveable(organizationId, userId) { mutableStateOf(LocalDate.now()) }
    var leaveReason by rememberSaveable(organizationId, userId) { mutableStateOf("") }
    var leaveNotes by rememberSaveable(organizationId, userId) { mutableStateOf("") }
    var leaveHandoff by rememberSaveable(organizationId, userId) { mutableStateOf("") }
    var leaveError by rememberSaveable(organizationId, userId) { mutableStateOf("") }

    fun pickDate(initial: LocalDate, onChosen: (LocalDate) -> Unit) {
        DatePickerDialog(
            context,
            { _, year, month, day -> onChosen(LocalDate.of(year, month + 1, day)) },
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth
        ).show()
    }

    fun loadMonth() {
        scope.launch {
            loading = true
            error = ""
            val rangeKey = visibleWindowKey
            if (blocks.isEmpty() && !showingCachedAvailability) {
                availabilityCache.load(userId, organizationId, rangeKey)?.let { snapshot ->
                    blocks = snapshot.blocks
                    cachedAvailabilityAtMillis = snapshot.savedAtMillis
                    showingCachedAvailability = true
                }
            }
            try {
                val start = visibleWindowStart.atStartOfDay(zone).toInstant().toString()
                val end = visibleWindowEndExclusive.atStartOfDay(zone).toInstant().toString()
                val loadedBlocks = repository.loadAvailabilityBlocks(organizationId, start, end)
                val loadedLeaveRequests = repository.loadLeaveRequests(organizationId, userId, leaderView)
                val loadedMembers = teamRepository.loadTeamMembers(organizationId)
                val loadedMinistryPositions = managementRepository.loadMinistryPositions(organizationId)
                val loadedMemberMinistryAssignments = managementRepository.loadMemberPositions(organizationId)
                val loadedRehearsals = rehearsalRepository.loadRehearsals(organizationId)
                val loadedEvents = repository.loadEvents(organizationId)
                val loadedMyServiceAssignments = teamRepository.loadMyAssignments(organizationId, userId)
                val currentMemberId = loadedMembers.firstOrNull { it.userId == userId }?.memberId
                val loadedMyRehearsalIds = if (currentMemberId == null) {
                    emptySet()
                } else {
                    rehearsalRepository.loadAssignmentsForOrganization(organizationId)
                        .asSequence()
                        .filter { it.memberId == currentMemberId }
                        .filter { it.responseStatus !in setOf("unavailable", "absent") }
                        .map { it.rehearsalId }
                        .toSet()
                }
                val loadedMyEventRsvps = repository.loadMyEventRsvps(organizationId, userId)
                val exceptionLookbackDays = loadedBlocks.mapNotNull { block ->
                    runCatching {
                        val blockStart = Instant.parse(block.startsAt)
                        val blockEnd = Instant.parse(block.endsAt)
                        if (!blockEnd.isAfter(blockStart)) null
                        else java.time.Duration.between(blockStart, blockEnd).toDays() + 1L
                    }.getOrNull()
                }.maxOrNull()?.coerceIn(1L, 740L) ?: 1L
                // Block-local dates can differ from display dates by one day at timezone extremes.
                val exceptionStartDate = visibleWindowStart.minusDays(exceptionLookbackDays + 1L)
                val exceptionEndDate = visibleWindowEndExclusive.plusDays(1)
                val loadedExceptions = repository.loadAvailabilityExceptions(
                    organizationId, userId, exceptionStartDate.toString(),
                    exceptionEndDate.toString()
                )
                blocks = loadedBlocks
                exceptions = loadedExceptions
                leaveRequests = loadedLeaveRequests
                members = loadedMembers
                ministryPositions = loadedMinistryPositions
                memberMinistryAssignments = loadedMemberMinistryAssignments
                rehearsals = loadedRehearsals
                events = loadedEvents
                myServiceAssignments = loadedMyServiceAssignments
                myRehearsalIds = loadedMyRehearsalIds
                myEventRsvps = loadedMyEventRsvps
                val savedAt = System.currentTimeMillis()
                availabilityCache.saveScoped(userId, organizationId, rangeKey, loadedBlocks.filter { it.userId == userId }, savedAt)
                cachedAvailabilityAtMillis = savedAt
                showingCachedAvailability = false
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = if (showingCachedAvailability) {
                    "Showing your saved availability. Team availability and leave requests need a connection."
                } else {
                    failure.message ?: "Availability could not be loaded. Check your connection and retry."
                }
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(organizationId, visibleWindowKey, userId, leaderView) { loadMonth() }

    LaunchedEffect(openLeaveRequestId, leaveRequests) {
        val request = leaveRequests.firstOrNull { it.id == openLeaveRequestId }
            ?: return@LaunchedEffect
        val requestZone = runCatching { ZoneId.of(request.timeZone) }.getOrDefault(zone)
        val requestDate = runCatching {
            java.time.Instant.parse(request.startsAt).atZone(requestZone).toLocalDate()
        }.getOrNull() ?: return@LaunchedEffect
        selectedDate = requestDate
        val requestMonth = YearMonth.from(requestDate)
        if (displayedMonth != requestMonth) displayedMonth = requestMonth
    }

    val memberNames = remember(members) { members.associate { it.userId to it.displayName } }
    val ministryMemberUserIds = remember(ministryFilterId, members, memberMinistryAssignments) {
        if (ministryFilterId == "all") emptySet() else {
            val assignedMemberIds = memberMinistryAssignments.filter { it.positionId == ministryFilterId }
                .map { it.memberId }.toSet()
            members.filter { it.memberId in assignedMemberIds }.map { it.userId }.toSet()
        }
    }
    val recurringBlocks = remember(blocks, exceptions, zone, visibleWindowStart, visibleWindowEndExclusive) {
        AvailabilityCalendarProjection.forRange(
            blocks = blocks,
            exceptions = exceptions,
            windowStart = visibleWindowStart,
            windowEndExclusive = visibleWindowEndExclusive,
            fallbackZone = zone
        )
    }
    val blocksByDate = remember(recurringBlocks, zone, visibleWindowStart, visibleWindowEndExclusive) {
        CommunityCalendarRules.availabilityBlocksByDateRange(
            recurringBlocks,
            visibleWindowStart,
            visibleWindowEndExclusive,
            zone
        )
    }
    val allSelectedBlocks = blocksByDate[selectedDate].orEmpty()
    val selectedBlocks = allSelectedBlocks.filter { block ->
        val memberMatches = memberFilter == "all" ||
            (memberFilter == "me" && block.userId == userId) ||
            block.userId == memberFilter
        val ministryMatches = ministryFilterId == "all" || block.userId in ministryMemberUserIds
        val statusMatches = statusFilter == "all" || block.status == statusFilter
        val nameMatches = memberSearch.isBlank() ||
            (memberNames[block.userId] ?: "You").contains(memberSearch.trim(), ignoreCase = true)
        memberMatches && ministryMatches && statusMatches && nameMatches
    }

    val eligibleMyEvents = remember(events, myEventRsvps, userId) {
        val rsvpByEventId = myEventRsvps.associateBy { it.eventId }
        events.filter { event ->
            val response = rsvpByEventId[event.id]?.response
            event.status == "published" &&
                (event.organizerId == userId || response in setOf("going", "maybe"))
        }
    }
    val myEventOccurrences = remember(selectedDate, eligibleMyEvents, zone) {
        expandChurchEventOccurrences(eligibleMyEvents, selectedDate, selectedDate, zone)
    }
    val leaveEventOccurrences = remember(leaveStart, leaveEnd, eligibleMyEvents, zone) {
        if (leaveEnd.isBefore(leaveStart)) emptyList()
        else expandChurchEventOccurrences(eligibleMyEvents, leaveStart, leaveEnd, zone)
    }
    val leaveImpactCandidates = remember(
        leaveStart, leaveEnd, myServiceAssignments, myRehearsalIds,
        rehearsals, leaveEventOccurrences, myEventRsvps, userId, zone
    ) {
        buildList {
            myServiceAssignments
                .filter { it.assignment.responseStatus != "declined" }
                .filter { it.servicePlan.status !in setOf("completed", "cancelled") }
                .forEach { assignment ->
                    val date = runCatching { LocalDate.parse(assignment.servicePlan.serviceDate) }.getOrNull()
                        ?: return@forEach
                    val responseStatusLabel = when (assignment.assignment.responseStatus) {
                        "accepted" -> "Accepted"
                        "pending" -> "Awaiting response"
                        else -> assignment.assignment.responseStatus
                            .replace("_", " ").replaceFirstChar(Char::uppercase)
                    }
                    val roleLabel = assignment.assignment.roleLabel.trim()
                    add(
                        LeaveRequestImpactCandidate(
                            id = assignment.servicePlan.id,
                            type = "Service",
                            title = assignment.servicePlan.title,
                            startsOn = date,
                            responseLabel = listOf(responseStatusLabel, roleLabel)
                                .filter(String::isNotBlank)
                                .joinToString(" · ")
                        )
                    )
                }

            rehearsals
                .filter { it.id in myRehearsalIds }
                .filter { it.status !in setOf("completed", "cancelled") }
                .forEach { rehearsal ->
                    val date = runCatching { LocalDate.parse(rehearsal.rehearsalDate) }.getOrNull()
                        ?: return@forEach
                    add(
                        LeaveRequestImpactCandidate(
                            id = rehearsal.id,
                            type = "Rehearsal",
                            title = rehearsal.title,
                            startsOn = date,
                            responseLabel = "Invited"
                        )
                    )
                }

            leaveEventOccurrences.forEach { event ->
                val startsOn = runCatching {
                    Instant.parse(event.startsAt).atZone(zone).toLocalDate()
                }.getOrNull() ?: return@forEach
                val endsOn = runCatching {
                    Instant.parse(event.endsAt).minusNanos(1).atZone(zone).toLocalDate()
                }.getOrNull() ?: startsOn
                val response = myEventRsvps.firstOrNull { it.eventId == event.id }?.response
                add(
                    LeaveRequestImpactCandidate(
                        id = event.id,
                        type = "Event",
                        title = event.title,
                        startsOn = startsOn,
                        endsOnInclusive = maxOf(startsOn, endsOn),
                        responseLabel = if (event.organizerId == userId) "Organizer"
                            else response?.replace("_", " ")?.replaceFirstChar(Char::uppercase).orEmpty()
                    )
                )
            }
        }
    }
    val commitmentsForLeaveRange = remember(leaveStart, leaveEnd, leaveImpactCandidates) {
        LeaveRequestImpactRules.forRange(leaveStart, leaveEnd, leaveImpactCandidates)
    }
    val leaveRangeCommitmentIds = remember(commitmentsForLeaveRange) {
        commitmentsForLeaveRange.map { it.id }.toSet()
    }
    val selectedVisibleLeaveCommitmentCount = remember(
        affectedCommitmentIds, leaveRangeCommitmentIds
    ) {
        affectedCommitmentIds.intersect(leaveRangeCommitmentIds).size
    }

    val commitmentsForSelectedDate = remember(
        selectedDate,
        myServiceAssignments,
        myRehearsalIds,
        myEventOccurrences,
        rehearsals
    ) {
        buildList {
            myServiceAssignments
                .filter { it.assignment.responseStatus != "declined" }
                .filter { it.servicePlan.status !in setOf("completed", "cancelled") }
                .filter { it.servicePlan.serviceDate == selectedDate.toString() }
                .distinctBy { it.servicePlan.id }
                .forEach { assignment ->
                    add(Triple(assignment.servicePlan.id, "Service", assignment.servicePlan.title))
                }

            rehearsals
                .filter { it.id in myRehearsalIds }
                .filter { it.status !in setOf("completed", "cancelled") }
                .filter { it.rehearsalDate == selectedDate.toString() }
                .forEach { rehearsal ->
                    add(Triple(rehearsal.id, "Rehearsal", rehearsal.title))
                }

            myEventOccurrences.forEach { event ->
                add(Triple(event.id, "Event", event.title))
            }
        }
    }

    val commitmentWindows = remember(
        selectedDate,
        commitmentsForSelectedDate,
        myServiceAssignments,
        rehearsals,
        myEventOccurrences,
        zone
    ) {
        buildList {
            commitmentsForSelectedDate.forEach { (id, type, title) ->
                when (type) {
                    "Service" -> {
                        val plan = myServiceAssignments.firstOrNull { it.servicePlan.id == id }?.servicePlan
                        val start = plan?.startTime?.let { raw ->
                            runCatching {
                                selectedDate.atTime(LocalTime.parse(raw.take(5))).atZone(zone).toInstant()
                            }.getOrNull()
                        }
                        if (start != null) {
                            add(AvailabilityCommitmentWindow(id, type, title, start))
                        }
                    }

                    "Rehearsal" -> {
                        val rehearsal = rehearsals.firstOrNull { it.id == id }
                        val start = rehearsal?.let {
                            runCatching {
                                selectedDate.atTime(LocalTime.parse(it.startTime.take(5))).atZone(zone).toInstant()
                            }.getOrNull()
                        }
                        val end = rehearsal?.endTime?.let { raw ->
                            runCatching {
                                selectedDate.atTime(LocalTime.parse(raw.take(5))).atZone(zone).toInstant()
                            }.getOrNull()
                        }
                        if (start != null) {
                            add(
                                AvailabilityCommitmentWindow(
                                    id = id,
                                    type = type,
                                    title = title,
                                    startInclusive = start,
                                    endExclusive = end?.takeIf { it.isAfter(start) }
                                )
                            )
                        }
                    }

                    "Event" -> {
                        val event = myEventOccurrences.firstOrNull { it.id == id } ?: return@forEach
                        val start = runCatching { Instant.parse(event.startsAt) }.getOrNull()
                            ?: return@forEach
                        val end = runCatching { Instant.parse(event.endsAt) }.getOrNull()
                        add(
                            AvailabilityCommitmentWindow(
                                id = id,
                                type = type,
                                title = title,
                                startInclusive = start,
                                endExclusive = end?.takeIf { it.isAfter(start) }
                            )
                        )
                    }
                }
            }
        }
    }

    val potentialConflicts = remember(commitmentWindows, allSelectedBlocks, leaveRequests, userId) {
        CommunityAvailabilityInsights.findConflicts(
            commitments = commitmentWindows,
            availabilityBlocks = allSelectedBlocks,
            leaveRequests = leaveRequests,
            userId = userId
        )
    }
    val visibleLeaveRequests = leaveRequests.filter { request ->
        when (leaveHistoryFilter) {
            "open" -> request.status in setOf("draft", "pending")
            "history" -> request.status in setOf("approved", "declined", "withdrawn", "cancelled")
            else -> true
        }
    }
    val matchingLeaveRequests = leaveRequests.filter { request ->
        val requestZone = runCatching { ZoneId.of(request.timeZone) }.getOrDefault(zone)
        val range = CommunityCalendarRules.inclusiveLocalDateRange(request.startsAt, request.endsAt, requestZone)
        range?.let { selectedDate >= it.first && selectedDate <= it.second } == true
    }
    // Coverage uses the same member, ministry, and search scope as the directory,
    // but deliberately ignores the availability-state filter so all states remain comparable.
    val coverageMemberUserIds = remember(
        members, memberFilter, ministryFilterId, ministryMemberUserIds, memberSearch, memberNames, userId
    ) {
        members.asSequence()
            .filter { member ->
                val matchesMember = memberFilter == "all" ||
                    (memberFilter == "me" && member.userId == userId) ||
                    (memberFilter !in setOf("all", "me") && member.userId == memberFilter)
                val matchesMinistry = ministryFilterId == "all" ||
                    member.userId in ministryMemberUserIds
                val matchesSearch = memberSearch.isBlank() ||
                    member.displayName.contains(memberSearch.trim(), ignoreCase = true)
                matchesMember && matchesMinistry && matchesSearch
            }
            .map { it.userId }
            .toSet()
    }
    // Use the same member/ministry/search scope as period coverage. The
    // availability-state filter is intentionally excluded so the summary
    // always compares every visible state on the selected day.
    val selectedDayCoverage = remember(blocksByDate, coverageMemberUserIds, selectedDate) {
        AvailabilityCoverageRules.summarize(
            blocksByDate = blocksByDate,
            memberUserIds = coverageMemberUserIds,
            startDate = selectedDate,
            endDateExclusive = selectedDate.plusDays(1)
        ).days.single()
    }
    val coverageRange = remember(
        blocksByDate, coverageMemberUserIds, visibleWindowStart, visibleWindowEndExclusive
    ) {
        AvailabilityCoverageRules.summarize(
            blocksByDate = blocksByDate,
            memberUserIds = coverageMemberUserIds,
            startDate = visibleWindowStart,
            endDateExclusive = visibleWindowEndExclusive
        )
    }

    fun saveBlock() {
        val startTime = if (blockAllDay) LocalTime.MIDNIGHT else runCatching { LocalTime.parse(blockStart) }.getOrNull()
        val endTime = if (blockAllDay) LocalTime.MIDNIGHT else runCatching { LocalTime.parse(blockEnd) }.getOrNull()
        if (startTime == null || endTime == null || (!blockAllDay && !endTime.isAfter(startTime))) {
            error = "Enter valid times. The end time must be after the start time."
            return
        }
        val start = selectedDate.atTime(startTime).atZone(zone).toInstant().toString()
        val finishDate = if (blockAllDay) selectedDate.plusDays(1) else selectedDate
        val end = finishDate.atTime(endTime).atZone(zone).toInstant().toString()
        scope.launch {
            saving = true
            error = ""
            try {
                val recurrence = if (blockRepeatWeekly) {
                    "FREQ=WEEKLY;UNTIL=${blockRepeatUntil.format(DateTimeFormatter.BASIC_ISO_DATE)}"
                } else null
                val existingBlock = editingBlock
                if (existingBlock == null) {
                    repository.createAvailabilityBlock(
                        organizationId, userId, blockTitle, blockStatus, start, end,
                        blockAllDay, zone.id, blockVisibility, recurrence
                    )
                } else {
                    repository.updateAvailabilityBlock(
                        organizationId, existingBlock.id, userId, blockTitle, blockStatus,
                        start, end, blockAllDay, zone.id, blockVisibility, recurrence
                    )
                }
                editingBlock = null
                blockRepeatWeekly = false
                availabilityDialogOpen = false
                loadMonth()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = failure.message ?: "Availability could not be saved."
            } finally {
                saving = false
            }
        }
    }

    fun leaveRangeInstants(): Pair<String, String> {
        val start = if (leaveAllDay) leaveStart.atStartOfDay(zone).toInstant()
        else leaveStart.atTime(LocalTime.parse(leaveStartTime)).atZone(zone).toInstant()
        val end = if (leaveAllDay) leaveEnd.plusDays(1).atStartOfDay(zone).toInstant()
        else leaveEnd.atTime(LocalTime.parse(leaveEndTime)).atZone(zone).toInstant()
        require(end.isAfter(start)) { "The leave end must be after its start." }
        return start.toString() to end.toString()
    }

    fun saveLeaveDraft() {
        if (leaveEnd.isBefore(leaveStart)) {
            leaveError = "The end date must be on or after the start date."
            return
        }
        scope.launch {
            saving = true
            leaveError = ""
            try {
                val (startsAt, endsAt) = leaveRangeInstants()
                val draft = editingLeaveDraft
                if (draft == null) {
                    repository.createLeaveRequest(
                        organizationId = organizationId,
                        userId = userId,
                        leaveType = leaveType,
                        startsAt = startsAt,
                        endsAt = endsAt,
                        allDay = leaveAllDay,
                        timeZone = zone.id,
                        reason = leaveReason,
                        notes = leaveNotes,
                        handoffNotes = leaveHandoff,
                        partialStartTime = if (leaveAllDay) null else leaveStartTime,
                        partialEndTime = if (leaveAllDay) null else leaveEndTime,
                        affectedCommitmentIds = affectedCommitmentIds.toList(),
                        status = "draft"
                    )
                } else {
                    repository.updateLeaveDraft(
                        organizationId, draft.id, userId, leaveType, startsAt, endsAt,
                        leaveAllDay, zone.id, leaveReason, leaveNotes, leaveHandoff,
                        if (leaveAllDay) null else leaveStartTime,
                        if (leaveAllDay) null else leaveEndTime,
                        affectedCommitmentIds.toList()
                    )
                }
                leaveDialogOpen = false
                editingLeaveDraft = null
                loadMonth()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                leaveError = failure.message ?: "The leave draft could not be saved."
            } finally {
                saving = false
            }
        }
    }

    fun submitLeave() {
        if (leaveEnd.isBefore(leaveStart)) {
            leaveError = "The end date must be on or after the start date."
            return
        }
        if (leaveReason.trim().isEmpty()) {
            leaveError = "Enter a reason so your leader can review the request."
            return
        }
        scope.launch {
            saving = true
            leaveError = ""
            try {
                val (startsAt, endsAt) = leaveRangeInstants()
                val draft = editingLeaveDraft
                if (draft == null) {
                    repository.createLeaveRequest(
                        organizationId = organizationId,
                        userId = userId,
                        leaveType = leaveType,
                        startsAt = startsAt,
                        endsAt = endsAt,
                        allDay = leaveAllDay,
                        timeZone = zone.id,
                        reason = leaveReason,
                        notes = leaveNotes,
                        handoffNotes = leaveHandoff,
                        partialStartTime = if (leaveAllDay) null else leaveStartTime,
                        partialEndTime = if (leaveAllDay) null else leaveEndTime,
                        affectedCommitmentIds = affectedCommitmentIds.toList()
                    )
                } else {
                    repository.updateLeaveDraft(
                        organizationId, draft.id, userId, leaveType, startsAt, endsAt,
                        leaveAllDay, zone.id, leaveReason, leaveNotes, leaveHandoff,
                        if (leaveAllDay) null else leaveStartTime,
                        if (leaveAllDay) null else leaveEndTime,
                        affectedCommitmentIds.toList()
                    )
                    repository.submitLeaveDraft(organizationId, draft.id, userId)
                }
                leaveDialogOpen = false
                editingLeaveDraft = null
                leaveReason = ""
                leaveNotes = ""
                leaveHandoff = ""
                affectedCommitmentIds = emptySet()
                loadMonth()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                leaveError = failure.message ?: "The leave request could not be submitted."
            } finally {
                saving = false
            }
        }
    }

    fun editLeaveDraft(request: MemberLeaveRequestDto) {
        editingLeaveDraft = request
        leaveType = request.leaveType
        val requestZone = runCatching { ZoneId.of(request.timeZone) }.getOrDefault(zone)
        val startInstant = runCatching { Instant.parse(request.startsAt).atZone(requestZone) }.getOrNull()
        val endInstant = runCatching { Instant.parse(request.endsAt).atZone(requestZone) }.getOrNull()
        leaveStart = startInstant?.toLocalDate() ?: LocalDate.now()
        leaveEnd = endInstant?.toLocalDate()?.let { if (request.isAllDay) it.minusDays(1) else it } ?: leaveStart
        leaveAllDay = request.isAllDay
        leaveStartTime = request.partialStartTime ?: startInstant?.toLocalTime()?.toString()?.take(5) ?: "09:00"
        leaveEndTime = request.partialEndTime ?: endInstant?.toLocalTime()?.toString()?.take(5) ?: "17:00"
        leaveReason = request.reason
        leaveNotes = request.notes
        leaveHandoff = request.handoffNotes
        affectedCommitmentIds = LeaveRequestImpactRules.savedIdsForEditing(request.affectedCommitmentIds)
        leaveError = ""
        leaveDialogOpen = true
    }

    PullToRefreshBox(
        isRefreshing = loading && blocks.isNotEmpty(),
        onRefresh = { loadMonth() },
        modifier = modifier.fillMaxWidth()
    ) {
    LazyColumn(
        flingBehavior = unityHubSmoothFlingBehavior(),
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            UnityHubSectionHeader(
                title = "My Availability",
                supportingText = "Plan your schedule and let your team know when you can serve."
            )
        }
        if (showingCachedAvailability && cachedAvailabilityAtMillis != null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Offline copy · Your availability only · last updated " +
                            java.time.format.DateTimeFormatter.ofPattern("MM-dd-yyyy hh-mm a", Locale.US).withZone(zone).format(java.time.Instant.ofEpochMilli(cachedAvailabilityAtMillis!!)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Team availability and leave requests require a connection.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (error.isNotBlank()) {
            item {
                UnityHubInlineFeedback(
                    message = error,
                    tone = UnityHubFeedbackTone.Error,
                    actionLabel = "Retry",
                    onAction = ::loadMonth
                )
            }
        }
        if (canRespond && (selectedBlocks.isNotEmpty() || visibleLeaveRequests.isNotEmpty())) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (selectedBlocks.isNotEmpty()) {
                        Button(onClick = {
                            editingBlock = null
                            blockTitle = ""
                            blockStatus = "busy"
                            blockStart = "09:00"
                            blockEnd = "17:00"
                            blockAllDay = false
                            blockVisibility = "leaders"
                            blockRepeatWeekly = false
                            availabilityDialogOpen = true
                        }, modifier = Modifier.weight(1f)) {
                            androidx.compose.material3.Icon(Icons.Default.Add, contentDescription = null)
                            Text("Add availability")
                        }
                    }
                    if (visibleLeaveRequests.isNotEmpty()) {
                        OutlinedButton(onClick = {
                            editingLeaveDraft = null
                            leaveError = ""
                            leaveStart = selectedDate
                            leaveEnd = selectedDate
                            leaveAllDay = true
                            leaveStartTime = "09:00"
                            leaveEndTime = "17:00"
                            leaveReason = ""
                            leaveNotes = ""
                            leaveHandoff = ""
                            affectedCommitmentIds = emptySet()
                            leaveDialogOpen = true
                        }, modifier = Modifier.weight(1f)) {
                            androidx.compose.material3.Icon(Icons.Default.EventBusy, contentDescription = null)
                            Text("Request leave")
                        }
                    }
                }
            }
        }
        item {
            UnityHubSurfaceCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = {
                            if (calendarView == "month") displayedMonth = displayedMonth.minusMonths(1)
                            else selectedDate = selectedDate.minusDays(if (calendarView == "week") 7 else 14)
                        }) { androidx.compose.material3.Icon(Icons.Default.ChevronLeft, contentDescription = "Previous period") }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                when (calendarView) {
                                    "month" -> displayedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
                                    "week" -> "Week of " + selectedDate.minusDays((selectedDate.dayOfWeek.value - 1).toLong())
                                    else -> "Agenda"
                                }
                            )
                            TextButton(onClick = { displayedMonth = YearMonth.now(); selectedDate = LocalDate.now() }) { Text("Today") }
                        }
                        TextButton(onClick = {
                            if (calendarView == "month") displayedMonth = displayedMonth.plusMonths(1)
                            else selectedDate = selectedDate.plusDays(if (calendarView == "week") 7 else 14)
                        }) { androidx.compose.material3.Icon(Icons.Default.ChevronRight, contentDescription = "Next period") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = calendarView == "month",
                            onClick = {
                                calendarView = "month"
                                if (YearMonth.from(selectedDate) != displayedMonth) {
                                    displayedMonth = YearMonth.from(selectedDate)
                                }
                            },
                            label = { Text("Month") }
                        )
                        FilterChip(selected = calendarView == "week", onClick = { calendarView = "week" }, label = { Text("Week") })
                        FilterChip(selected = calendarView == "agenda", onClick = { calendarView = "agenda" }, label = { Text("Agenda") })
                    }
                    if (calendarView == "month") {
                        UnityHubMonthCalendarGrid(
                            displayedMonth = displayedMonth,
                            selectedDate = selectedDate,
                            onDateSelected = {
                                selectedDate = it
                                if (YearMonth.from(it) != displayedMonth) {
                                    displayedMonth = YearMonth.from(it)
                                }
                            },
                            dayDescription = { calendarDay ->
                                val dayBlocks = blocksByDate[calendarDay.date].orEmpty()
                                if (dayBlocks.isEmpty()) {
                                    "No availability blocks"
                                } else {
                                    dayBlocks.map { it.status.replaceFirstChar(Char::uppercase) }
                                        .distinct()
                                        .joinToString(", ")
                                }
                            },
                            dayContent = { calendarDay ->
                                val dayBlocks = blocksByDate[calendarDay.date].orEmpty()
                                if (dayBlocks.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        dayBlocks.take(3).forEach { block ->
                                            Box(
                                                Modifier.size(5.dp).background(
                                                    availabilityColor(block.status),
                                                    CircleShape
                                                )
                                            )
                                        }
                                    }
                                } else {
                                    Box(Modifier.size(12.dp))
                                }
                            }
                        )
                    } else {
                        val weekStart = selectedDate.minusDays((selectedDate.dayOfWeek.value - 1).toLong())
                        val dates = if (calendarView == "week") {
                            (0L..6L).map { weekStart.plusDays(it) }
                        } else {
                            (0L..13L).map { selectedDate.plusDays(it) }
                        }
                        dates.forEach { date ->
                            val dateBlocks = blocksByDate[date].orEmpty()
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .background(
                                        if (date == selectedDate) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surface,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedDate = date }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(date.format(DateTimeFormatter.ofPattern("MM-dd-yyyy", Locale.US)),
                                        fontWeight = if (date == selectedDate) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium)
                                    Text(if (dateBlocks.isEmpty()) "No availability blocks" else
                                        dateBlocks.joinToString(" · ") { "${it.status.replaceFirstChar(Char::uppercase)}: ${it.title.ifBlank { memberNames[it.userId] ?: "Team" }}" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(dateBlocks.size.toString(), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { availabilityFiltersDialogOpen = true }) {
                            Icon(Icons.Default.FilterList, contentDescription = "Availability filters")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AvailabilityLegend("Available", "available")
                        AvailabilityLegend("Busy", "busy")
                        AvailabilityLegend("Unavailable", "unavailable")
                        AvailabilityLegend("Tentative", "tentative")
                    }
                }
            }
        }
        item {
            UnityHubSurfaceCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Availability coverage · selected day", style = MaterialTheme.typography.titleSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("${selectedDayCoverage.availableMembers} available", style = MaterialTheme.typography.labelSmall)
                        Text("${selectedDayCoverage.busyMembers} busy", style = MaterialTheme.typography.labelSmall)
                        Text("${selectedDayCoverage.unavailableMembers} unavailable", style = MaterialTheme.typography.labelSmall)
                        Text("${selectedDayCoverage.tentativeMembers} tentative", style = MaterialTheme.typography.labelSmall)
                    }
                    Text(
                        "${selectedDayCoverage.respondedMembers} of ${selectedDayCoverage.totalMembers} members have shared availability on $selectedDate",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "${selectedDayCoverage.noVisibleResponseMembers} with no shared response. This is not an unavailable status; private or otherwise hidden entries are not inferred.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (leaderView) {
            item {
                UnityHubSurfaceCard(contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text(
                            "Team response coverage · visible period",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "${coverageRange.responsePercent}% visible response coverage",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "${coverageRange.visibleResponseMemberDays} of ${coverageRange.totalMemberDays} member-days have availability shared with leaders",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "${coverageRange.noVisibleResponseMemberDays} no-visible-response",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            coverageRange.days.forEach { day ->
                                Column(
                                    modifier = Modifier
                                        .background(
                                            if (day.date == selectedDate) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceVariant,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { selectedDate = day.date }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        day.date.format(DateTimeFormatter.ofPattern("EEE", Locale.getDefault())),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Text(
                                        day.date.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                                    )
                                    Text(
                                        "${day.respondedMembers}/${day.totalMembers}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Text(
                                        "${day.responsePercent}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        Text(
                            "Only availability visible to your role is included. No visible response may include members who keep their blocks private; their private details are never shown.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item {
            UnityHubSurfaceCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Your commitments on this date", style = MaterialTheme.typography.titleSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                    if (commitmentsForSelectedDate.isEmpty() && matchingLeaveRequests.isEmpty()) {
                        Text("No services, rehearsals, events or leave requests are scheduled for this day.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (potentialConflicts.isNotEmpty()) {
                        UnityHubInlineFeedback(
                            message = "Some of your commitments overlap your busy or unavailable time, or an active leave request: " +
                                potentialConflicts.joinToString { conflict ->
                                    conflict.title + " (" + conflict.conflictSources.joinToString() + ")"
                                } + ". Review these before confirming attendance.",
                            tone = UnityHubFeedbackTone.Warning
                        )
                    }
                    commitmentsForSelectedDate.forEach { (id, type, title) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.bodySmall, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
                                Text(type, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            UnityHubStatusChip(label = "Scheduled", tone = UnityHubFeedbackTone.Neutral)
                        }
                    }
                    matchingLeaveRequests.forEach { request ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(request.leaveType.replaceFirstChar(Char::uppercase) + " leave", style = MaterialTheme.typography.bodySmall)
                                Text(if (request.userId == userId) "Your request" else memberNames[request.userId] ?: "Team leave",
                                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (request.id == openLeaveRequestId) {
                                    Text("Opened from notification", style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            UnityHubStatusChip(label = request.status.replaceFirstChar(Char::uppercase), tone = UnityHubFeedbackTone.Warning)
                        }
                    }
                }
            }
        }
        item {
            UnityHubSurfaceCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    UnityHubSectionHeader(
                        title = selectedDate.format(DateTimeFormatter.ofPattern("MM-dd-yyyy", Locale.US)),
                        supportingText = "Availability shown here follows each member's privacy choice."
                    )
                    if (loading && !showingCachedAvailability) {
                        UnityHubLoadingState(label = "Loading daily availability")
                    } else if (selectedBlocks.isEmpty() && error.isBlank()) {
                        UnityHubEmptyState(
                            title = "No availability for this date",
                            description = if (canRespond) {
                                "Add a busy or unavailable block so your team can plan around your schedule."
                            } else {
                                "No availability blocks are visible for this date."
                            },
                            actionLabel = if (canRespond) "Add availability" else null,
                            centered = false,
                            onAction = if (canRespond) {
                                {
                                    editingBlock = null
                                    blockTitle = ""
                                    blockStatus = "busy"
                                    blockStart = "09:00"
                                    blockEnd = "17:00"
                                    blockAllDay = false
                                    blockVisibility = "leaders"
                                    blockRepeatWeekly = false
                                    availabilityDialogOpen = true
                                }
                            } else null
                        )
                    } else {
                        selectedBlocks.forEach { block ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(block.title.ifBlank { block.status.replaceFirstChar(Char::uppercase) }, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                                    Text(
                                        (if (block.userId == userId) "You" else memberNames[block.userId] ?: "Team member") + " · " + formatAvailabilityTime(block, selectedDate, zone),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                UnityHubAvailabilityChip(block.status.toAvailabilityState())
                                if (block.userId == userId) {
                                    Row {
                                        TextButton(onClick = {
                                            editingBlock = block
                                            blockTitle = block.title
                                            blockStatus = block.status
                                            blockStart = Instant.parse(block.startsAt).atZone(zone).toLocalTime().toString().take(5)
                                            blockEnd = Instant.parse(block.endsAt).atZone(zone).toLocalTime().toString().take(5)
                                            blockAllDay = block.isAllDay
                                            blockVisibility = block.visibility
                                            blockRepeatWeekly = block.recurrenceRule?.contains("FREQ=WEEKLY") == true
                                            blockRepeatUntil = block.recurrenceRule?.split(';')
                                                ?.firstOrNull { it.startsWith("UNTIL=") }
                                                ?.substringAfter("UNTIL=")
                                                ?.let { runCatching { LocalDate.parse(it, DateTimeFormatter.BASIC_ISO_DATE) }.getOrNull() }
                                                ?: selectedDate.plusMonths(3)
                                            availabilityDialogOpen = true
                                        }) { Text("Edit") }
                                        if (block.recurrenceRule?.contains("FREQ=WEEKLY") == true) {
                                            TextButton(onClick = {
                                                scope.launch {
                                                    runCatching {
                                                        repository.saveAvailabilityException(
                                                            organizationId, userId, block.id, selectedDate.toString(), "skip",
                                                            note = "Skipped from calendar"
                                                        )
                                                    }.onSuccess { loadMonth() }
                                                        .onFailure { error = it.message ?: "This occurrence could not be skipped." }
                                                }
                                            }) { Text("Skip date") }
                                        }
                                        TextButton(onClick = {
                                            scope.launch {
                                                runCatching { repository.deleteAvailabilityBlock(organizationId, block.id, userId) }
                                                    .onSuccess { loadMonth() }
                                                    .onFailure { error = it.message ?: "Availability could not be removed." }
                                            }
                                        }) { Text("Remove") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            UnityHubSurfaceCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UnityHubSectionHeader(title = if (leaderView) "Leave requests" else "My leave requests")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("all" to "All", "open" to "Open", "history" to "History").forEach { (key, label) ->
                            FilterChip(
                                selected = leaveHistoryFilter == key,
                                onClick = { leaveHistoryFilter = key },
                                label = { Text(label) }
                            )
                        }
                    }
                    if (showingCachedAvailability || (visibleLeaveRequests.isEmpty() && error.isBlank())) {
                        UnityHubEmptyState(
                            title = when {
                                showingCachedAvailability -> "Leave requests unavailable offline"
                                leaveRequests.isEmpty() -> "No leave requests yet"
                                else -> "No requests in this view"
                            },
                            description = when {
                                showingCachedAvailability -> "Leave requests are not stored in the offline availability copy. Connect to load them."
                                leaveRequests.isEmpty() && canRespond -> "Create a leave request and include the commitments your team may need to cover."
                                leaveRequests.isEmpty() -> "Your submitted leave requests and their review status will appear here."
                                else -> "Choose another view to see the rest of your request history."
                            },
                            actionLabel = when {
                                showingCachedAvailability -> null
                                leaveRequests.isEmpty() && canRespond -> "Request leave"
                                leaveRequests.isNotEmpty() -> "View all requests"
                                else -> null
                            },
                            centered = false,
                            onAction = when {
                                showingCachedAvailability -> null
                                leaveRequests.isEmpty() && canRespond -> ({
                                    editingLeaveDraft = null
                                    leaveError = ""
                                    leaveStart = selectedDate
                                    leaveEnd = selectedDate
                                    leaveAllDay = true
                                    leaveStartTime = "09:00"
                                    leaveEndTime = "17:00"
                                    leaveReason = ""
                                    leaveNotes = ""
                                    leaveHandoff = ""
                                    affectedCommitmentIds = emptySet()
                                    leaveDialogOpen = true
                                })
                                leaveRequests.isNotEmpty() -> ({ leaveHistoryFilter = "all" })
                                else -> null
                            }
                        )
                    } else {
                        visibleLeaveRequests.forEach { request ->
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(request.leaveType.replaceFirstChar(Char::uppercase), fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                                        if (leaderView) {
                                            Text(
                                                memberNames[request.userId] ?: "Team member",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    UnityHubStatusChip(
                                        label = request.status.replaceFirstChar(Char::uppercase),
                                        tone = when (request.status) {
                                            "approved" -> UnityHubFeedbackTone.Success
                                            "declined", "cancelled" -> UnityHubFeedbackTone.Error
                                            else -> UnityHubFeedbackTone.Warning
                                        }
                                    )
                                }
                                val requestZone = runCatching { ZoneId.of(request.timeZone) }.getOrDefault(zone)
                                val requestDateRange = CommunityCalendarRules.inclusiveLocalDateRange(
                                    request.startsAt,
                                    request.endsAt,
                                    requestZone
                                )
                                val requestDateLabel = requestDateRange?.let { (firstDay, lastDay) ->
                                    val dateFormatter = DateTimeFormatter.ofPattern("MM-dd-yyyy", Locale.US)
                                    val firstLabel = firstDay.format(dateFormatter)
                                    val lastLabel = lastDay.format(dateFormatter)
                                    if (firstDay == lastDay) firstLabel else "$firstLabel – $lastLabel"
                                } ?: "Dates unavailable"
                                Text(requestDateLabel, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "Submitted · " + formatLeaveRequestTimestamp(request.createdAt, requestZone),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (request.userId == userId || leaderView) {
                                    Text(request.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (request.handoffNotes.isNotBlank()) {
                                        Text("Handoff: " + request.handoffNotes, style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (request.affectedCommitmentIds.isNotEmpty()) {
                                        Text("${request.affectedCommitmentIds.size} affected commitment(s) identified",
                                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    if (request.reviewerNote.isNotBlank()) {
                                        Text("Reviewer note: " + request.reviewerNote, style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.secondary)
                                    }
                                    if (request.reviewedAt != null) {
                                        Text(
                                            "Reviewed · " + formatLeaveRequestTimestamp(request.reviewedAt, requestZone),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (request.userId == userId && request.status == "draft") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { editLeaveDraft(request) }) { Text("Edit draft") }
                                        TextButton(onClick = {
                                            scope.launch {
                                                runCatching { repository.deleteLeaveDraft(organizationId, request.id, userId) }
                                                    .onSuccess { loadMonth() }
                                                    .onFailure { error = it.message ?: "The leave draft could not be removed." }
                                            }
                                        }) { Text("Delete draft") }
                                    }
                                }
                                if (request.userId == userId && request.status == "pending") {
                                    TextButton(onClick = {
                                        scope.launch {
                                            runCatching { repository.withdrawLeaveRequest(organizationId, request.id, userId) }
                                                .onSuccess { loadMonth() }
                                                .onFailure { error = it.message ?: "The leave request could not be withdrawn." }
                                        }
                                    }) { Text("Withdraw request") }
                                }
                                if (leaderView && request.status == "pending") {
                                    OutlinedTextField(
                                        value = reviewNote,
                                        onValueChange = { reviewNote = it.take(1_000) },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("Reviewer note (optional)") },
                                        minLines = 1,
                                        maxLines = 3
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = {
                                            scope.launch {
                                                runCatching {
                                                    repository.reviewLeaveRequest(organizationId, request.id, userId, "approved", reviewNote)
                                                }.onSuccess { reviewNote = ""; loadMonth() }
                                                    .onFailure { error = it.message ?: "The request could not be approved." }
                                            }
                                        }) { Text("Approve") }
                                        TextButton(onClick = {
                                            scope.launch {
                                                runCatching {
                                                    repository.reviewLeaveRequest(organizationId, request.id, userId, "declined", reviewNote)
                                                }.onSuccess { reviewNote = ""; loadMonth() }
                                                    .onFailure { error = it.message ?: "The request could not be declined." }
                                            }
                                        }) { Text("Decline") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (availabilityFiltersDialogOpen) {
        AlertDialog(
            onDismissRequest = { availabilityFiltersDialogOpen = false },
            title = { Text("Availability filters") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = memberSearch,
                        onValueChange = { memberSearch = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Search members") },
                        singleLine = true
                    )
                    Text("Members", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = memberFilter == "all", onClick = { memberFilter = "all" }, label = { Text("Everyone") })
                        FilterChip(selected = memberFilter == "me", onClick = { memberFilter = "me" }, label = { Text("Me") })
                    }
                    if (leaderView && members.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            members.forEach { member ->
                                FilterChip(
                                    selected = memberFilter == member.userId,
                                    onClick = { memberFilter = if (memberFilter == member.userId) "all" else member.userId },
                                    label = { Text(member.displayName) }
                                )
                            }
                        }
                    }
                    Text("Availability", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = statusFilter == "all", onClick = { statusFilter = "all" }, label = { Text("All") })
                        FilterChip(selected = statusFilter == "available", onClick = { statusFilter = "available" }, label = { Text("Available") })
                        FilterChip(selected = statusFilter == "busy", onClick = { statusFilter = "busy" }, label = { Text("Busy") })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = statusFilter == "unavailable", onClick = { statusFilter = "unavailable" }, label = { Text("Unavailable") })
                        FilterChip(selected = statusFilter == "tentative", onClick = { statusFilter = "tentative" }, label = { Text("Tentative") })
                    }
                    if (leaderView && ministryPositions.isNotEmpty()) {
                        Text("Ministry", style = MaterialTheme.typography.labelLarge)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilterChip(selected = ministryFilterId == "all", onClick = { ministryFilterId = "all" }, label = { Text("All ministries") })
                            ministryPositions.forEach { position ->
                                FilterChip(
                                    selected = ministryFilterId == position.id,
                                    onClick = { ministryFilterId = if (ministryFilterId == position.id) "all" else position.id },
                                    label = { Text(position.name) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { availabilityFiltersDialogOpen = false }) { Text("Done") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        memberSearch = ""
                        memberFilter = "all"
                        statusFilter = "all"
                        ministryFilterId = "all"
                    }
                ) { Text("Clear") }
            }
        )
    }

    if (availabilityDialogOpen) {
        AlertDialog(
            onDismissRequest = { if (!saving) { availabilityDialogOpen = false; editingBlock = null } },
            title = { Text((if (editingBlock == null) "Add availability · " else "Edit availability · ") + selectedDate) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = blockTitle, onValueChange = { blockTitle = it.take(120) }, label = { Text("Label (optional)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("available", "busy", "unavailable", "tentative").forEach { status ->
                            FilterChip(
                                selected = blockStatus == status,
                                onClick = { blockStatus = status },
                                label = { Text(status.replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = blockAllDay, onCheckedChange = { blockAllDay = it })
                        Text("All day")
                    }
                    if (!blockAllDay) {
                        OutlinedTextField(value = blockStart, onValueChange = { blockStart = it }, label = { Text("Start time (HH:mm)") }, singleLine = true)
                        OutlinedTextField(value = blockEnd, onValueChange = { blockEnd = it }, label = { Text("End time (HH:mm)") }, singleLine = true)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = blockRepeatWeekly, onCheckedChange = { blockRepeatWeekly = it })
                        Text("Repeat weekly")
                    }
                    if (blockRepeatWeekly) {
                        OutlinedButton(
                            onClick = { pickDate(blockRepeatUntil) { blockRepeatUntil = it } },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Repeat until · $blockRepeatUntil") }
                    }
                    Text("Who can see this?", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("private", "leaders", "organization").forEach { visibility ->
                            FilterChip(
                                selected = blockVisibility == visibility,
                                onClick = { blockVisibility = visibility },
                                label = { Text(visibility.replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = ::saveBlock, enabled = !saving) { Text(if (saving) "Saving…" else "Save") } },
            dismissButton = { TextButton(onClick = { availabilityDialogOpen = false }, enabled = !saving) { Text("Cancel") } }
        )
    }

    if (leaveDialogOpen) {
        AlertDialog(
            onDismissRequest = { if (!saving) leaveDialogOpen = false },
            title = { Text(if (editingLeaveDraft == null) "Request leave" else "Edit leave draft") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 470.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Your reason is visible only to you and authorized church leaders.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Time zone · ${zone.id}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = leaveAllDay, onCheckedChange = { leaveAllDay = it })
                        Text("All day")
                    }
                    if (!leaveAllDay) {
                        OutlinedTextField(value = leaveStartTime, onValueChange = { leaveStartTime = it.take(5) },
                            label = { Text("Start time · HH:mm") }, singleLine = true)
                        OutlinedTextField(value = leaveEndTime, onValueChange = { leaveEndTime = it.take(5) },
                            label = { Text("End time · HH:mm") }, singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("personal", "sick", "family", "travel", "emergency", "other").forEach { type ->
                            FilterChip(
                                selected = leaveType == type,
                                onClick = { leaveType = type },
                                label = { Text(type.replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedButton(onClick = { pickDate(leaveStart) { leaveStart = it } }, modifier = Modifier.fillMaxWidth()) {
                        Text("Start date · " + leaveStart)
                    }
                    OutlinedButton(onClick = { pickDate(leaveEnd) { leaveEnd = it } }, modifier = Modifier.fillMaxWidth()) {
                        Text("End date · " + leaveEnd)
                    }
                    OutlinedTextField(value = leaveReason, onValueChange = { leaveReason = it.take(1_000) }, label = { Text("Reason / excuse *") }, minLines = 2, maxLines = 4)
                    OutlinedTextField(value = leaveNotes, onValueChange = { leaveNotes = it.take(2_000) }, label = { Text("Additional notes (optional)") }, minLines = 2, maxLines = 4)
                    OutlinedTextField(value = leaveHandoff, onValueChange = { leaveHandoff = it.take(1_000) }, label = { Text("Handoff / coverage suggestion") }, minLines = 2, maxLines = 4)
                    Text("Impact on your commitments", style = MaterialTheme.typography.labelMedium)
                    Text(
                        "Showing services, rehearsals, and events across the full leave date range · ${zone.id}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (commitmentsForLeaveRange.isEmpty()) {
                        Text(
                            if (leaveEnd.isBefore(leaveStart)) {
                                "Choose an end date on or after the start date to calculate the impact."
                            } else {
                                "No scheduled commitments were found during these dates."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        commitmentsForLeaveRange.forEach { item ->
                            val dateLabel = if (item.startsOn == item.endsOnInclusive) {
                                item.startsOn.format(DateTimeFormatter.ofPattern("MM-dd-yyyy", Locale.US))
                            } else {
                                item.startsOn.format(DateTimeFormatter.ofPattern("MM-dd-yyyy", Locale.US)) +
                                    " – " + item.endsOnInclusive.format(DateTimeFormatter.ofPattern("MM-dd-yyyy", Locale.US))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.id in affectedCommitmentIds,
                                    onCheckedChange = { checked ->
                                        affectedCommitmentIds = if (checked) {
                                            affectedCommitmentIds + item.id
                                        } else {
                                            affectedCommitmentIds - item.id
                                        }
                                    }
                                )
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(item.title, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "${item.type} · $dateLabel · ${item.responseLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        "$selectedVisibleLeaveCommitmentCount of ${leaveRangeCommitmentIds.size} commitments selected for handoff.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    val previouslyLinkedCount = affectedCommitmentIds - leaveRangeCommitmentIds
                    if (previouslyLinkedCount.isNotEmpty()) {
                        Text(
                            "${previouslyLinkedCount.size} previously selected commitment(s) are no longer in the current schedule.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (leaveError.isNotBlank()) UnityHubInlineFeedback(message = leaveError, tone = UnityHubFeedbackTone.Error)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = ::saveLeaveDraft, enabled = !saving) { Text("Save draft") }
                    Button(onClick = ::submitLeave, enabled = !saving && leaveReason.isNotBlank()) {
                        Text(if (saving) "Submitting…" else if (editingLeaveDraft != null) "Submit draft" else "Submit request")
                    }
                }
            },
            dismissButton = { TextButton(onClick = { leaveDialogOpen = false; editingLeaveDraft = null }, enabled = !saving) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AvailabilityLegend(label: String, status: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).background(availabilityColor(status), CircleShape))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun formatLeaveRequestTimestamp(value: String?, zone: ZoneId): String =
    value?.let { raw ->
        runCatching {
            Instant.parse(raw).atZone(zone)
                .format(DateTimeFormatter.ofPattern("MM-dd-yyyy hh-mm a", Locale.US))
        }.getOrNull()
    } ?: "Date unavailable"

private fun availabilityColor(status: String) = when (status) {
    "available" -> androidx.compose.ui.graphics.Color(0xFF315C46)
    "busy" -> androidx.compose.ui.graphics.Color(0xFFB59A5A)
    "unavailable" -> androidx.compose.ui.graphics.Color(0xFFA7523B)
    else -> androidx.compose.ui.graphics.Color(0xFF8B8F8C)
}

private fun String.toAvailabilityState(): UnityHubAvailabilityState = when (lowercase()) {
    "available" -> UnityHubAvailabilityState.Available
    "busy" -> UnityHubAvailabilityState.Busy
    "unavailable" -> UnityHubAvailabilityState.Unavailable
    "tentative" -> UnityHubAvailabilityState.Tentative
    else -> UnityHubAvailabilityState.NotSet
}

private fun formatAvailabilityTime(
    block: MemberAvailabilityBlockDto,
    day: LocalDate,
    zone: ZoneId
): String = runCatching {
    if (block.isAllDay) {
        "All day"
    } else {
        val segment = CommunityCalendarRules.availabilityBlockDaySegment(block, day, zone)
            ?: return@runCatching "Time unavailable"
        val start = Instant.parse(block.startsAt).atZone(zone)
        val end = Instant.parse(block.endsAt).atZone(zone)
        val formatter = DateTimeFormatter.ofPattern("hh-mm a", Locale.US)
        val startLabel = start.format(formatter)
        val endLabel = if (end.toLocalTime() == LocalTime.MIDNIGHT) {
            "midnight"
        } else {
            end.format(formatter)
        }

        when (segment) {
            com.unityhub.app.data.AvailabilityBlockDaySegment.SINGLE_DAY ->
                "$startLabel – $endLabel"
            com.unityhub.app.data.AvailabilityBlockDaySegment.START ->
                "Starts $startLabel · continues"
            com.unityhub.app.data.AvailabilityBlockDaySegment.CONTINUATION ->
                "Continues all day"
            com.unityhub.app.data.AvailabilityBlockDaySegment.END ->
                "Continues · ends $endLabel"
        }
    }
}.getOrDefault("Time unavailable")
