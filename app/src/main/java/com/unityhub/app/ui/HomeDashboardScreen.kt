package com.unityhub.app.ui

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MusicNote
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.work.WorkInfo
import com.unityhub.app.data.MyServiceAssignment
import com.unityhub.app.data.OfflineServiceCache
import com.unityhub.app.data.OfflineSongCache
import com.unityhub.app.data.SongDto
import com.unityhub.app.data.SongRepository
import com.unityhub.app.data.PendingServiceAssignmentResponseQueue
import com.unityhub.app.data.ServiceAssignmentRepository
import com.unityhub.app.data.ServiceAssignmentRules
import com.unityhub.app.data.ServicePlanDto
import com.unityhub.app.data.ServicePlanRepository
import com.unityhub.app.data.TeamAccessRules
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

private data class HomeGettingStartedTask(
    val title: String,
    val description: String,
    val completed: Boolean,
    val actionLabel: String,
    val onAction: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen(
    organizationId: String,
    userId: String,
    role: String?,
    memberCount: Int,
    pendingCount: Int,
    onOpenSongs: () -> Unit,
    onOpenServices: () -> Unit,
    onOpenServicePlan: (String) -> Unit,
    onOpenRehearsal: (String) -> Unit,
    onOpenCommunity: () -> Unit = {},
    onRefreshWorkspace: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val repository = remember { ServicePlanRepository(SupabaseClientProvider.client) }
    val assignmentRepository = remember { ServiceAssignmentRepository(SupabaseClientProvider.client) }
    val rehearsalRepository = remember { RehearsalRepository(SupabaseClientProvider.client) }
    val songRepository = remember { SongRepository(SupabaseClientProvider.client) }
    val context = LocalContext.current
    val offlineServiceCache = remember(context) { OfflineServiceCache(context) }
    val offlineSongCache = remember(context) { OfflineSongCache(context) }
    val responseQueue = remember(context) { PendingServiceAssignmentResponseQueue(context) }
    val scope = rememberCoroutineScope()
    val canParticipate = TeamAccessRules.canParticipate(role)
    var plans by remember { mutableStateOf<List<ServicePlanDto>>(emptyList()) }
    var songs by remember { mutableStateOf<List<SongDto>>(emptyList()) }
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

    fun refresh(showIndicator: Boolean = false) {
        if (refreshInProgress) return
        scope.launch {
            refreshInProgress = true
            refreshing = showIndicator
            try {
                loading = true
                assignmentsLoading = true
                errorMessage = ""
                assignmentErrorMessage = ""

                try {
                    songs = songRepository.loadSongs(organizationId)
                    runCatching { offlineSongCache.saveSongs(userId, organizationId, songs) }
                } catch (_: Exception) {
                    songs = runCatching {
                        offlineSongCache.loadSongs(userId, organizationId).songs
                    }.getOrDefault(emptyList())
                }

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
    }

    fun respondToAssignment(
        item: MyServiceAssignment,
        response: String,
        responseNote: String = ""
    ) {
        if (!canParticipate) return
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
                    if (handledWorkIds.add(info.id.toString())) refresh()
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
    val gettingStartedTitle = when (role) {
        "admin" -> "Getting started · Administrator"
        "song_editor" -> "Getting started · Song Editor"
        "worship_leader" -> "Getting started · Song Leader"
        "viewer" -> "Getting started · Guest"
        else -> "Getting started · Team Member"
    }
    val gettingStartedTasks = when (role) {
        "admin" -> listOf(
            HomeGettingStartedTask(
                "Add your first song",
                "Create a shared chart for your worship team.",
                songs.isNotEmpty(),
                "Open Songs",
                onOpenSongs
            ),
            HomeGettingStartedTask(
                "Plan your first service",
                "Create a service and build its setlist.",
                plans.isNotEmpty(),
                "Open Services",
                onOpenServices
            ),
            HomeGettingStartedTask(
                "Connect your team",
                "Open Community to manage members and invite your team.",
                memberCount > 1,
                "Open Community",
                onOpenCommunity
            )
        )
        "song_editor" -> listOf(
            HomeGettingStartedTask(
                "Create your first song",
                "Add a ChordPro chart to the shared library.",
                songs.any { it.createdBy == userId },
                "Add a song",
                onOpenSongs
            ),
            HomeGettingStartedTask(
                "Review the shared library",
                "Check song keys, charts, and existing arrangements.",
                songs.isNotEmpty(),
                "Browse songs",
                onOpenSongs
            )
        )
        "worship_leader" -> listOf(
            HomeGettingStartedTask(
                "Prepare a worship chart",
                "Check the song library and build the team's arrangements.",
                songs.any { it.chordpro.isNotBlank() },
                "Open Songs",
                onOpenSongs
            ),
            HomeGettingStartedTask(
                "Review your next service",
                "Check the service order and your team's assignments.",
                plans.isNotEmpty(),
                "Open Services",
                onOpenServices
            ),
            HomeGettingStartedTask(
                "Check rehearsal plans",
                "Keep the team ready for the next rehearsal.",
                !rehearsalsLoading && nextRehearsal != null,
                "Open Services",
                onOpenServices
            )
        )
        "viewer" -> listOf(
            HomeGettingStartedTask(
                "Explore the song library",
                "Browse shared songs and read their charts.",
                songs.isNotEmpty(),
                "Browse songs",
                onOpenSongs
            ),
            HomeGettingStartedTask(
                "Review the service schedule",
                "See upcoming services and setlists.",
                plans.isNotEmpty(),
                "View services",
                onOpenServices
            )
        )
        else -> listOf(
            HomeGettingStartedTask(
                "Explore the song library",
                "Find the songs your team uses.",
                songs.isNotEmpty(),
                "Browse songs",
                onOpenSongs
            ),
            HomeGettingStartedTask(
                "Review your team assignments",
                "Check your upcoming service roles and responses.",
                !assignmentsLoading,
                "View services",
                onOpenServices
            ),
            HomeGettingStartedTask(
                "See the team schedule",
                "Review upcoming services and rehearsals.",
                plans.isNotEmpty() && !rehearsalsLoading,
                "Open Services",
                onOpenServices
            )
        )
    }
    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }
    val dateLabel = today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault()))

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            refresh(showIndicator = true)
            onRefreshWorkspace()
        },
        modifier = modifier.fillMaxSize()
    ) {
    LazyColumn(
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
                Text(
                    dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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

        if (gettingStartedTasks.any { !it.completed }) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(gettingStartedTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${gettingStartedTasks.count { it.completed }} of ${gettingStartedTasks.size} steps complete",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        gettingStartedTasks.forEach { task ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    if (task.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = if (task.completed) "Completed" else "Not completed",
                                    tint = if (task.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        task.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        task.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!task.completed) {
                                    TextButton(onClick = task.onAction) { Text(task.actionLabel) }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent songs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = onOpenSongs) { Text("View all") }
                }
                if (recentSongs.isEmpty()) {
                    Card(shape = RoundedCornerShape(14.dp)) {
                        Text(
                            "Your team's newest songs will appear here.",
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    recentSongs.forEach { song ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button, onClick = onOpenSongs),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(song.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Next rehearsal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = { nextRehearsal?.let { onOpenRehearsal(it.id) } }, enabled = nextRehearsal != null) {
                        Text("Open")
                    }
                }
                when {
                    rehearsalsLoading -> Row(
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Loading your rehearsal schedule", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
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
                            TextButton(onClick = { refresh() }, enabled = !assignmentsLoading) {
                                Text("Try again")
                            }
                        }
                    }
                } else if (upcomingAssignments.isEmpty()) {
                    Card(shape = RoundedCornerShape(14.dp)) {
                        Column(
                            Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text("No upcoming roles assigned to you", fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    upcomingAssignments.forEach { assignment ->
                        MyUpcomingAssignmentCard(
                            item = assignment,
                            today = today,
                            responding = respondingAssignmentId == assignment.assignment.id,
                            canParticipate = canParticipate,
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
                        TextButton(onClick = { refresh() }) {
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

    if (canParticipate) decliningAssignment?.let { item ->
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
    responding: Boolean,
    canParticipate: Boolean,
    onOpen: () -> Unit,
    onConfirm: () -> Unit,
    onDecline: () -> Unit
) {
    val status = item.assignment.responseStatus
    val canRespond = canParticipate && ServiceAssignmentRules.canRespondToService(item.servicePlan.status)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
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
                Text(
                    when (status) {
                        "confirmed" -> "Confirmed"
                        "declined" -> "Unable to serve"
                        else -> "Awaiting response"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = when (status) {
                        "confirmed" -> MaterialTheme.colorScheme.primary
                        "declined" -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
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
                    when {
                        !canParticipate -> "Guest access · read-only"
                        item.servicePlan.status == "completed" -> "Service completed"
                        else -> "Service cancelled"
                    },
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
    val statusColor = when (plan.status) {
        "published" -> MaterialTheme.colorScheme.primary
        "cancelled" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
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
                Text(
                    statusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = statusColor,
                    fontWeight = FontWeight.SemiBold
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
        else -> date.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault()))
    }
    val timeLabel = timeValue?.let {
        runCatching {
            LocalTime.parse(it).format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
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
    "worship_leader" -> "Song Leader"
    "song_editor" -> "Song Editor"
    "viewer" -> "Guest"
    "team_member" -> "Team Member"
    else -> "Team Member"
}
