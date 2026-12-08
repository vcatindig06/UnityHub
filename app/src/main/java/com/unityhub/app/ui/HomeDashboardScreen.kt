package com.unityhub.app.ui

import com.unityhub.app.ui.components.unityHubSmoothFlingBehavior
import com.unityhub.app.ui.components.UnityHubFeedbackTone
import com.unityhub.app.ui.components.UnityHubLoadingState
import com.unityhub.app.ui.components.UnityHubSectionHeader
import com.unityhub.app.ui.components.UnityHubStatusChip
import com.unityhub.app.ui.components.UnityHubSurfaceCard
import com.unityhub.app.ui.components.UnityHubExpandableCard
import com.unityhub.app.ui.components.UnityHubChecklistItem
import com.unityhub.app.ui.components.UnityHubProgressIndicator
import com.unityhub.app.ui.components.UnityHubInlineFeedback
import com.unityhub.app.ui.components.UnityHubEmptyState

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.work.WorkInfo
import com.unityhub.app.data.CommunityFeatureRepository
import com.unityhub.app.data.ChurchProfileDto
import com.unityhub.app.data.ChurchServiceScheduleDto
import com.unityhub.app.data.MyServiceAssignment
import com.unityhub.app.data.OfflineServiceCache
import com.unityhub.app.data.PendingServiceAssignmentResponseQueue
import com.unityhub.app.data.ServiceAssignmentRepository
import com.unityhub.app.data.ServiceAssignmentRules
import com.unityhub.app.data.TeamAccessRules
import com.unityhub.app.data.ServicePlanDto
import com.unityhub.app.data.WorkspacePageMemoryCache
import com.unityhub.app.data.ServicePlanRepository
import com.unityhub.app.data.SongRepository
import com.unityhub.app.data.SongDto
import com.unityhub.app.data.SongSetlistRepository
import com.unityhub.app.data.RehearsalDto
import com.unityhub.app.data.RehearsalRepository
import com.unityhub.app.data.RehearsalRules
import com.unityhub.app.data.SupabaseClientProvider
import com.unityhub.app.sync.OfflineSyncScheduler
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val HOME_SERVICE_PAGE_CACHE_KEY = "home-services"
private const val HOME_GETTING_STARTED_CACHE_KEY = "home-getting-started"
private const val HOME_CHURCH_PAGE_CACHE_KEY = "home-church"

private data class HomeServicePageSnapshot(
    val plans: List<ServicePlanDto>,
    val rehearsals: List<RehearsalDto>,
    val assignments: List<MyServiceAssignment>
)

private data class HomeGettingStartedSnapshot(
    val songs: List<SongDto>,
    val songCount: Int?,
    val setlistCount: Int?
)

private data class HomeChurchPageSnapshot(
    val profile: ChurchProfileDto?,
    val schedules: List<ChurchServiceScheduleDto>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen(
    organizationId: String,
    organizationName: String,
    userId: String,
    role: String?,
    memberCount: Int,
    pendingCount: Int,
    onOpenSongs: () -> Unit,
    onOpenServices: () -> Unit,
    onOpenServicePlan: (String) -> Unit,
    onOpenRehearsal: (String) -> Unit,
    onRefreshWorkspace: () -> Unit = {},
    onOpenTeam: () -> Unit = {},
    onOpenChurch: () -> Unit = {},
    onAddSong: () -> Unit = {},
    onCreateSetlist: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val repository = remember { ServicePlanRepository(SupabaseClientProvider.client) }
    val assignmentRepository = remember { ServiceAssignmentRepository(SupabaseClientProvider.client) }
    val rehearsalRepository = remember { RehearsalRepository(SupabaseClientProvider.client) }
    val songRepository = remember { SongRepository(SupabaseClientProvider.client) }
    val setlistRepository = remember { SongSetlistRepository(SupabaseClientProvider.client) }
    val communityRepository = remember { CommunityFeatureRepository(SupabaseClientProvider.client) }
    val context = LocalContext.current
    val offlineServiceCache = remember(context) { OfflineServiceCache(context) }
    val responseQueue = remember(context) { PendingServiceAssignmentResponseQueue(context) }
    val canRespondToAssignments = TeamAccessRules.canParticipate(role)
    val scope = rememberCoroutineScope()
    var plans by remember { mutableStateOf<List<ServicePlanDto>>(emptyList()) }
    var songs by remember { mutableStateOf<List<SongDto>>(emptyList()) }
    var songCount by remember { mutableStateOf<Int?>(null) }
    var setlistCount by remember { mutableStateOf<Int?>(null) }
    var gettingStartedLoading by remember { mutableStateOf(false) }
    var gettingStartedLoaded by remember { mutableStateOf(false) }
    var gettingStartedExpanded by remember { mutableStateOf(true) }
    var gettingStartedErrorMessage by remember { mutableStateOf("") }
    var rehearsals by remember { mutableStateOf<List<RehearsalDto>>(emptyList()) }
    var rehearsalsLoading by remember { mutableStateOf(true) }
    var rehearsalErrorMessage by remember { mutableStateOf("") }
    var myAssignments by remember { mutableStateOf<List<MyServiceAssignment>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var refreshInProgress by remember { mutableStateOf(false) }
    var assignmentsLoading by remember { mutableStateOf(true) }
    var respondingAssignmentId by remember { mutableStateOf<String?>(null) }
    var decliningAssignment by remember { mutableStateOf<MyServiceAssignment?>(null) }
    var errorMessage by remember { mutableStateOf("") }
    var assignmentErrorMessage by remember { mutableStateOf("") }
    var churchProfile by remember(organizationId) { mutableStateOf<ChurchProfileDto?>(null) }
    var churchSchedules by remember(organizationId) { mutableStateOf<List<ChurchServiceScheduleDto>>(emptyList()) }
    var churchInformationLoading by remember(organizationId) { mutableStateOf(true) }
    val nextChurchSchedule = remember(churchSchedules) {
        HomeDashboardRules.nextChurchService(churchSchedules, Instant.now())
    }

    LaunchedEffect(organizationId, userId) {
        val cached = WorkspacePageMemoryCache.read(
            userId, organizationId, HOME_CHURCH_PAGE_CACHE_KEY, HomeChurchPageSnapshot::class.java
        )
        if (cached != null) {
            churchProfile = cached.profile
            churchSchedules = cached.schedules
            churchInformationLoading = false
            return@LaunchedEffect
        }
        churchInformationLoading = true
        try {
            val profile = communityRepository.loadChurchProfile(organizationId)
            val schedules = communityRepository.loadServiceSchedules(organizationId)
            churchProfile = profile
            churchSchedules = schedules
            WorkspacePageMemoryCache.write(
                userId, organizationId, HOME_CHURCH_PAGE_CACHE_KEY,
                HomeChurchPageSnapshot(profile, schedules.toList())
            )
        } catch (_: Exception) {
            churchProfile = null
            churchSchedules = emptyList()
        } finally {
            churchInformationLoading = false
        }
    }

    fun refreshGettingStarted(force: Boolean = false) {
        if (gettingStartedLoading) return
        if (!force) {
            val cached = WorkspacePageMemoryCache.read(
                userId, organizationId, HOME_GETTING_STARTED_CACHE_KEY, HomeGettingStartedSnapshot::class.java
            )
            if (cached != null) {
                songs = cached.songs
                songCount = cached.songCount
                setlistCount = cached.setlistCount
                gettingStartedLoaded = true
                gettingStartedErrorMessage = ""
                return
            }
        }
        scope.launch {
            gettingStartedLoading = true
            gettingStartedErrorMessage = ""
            try {
                val loadedSongs = songRepository.loadSongs(organizationId)
                val setlists = setlistRepository.loadSetlists(organizationId)
                songs = loadedSongs
                songCount = loadedSongs.size
                setlistCount = setlists.size
                gettingStartedLoaded = true
                WorkspacePageMemoryCache.write(
                    userId, organizationId, HOME_GETTING_STARTED_CACHE_KEY,
                    HomeGettingStartedSnapshot(loadedSongs.toList(), loadedSongs.size, setlists.size)
                )
            } catch (_: Exception) {
                gettingStartedErrorMessage =
                    "The Getting Started progress could not be loaded. Check your connection and retry."
            } finally {
                gettingStartedLoading = false
            }
        }
    }

    fun refresh(showIndicator: Boolean = false, force: Boolean = false) {
        if (refreshInProgress) return
        if (!force) {
            val cached = WorkspacePageMemoryCache.read(
                userId, organizationId, HOME_SERVICE_PAGE_CACHE_KEY, HomeServicePageSnapshot::class.java
            )
            if (cached != null) {
                plans = cached.plans
                rehearsals = cached.rehearsals
                myAssignments = cached.assignments
                loading = false
                rehearsalsLoading = false
                assignmentsLoading = false
                errorMessage = ""
                assignmentErrorMessage = ""
                refreshGettingStarted(force = false)
                return
            }
        }
        refreshGettingStarted(force = force)
        scope.launch {
            refreshInProgress = true
            refreshing = showIndicator
            try {
                loading = true
                assignmentsLoading = true
                errorMessage = ""
                assignmentErrorMessage = ""
                    try {
                    plans = repository.loadPlans(organizationId)
                } catch (_: Exception) {
                    val cached = runCatching {
                        offlineServiceCache.loadServicePlans(userId, organizationId)
                    }.getOrNull()
                    plans = cached?.plans.orEmpty()
                    if (plans.isEmpty()) {
                        errorMessage = "Upcoming services could not be loaded and no saved copy is available."
                    } else {
                    }
                } finally {
                    loading = false
                }

                try {
                    rehearsalsLoading = true
                    rehearsals = rehearsalRepository.loadRehearsals(organizationId)
                    rehearsalErrorMessage = ""
                } catch (_: Exception) {
                    rehearsalErrorMessage = "Upcoming rehearsals could not be loaded."
                } finally {
                    rehearsalsLoading = false
                }

                try {
                    myAssignments = assignmentRepository.loadMyAssignments(organizationId, userId)
                    assignmentErrorMessage = ""
                } catch (_: Exception) {
                    val cached = runCatching {
                        offlineServiceCache.loadServicePlans(userId, organizationId)
                    }.getOrNull()
                    val cachedAssignments = mutableListOf<MyServiceAssignment>()
                    cached?.plans.orEmpty().forEach { plan ->
                        runCatching {
                            offlineServiceCache.loadAssignments(userId, organizationId, plan.id)
                        }.getOrNull()?.assignments.orEmpty()
                            .filter { it.isCurrentUser }
                            .forEach { entry ->
                                cachedAssignments += MyServiceAssignment(
                                    assignment = entry.assignment,
                                    servicePlan = plan
                                )
                            }
                    }
                    myAssignments = cachedAssignments
                    if (cachedAssignments.isEmpty()) {
                        assignmentErrorMessage = "Your assignments could not be loaded. Check your connection and retry."
                    }
                } finally {
                    assignmentsLoading = false
                }

                val pending = runCatching {
                    responseQueue.loadPending(userId, organizationId)
                }.getOrDefault(emptyList())
                val pendingByAssignment = pending.associateBy { it.assignmentId }
                myAssignments = myAssignments.map { item ->
                    val savedResponse = pendingByAssignment[item.assignment.id] ?: return@map item
                    item.copy(
                        assignment = item.assignment.copy(
                            responseStatus = savedResponse.responseStatus,
                            responseNote = savedResponse.responseNote,
                            respondedAt = Instant.ofEpochMilli(savedResponse.queuedAt).toString()
                        )
                    )
                }
                if (errorMessage.isBlank() && assignmentErrorMessage.isBlank() && rehearsalErrorMessage.isBlank()) {
                    WorkspacePageMemoryCache.write(
                        userId, organizationId, HOME_SERVICE_PAGE_CACHE_KEY,
                        HomeServicePageSnapshot(plans.toList(), rehearsals.toList(), myAssignments.toList())
                    )
                }
            } finally {
                refreshing = false
                refreshInProgress = false
            }
        }
    }

    fun applyLocalResponse(
        item: MyServiceAssignment,
        response: String,
        responseNote: String,
        queued: Boolean
    ) {
        val respondedAt = Instant.now().toString()
        myAssignments = myAssignments.map { current ->
            if (current.assignment.id == item.assignment.id) {
                current.copy(
                    assignment = current.assignment.copy(
                        responseStatus = response,
                        responseNote = if (response == "declined") responseNote.trim() else "",
                        respondedAt = respondedAt
                    )
                )
            } else current
        }
        WorkspacePageMemoryCache.write(
            userId, organizationId, HOME_SERVICE_PAGE_CACHE_KEY,
            HomeServicePageSnapshot(plans.toList(), rehearsals.toList(), myAssignments.toList())
        )
    }

    fun respondToAssignment(
        item: MyServiceAssignment,
        response: String,
        responseNote: String = ""
    ) {
        if (!canRespondToAssignments) {
            assignmentErrorMessage = "Guest access is read-only. Ask a team administrator to update your role to respond."
            return
        }
        scope.launch {
            respondingAssignmentId = item.assignment.id
            assignmentErrorMessage = ""
            try {
                if (!hasValidatedNetwork(context)) {
                    responseQueue.enqueue(
                        userId = userId,
                        organizationId = organizationId,
                        assignmentId = item.assignment.id,
                        memberId = item.assignment.memberId,
                        responseStatus = response,
                        responseNote = responseNote
                    )
                    applyLocalResponse(item, response, responseNote, queued = true)
                    OfflineSyncScheduler.syncNow(context, userId, organizationId)
                    return@launch
                }

                val applied = assignmentRepository.respond(
                    assignmentId = item.assignment.id,
                    organizationId = organizationId,
                    memberId = item.assignment.memberId,
                    response = response,
                    responseNote = responseNote
                )
                if (!applied) {
                    assignmentErrorMessage = "This assignment is no longer available to your team membership. Refresh the dashboard and try again."
                } else {
                    responseQueue.remove(userId, item.assignment.id)
                    applyLocalResponse(item, response, responseNote, queued = false)
                }
            } catch (exception: Exception) {
                if (!hasValidatedNetwork(context) || isNetworkFailure(exception)) {
                    runCatching {
                        responseQueue.enqueue(
                            userId = userId,
                            organizationId = organizationId,
                            assignmentId = item.assignment.id,
                            memberId = item.assignment.memberId,
                            responseStatus = response,
                            responseNote = responseNote
                        )
                    }.onSuccess {
                        applyLocalResponse(item, response, responseNote, queued = true)
                        OfflineSyncScheduler.syncNow(context, userId, organizationId)
                    }.onFailure {
                        assignmentErrorMessage = "Your response could not be saved on this device. Please try again."
                    }
                } else {
                    assignmentErrorMessage = "Your response could not be saved. Check your team access and try again."
                }
            } finally {
                respondingAssignmentId = null
            }
        }
    }

    LaunchedEffect(organizationId, userId) {
        refresh()
    }

    // A completed response-upload worker can update Supabase while the dashboard
    // remains open. Refresh the local assignment snapshot after each completed
    // immediate sync so server-confirmed responses are reflected in the UI.
    LaunchedEffect(context, userId, organizationId) {
        val handledWorkIds = mutableSetOf<String>()
        OfflineSyncScheduler.observeWork(context, userId).collect { workInfos ->
            workInfos
                .filter { info ->
                    info.state == WorkInfo.State.SUCCEEDED &&
                        OfflineSyncScheduler.immediateTagFor(userId) in info.tags
                }
                .forEach { info ->
                    if (handledWorkIds.add(info.id.toString())) refresh(force = true)
                }
        }
    }

    val today = LocalDate.now()
    val allUpcomingPlans = remember(plans, today) {
        HomeDashboardRules.upcomingPlans(plans, today)
    }
    val upcomingPlans = allUpcomingPlans.take(4)
    val nextRehearsal = remember(rehearsals, today) {
        rehearsals.filter { it.status == "scheduled" && it.rehearsalDate >= today.toString() }
            .minWithOrNull(compareBy<RehearsalDto> { it.rehearsalDate }.thenBy { it.startTime })
    }
    val allUpcomingAssignments = remember(myAssignments, today) {
        HomeDashboardRules.upcomingAssignments(myAssignments, today)
    }
    val upcomingAssignments = allUpcomingAssignments.take(3)
    val recentSongs = remember(songs) {
        songs.sortedWith(
            compareByDescending<SongDto> {
                runCatching { Instant.parse(it.createdAt) }.getOrDefault(Instant.MIN)
            }.thenBy { it.title.lowercase() }
        ).take(3)
    }
    val isAdmin = role == "admin"
    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }
    val dateLabel = today.format(DateTimeFormatter.ofPattern("MM-dd-yyyy", Locale.US))

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            refresh(showIndicator = true, force = true)
            onRefreshWorkspace()
        },
        modifier = modifier.fillMaxSize()
    ) {
    LazyColumn(
        flingBehavior = unityHubSmoothFlingBehavior(),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(greeting, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isAdmin) {
                        UnityHubStatusChip(
                            label = "Administrator",
                            tone = UnityHubFeedbackTone.Neutral
                        )
                    }
                }
            }
        }

        item {
            UnityHubSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(0.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DashboardMetric("Members", memberCount.toString(), Modifier.weight(1f))
                    DashboardMetric(
                        "Upcoming",
                        if (loading) "—" else allUpcomingPlans.size.toString(),
                        Modifier.weight(1f)
                    )
                    if (isAdmin) {
                        DashboardMetric("Requests", pendingCount.toString(), Modifier.weight(1f), emphasize = pendingCount > 0)
                    }
                }
            }
        }

        if (organizationName.isNotBlank()) {
            item {
                HomeChurchSummaryCard(
                    organizationName = organizationName,
                    shortDescription = if (churchInformationLoading) null else churchProfile?.shortDescription,
                    upcomingServiceLabel = if (churchInformationLoading) {
                        null
                    } else {
                        nextChurchSchedule?.let(::homeChurchServiceLabel)
                    },
                    onOpenChurch = onOpenChurch
                )
            }
        }

        item {
            val gettingStartedReady = gettingStartedLoaded &&
                !gettingStartedLoading &&
                !loading &&
                !rehearsalsLoading &&
                gettingStartedErrorMessage.isBlank() &&
                errorMessage.isBlank() &&
                rehearsalErrorMessage.isBlank()
            val gettingStartedTasks = if (gettingStartedReady) {
                HomeDashboardRules.gettingStartedTasks(
                    role = role,
                    songCount = songCount ?: 0,
                    setlistCount = setlistCount ?: 0,
                    servicePlanCount = plans.count { it.status != "cancelled" },
                    rehearsalCount = rehearsals.count { it.status != "cancelled" },
                    memberCount = memberCount
                )
            } else {
                emptyList()
            }
            val completedTasks = gettingStartedTasks.count { it.completed }

            UnityHubExpandableCard(
                title = "Getting started",
                supportingText = if (gettingStartedReady) {
                    "$completedTasks of ${gettingStartedTasks.size} goals completed"
                } else {
                    "Your first steps in UnityHub"
                },
                expanded = gettingStartedExpanded,
                onExpandedChange = { gettingStartedExpanded = it }
            ) {
                when {
                    gettingStartedLoading || loading || rehearsalsLoading -> {
                        UnityHubLoadingState(label = "Checking your workspace progress")
                    }
                    !gettingStartedReady -> {
                        val message = gettingStartedErrorMessage
                            .ifBlank { errorMessage.ifBlank { rehearsalErrorMessage } }
                            .ifBlank { "Workspace progress is temporarily unavailable." }
                        UnityHubInlineFeedback(
                            message = message,
                            tone = UnityHubFeedbackTone.Error,
                            actionLabel = "Retry",
                            onAction = { refresh(force = true) }
                        )
                    }
                    else -> {
                        UnityHubProgressIndicator(
                            completedCount = completedTasks,
                            totalCount = gettingStartedTasks.size
                        )
                        Spacer(Modifier.height(4.dp))
                        gettingStartedTasks.forEach { task ->
                            UnityHubChecklistItem(
                                title = task.title,
                                description = task.description,
                                completed = task.completed,
                                actionLabel = task.actionLabel,
                                onAction = {
                                    when (task.action) {
                                        HomeGettingStartedAction.AddSong -> onAddSong()
                                        HomeGettingStartedAction.BrowseSongs -> onOpenSongs()
                                        HomeGettingStartedAction.CreateSetlist -> onCreateSetlist()
                                        HomeGettingStartedAction.OpenServices -> onOpenServices()
                                        HomeGettingStartedAction.OpenTeam -> onOpenTeam()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                UnityHubSectionHeader(
                    title = "Recent songs",
                    actionLabel = if (recentSongs.isNotEmpty()) "View all" else null,
                    onAction = onOpenSongs
                )
                when {
                    gettingStartedLoading && songs.isEmpty() -> UnityHubLoadingState(
                        label = "Loading recent songs"
                    )
                    recentSongs.isEmpty() -> UnityHubEmptyState(
                        title = "No recent songs yet",
                        description = "Open the shared song library to browse your team's charts and add a first song.",
                        actionLabel = "Open song library",
                        centered = false,
                        onAction = onOpenSongs
                    )
                    else -> recentSongs.forEach { song ->
                        UnityHubSurfaceCard(
                            modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) {
                                onOpenSongs()
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        song.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        song.artist.ifBlank { "Artist not specified" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    "Key ${song.keySignature.ifBlank { "—" }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                UnityHubSectionHeader(
                    title = "Next rehearsal",
                    actionLabel = "Open",
                    actionEnabled = nextRehearsal != null,
                    onAction = { nextRehearsal?.let { onOpenRehearsal(it.id) } }
                )
                when {
                    rehearsalsLoading -> UnityHubLoadingState(
                        label = "Loading your rehearsal schedule"
                    )
                    nextRehearsal != null -> Card(
                        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpenRehearsal(nextRehearsal.id) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(nextRehearsal.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                RehearsalRules.formatDate(nextRehearsal.rehearsalDate) + " · " +
                                    RehearsalRules.formatTime(nextRehearsal.startTime),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (nextRehearsal.location.isNotBlank()) {
                                Text(nextRehearsal.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    rehearsalErrorMessage.isNotBlank() -> Text(rehearsalErrorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    else -> Card(shape = RoundedCornerShape(14.dp)) {
                        Text(
                            "No upcoming rehearsals.",
                            modifier = Modifier.fillMaxWidth().padding(15.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("My upcoming assignments", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }

                if (assignmentsLoading && myAssignments.isEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("Loading your assignments", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else if (assignmentErrorMessage.isNotBlank() && myAssignments.isEmpty()) {
                    Card(shape = RoundedCornerShape(14.dp)) {
                        Column(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(assignmentErrorMessage, color = MaterialTheme.colorScheme.error)
                            TextButton(onClick = { refresh(force = true) }, enabled = !assignmentsLoading) {
                                Text("Try again")
                            }
                        }
                    }
                } else if (upcomingAssignments.isEmpty()) {
                    UnityHubEmptyState(
                        title = "No upcoming roles assigned",
                        description = "Your service commitments will appear here when a leader assigns you. Browse the service schedule to see what's coming up.",
                        actionLabel = "Open services",
                        centered = false,
                        onAction = onOpenServices
                    )
                } else {
                    upcomingAssignments.forEach { assignment ->
                        MyUpcomingAssignmentCard(
                            item = assignment,
                            today = today,
                            allowResponses = canRespondToAssignments,
                            responding = respondingAssignmentId == assignment.assignment.id,
                            onOpen = { onOpenServicePlan(assignment.servicePlan.id) },
                            onConfirm = { respondToAssignment(assignment, "confirmed") },
                            onDecline = { decliningAssignment = assignment }
                        )
                    }
                    if (allUpcomingAssignments.size > upcomingAssignments.size) {
                        TextButton(onClick = onOpenServices) {
                            Text("View all ${allUpcomingAssignments.size} upcoming roles")
                        }
                    }
                }

                if (assignmentErrorMessage.isNotBlank() && myAssignments.isNotEmpty()) {
                    Text(
                        assignmentErrorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Upcoming services", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = onOpenServices) { Text("View all") }
            }
        }

        if (loading && plans.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        Text("Loading your service schedule", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else if (errorMessage.isNotBlank()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(errorMessage, color = MaterialTheme.colorScheme.onErrorContainer)
                        TextButton(onClick = { refresh(force = true) }) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Text("Try again")
                        }
                    }
                }
            }
        } else if (upcomingPlans.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text("No upcoming services", fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = onOpenServices) { Text("Open service planning") }
                    }
                }
            }
        } else {
            items(upcomingPlans, key = { it.id }) { plan ->
                UpcomingServiceCard(
                    plan = plan,
                    today = today,
                    onClick = { onOpenServicePlan(plan.id) }
                )
            }
        }
    }
    }

    decliningAssignment?.let { item ->
        DeclineServiceAssignmentDialog(
            assignment = item.assignment,
            saving = respondingAssignmentId == item.assignment.id,
            onDismiss = {
                if (respondingAssignmentId != item.assignment.id) decliningAssignment = null
            },
            onSubmit = { note ->
                decliningAssignment = null
                respondToAssignment(item, "declined", note)
            }
        )
    }
}

@Composable
private fun MyUpcomingAssignmentCard(
    item: MyServiceAssignment,
    today: LocalDate,
    allowResponses: Boolean,
    responding: Boolean,
    onOpen: () -> Unit,
    onConfirm: () -> Unit,
    onDecline: () -> Unit
) {
    val status = item.assignment.responseStatus
    val canRespond = allowResponses && ServiceAssignmentRules.canRespondToService(item.servicePlan.status)

    UnityHubSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    item.assignment.roleLabel,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                UnityHubStatusChip(
                    label = when (status) {
                        "confirmed" -> "Confirmed"
                        "declined" -> "Unable to serve"
                        else -> "Awaiting response"
                    },
                    tone = when (status) {
                        "confirmed" -> UnityHubFeedbackTone.Success
                        "declined" -> UnityHubFeedbackTone.Error
                        else -> UnityHubFeedbackTone.Warning
                    }
                )
            }
            Text(item.servicePlan.title, style = MaterialTheme.typography.bodyMedium)
            Text(
                dashboardDateTimeLabel(item.servicePlan.serviceDate, item.servicePlan.startTime, today),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (status == "declined" && item.assignment.responseNote.isNotBlank()) {
                Text(
                    "Response note",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(item.assignment.responseNote, style = MaterialTheme.typography.bodySmall)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onOpen) { Text("View service") }
            }
            if (canRespond) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onConfirm,
                        enabled = !responding && status != "confirmed"
                    ) {
                        if (responding) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text(if (status == "confirmed") "Confirmed" else "Confirm")
                        }
                    }
                    TextButton(
                        onClick = onDecline,
                        enabled = !responding
                    ) {
                        Text(if (status == "declined") "Edit note" else "Can't serve")
                    }
                }
            } else {
                Text(
                    if (item.servicePlan.status == "completed") "Service completed"
                    else "Service cancelled",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DashboardMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    emphasize: Boolean = false
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = if (emphasize) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun UpcomingServiceCard(
    plan: ServicePlanDto,
    today: LocalDate,
    onClick: () -> Unit
) {
    val statusLabel = when (plan.status) {
        "published" -> "Published"
        "completed" -> "Completed"
        "cancelled" -> "Cancelled"
        else -> "Draft"
    }
    UnityHubSurfaceCard(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(plan.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    dashboardDateTimeLabel(plan.serviceDate, plan.startTime, today),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                UnityHubStatusChip(
                    label = statusLabel,
                    tone = when (plan.status) {
                        "published" -> UnityHubFeedbackTone.Success
                        "cancelled" -> UnityHubFeedbackTone.Error
                        else -> UnityHubFeedbackTone.Neutral
                    }
                )
            }
            Icon(
                Icons.Default.ArrowForward,
                contentDescription = "Open ${plan.title}",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private fun dashboardDateTimeLabel(dateValue: String?, timeValue: String?, today: LocalDate): String {
    val date = dateValue?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?: return "Date to be confirmed"
    val dateLabel = when {
        date == today -> "Today"
        date == today.plusDays(1) -> "Tomorrow"
        else -> date.format(DateTimeFormatter.ofPattern("MM-dd-yyyy", Locale.US))
    }
    val timeLabel = timeValue?.let {
        runCatching {
            LocalTime.parse(it).format(DateTimeFormatter.ofPattern("hh-mm a", Locale.US))
        }.getOrNull()
    }
    return if (timeLabel.isNullOrBlank()) dateLabel else "$dateLabel · $timeLabel"
}


private fun hasValidatedNetwork(context: Context): Boolean {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return false
    val network = manager.activeNetwork ?: return false
    val capabilities = manager.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}

private fun isNetworkFailure(exception: Throwable): Boolean =
    generateSequence(exception) { it.cause }
        .take(8)
        .any {
        it is IOException || it.javaClass.simpleName in setOf(
            "HttpRequestTimeoutException",
            "ConnectTimeoutException"
        )
    }

private fun dashboardRoleLabel(role: String?): String = when (role) {
    "admin" -> "Administrator"
    "worship_leader" -> "Worship Leader"
    "song_editor" -> "Song Editor"
    "viewer" -> "Guest"
    "team_member" -> "Team Member"
    else -> "Team Member"
}


@Composable
internal fun HomeChurchSummaryCard(
    organizationName: String,
    shortDescription: String?,
    upcomingServiceLabel: String?,
    onOpenChurch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val churchName = organizationName.trim()
    if (churchName.isBlank()) return

    UnityHubSurfaceCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        "My Church",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        churchName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = onOpenChurch) { Text("Details") }
            }
            shortDescription?.trim()?.takeIf(String::isNotBlank)?.let {
                Text(it, style = MaterialTheme.typography.bodySmall)
            }
            upcomingServiceLabel?.trim()?.takeIf(String::isNotBlank)?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun homeChurchServiceLabel(schedule: ChurchServiceScheduleDto): String {
    val weekday = runCatching {
        java.time.DayOfWeek.of(schedule.dayOfWeek)
            .getDisplayName(java.time.format.TextStyle.FULL, Locale.getDefault())
    }.getOrDefault("Weekly")
    val time = runCatching {
        LocalTime.parse(schedule.startTime)
            .format(DateTimeFormatter.ofPattern("hh-mm a", Locale.US))
    }.getOrDefault(schedule.startTime)
    return "Next regular service · " + weekday + " · " + time + " · " + schedule.timeZone
}
