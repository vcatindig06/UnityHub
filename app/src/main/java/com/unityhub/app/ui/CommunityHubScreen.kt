package com.unityhub.app.ui

import com.unityhub.app.ui.components.unityHubSmoothFlingBehavior
import com.unityhub.app.ui.components.UnityHubSectionHeader
import com.unityhub.app.ui.components.UnityHubSurfaceCard
import com.unityhub.app.ui.components.UnityHubListItem
import com.unityhub.app.ui.components.UnityHubMetricCard
import com.unityhub.app.ui.components.UnityHubFilterChip
import com.unityhub.app.ui.components.UnityHubEmptyState
import com.unityhub.app.ui.components.UnityHubCommunitySkeleton
import com.unityhub.app.ui.components.UnityHubInlineFeedback
import com.unityhub.app.ui.components.UnityHubFeedbackTone
import com.unityhub.app.ui.components.UnityHubStatusChip
import com.unityhub.app.ui.components.UnityHubProgressIndicator

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.unityhub.app.data.AttendancePeriod
import com.unityhub.app.data.MinistryPositionDto
import com.unityhub.app.data.MemberMinistryPositionDto
import com.unityhub.app.data.RehearsalAttendanceSnapshot
import com.unityhub.app.data.RehearsalRepository
import com.unityhub.app.data.RehearsalRosterRules
import com.unityhub.app.data.ServiceAssignmentOverviewEntry
import com.unityhub.app.data.ServiceAssignmentRepository
import com.unityhub.app.data.ServiceMemberOption
import com.unityhub.app.data.ServicePlanDto
import com.unityhub.app.data.ServicePlanRepository
import com.unityhub.app.data.SupabaseClientProvider
import com.unityhub.app.data.TeamManagementRepository
import com.unityhub.app.data.WorkspacePageMemoryCache
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val COMMUNITY_HUB_PAGE_CACHE_KEY = "community-overview"

private data class CommunityHubPageSnapshot(
    val members: List<ServiceMemberOption>,
    val positions: List<MinistryPositionDto>,
    val memberPositions: List<MemberMinistryPositionDto>,
    val upcomingServices: List<ServicePlanDto>,
    val serviceAssignments: List<ServiceAssignmentOverviewEntry>,
    val attendanceSnapshots: List<RehearsalAttendanceSnapshot>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityHubScreen(
    organizationId: String,
    userId: String,
    memberCount: Int,
    onOpenTeam: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenFiles: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenServices: () -> Unit,
    onOpenServicePlan: (String) -> Unit,
    onOpenMyChurch: () -> Unit,
    onOpenAvailability: () -> Unit,
    onOpenEvents: () -> Unit,
    modifier: Modifier = Modifier
) {
    val client = remember { SupabaseClientProvider.client }
    val assignmentRepository = remember { ServiceAssignmentRepository(client) }
    val teamRepository = remember { TeamManagementRepository(client) }
    val serviceRepository = remember { ServicePlanRepository(client) }
    val rehearsalRepository = remember { RehearsalRepository(client) }
    val scope = rememberCoroutineScope()

    var members by remember { mutableStateOf<List<ServiceMemberOption>>(emptyList()) }
    var positions by remember { mutableStateOf<List<MinistryPositionDto>>(emptyList()) }
    var memberPositions by remember { mutableStateOf<List<MemberMinistryPositionDto>>(emptyList()) }
    var upcomingServices by remember { mutableStateOf<List<ServicePlanDto>>(emptyList()) }
    var serviceAssignments by remember { mutableStateOf<List<ServiceAssignmentOverviewEntry>>(emptyList()) }
    var attendanceSnapshots by remember { mutableStateOf<List<RehearsalAttendanceSnapshot>>(emptyList()) }
    var attendancePeriod by rememberSaveable { mutableStateOf(AttendancePeriod.LAST_90_DAYS) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var refreshInProgress by remember { mutableStateOf(false) }
    var hasLoadedSnapshot by remember { mutableStateOf(false) }
    var loadingError by remember { mutableStateOf("") }
    var ministryCoverageExpanded by rememberSaveable(organizationId) { mutableStateOf(false) }
    var participationExpanded by rememberSaveable(organizationId) { mutableStateOf(false) }
    var upcomingServicesExpanded by rememberSaveable(organizationId) { mutableStateOf(false) }

    fun refresh(showIndicator: Boolean = false, force: Boolean = false) {
        if (refreshInProgress) return
        if (!force) {
            val cached = WorkspacePageMemoryCache.read(
                userId, organizationId, COMMUNITY_HUB_PAGE_CACHE_KEY, CommunityHubPageSnapshot::class.java
            )
            if (cached != null) {
                members = cached.members
                positions = cached.positions
                memberPositions = cached.memberPositions
                upcomingServices = cached.upcomingServices
                serviceAssignments = cached.serviceAssignments
                attendanceSnapshots = cached.attendanceSnapshots
                hasLoadedSnapshot = true
                loadingError = ""
                loading = false
                return
            }
        }
        refreshInProgress = true
        scope.launch {
            refreshing = showIndicator
            loading = true
            loadingError = ""
            try {
                // Commit one complete snapshot so a failed request never mixes
                // freshly loaded sections with stale sections.
                val loadedMembers = assignmentRepository.loadTeamMembers(organizationId)
                val loadedPositions = teamRepository.loadMinistryPositions(organizationId)
                val loadedMemberPositions = teamRepository.loadMemberPositions(organizationId)
                val todayValue = LocalDate.now().toString()
                val loadedUpcomingServices = serviceRepository.loadPlans(organizationId).filter { plan ->
                    plan.status != "completed" && plan.status != "cancelled" &&
                        (plan.serviceDate.isNullOrBlank() || plan.serviceDate >= todayValue)
                }.take(4)
                val loadedServiceAssignments = assignmentRepository.loadOrganizationAssignments(organizationId)
                val loadedAttendanceSnapshots = rehearsalRepository.loadCompletedAttendance(organizationId)

                members = loadedMembers
                positions = loadedPositions
                memberPositions = loadedMemberPositions
                upcomingServices = loadedUpcomingServices
                serviceAssignments = loadedServiceAssignments
                attendanceSnapshots = loadedAttendanceSnapshots
                hasLoadedSnapshot = true
                WorkspacePageMemoryCache.write(
                    userId, organizationId, COMMUNITY_HUB_PAGE_CACHE_KEY,
                    CommunityHubPageSnapshot(
                        loadedMembers.toList(),
                        loadedPositions.toList(),
                        loadedMemberPositions.toList(),
                        loadedUpcomingServices.toList(),
                        loadedServiceAssignments.toList(),
                        loadedAttendanceSnapshots.toList()
                    )
                )
            } catch (_: Exception) {
                loadingError = "Some community information could not be loaded. Check your connection and retry."
            } finally {
                loading = false
                refreshing = false
                refreshInProgress = false
            }
        }
    }

    LaunchedEffect(organizationId, userId) { refresh() }

    val activeMemberIds = remember(members) { members.map { it.memberId }.toSet() }
    val existingPositionIds = remember(positions) { positions.map { it.id }.toSet() }
    val assignedMemberIds = remember(memberPositions, activeMemberIds, existingPositionIds) {
        CommunityHubRules.coveredMemberIds(activeMemberIds, existingPositionIds, memberPositions)
    }
    val assignedPositionIds = remember(memberPositions, activeMemberIds, existingPositionIds) {
        CommunityHubRules.coveredPositionIds(activeMemberIds, existingPositionIds, memberPositions)
    }
    val teamSize = if (hasLoadedSnapshot) members.size else memberCount
    val unassignedMembers = (teamSize - assignedMemberIds.size).coerceAtLeast(0)
    val servicesById = remember(serviceAssignments) { serviceAssignments.groupBy { it.servicePlan.id } }
    val upcomingServiceIds = remember(upcomingServices) { upcomingServices.map { it.id }.toSet() }
    val upcomingRoleAssignments = remember(serviceAssignments, upcomingServiceIds) {
        serviceAssignments.filter { it.servicePlan.id in upcomingServiceIds }
    }
    val today = LocalDate.now()

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = { refresh(showIndicator = true, force = true) },
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            flingBehavior = unityHubSmoothFlingBehavior(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                UnityHubSectionHeader(
                    title = "Your community",
                    supportingText = "A snapshot of your worship team and what is coming up."
                )
            }
            if (loadingError.isNotBlank()) {
                item {
                    UnityHubInlineFeedback(
                        title = "Community data",
                        message = loadingError,
                        tone = UnityHubFeedbackTone.Error,
                        actionLabel = "Retry",
                        onAction = { refresh(showIndicator = true, force = true) }
                    )
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UnityHubSectionHeader(title = "Quick access")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CommunityQuickAccessCard(
                            title = "My Church",
                            icon = Icons.Default.Home,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenMyChurch
                        )
                        CommunityQuickAccessCard(
                            title = "My Availability",
                            icon = Icons.Default.CalendarMonth,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenAvailability
                        )
                        CommunityQuickAccessCard(
                            title = "Events",
                            icon = Icons.Default.Event,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenEvents
                        )
                    }
                }
            }
            if (!hasLoadedSnapshot && loading) {
                item {
                    UnityHubCommunitySkeleton(modifier = Modifier.fillMaxWidth())
                }
            } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    UnityHubMetricCard("Members", if (!hasLoadedSnapshot) "—" else teamSize.toString(), Modifier.weight(1f))
                    UnityHubMetricCard("Ministries", if (!hasLoadedSnapshot) "—" else positions.size.toString(), Modifier.weight(1f))
                    UnityHubMetricCard("Upcoming", if (!hasLoadedSnapshot) "—" else upcomingServices.size.toString(), Modifier.weight(1f))
                }
            }
            item {
                UnityHubSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(15.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        UnityHubSectionHeader(
                            title = "Ministry coverage",
                            actionLabel = "Manage",
                            onAction = onOpenTeam
                        )
                        when {
                            !hasLoadedSnapshot -> UnityHubEmptyState(
                                title = "Coverage unavailable",
                                description = "Team ministry coverage will appear when workspace data is available.",
                                centered = false
                            )
                            positions.isEmpty() -> UnityHubEmptyState(
                                title = "No ministry positions yet",
                                description = "Create ministry positions in Team to start organizing coverage.",
                                centered = false
                            )
                            else -> {
                                val assignedCount = assignedMemberIds.size.coerceAtMost(teamSize)
                                Text(
                                    "$assignedCount of $teamSize members have at least one ministry position.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                UnityHubProgressIndicator(
                                    completedCount = assignedCount,
                                    totalCount = teamSize,
                                    progressLabel = "members assigned"
                                )
                                Text(
                                    "$unassignedMembers " + if (unassignedMembers == 1) {
                                        "member has no ministry position assigned."
                                    } else {
                                        "members have no ministry position assigned."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "${assignedPositionIds.size} of ${positions.size} ministry positions have at least one member.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (positions.isNotEmpty() && hasLoadedSnapshot) {
                            positions.take(if (ministryCoverageExpanded) positions.size else 3).forEach { position ->
                                val count = memberPositions.count { it.positionId == position.id }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        position.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    UnityHubStatusChip(
                                        label = if (count == 0) "Needs coverage" else {
                                            "$count " + if (count == 1) "member" else "members"
                                        },
                                        tone = if (count == 0) UnityHubFeedbackTone.Warning else UnityHubFeedbackTone.Success
                                    )
                                }
                            }
                            if (positions.size > 3) {
                                TextButton(onClick = { ministryCoverageExpanded = !ministryCoverageExpanded }) {
                                    Text(if (ministryCoverageExpanded) "Show fewer" else "Show all ${positions.size} ministries")
                                }
                            }
                        }
                    }
                }
            }
            if (hasLoadedSnapshot) {
                item {
                    ParticipationSummaryCard(
                        completedRehearsals = attendanceSnapshots,
                        upcomingRoleAssignments = upcomingRoleAssignments,
                        selectedPeriod = attendancePeriod,
                        onPeriodChange = { attendancePeriod = it },
                        today = today,
                        expanded = participationExpanded,
                        onToggleExpanded = { participationExpanded = !participationExpanded }
                    )
                }
            }
            item {
                UnityHubSectionHeader(
                    title = "Upcoming services",
                    actionLabel = "View all",
                    onAction = onOpenServices
                )
            }
            if (hasLoadedSnapshot && upcomingServices.isEmpty()) {
                item {
                    UnityHubEmptyState(
                        title = "No upcoming services",
                        description = "Your team's scheduled services will appear here.",
                        actionLabel = "Open services",
                        onAction = onOpenServices,
                        centered = false
                    )
                }
            } else if (hasLoadedSnapshot) {
                items(upcomingServices.take(if (upcomingServicesExpanded) upcomingServices.size else 2), key = { it.id }) { service ->
                    val entries = servicesById[service.id].orEmpty()
                    val confirmed = entries.count { it.assignment.responseStatus == "confirmed" }
                    UnityHubSurfaceCard(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenServicePlan(service.id) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                service.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                communityDateLabel(service.serviceDate, service.startTime, today),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            UnityHubStatusChip(
                                label = "${entries.size} assigned · $confirmed confirmed",
                                tone = if (confirmed > 0) UnityHubFeedbackTone.Success else UnityHubFeedbackTone.Neutral
                            )
                        }
                    }
                }
                if (upcomingServices.size > 2) {
                    item {
                        TextButton(onClick = { upcomingServicesExpanded = !upcomingServicesExpanded }) {
                            Text(if (upcomingServicesExpanded) "Show fewer" else "Show all ${upcomingServices.size} services")
                        }
                    }
                }
            }

            }
            item {
                UnityHubSectionHeader(title = "People and resources")
            }
            item {
                CommunityDestinationCard("Team", "Members, ministry roles, requests and team access", Icons.Default.Groups, onOpenTeam)
            }
            item {
                CommunityDestinationCard("Team Chat", "Conversations, updates and team coordination", Icons.Default.ChatBubbleOutline, onOpenChat)
            }
            item {
                CommunityDestinationCard("Shared files", "Documents, photos and team reference materials", Icons.Default.FolderOpen, onOpenFiles)
            }
            item {
                CommunityDestinationCard("My Profile", "Your personal information, contributions and links", Icons.Default.Person, onOpenProfile)
            }
        }
    }
}

@Composable
private fun ParticipationSummaryCard(
    completedRehearsals: List<RehearsalAttendanceSnapshot>,
    upcomingRoleAssignments: List<ServiceAssignmentOverviewEntry>,
    selectedPeriod: AttendancePeriod,
    onPeriodChange: (AttendancePeriod) -> Unit,
    today: LocalDate,
    expanded: Boolean,
    onToggleExpanded: () -> Unit
) {
    val periodRehearsals = remember(completedRehearsals, selectedPeriod, today) {
        RehearsalRosterRules.filterByPeriod(completedRehearsals, selectedPeriod, today)
    }
    val rehearsalSummaries = remember(periodRehearsals) {
        periodRehearsals.map { rehearsal ->
            rehearsal to RehearsalRosterRules.summary(rehearsal.assignments)
        }
    }
    val attended = rehearsalSummaries.sumOf { it.second.attended }
    val absent = rehearsalSummaries.sumOf { it.second.absent }
    val notRecorded = rehearsalSummaries.sumOf { it.second.notRecorded }
    val attendanceRate = RehearsalRosterRules.attendanceRate(attended = attended, absent = absent)

    val confirmedRoles = upcomingRoleAssignments.count { it.assignment.responseStatus == "confirmed" }
    val declinedRoles = upcomingRoleAssignments.count { it.assignment.responseStatus == "declined" }
    val awaitingRoles = (upcomingRoleAssignments.size - confirmedRoles - declinedRoles).coerceAtLeast(0)

    UnityHubSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(15.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            UnityHubSectionHeader(
                title = "Participation",
                supportingText = "Rehearsal attendance",
                actionLabel = if (expanded) "Hide details" else "Details",
                onAction = onToggleExpanded
            )
            Text(
                attendanceRate?.let { "$it% attendance" }
                    ?: "${completedRehearsals.size} completed rehearsals",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AttendancePeriod.values().forEach { period ->
                    UnityHubFilterChip(
                        selected = selectedPeriod == period,
                        onClick = { onPeriodChange(period) },
                        label = period.label
                    )
                }
            }
            when {
                completedRehearsals.isEmpty() -> UnityHubEmptyState(
                    title = "No completed rehearsal attendance",
                    description = "Attendance summaries will appear after completed rehearsals have been recorded.",
                    centered = false
                )
                periodRehearsals.isEmpty() -> UnityHubEmptyState(
                    title = "No attendance in this period",
                    description = "Choose another period to review earlier completed rehearsals.",
                    centered = false
                )
                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                        UnityHubMetricCard("Attended", attended.toString(), Modifier.weight(1f))
                        UnityHubMetricCard("Absent", absent.toString(), Modifier.weight(1f), accentColor = MaterialTheme.colorScheme.error)
                        UnityHubMetricCard("Not recorded", notRecorded.toString(), Modifier.weight(1f), accentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        attendanceRate?.let { "$it% of recorded attendance outcomes are marked attended." }
                            ?: "No attended or absent outcomes have been recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    UnityHubSectionHeader(title = "Recent completed rehearsals")
                    rehearsalSummaries.take(3).forEach { (snapshot, summary) ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(snapshot.rehearsal.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                communityDateLabel(snapshot.rehearsal.rehearsalDate, snapshot.rehearsal.startTime, today),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${summary.attended} attended · ${summary.absent} absent · ${summary.notRecorded} not recorded",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (upcomingRoleAssignments.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text("Upcoming service responses", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                    UnityHubMetricCard("Confirmed", confirmedRoles.toString(), Modifier.weight(1f))
                    UnityHubMetricCard("Declined", declinedRoles.toString(), Modifier.weight(1f), accentColor = MaterialTheme.colorScheme.error)
                    UnityHubMetricCard("Awaiting", awaitingRoles.toString(), Modifier.weight(1f), accentColor = MaterialTheme.colorScheme.secondary)
                }
                Text(
                    "Responses are commitments to serve, not attendance records.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
                }
            }
        }
    }
}

@Composable
internal fun CommunityQuickAccessCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    UnityHubSurfaceCard(
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CommunityDestinationCard(title: String, description: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    UnityHubSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(0.dp)
    ) {
        UnityHubListItem(
            title = title,
            subtitle = description,
            onClick = onClick,
            leadingContent = {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        )
    }
}

private fun communityDateLabel(dateValue: String?, timeValue: String?, today: LocalDate): String {
    val date = dateValue?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return "Date to be confirmed"
    val dateLabel = when {
        date == today -> "Today"
        date == today.plusDays(1) -> "Tomorrow"
        else -> date.format(DateTimeFormatter.ofPattern("MM-dd-yyyy", Locale.US))
    }
    val timeLabel = timeValue?.let { runCatching { java.time.LocalTime.parse(it).format(DateTimeFormatter.ofPattern("hh-mm a", Locale.US)) }.getOrNull() }
    return if (timeLabel.isNullOrBlank()) dateLabel else dateLabel + " · " + timeLabel
}
