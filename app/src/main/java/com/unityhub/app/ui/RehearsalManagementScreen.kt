package com.unityhub.app.ui

import com.unityhub.app.ui.components.unityHubSmoothFlingBehavior

import com.unityhub.app.ui.components.UnityHubFeedbackTone
import com.unityhub.app.ui.components.UnityHubStatusChip
import com.unityhub.app.ui.components.UnityHubSurfaceCard
import com.unityhub.app.ui.components.UnityHubEmptyState
import com.unityhub.app.ui.components.UnityHubLoadingState
import com.unityhub.app.ui.components.UnityHubSearchField
import com.unityhub.app.ui.components.UnityHubFilterChip
import com.unityhub.app.ui.components.UnityHubInlineFeedback
import com.unityhub.app.ui.components.UnityHubSectionHeader

import android.app.DatePickerDialog
import android.app.TimePickerDialog

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.draw.clip
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.foundation.clickable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.unityhub.app.data.OfflineRehearsalCache
import com.unityhub.app.data.OfflineServiceCache
import com.unityhub.app.data.PendingRehearsalAvailabilityResponseQueue
import com.unityhub.app.data.RehearsalAssignmentDto
import com.unityhub.app.data.RehearsalMonthCalendarRules
import com.unityhub.app.data.RehearsalTimeFilter
import com.unityhub.app.data.RehearsalStatusFilter
import com.unityhub.app.sync.RehearsalReminderScheduler
import com.unityhub.app.data.RehearsalDto
import com.unityhub.app.data.RehearsalRepository
import com.unityhub.app.data.RehearsalRules
import com.unityhub.app.data.RehearsalRosterFilter
import com.unityhub.app.data.RehearsalRosterRules
import com.unityhub.app.data.TeamAccessRules
import com.unityhub.app.data.ServiceMemberOption
import com.unityhub.app.data.ServicePlanDto
import com.unityhub.app.data.ServicePlanItemDto
import com.unityhub.app.data.SupabaseClientProvider
import com.unityhub.app.sync.OfflineSyncScheduler
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.util.Locale

private fun hasValidatedInternetConnection(context: Context): Boolean {
    val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
    val network = connectivityManager.activeNetwork ?: return false
    val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}

private fun applyPendingAvailabilityResponses(
    assignments: List<RehearsalAssignmentDto>,
    pendingResponses: Map<String, String>
): List<RehearsalAssignmentDto> =
    assignments.map { assignment ->
        val pendingStatus = pendingResponses[assignment.id]
        if (pendingStatus == null) assignment else assignment.copy(responseStatus = pendingStatus)
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RehearsalManagementScreen(
    organizationId: String,
    userId: String,
    role: String?,
    onBack: () -> Unit,
    openRehearsalId: String? = null,
    openRehearsalRequestId: String? = null,
    onOpenRehearsalHandled: () -> Unit = {},
    onOpenServicePlan: (String) -> Unit = {},
    createForServicePlanId: String? = null,
    createRequestId: Int = 0,
    onCreateRequestHandled: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val repository = remember { RehearsalRepository(SupabaseClientProvider.client) }
    val context = LocalContext.current
    val offlineCache = remember(context) { OfflineRehearsalCache(context) }
    val responseQueue = remember(context) { PendingRehearsalAvailabilityResponseQueue(context) }
    val scope = rememberCoroutineScope()
    val canManage = role == "admin" || role == "worship_leader"
    val canRespond = TeamAccessRules.canParticipate(role)

    var rehearsals by remember(organizationId) { mutableStateOf<List<RehearsalDto>>(emptyList()) }
    var members by remember(organizationId) { mutableStateOf<List<ServiceMemberOption>>(emptyList()) }
    var servicePlans by remember(organizationId) { mutableStateOf<List<ServicePlanDto>>(emptyList()) }
    var assignments by remember { mutableStateOf<List<RehearsalAssignmentDto>>(emptyList()) }
    var rehearsalStageItems by remember { mutableStateOf<List<ServicePlanItemDto>>(emptyList()) }
    var selected by remember { mutableStateOf<RehearsalDto?>(null) }
    var returnToServiceOnDetailBack by remember { mutableStateOf(false) }
    var editorOpen by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<RehearsalDto?>(null) }
    var createPrefillPlan by remember { mutableStateOf<ServicePlanDto?>(null) }
    var consumedCreateRequestId by remember { mutableStateOf(0) }
    var editorMemberIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var loading by remember { mutableStateOf(true) }
    var reloadInProgress by remember { mutableStateOf(false) }
    var assignmentsLoading by remember { mutableStateOf(false) }
    var assignmentRequestId by remember { mutableStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    var respondingId by remember { mutableStateOf<String?>(null) }
    var pendingResponseStatuses by remember(userId, organizationId) {
        mutableStateOf<Map<String, String>>(emptyMap())
    }
    var offlineSnapshot by remember(userId, organizationId) { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var consumedRequestId by remember { mutableStateOf<String?>(null) }
    var timeFilter by rememberSaveable(organizationId) {
        mutableStateOf(RehearsalTimeFilter.UPCOMING)
    }
    var statusFilter by rememberSaveable(organizationId) {
        mutableStateOf(RehearsalStatusFilter.ALL)
    }
    var rehearsalSearch by rememberSaveable(organizationId) { mutableStateOf("") }
    var calendarViewMode by rememberSaveable(organizationId) { mutableStateOf("list") }
    var selectedCalendarDate by rememberSaveable(organizationId) {
        mutableStateOf(LocalDate.now().toString())
    }
    var displayedCalendarMonth by rememberSaveable(organizationId) {
        mutableStateOf(YearMonth.now().toString())
    }

    fun updateTimeFilter(filter: RehearsalTimeFilter) {
        timeFilter = filter
        val matching = RehearsalMonthCalendarRules.filter(
            rehearsals = rehearsals,
            filter = filter,
            statusFilter = statusFilter,
            searchQuery = rehearsalSearch
        )
        val targetDateText = if (filter == RehearsalTimeFilter.ALL) {
            matching.firstOrNull {
                it.status == "scheduled" && it.rehearsalDate >= LocalDate.now().toString()
            }?.rehearsalDate
        } else {
            matching.firstOrNull()?.rehearsalDate
        } ?: LocalDate.now().toString()
        val targetDate = runCatching { LocalDate.parse(targetDateText) }.getOrDefault(LocalDate.now())
        selectedCalendarDate = targetDate.toString()
        displayedCalendarMonth = YearMonth.from(targetDate).toString()
    }

    BackHandler(enabled = selected != null) {
        assignmentRequestId += 1
        assignmentsLoading = false
        selected = null
        assignments = emptyList()
        error = ""
    }

    fun reload() {
        if (reloadInProgress || saving) return
        reloadInProgress = true
        scope.launch {
            loading = true
            error = ""
            try {
                pendingResponseStatuses = responseQueue.loadPending(userId, organizationId)
                    .associate { it.assignmentId to it.responseStatus }
                val loadedRehearsals = repository.loadRehearsals(organizationId)
                val loadedMembers = repository.loadTeamMembers(organizationId)
                val loadedPlans = repository.loadServicePlans(organizationId)
                rehearsals = loadedRehearsals
                members = loadedMembers
                servicePlans = loadedPlans
                runCatching { offlineCache.saveRehearsals(userId, organizationId, loadedRehearsals) }
                offlineSnapshot = false
            } catch (_: Exception) {
                pendingResponseStatuses = runCatching {
                    responseQueue.loadPending(userId, organizationId)
                        .associate { it.assignmentId to it.responseStatus }
                }.getOrDefault(emptyMap())
                val cachedRehearsals = runCatching {
                    offlineCache.loadRehearsals(userId, organizationId)
                }.getOrDefault(emptyList())
                if (cachedRehearsals.isNotEmpty()) {
                    rehearsals = cachedRehearsals
                    members = emptyList()
                    servicePlans = runCatching {
                        OfflineServiceCache(context).loadServicePlans(userId, organizationId).plans
                    }.getOrDefault(emptyList())
                    offlineSnapshot = true
                    error = ""
                } else {
                    error = "Rehearsals could not be loaded. Connect to the internet and try again."
                }
            } finally {
                loading = false
                reloadInProgress = false
            }
        }
    }

    fun loadAssignments(rehearsal: RehearsalDto) {
        assignmentRequestId += 1
        val requestId = assignmentRequestId
        scope.launch {
            assignmentsLoading = true
            error = ""
            pendingResponseStatuses = runCatching {
                responseQueue.loadPending(userId, organizationId)
                    .associate { it.assignmentId to it.responseStatus }
            }.getOrDefault(pendingResponseStatuses)
            try {
                val loadedAssignments = repository.loadAssignments(rehearsal.id, organizationId)
                val loadedMembers = repository.loadTeamMembers(organizationId)
                val loadedStageItems = rehearsal.servicePlanId?.let { planId ->
                    runCatching { repository.loadServicePlanItems(planId, organizationId) }.getOrDefault(emptyList())
                }.orEmpty()
                if (selected?.id != rehearsal.id || requestId != assignmentRequestId) return@launch
                members = loadedMembers
                assignments = applyPendingAvailabilityResponses(
                    loadedAssignments,
                    pendingResponseStatuses
                )
                rehearsalStageItems = loadedStageItems
                runCatching {
                    offlineCache.saveRoster(
                        userId = userId,
                        organizationId = organizationId,
                        rehearsalId = rehearsal.id,
                        assignments = loadedAssignments,
                        members = loadedMembers
                    )
                }
                offlineSnapshot = false
            } catch (_: Exception) {
                val cachedRoster = runCatching {
                    offlineCache.loadRoster(userId, organizationId, rehearsal.id)
                }.getOrNull()
                if (selected?.id == rehearsal.id && requestId == assignmentRequestId) {
                    if (cachedRoster != null && cachedRoster.assignments.isNotEmpty()) {
                        members = cachedRoster.members
                        assignments = applyPendingAvailabilityResponses(
                            cachedRoster.assignments,
                            pendingResponseStatuses
                        )
                        offlineSnapshot = true
                        error = ""
                    } else {
                        error = "The rehearsal team list could not be loaded. Refresh when you are online."
                    }
                }
            } finally {
                if (requestId == assignmentRequestId) assignmentsLoading = false
            }
        }
    }

    fun openDetails(rehearsal: RehearsalDto) {
        val selectionChanged = selected?.id != rehearsal.id
        selected = rehearsal
        if (selectionChanged) {
            // Never flash the previous rehearsal's attendance while the new
            // rehearsal's roster is being loaded.
            assignments = emptyList()
            offlineSnapshot = false
        }
        loadAssignments(rehearsal)
    }

    fun startCreate() {
        editing = null
        createPrefillPlan = null
        returnToServiceOnDetailBack = false
        editorMemberIds = emptySet()
        error = ""
        editorOpen = true
    }

    fun startCreateForServicePlan(servicePlan: ServicePlanDto) {
        editing = null
        createPrefillPlan = servicePlan
        returnToServiceOnDetailBack = true
        editorMemberIds = emptySet()
        error = ""
        editorOpen = true
    }

    fun startEdit(rehearsal: RehearsalDto) {
        editing = rehearsal
        createPrefillPlan = null
        editorMemberIds = assignments.map { it.memberId }.toSet()
        error = ""
        editorOpen = true
    }

    fun saveRehearsal(
        title: String,
        date: String,
        start: String,
        end: String,
        location: String,
        notes: String,
        servicePlanId: String?
    ) {
        scope.launch {
            saving = true
            error = ""
            try {
                val existing = editing
                if (existing == null) {
                    val created = repository.createRehearsal(
                        organizationId = organizationId,
                        userId = userId,
                        title = title,
                        date = date,
                        startTime = start,
                        endTime = end,
                        location = location,
                        notes = notes,
                        servicePlanId = servicePlanId,
                        memberIds = editorMemberIds
                    )
                    rehearsals = repository.loadRehearsals(organizationId)
                    runCatching { offlineCache.saveRehearsals(userId, organizationId, rehearsals) }
                    editorOpen = false
                    openDetails(created)
                } else {
                    repository.updateRehearsal(
                        rehearsalId = existing.id,
                        organizationId = organizationId,
                        userId = userId,
                        title = title,
                        date = date,
                        startTime = start,
                        endTime = end,
                        location = location,
                        notes = notes,
                        servicePlanId = servicePlanId,
                        memberIds = editorMemberIds
                    )
                    editorOpen = false
                    val updated = repository.loadRehearsals(organizationId)
                    rehearsals = updated
                    runCatching { offlineCache.saveRehearsals(userId, organizationId, updated) }
                    val updatedRehearsal = updated.firstOrNull { it.id == existing.id }
                    val reminderMinutes = RehearsalReminderScheduler.getMinutesBefore(
                        context,
                        userId,
                        existing.id
                    )
                    if (reminderMinutes != null && updatedRehearsal != null) {
                        val reminderRescheduled = runCatching {
                            RehearsalReminderScheduler.schedule(
                                context = context,
                                userId = userId,
                                organizationId = organizationId,
                                rehearsal = updatedRehearsal,
                                minutesBefore = reminderMinutes
                            )
                        }.getOrDefault(false)
                        if (!reminderRescheduled) {
                            error = "The rehearsal was updated, but its old reminder time had passed. Set a new reminder."
                        }
                    }
                    updatedRehearsal?.let(::openDetails)
                }
            } catch (exception: Exception) {
                error = exception.message ?: "The rehearsal could not be saved."
            } finally {
                saving = false
            }
        }
    }

    fun updateState(rehearsal: RehearsalDto, status: String) {
        scope.launch {
            saving = true
            error = ""
            try {
                repository.updateStatus(rehearsal.id, organizationId, status)
                if (status == "completed" || status == "cancelled") {
                    RehearsalReminderScheduler.cancel(context, userId, rehearsal.id)
                }
                val updated = repository.loadRehearsals(organizationId)
                rehearsals = updated
                runCatching { offlineCache.saveRehearsals(userId, organizationId, updated) }
                selected = updated.firstOrNull { it.id == rehearsal.id }
                selected?.let(::loadAssignments)
            } catch (exception: Exception) {
                error = exception.message ?: "The rehearsal status could not be updated."
            } finally {
                saving = false
            }
        }
    }

    fun deleteSelected(rehearsal: RehearsalDto) {
        scope.launch {
            saving = true
            error = ""
            try {
                repository.deleteRehearsal(rehearsal.id, organizationId)
                RehearsalReminderScheduler.cancel(context, userId, rehearsal.id)
                selected = null
                assignments = emptyList()
                rehearsals = repository.loadRehearsals(organizationId)
                runCatching { offlineCache.saveRehearsals(userId, organizationId, rehearsals) }
            } catch (exception: Exception) {
                error = exception.message ?: "The rehearsal could not be deleted."
            } finally {
                saving = false
            }
        }
    }

    fun respond(assignment: RehearsalAssignmentDto, response: String) {
        if (!canRespond) {
            error = "Guest access is read-only. Ask a team administrator to update your role to respond."
            return
        }
        val rehearsal = selected ?: return
        if (!RehearsalRules.canRespond(rehearsal.status)) {
            error = "This rehearsal is no longer accepting availability responses."
            return
        }
        scope.launch {
            respondingId = assignment.id
            error = ""
            try {
                if (!hasValidatedInternetConnection(context)) {
                    responseQueue.enqueue(
                        userId = userId,
                        organizationId = organizationId,
                        rehearsalId = rehearsal.id,
                        assignmentId = assignment.id,
                        memberId = assignment.memberId,
                        responseStatus = response
                    )
                    pendingResponseStatuses = pendingResponseStatuses + (assignment.id to response)
                    assignments = assignments.map {
                        if (it.id == assignment.id) it.copy(responseStatus = response) else it
                    }
                    OfflineSyncScheduler.schedule(context, userId, organizationId)
                } else {
                    val submitted = repository.respond(
                        assignmentId = assignment.id,
                        rehearsalId = rehearsal.id,
                        organizationId = organizationId,
                        memberId = assignment.memberId,
                        response = response
                    )
                    if (!submitted) {
                        throw IllegalStateException(
                            "This rehearsal is no longer accepting availability responses. Refresh and check its current status."
                        )
                    }
                    responseQueue.remove(userId, assignment.id)
                    pendingResponseStatuses = pendingResponseStatuses - assignment.id
                    val refreshedAssignments =
                        repository.loadAssignments(rehearsal.id, organizationId)
                    assignments = refreshedAssignments
                    runCatching {
                        offlineCache.saveRoster(
                            userId = userId,
                            organizationId = organizationId,
                            rehearsalId = rehearsal.id,
                            assignments = refreshedAssignments,
                            members = members
                        )
                    }
                    offlineSnapshot = false
                }
            } catch (exception: Exception) {
                error = exception.message ?: "Your availability could not be saved."
            } finally {
                respondingId = null
            }
        }
    }

    fun markAttendance(assignment: RehearsalAssignmentDto, attendance: String) {
        scope.launch {
            respondingId = assignment.id
            error = ""
            try {
                repository.markAttendance(
                    assignmentId = assignment.id,
                    organizationId = organizationId,
                    status = attendance
                )
                assignments = repository.loadAssignments(assignment.rehearsalId, organizationId)
                runCatching {
                    offlineCache.saveRoster(
                        userId = userId,
                        organizationId = organizationId,
                        rehearsalId = assignment.rehearsalId,
                        assignments = assignments,
                        members = members
                    )
                }
            } catch (exception: Exception) {
                error = exception.message ?: "Attendance could not be saved."
            } finally {
                respondingId = null
            }
        }
    }

    LaunchedEffect(userId, organizationId) { reload() }

    LaunchedEffect(openRehearsalId, openRehearsalRequestId, rehearsals, loading) {
        if (openRehearsalRequestId.isNullOrBlank()) {
            consumedRequestId = null
        } else if (consumedRequestId != openRehearsalRequestId && !loading) {
            consumedRequestId = openRehearsalRequestId
            returnToServiceOnDetailBack = openRehearsalRequestId.startsWith("service-plan-rehearsal-")
            rehearsals.firstOrNull { it.id == openRehearsalId }?.let(::openDetails)
                ?: run { error = "The rehearsal linked to this notification is no longer available." }
            onOpenRehearsalHandled()
        }
    }

    LaunchedEffect(createRequestId, createForServicePlanId, servicePlans, loading) {
        if (createRequestId > 0 && createRequestId != consumedCreateRequestId && !loading) {
            consumedCreateRequestId = createRequestId
            val linkedService = servicePlans.firstOrNull {
                it.id == createForServicePlanId && it.organizationId == organizationId
            }
            when {
                !canManage || offlineSnapshot -> {
                    error = "Connect to the internet with service-leader permissions to schedule a linked rehearsal."
                }
                linkedService == null -> {
                    error = "The selected service is no longer available. Refresh and try again."
                }
                linkedService.status == "completed" || linkedService.status == "cancelled" -> {
                    error = "A rehearsal cannot be added to a completed or cancelled service."
                }
                else -> startCreateForServicePlan(linkedService)
            }
            onCreateRequestHandled()
        }
    }

    if (editorOpen) {
        RehearsalEditorDialog(
            rehearsal = editing,
            initialServicePlan = createPrefillPlan,
            members = members,
            servicePlans = servicePlans,
            selectedMemberIds = editorMemberIds,
            onSelectedMemberIdsChange = { editorMemberIds = it },
            saving = saving,
            onDismiss = {
                if (!saving) {
                    editorOpen = false
                    if (createPrefillPlan != null) {
                        createPrefillPlan = null
                        returnToServiceOnDetailBack = false
                        onBack()
                    }
                }
            },
            onSave = ::saveRehearsal
        )
    }

    selected?.let { rehearsal ->
        RehearsalDetailContent(
            rehearsal = rehearsal,
            assignments = assignments,
            members = members,
            servicePlans = servicePlans,
            stageItems = rehearsalStageItems,
            currentUserId = userId,
            canManage = canManage,
            canRespond = canRespond,
            loading = assignmentsLoading,
            saving = saving,
            respondingId = respondingId,
            pendingResponseIds = pendingResponseStatuses.keys,
            offlineSnapshot = offlineSnapshot,
            error = error,
            onBack = {
                selected = null
                assignments = emptyList()
                error = ""
                if (returnToServiceOnDetailBack) {
                    returnToServiceOnDetailBack = false
                    onBack()
                }
            },
            onRefresh = { loadAssignments(rehearsal) },
            onEdit = {
                if (!assignmentsLoading) startEdit(rehearsal)
            },
            onStatusChange = { status -> updateState(rehearsal, status) },
            onDelete = { deleteSelected(rehearsal) },
            onRespond = ::respond,
            onMarkAttendance = ::markAttendance,
            onOpenServicePlan = onOpenServicePlan,
            modifier = modifier
        )
        return
    }

    PullToRefreshBox(
        isRefreshing = loading && rehearsals.isNotEmpty(),
        onRefresh = { reload() },
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
        flingBehavior = unityHubSmoothFlingBehavior(),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back to services")
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Rehearsals", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Schedule practice, coordinate availability, and track attendance",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (offlineSnapshot) {
            item {
                Text(
                    "Offline copy · schedule and roster changes are read-only. Member availability can be saved on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (canManage) {
            item {
                Button(
                    onClick = ::startCreate,
                    enabled = !saving && !offlineSnapshot,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Schedule rehearsal")
                }
            }
        }

        if (error.isNotBlank() && rehearsals.isNotEmpty()) {
            item {
                UnityHubInlineFeedback(message = error, tone = UnityHubFeedbackTone.Error, actionLabel = "Retry", onAction = { reload() })
            }
        }

        if (loading) {
            item { UnityHubLoadingState(label = "Loading rehearsals", centered = true) }
        } else if (rehearsals.isEmpty() && error.isNotBlank()) {
            item {
                UnityHubEmptyState(
                    title = "Rehearsals could not be loaded",
                    description = error,
                    actionLabel = "Retry",
                    centered = false,
                    onAction = ::reload
                )
            }
        } else if (rehearsals.isEmpty()) {
            item {
                UnityHubSurfaceCard {
                    UnityHubEmptyState(
                        title = "No rehearsals scheduled",
                        description = if (canManage) "Create your first rehearsal and invite the team members who will attend."
                            else "Your worship leader can schedule rehearsals and invite you here.",
                        actionLabel = if (canManage) "Schedule rehearsal" else null,
                        onAction = if (canManage) ::startCreate else null
                    )
                }
            }
        } else {
            val filteredRehearsals = RehearsalMonthCalendarRules.filter(
                rehearsals = rehearsals,
                filter = timeFilter,
                statusFilter = statusFilter,
                searchQuery = rehearsalSearch
            )
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RehearsalTimeFilter.values().forEach { filter ->
                        UnityHubFilterChip(label = filter.label, selected = timeFilter == filter, onClick = { updateTimeFilter(filter) })
                    }
                }
            }
            item {
                UnityHubSearchField(value = rehearsalSearch, onValueChange = { rehearsalSearch = it }, label = "Search rehearsals")
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RehearsalStatusFilter.values().forEach { filter ->
                        UnityHubFilterChip(label = filter.label, selected = statusFilter == filter, onClick = { statusFilter = filter })
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UnityHubFilterChip(label = "Calendar", selected = calendarViewMode == "calendar", onClick = { calendarViewMode = "calendar" })
                    UnityHubFilterChip(label = "List", selected = calendarViewMode == "list", onClick = { calendarViewMode = "list" })
                }
            }

            if (filteredRehearsals.isEmpty()) {
                item {
                    UnityHubSurfaceCard {
                        UnityHubEmptyState(
                            title = if (rehearsalSearch.isNotBlank() || statusFilter != RehearsalStatusFilter.ALL) {
                                "No rehearsals match these filters."
                            } else when (timeFilter) {
                                RehearsalTimeFilter.UPCOMING -> "No upcoming rehearsals."
                                RehearsalTimeFilter.PAST -> "No past rehearsals yet."
                                RehearsalTimeFilter.ALL -> "No rehearsals are available."
                            },
                            description = "Try another date range or clear the current filters.",
                            actionLabel = if (rehearsalSearch.isNotBlank() || statusFilter != RehearsalStatusFilter.ALL || timeFilter != RehearsalTimeFilter.ALL) "Clear filters" else null,
                            centered = false,
                            onAction = {
                                rehearsalSearch = ""
                                statusFilter = RehearsalStatusFilter.ALL
                                timeFilter = RehearsalTimeFilter.ALL
                                selectedCalendarDate = LocalDate.now().toString()
                                displayedCalendarMonth = YearMonth.now().toString()
                            }
                        )
                    }
                }
            } else if (calendarViewMode == "calendar") {
                item {
                    RehearsalCalendarContent(
                        rehearsals = filteredRehearsals,
                        servicePlans = servicePlans,
                        timeFilter = timeFilter,
                        selectedDateText = selectedCalendarDate,
                        displayedMonthText = displayedCalendarMonth,
                        onSelectedDateChange = { selectedCalendarDate = it },
                        onDisplayedMonthChange = { displayedCalendarMonth = it },
                        onOpenRehearsal = ::openDetails
                    )
                }
            } else {
                item {
                    Text(
                        if (timeFilter == RehearsalTimeFilter.ALL) {
                            "All rehearsals · ${filteredRehearsals.size}"
                        } else {
                            "${timeFilter.label} · ${filteredRehearsals.size}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                items(filteredRehearsals, key = { it.id }) { rehearsal ->
                    RehearsalListCard(
                        rehearsal = rehearsal,
                        servicePlan = servicePlans.firstOrNull { it.id == rehearsal.servicePlanId }
                    ) {
                        openDetails(rehearsal)
                    }
                }
            }
            item {
                Text(
                    "Rehearsal invitations are sent to each assigned member through UnityHub notifications.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
}

@Composable
internal fun RehearsalListCard(
    rehearsal: RehearsalDto,
    servicePlan: ServicePlanDto?,
    onClick: () -> Unit
) {
    UnityHubSurfaceCard(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(rehearsal.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                RehearsalStatusPill(rehearsal.status)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                Text(RehearsalRules.formatDate(rehearsal.rehearsalDate), style = MaterialTheme.typography.bodyMedium)
                Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                Text(
                    rehearsalTimeLabel(rehearsal),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (rehearsal.location.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                    Text(rehearsal.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (servicePlan != null) {
                Text(
                    "For service: ${servicePlan.title}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun RehearsalDetailContent(
    rehearsal: RehearsalDto,
    assignments: List<RehearsalAssignmentDto>,
    members: List<ServiceMemberOption>,
    servicePlans: List<ServicePlanDto>,
    stageItems: List<ServicePlanItemDto>,
    currentUserId: String,
    canManage: Boolean,
    canRespond: Boolean,
    loading: Boolean,
    saving: Boolean,
    respondingId: String?,
    pendingResponseIds: Set<String>,
    offlineSnapshot: Boolean,
    error: String,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onEdit: () -> Unit,
    onStatusChange: (String) -> Unit,
    onDelete: () -> Unit,
    onRespond: (RehearsalAssignmentDto, String) -> Unit,
    onMarkAttendance: (RehearsalAssignmentDto, String) -> Unit,
    onOpenServicePlan: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var confirmDeleteOpen by rememberSaveable(rehearsal.id) { mutableStateOf(false) }
    var reminderDialogOpen by rememberSaveable(rehearsal.id) { mutableStateOf(false) }
    var reminderSetMinutes by remember(rehearsal.id, currentUserId) {
        mutableStateOf(
            RehearsalReminderScheduler.getMinutesBefore(context, currentUserId, rehearsal.id)
        )
    }
    var reminderChoice by remember(rehearsal.id, currentUserId) {
        mutableStateOf(
            reminderSetMinutes ?: RehearsalReminderScheduler.ONE_HOUR_BEFORE_MINUTES
        )
    }
    var calendarReminderMessage by remember(rehearsal.id) { mutableStateOf("") }
    var liveStageOpen by rememberSaveable(rehearsal.id) { mutableStateOf(false) }
    LaunchedEffect(rehearsal.updatedAt, currentUserId) {
        reminderSetMinutes = RehearsalReminderScheduler.getMinutesBefore(
            context,
            currentUserId,
            rehearsal.id
        )
    }
    var rosterSearch by rememberSaveable(rehearsal.id) { mutableStateOf("") }
    var rosterFilter by rememberSaveable(rehearsal.id, rehearsal.status) {
        mutableStateOf(RehearsalRosterFilter.ALL)
    }
    if (confirmDeleteOpen) {
        AlertDialog(
            onDismissRequest = { if (!saving) confirmDeleteOpen = false },
            title = { Text("Delete rehearsal?") },
            text = { Text("This permanently deletes the rehearsal invitation roster and associated rehearsal notifications.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteOpen = false
                        onDelete()
                    },
                    enabled = !saving
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteOpen = false }, enabled = !saving) { Text("Keep rehearsal") }
            }
        )
    }

    if (reminderDialogOpen) {
        AlertDialog(
            onDismissRequest = { reminderDialogOpen = false },
            title = { Text("Rehearsal reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Choose when this device should remind you.")
                    listOf(
                        RehearsalReminderScheduler.ONE_DAY_BEFORE_MINUTES,
                        RehearsalReminderScheduler.ONE_HOUR_BEFORE_MINUTES,
                        RehearsalReminderScheduler.FIFTEEN_MINUTES_BEFORE_MINUTES
                    ).forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { reminderChoice = option },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = reminderChoice == option,
                                onClick = { reminderChoice = option }
                            )
                            Text(RehearsalReminderScheduler.labelFor(option))
                        }
                    }
                    Text(
                        "UnityHub uses an on-device reminder. Android notification permission and the Rehearsal reminders channel must be enabled.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val scheduled = runCatching {
                            RehearsalReminderScheduler.schedule(
                                context = context,
                                userId = currentUserId,
                                organizationId = rehearsal.organizationId,
                                rehearsal = rehearsal,
                                minutesBefore = reminderChoice
                            )
                        }.getOrDefault(false)
                        if (scheduled) {
                            reminderSetMinutes = reminderChoice
                            calendarReminderMessage =
                                "Reminder set · ${RehearsalReminderScheduler.labelFor(reminderChoice)}"
                            reminderDialogOpen = false
                        } else {
                            calendarReminderMessage =
                                "That reminder time has already passed. Choose a later reminder."
                        }
                    },
                    enabled = rehearsal.status == "scheduled"
                ) { Text("Set reminder") }
            },
            dismissButton = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (reminderSetMinutes != null) {
                        TextButton(
                            onClick = {
                                RehearsalReminderScheduler.cancel(
                                    context,
                                    currentUserId,
                                    rehearsal.id
                                )
                                reminderSetMinutes = null
                                calendarReminderMessage = "Reminder removed."
                                reminderDialogOpen = false
                            }
                        ) { Text("Remove") }
                    }
                    TextButton(onClick = { reminderDialogOpen = false }) { Text("Cancel") }
                }
            }
        )
    }

    val membersById = remember(members) { members.associateBy { it.memberId } }
    val memberNames = remember(members) { members.associate { it.memberId to it.displayName } }
    val myMemberId = members.firstOrNull { it.userId == currentUserId }?.memberId
    val myAssignment = assignments.firstOrNull { it.memberId == myMemberId }
    val linkedPlan = servicePlans.firstOrNull { it.id == rehearsal.servicePlanId }

    if (liveStageOpen) {
        LiveStageScreen(
            serviceTitle = "${rehearsal.title} · rehearsal",
            items = stageItems,
            onBack = { liveStageOpen = false },
            modifier = modifier
        )
        return
    }
    val rosterSummary = remember(assignments) { RehearsalRosterRules.summary(assignments) }
    val visibleAssignments = remember(assignments, memberNames, rosterSearch, rosterFilter) {
        RehearsalRosterRules.filter(assignments, memberNames, rosterFilter, rosterSearch)
    }
    val rosterFilters = remember(rehearsal.status) {
        RehearsalRosterRules.filtersFor(rehearsal.status)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back to rehearsals") }
                Column(Modifier.weight(1f)) {
                    Text("Rehearsal details", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(rehearsal.status.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onRefresh, enabled = !loading) { Icon(Icons.Default.Refresh, contentDescription = "Refresh team responses") }
            }
        }
        item {
            UnityHubSurfaceCard(contentPadding = PaddingValues(18.dp)) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(rehearsal.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        RehearsalStatusPill(rehearsal.status)
                    }
                    RehearsalDetailLine(Icons.Default.CalendarMonth, RehearsalRules.formatDate(rehearsal.rehearsalDate))
                    RehearsalDetailLine(Icons.Default.Schedule, rehearsalTimeLabel(rehearsal))
                    if (rehearsal.location.isNotBlank()) RehearsalDetailLine(Icons.Default.LocationOn, rehearsal.location)
                    if (linkedPlan != null) RehearsalDetailLine(Icons.Default.Groups, "Reference setlist: ${linkedPlan.title}")
                    if (linkedPlan != null) {
                        TextButton(onClick = { onOpenServicePlan(linkedPlan.id) }) {
                            Text("Open reference setlist")
                        }
                    }
                    if (stageItems.isNotEmpty() && rehearsal.status == "scheduled") {
                        Button(
                            onClick = { liveStageOpen = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text("Start rehearsal stage")
                        }
                    }
                    if (rehearsal.notes.isNotBlank()) {
                        HorizontalDivider()
                        Text("Notes", fontWeight = FontWeight.SemiBold)
                        Text(rehearsal.notes, style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val opened = runCatching {
                                    context.startActivity(RehearsalCalendarIntent.create(rehearsal))
                                    true
                                }.getOrDefault(false)
                                calendarReminderMessage = if (opened) {
                                    "Calendar opened · review and save the event there."
                                } else {
                                    "No calendar app is available to add this rehearsal."
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null)
                            Text("Add to calendar")
                        }
                        if (rehearsal.status == "scheduled") {
                            OutlinedButton(
                                onClick = {
                                    reminderChoice = reminderSetMinutes
                                        ?: RehearsalReminderScheduler.ONE_HOUR_BEFORE_MINUTES
                                    reminderDialogOpen = true
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Schedule, contentDescription = null)
                                Text(if (reminderSetMinutes == null) "Set reminder" else "Reminder set")
                            }
                        }
                    }
                    if (reminderSetMinutes != null && rehearsal.status == "scheduled") {
                        Text(
                            "Reminder · ${RehearsalReminderScheduler.labelFor(reminderSetMinutes!!)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (calendarReminderMessage.isNotBlank()) {
                        Text(
                            calendarReminderMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (canManage) {
                        if (rehearsal.status == "scheduled") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = onEdit, enabled = !saving && !loading && !offlineSnapshot, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Edit, contentDescription = null)
                                    Text("Edit")
                                }
                                Button(onClick = { onStatusChange("completed") }, enabled = !saving && !offlineSnapshot, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                                    Text("Complete")
                                }
                            }
                        }
                        if (rehearsal.status == "scheduled") {
                            TextButton(onClick = { onStatusChange("cancelled") }, enabled = !saving && !offlineSnapshot) {
                                Text("Cancel rehearsal", color = MaterialTheme.colorScheme.error)
                            }
                        }
                        TextButton(onClick = { confirmDeleteOpen = true }, enabled = !saving && !offlineSnapshot) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null)
                            Text("Delete rehearsal")
                        }
                    }
                }
            }
        }

        if (myAssignment != null && rehearsal.status == "scheduled") {
            item {
                RehearsalAvailabilityResponseCard(
                    assignment = myAssignment,
                    pendingSync = myAssignment.id in pendingResponseIds,
                    offlineSnapshot = offlineSnapshot,
                    busy = respondingId == myAssignment.id,
                    canRespond = canRespond,
                    onRespond = { status -> onRespond(myAssignment, status) }
                )
            }
        }

        item {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(Modifier.weight(1f)) {
                    UnityHubSectionHeader(
                        title = "Team attendance",
                        supportingText = "${assignments.size} invited members"
                    )
                }
                if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            }
        }

        if (assignments.isNotEmpty()) {
            item {
                RehearsalRosterSummaryCard(
                    total = rosterSummary.invited,
                    responded = if (rehearsal.status == "completed") {
                        rosterSummary.attended + rosterSummary.absent
                    } else {
                        rosterSummary.available + rosterSummary.unavailable
                    },
                    responseLabel = if (rehearsal.status == "completed") {
                        "Attendance recorded"
                    } else {
                        "Availability responses"
                    },
                    metrics = if (rehearsal.status == "completed") {
                        listOf(
                            RehearsalRosterMetric("Attended", rosterSummary.attended, MaterialTheme.colorScheme.primary),
                            RehearsalRosterMetric("Absent", rosterSummary.absent, MaterialTheme.colorScheme.error),
                            RehearsalRosterMetric("Not recorded", rosterSummary.notRecorded, MaterialTheme.colorScheme.tertiary)
                        )
                    } else {
                        listOf(
                            RehearsalRosterMetric("Available", rosterSummary.available, MaterialTheme.colorScheme.primary),
                            RehearsalRosterMetric("Can't attend", rosterSummary.unavailable, MaterialTheme.colorScheme.error),
                            RehearsalRosterMetric("Awaiting", rosterSummary.awaiting, MaterialTheme.colorScheme.secondary)
                        )
                    }
                )
            }
            item {
                UnityHubSearchField(
                    value = rosterSearch,
                    onValueChange = { rosterSearch = it.take(80) },
                    label = "Search invited members"
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rosterFilters.forEach { filter ->
                        UnityHubFilterChip(
                            label = filter.label,
                            selected = rosterFilter == filter,
                            onClick = { rosterFilter = filter }
                        )
                    }
                }
            }
            item {
                Text(
                    "${visibleAssignments.size} of ${assignments.size} invited members",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (error.isNotBlank()) {
            item {
                UnityHubInlineFeedback(
                    message = error,
                    tone = UnityHubFeedbackTone.Error,
                    actionLabel = "Retry",
                    onAction = onRefresh
                )
            }
        }

        if (!loading && assignments.isEmpty() && error.isBlank()) {
            item {
                UnityHubSurfaceCard {
                    UnityHubEmptyState(
                        title = "No members invited yet",
                        description = "Invite team members while scheduling or editing this rehearsal.",
                        centered = false
                    )
                }
            }
        } else if (!loading && assignments.isNotEmpty() && visibleAssignments.isEmpty()) {
            item {
                UnityHubSurfaceCard {
                    UnityHubEmptyState(
                        title = "No invited members match",
                        description = "Change the name search or response filter.",
                        actionLabel = "Clear filters",
                        centered = false,
                        onAction = {
                            rosterSearch = ""
                            rosterFilter = RehearsalRosterFilter.ALL
                        }
                    )
                }
            }
        }

        items(visibleAssignments, key = { it.id }) { assignment ->
            val memberName = membersById[assignment.memberId]?.displayName ?: "Team member"
            RehearsalAssignmentCard(
                assignment = assignment,
                memberName = memberName,
                canManage = canManage && !offlineSnapshot,
                attendanceEnabled = rehearsal.status == "completed",
                busy = respondingId == assignment.id,
                onMarkAttendance = { status -> onMarkAttendance(assignment, status) }
            )
        }
    }
}

private data class RehearsalRosterMetric(
    val label: String,
    val value: Int,
    val color: androidx.compose.ui.graphics.Color
)

@Composable
internal fun RehearsalAvailabilityResponseCard(
    assignment: RehearsalAssignmentDto,
    pendingSync: Boolean,
    offlineSnapshot: Boolean,
    busy: Boolean,
    canRespond: Boolean = true,
    onRespond: (String) -> Unit
) {
    UnityHubSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Your availability",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "Current response: ${RehearsalRules.responseLabel(assignment.responseStatus)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            if (pendingSync) {
                Text(
                    "Saved on this device · waiting to sync",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (offlineSnapshot) {
                Text(
                    "Showing the last synced rehearsal details. Your response will be sent when the connection returns.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            if (canRespond) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onRespond("available") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        enabled = !busy && assignment.responseStatus != "available"
                    ) { Text("Available") }
                    OutlinedButton(
                        onClick = { onRespond("unavailable") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        enabled = !busy && assignment.responseStatus != "unavailable"
                    ) { Text("Can't attend") }
                }
            } else {
                Text(
                    "Guest access · You can view rehearsal details but cannot submit availability.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (busy) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(
                        "Saving response…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

@Composable
internal fun RehearsalMemberInviteSelector(
    members: List<ServiceMemberOption>,
    selectedMemberIds: Set<String>,
    query: String,
    enabled: Boolean,
    onQueryChange: (String) -> Unit,
    onSelectedMemberIdsChange: (Set<String>) -> Unit
) {
    val visibleMembers = remember(members, query) {
        val normalizedQuery = query.trim()
        members.filter { member ->
            normalizedQuery.isBlank() ||
                member.displayName.contains(normalizedQuery, ignoreCase = true) ||
                TeamAccessRules.roleLabel(member.teamRole).contains(normalizedQuery, ignoreCase = true) ||
                member.teamRole.replace('_', ' ').contains(normalizedQuery, ignoreCase = true)
        }.sortedBy { it.displayName.lowercase() }
    }
    val visibleIds = remember(visibleMembers) { visibleMembers.map { it.memberId }.toSet() }
    val allVisibleSelected = visibleMembers.isNotEmpty() &&
        visibleMembers.all { it.memberId in selectedMemberIds }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (members.isNotEmpty()) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth().testTag("rehearsal-member-search"),
                label = { Text("Search team members") },
                placeholder = { Text("Name or team role") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { onQueryChange("") }, enabled = enabled) {
                            Icon(Icons.Default.Close, contentDescription = "Clear member search")
                        }
                    }
                },
                singleLine = true,
                enabled = enabled
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "${visibleMembers.size} of ${members.size} members",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(
                onClick = {
                    onSelectedMemberIdsChange(
                        if (allVisibleSelected) selectedMemberIds - visibleIds
                        else selectedMemberIds + visibleIds
                    )
                },
                modifier = Modifier.heightIn(min = 48.dp),
                enabled = enabled && visibleMembers.isNotEmpty()
            ) {
                Text(if (allVisibleSelected) "Clear shown" else "Select shown")
            }
        }
        when {
            members.isEmpty() -> Text(
                "No team members found.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            visibleMembers.isEmpty() -> Text(
                "No members match this search.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            else -> visibleMembers.forEach { member ->
                val selected = member.memberId in selectedMemberIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(
                            value = selected,
                            enabled = enabled,
                            role = Role.Checkbox
                        ) { checked ->
                            onSelectedMemberIdsChange(
                                if (checked) selectedMemberIds + member.memberId
                                else selectedMemberIds - member.memberId
                            )
                        }
                        .semantics {
                            stateDescription = if (selected) "Selected" else "Not selected"
                        }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = selected, onCheckedChange = null, enabled = enabled)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            member.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            TeamAccessRules.roleLabel(member.teamRole),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RehearsalRosterSummaryCard(
    metrics: List<RehearsalRosterMetric>,
    total: Int,
    responded: Int,
    responseLabel: String
) {
    val responseRate = if (total > 0) (responded * 100) / total else 0
    UnityHubSurfaceCard(contentPadding = PaddingValues(12.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                metrics.forEach { metric ->
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 11.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                metric.value.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = metric.color
                            )
                            Text(
                                metric.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(10.dp)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                metrics.filter { it.value > 0 }.forEach { metric ->
                    Box(
                        modifier = Modifier
                            .weight(metric.value.toFloat())
                            .fillMaxHeight()
                            .background(metric.color)
                    )
                }
            }
            Text(
                "$responseLabel · $responded of $total · $responseRate%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun RehearsalAssignmentCard(
    assignment: RehearsalAssignmentDto,
    memberName: String,
    canManage: Boolean,
    attendanceEnabled: Boolean,
    busy: Boolean,
    onMarkAttendance: (String) -> Unit
) {
    UnityHubSurfaceCard(contentPadding = PaddingValues(14.dp)) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(memberName, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                UnityHubStatusChip(
                    label = RehearsalRules.responseLabel(assignment.responseStatus),
                    tone = when (assignment.responseStatus) {
                        "available", "attended" -> UnityHubFeedbackTone.Success
                        "unavailable", "absent" -> UnityHubFeedbackTone.Error
                        "pending" -> UnityHubFeedbackTone.Warning
                        else -> UnityHubFeedbackTone.Neutral
                    }
                )
            }
            if (assignment.responseNote.isNotBlank()) {
                Text(assignment.responseNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (canManage && attendanceEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onMarkAttendance("attended") }, enabled = !busy && assignment.responseStatus != "attended") {
                        Text("Attended")
                    }
                    OutlinedButton(onClick = { onMarkAttendance("absent") }, enabled = !busy && assignment.responseStatus != "absent") {
                        Text("Absent")
                    }
                }
            }
            if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
        }
    }
}

@Composable
private fun RehearsalEditorDialog(
    rehearsal: RehearsalDto?,
    initialServicePlan: ServicePlanDto? = null,
    members: List<ServiceMemberOption>,
    servicePlans: List<ServicePlanDto>,
    selectedMemberIds: Set<String>,
    onSelectedMemberIdsChange: (Set<String>) -> Unit,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String?) -> Unit
) {
    var title by rememberSaveable(rehearsal?.id, initialServicePlan?.id) {
        mutableStateOf(rehearsal?.title ?: initialServicePlan?.title?.let { "${it.take(110)} rehearsal" }.orEmpty())
    }
    var date by rememberSaveable(rehearsal?.id, initialServicePlan?.id) {
        mutableStateOf(rehearsal?.rehearsalDate ?: initialServicePlan?.serviceDate ?: LocalDate.now().toString())
    }
    var startTime by rememberSaveable(rehearsal?.id) { mutableStateOf(rehearsal?.startTime?.take(5) ?: "18:00") }
    var endTime by rememberSaveable(rehearsal?.id) { mutableStateOf(rehearsal?.endTime?.take(5).orEmpty()) }
    var location by rememberSaveable(rehearsal?.id) { mutableStateOf(rehearsal?.location.orEmpty()) }
    var notes by rememberSaveable(rehearsal?.id) { mutableStateOf(rehearsal?.notes.orEmpty()) }
    var selectedPlanId by rememberSaveable(rehearsal?.id, initialServicePlan?.id) {
        mutableStateOf(rehearsal?.servicePlanId ?: initialServicePlan?.id.orEmpty())
    }
    var planMenuExpanded by remember { mutableStateOf(false) }
    var membersExpanded by rememberSaveable { mutableStateOf(true) }
    var memberQuery by rememberSaveable(rehearsal?.id, initialServicePlan?.id) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (rehearsal == null) "Schedule rehearsal" else "Edit rehearsal") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(title, { title = it }, label = { Text("Rehearsal title") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !saving)
                NativeDatePickerField(
                    value = date,
                    label = "Rehearsal date",
                    enabled = !saving,
                    onValueChange = { date = it }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        NativeTimePickerField(
                            value = startTime,
                            label = "Start",
                            enabled = !saving,
                            onValueChange = { startTime = it }
                        )
                    }
                    Box(Modifier.weight(1f)) {
                        NativeTimePickerField(
                            value = endTime.ifBlank { "18:00" },
                            label = if (endTime.isBlank()) "Set end" else "End",
                            enabled = !saving,
                            onValueChange = { endTime = it }
                        )
                    }
                }
                OutlinedTextField(location, { location = it }, label = { Text("Location") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !saving)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Reference setlist", style = MaterialTheme.typography.labelLarge)
                    OutlinedButton(onClick = { planMenuExpanded = true }, enabled = !saving, modifier = Modifier.fillMaxWidth()) {
                        Text(servicePlans.firstOrNull { it.id == selectedPlanId }?.title ?: "No reference setlist")
                    }
                    DropdownMenu(expanded = planMenuExpanded, onDismissRequest = { planMenuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("No reference setlist") },
                            onClick = { selectedPlanId = ""; planMenuExpanded = false }
                        )
                        servicePlans.filter { it.status != "cancelled" }.forEach { plan ->
                            DropdownMenuItem(
                                text = { Text(plan.title) },
                                onClick = { selectedPlanId = plan.id; planMenuExpanded = false }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    notes, { notes = it },
                    label = { Text("Rehearsal notes") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                    enabled = !saving
                )
                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { membersExpanded = !membersExpanded }
                        .semantics {
                            role = Role.Button
                            stateDescription = if (membersExpanded) "Expanded" else "Collapsed"
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Invite team members", fontWeight = FontWeight.SemiBold)
                        Text("${selectedMemberIds.size} selected", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(if (membersExpanded) "Hide" else "Show", color = MaterialTheme.colorScheme.primary)
                }
                if (membersExpanded) {
                    RehearsalMemberInviteSelector(
                        members = members,
                        selectedMemberIds = selectedMemberIds,
                        query = memberQuery,
                        enabled = !saving,
                        onQueryChange = { memberQuery = it },
                        onSelectedMemberIdsChange = onSelectedMemberIdsChange
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, date, startTime, endTime, location, notes, selectedPlanId.takeIf(String::isNotBlank)) }, enabled = !saving) {
                if (saving) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text(if (rehearsal == null) "Schedule" else "Save changes")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") } }
    )
}

@Composable
private fun RehearsalStatusPill(status: String) {
    val label = when (status) {
        "completed" -> "Completed"
        "cancelled" -> "Cancelled"
        else -> "Scheduled"
    }
    val tone = when (status) {
        "completed" -> UnityHubFeedbackTone.Success
        "cancelled" -> UnityHubFeedbackTone.Error
        else -> UnityHubFeedbackTone.Neutral
    }
    UnityHubStatusChip(label = label, tone = tone)
}

@Composable
private fun RehearsalDetailLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun rehearsalTimeLabel(rehearsal: RehearsalDto): String =
    if (rehearsal.endTime.isNullOrBlank()) {
        RehearsalRules.formatTime(rehearsal.startTime)
    } else {
        "${RehearsalRules.formatTime(rehearsal.startTime)} – ${RehearsalRules.formatTime(rehearsal.endTime)}"
    }


@Composable
private fun NativeDatePickerField(
    value: String,
    label: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit
) {
    val context = LocalContext.current
    val selected = runCatching { LocalDate.parse(value) }.getOrDefault(LocalDate.now())
    OutlinedButton(
        onClick = {
            DatePickerDialog(
                context,
                { _, year, month, day -> onValueChange(LocalDate.of(year, month + 1, day).toString()) },
                selected.year,
                selected.monthValue - 1,
                selected.dayOfMonth
            ).show()
        },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Default.CalendarMonth, contentDescription = null)
        Text("$label · " + runCatching {
            LocalDate.parse(value).format(java.time.format.DateTimeFormatter.ofPattern("MM-dd-yyyy", Locale.getDefault()))
        }.getOrDefault("Select date"))
    }
}

@Composable
private fun NativeTimePickerField(
    value: String,
    label: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit
) {
    val context = LocalContext.current
    val selected = runCatching { LocalTime.parse(value) }.getOrDefault(LocalTime.of(18, 0))
    OutlinedButton(
        onClick = {
            TimePickerDialog(
                context,
                { _, hour, minute -> onValueChange(LocalTime.of(hour, minute).format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))) },
                selected.hour,
                selected.minute,
                false
            ).show()
        },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Default.CalendarMonth, contentDescription = null)
        Text("$label · " + runCatching {
            LocalTime.parse(value).format(java.time.format.DateTimeFormatter.ofPattern("hh-mm a", Locale.US))
        }.getOrDefault("Select time"))
    }
}
