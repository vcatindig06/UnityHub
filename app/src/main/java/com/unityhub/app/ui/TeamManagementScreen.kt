package com.unityhub.app.ui

import com.unityhub.app.ui.components.UnityHubEmptyState
import com.unityhub.app.ui.components.UnityHubFeedbackTone
import com.unityhub.app.ui.components.UnityHubFilterChip
import com.unityhub.app.ui.components.UnityHubInlineFeedback
import com.unityhub.app.ui.components.UnityHubLoadingState
import com.unityhub.app.ui.components.UnityHubSurfaceCard
import com.unityhub.app.ui.components.UnityHubStatusChip

import com.unityhub.app.ui.components.UnityHubConfirmDialog
import com.unityhub.app.ui.components.UnityHubLabeledTextField
import com.unityhub.app.ui.components.UnityHubSearchField
import com.unityhub.app.ui.components.UnityHubSectionHeader
import com.unityhub.app.ui.components.UnityHubAvatar

import androidx.compose.foundation.clickable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.background
import coil.compose.AsyncImage
import com.unityhub.app.data.AccountRepository
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.unityhub.app.data.MemberMinistryPositionDto
import com.unityhub.app.data.MinistryPositionDto
import com.unityhub.app.data.OrganizationJoinRequestDto
import com.unityhub.app.data.OrganizationWorkspace
import com.unityhub.app.data.ServiceAssignmentRepository
import com.unityhub.app.data.ServiceMemberOption
import com.unityhub.app.data.SupabaseClientProvider
import com.unityhub.app.data.TeamAccessRules
import com.unityhub.app.data.TeamDirectoryRules
import com.unityhub.app.data.TeamManagementRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamManagementScreen(
    workspace: OrganizationWorkspace,
    currentUserId: String,
    onReviewRequest: (String, Boolean, String) -> Unit,
    errorMessage: String,
    onWorkspaceChanged: () -> Unit = {},
    onOpenMemberProfile: (ServiceMemberOption) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val organizationId = workspace.organization?.id ?: return
    val client = remember { SupabaseClientProvider.client }
    val assignmentRepository = remember { ServiceAssignmentRepository(client) }
    val repository = remember { TeamManagementRepository(client) }
    val scope = rememberCoroutineScope()

    var members by remember { mutableStateOf<List<ServiceMemberOption>>(emptyList()) }
    var positions by remember { mutableStateOf<List<MinistryPositionDto>>(emptyList()) }
    var memberPositions by remember { mutableStateOf<List<MemberMinistryPositionDto>>(emptyList()) }
    var dataLoading by remember { mutableStateOf(true) }
    var refreshInProgress by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var managementError by remember { mutableStateOf("") }
    var addPositionOpen by rememberSaveable { mutableStateOf(false) }
    var editingPosition by remember { mutableStateOf<MinistryPositionDto?>(null) }
    var deletingPosition by remember { mutableStateOf<MinistryPositionDto?>(null) }
    var selectedMember by remember { mutableStateOf<ServiceMemberOption?>(null) }
    var memberAccessTarget by remember { mutableStateOf<ServiceMemberOption?>(null) }
    var memberRemovalTarget by remember { mutableStateOf<ServiceMemberOption?>(null) }
    var ownershipTransferOpen by rememberSaveable { mutableStateOf(false) }
    var memberSearchQuery by rememberSaveable { mutableStateOf("") }
    var selectedPositionFilter by rememberSaveable { mutableStateOf("") }
    var selectedRoleFilter by rememberSaveable { mutableStateOf("") }
    var memberSort by rememberSaveable { mutableStateOf("Name") }
    var memberListPage by rememberSaveable { mutableStateOf(0) }
    val memberListPageSize = 10
    var positionFilterPage by rememberSaveable { mutableStateOf(0) }
    val positionFilterPageSize = 6
    val positionFilterPages = (positions.size + positionFilterPageSize - 1) / positionFilterPageSize
    val visiblePositionFilters = positions.drop(positionFilterPage * positionFilterPageSize).take(positionFilterPageSize)
    var positionListPage by rememberSaveable { mutableStateOf(0) }
    val positionListPageSize = 6
    val positionListPages = (positions.size + positionListPageSize - 1) / positionListPageSize
    val visibleManagementPositions = positions
        .drop(positionListPage * positionListPageSize)
        .take(positionListPageSize)

    val assignedPositionsByMember = remember(memberPositions, positions) {
        memberPositions.groupBy { it.memberId }.mapValues { (_, assignments) ->
            assignments.mapNotNull { assignment ->
                positions.firstOrNull { it.id == assignment.positionId }?.name
            }.sortedBy { it.lowercase() }
        }
    }
    val availableRoleFilters = remember(members) {
        TeamAccessRules.availableRoles.filter { role ->
            members.any { it.teamRole.equals(role, ignoreCase = true) }
        }
    }
    val filteredMembers = remember(
        members,
        assignedPositionsByMember,
        memberSearchQuery,
        selectedPositionFilter,
        selectedRoleFilter
    ) {
        TeamDirectoryRules.filterMembers(
            members = members,
            assignedPositionsByMember = assignedPositionsByMember,
            searchQuery = memberSearchQuery,
            selectedPosition = selectedPositionFilter,
            selectedRole = selectedRoleFilter
        )
    }

    val sortedMembers = remember(filteredMembers, memberSort) {
        when (memberSort) {
            "Team role" -> filteredMembers.sortedWith(
                compareBy<ServiceMemberOption> { it.teamRole.lowercase() }
                    .thenBy { it.displayName.lowercase() }
            )
            "Ministry" -> filteredMembers.sortedWith(
                compareBy<ServiceMemberOption> {
                    assignedPositionsByMember[it.memberId].orEmpty().firstOrNull().orEmpty().lowercase()
                }.thenBy { it.displayName.lowercase() }
            )
            else -> filteredMembers.sortedBy { it.displayName.lowercase() }
        }
    }
    val memberListPages = (sortedMembers.size + memberListPageSize - 1) / memberListPageSize
    val visibleMembers = sortedMembers.drop(memberListPage * memberListPageSize).take(memberListPageSize)

    val canManagePositions = workspace.role == "admin" || workspace.role == "worship_leader"
    val canManageMembers = workspace.role == "admin"
    val organizationOwnerId = workspace.organization?.createdBy.orEmpty()
    val administratorCount = members.count { it.teamRole == "admin" }

    suspend fun loadTeamData() {
        // Fetch first and publish only after every query succeeds. This prevents
        // mixed old/new member, position and assignment snapshots on failures.
        val loadedMembers = assignmentRepository.loadTeamMembers(organizationId)
        val loadedPositions = repository.loadMinistryPositions(organizationId)
        val loadedMemberPositions = repository.loadMemberPositions(organizationId)
        members = loadedMembers
        positions = loadedPositions
        memberPositions = loadedMemberPositions
    }

    fun refresh() {
        if (!WorkspaceRefreshRules.canStart(refreshInProgress, saving)) return
        refreshInProgress = true
        scope.launch {
            dataLoading = true
            managementError = ""
            try {
                loadTeamData()
            } catch (_: Exception) {
                managementError = "Team information could not be refreshed. Your last loaded member and position data is still shown."
            } finally {
                dataLoading = false
                refreshInProgress = false
            }
        }
    }

    fun runAction(action: suspend () -> Unit) {
        if (saving || dataLoading || refreshInProgress) return
        scope.launch {
            saving = true
            managementError = ""
            try {
                action()
                onWorkspaceChanged()
                try {
                    loadTeamData()
                } catch (_: Exception) {
                    managementError = "Your change was saved, but the Team screen could not refresh its latest data. Use Refresh to reload it."
                }
            } catch (exception: Exception) {
                val serverMessage = exception.message.orEmpty().lowercase()
                managementError = when {
                    "already exists" in serverMessage ->
                        "That ministry position already exists. Choose a different name."
                    "must contain 2" in serverMessage ->
                        "Use a ministry position name between 2 and 60 characters."
                    "ministry position no longer exists" in serverMessage ->
                        "That ministry position changed or was removed. Refresh the Team screen and try again."
                    "last administrator" in serverMessage ->
                        "UnityHub must keep at least one administrator. Assign another administrator before changing or removing this member."
                    "organization owner" in serverMessage ->
                        "The organization owner must transfer ownership before their access can be changed or removed."
                    "only an administrator" in serverMessage ->
                        "Only a team administrator can manage member access."
                    "current organization owner" in serverMessage ->
                        "Only the current organization owner can transfer ownership."
                    "must already be a member" in serverMessage ->
                        "Choose someone who is already a member of this team."
                    else -> "The team update could not be saved. Check your connection and permissions, then try again."
                }
            } finally {
                saving = false
                dataLoading = false
            }
        }
    }

    LaunchedEffect(organizationId) {
        refresh()
    }

    LaunchedEffect(memberListPages) {
        memberListPage = memberListPage.coerceIn(0, (memberListPages - 1).coerceAtLeast(0))
    }

    LaunchedEffect(positionListPages) {
        positionListPage = positionListPage.coerceIn(0, (positionListPages - 1).coerceAtLeast(0))
    }

    LaunchedEffect(positionFilterPages) {
        positionFilterPage = positionFilterPage.coerceIn(0, (positionFilterPages - 1).coerceAtLeast(0))
    }

    LaunchedEffect(availableRoleFilters) {
        if (selectedRoleFilter.isNotBlank() &&
            availableRoleFilters.none { it.equals(selectedRoleFilter, ignoreCase = true) }
        ) {
            selectedRoleFilter = ""
        }
    }

    LaunchedEffect(positions) {
        if (selectedPositionFilter.isNotBlank() &&
            positions.none { it.name.equals(selectedPositionFilter, ignoreCase = true) }
        ) {
            selectedPositionFilter = ""
            memberListPage = 0
        }
    }

    if (addPositionOpen) {
        CreateMinistryPositionDialog(
            saving = saving,
            onDismiss = { addPositionOpen = false },
            onCreate = { name ->
                addPositionOpen = false
                runAction {
                    repository.createMinistryPosition(organizationId, name)
                }
            }
        )
    }

    editingPosition?.let { position ->
        EditMinistryPositionDialog(
            position = position,
            positions = positions,
            saving = saving,
            onDismiss = { if (!saving) editingPosition = null },
            onSave = { name ->
                editingPosition = null
                runAction {
                    repository.updateMinistryPosition(
                        organizationId = organizationId,
                        positionId = position.id,
                        name = name
                    )
                    if (selectedPositionFilter == position.name) {
                        selectedPositionFilter = name.trim()
                    }
                }
            }
        )
    }

    deletingPosition?.let { position ->
        val assignedCount = memberPositions.count { it.positionId == position.id }
        DeleteMinistryPositionDialog(
            position = position,
            assignedCount = assignedCount,
            saving = saving,
            onDismiss = { if (!saving) deletingPosition = null },
            onDelete = {
                deletingPosition = null
                runAction {
                    repository.deleteMinistryPosition(organizationId, position.id)
                    if (selectedPositionFilter == position.name) {
                        selectedPositionFilter = ""
                    }
                }
            }
        )
    }

    selectedMember?.let { member ->
        ManageMemberPositionsDialog(
            member = member,
            positions = positions,
            currentPositionIds = memberPositions
                .filter { it.memberId == member.memberId }
                .map { it.positionId }
                .toSet(),
            saving = saving,
            onDismiss = { if (!saving) selectedMember = null },
            onSave = { selectedIds ->
                selectedMember = null
                runAction {
                    val currentIds = memberPositions
                        .filter { it.memberId == member.memberId }
                        .map { it.positionId }
                        .toSet()
                    val addIds = selectedIds - currentIds
                    val removeIds = currentIds - selectedIds

                    addIds.forEach { positionId ->
                        repository.assignPosition(
                            organizationId = organizationId,
                            memberId = member.memberId,
                            positionId = positionId,
                            assignedBy = currentUserId
                        )
                    }
                    removeIds.forEach { positionId ->
                        repository.removePosition(
                            organizationId = organizationId,
                            memberId = member.memberId,
                            positionId = positionId
                        )
                    }
                }
            }
        )
    }

    memberAccessTarget?.let { member ->
        val isLastAdministrator = member.teamRole == "admin" && administratorCount <= 1
        ManageMemberAccessDialog(
            member = member,
            allowedRoles = if (isLastAdministrator) listOf("admin") else TeamAccessRules.availableRoles,
            canRemove = !isLastAdministrator,
            saving = saving,
            onDismiss = { if (!saving) memberAccessTarget = null },
            onSaveRole = { newRole ->
                memberAccessTarget = null
                runAction { repository.changeMemberRole(workspace.organization?.id.orEmpty(), member.memberId, newRole) }
            },
            onRemove = {
                memberAccessTarget = null
                memberRemovalTarget = member
            }
        )
    }

    memberRemovalTarget?.let { member ->
        UnityHubConfirmDialog(
            title = "Remove team member?",
            confirmLabel = "Remove member",
            onConfirm = {
                memberRemovalTarget = null
                runAction { repository.removeMember(workspace.organization?.id.orEmpty(), member.memberId) }
            },
            onDismissRequest = { memberRemovalTarget = null },
            loading = saving,
            destructive = true
        ) {
            Text("Remove ${member.displayName} from ${workspace.organization?.name ?: "this team"}?")
            Text(
                "Their UnityHub account will remain active, but they will lose access to this team's workspace and resources.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (ownershipTransferOpen) {
        TransferOrganizationOwnershipDialog(
            currentUserId = currentUserId,
            members = members,
            saving = saving,
            onDismiss = { if (!saving) ownershipTransferOpen = false },
            onTransfer = { newOwner ->
                ownershipTransferOpen = false
                runAction {
                    repository.transferOrganizationOwnership(organizationId, newOwner.userId)
                }
            }
        )
    }

    PullToRefreshBox(
        isRefreshing = refreshInProgress,
        onRefresh = { refresh() },
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            UnityHubSectionHeader(
                title = "Members",
                supportingText = "${members.size} team members",
                actionLabel = "Refresh",
                actionEnabled = !dataLoading && !saving && !refreshInProgress,
                onAction = { refresh() }
            )
        }

        if (errorMessage.isNotBlank() || managementError.isNotBlank()) {
            item {
                UnityHubInlineFeedback(
                    message = listOf(errorMessage, managementError)
                        .filter(String::isNotBlank)
                        .joinToString("\n"),
                    tone = UnityHubFeedbackTone.Error,
                    actionLabel = if (managementError.contains("Refresh", ignoreCase = true)) "Refresh" else null,
                    onAction = if (managementError.contains("Refresh", ignoreCase = true)) ({ refresh() }) else null
                )
            }
        }

        item {
            UnityHubSearchField(
                value = memberSearchQuery,
                onValueChange = { memberSearchQuery = it; memberListPage = 0 },
                label = "Search members by name, role or position"
            )
        }

        if (availableRoleFilters.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Filter by team role",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UnityHubFilterChip(
                            selected = selectedRoleFilter.isBlank(),
                            onClick = { selectedRoleFilter = ""; memberListPage = 0 },
                            label = "All roles"
                        )
                        availableRoleFilters.forEach { role ->
                            UnityHubFilterChip(
                                selected = selectedRoleFilter.equals(role, ignoreCase = true),
                                onClick = {
                                    selectedRoleFilter = if (selectedRoleFilter.equals(role, ignoreCase = true)) "" else role
                                    memberListPage = 0
                                },
                                label = TeamAccessRules.roleLabel(role)
                            )
                        }
                    }
                }
            }
        }

        if (positions.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UnityHubFilterChip(
                            selected = selectedPositionFilter.isBlank(),
                            onClick = { selectedPositionFilter = ""; memberListPage = 0 },
                            label = "All positions"
                        )
                        visiblePositionFilters.forEach { position ->
                            UnityHubFilterChip(
                                selected = selectedPositionFilter == position.name,
                                onClick = {
                                    selectedPositionFilter = if (selectedPositionFilter == position.name) "" else position.name
                                    memberListPage = 0
                                },
                                label = position.name
                            )
                        }
                    }
                    if (positionFilterPages > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Positions ${positionFilterPage + 1} of $positionFilterPages",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = { positionFilterPage = (positionFilterPage - 1).coerceAtLeast(0) },
                                enabled = positionFilterPage > 0
                            ) { Text("Previous") }
                            TextButton(
                                onClick = { positionFilterPage = (positionFilterPage + 1).coerceAtMost(positionFilterPages - 1) },
                                enabled = positionFilterPage < positionFilterPages - 1
                            ) { Text("Next") }
                        }
                    }
                }
            }
        }

        if (dataLoading && members.isEmpty()) {
            item {
                UnityHubLoadingState(
                    label = "Loading team profiles",
                    modifier = Modifier.padding(vertical = 16.dp),
                    centered = true
                )
            }
        } else if (members.isEmpty()) {
            item {
                UnityHubEmptyState(
                    title = "No team members yet",
                    description = "Approved members of this workspace will appear here.",
                    centered = false
                )
            }
        } else if (filteredMembers.isEmpty()) {
            item {
                UnityHubEmptyState(
                    title = "No matching members",
                    description = "Change your search or position filter.",
                    actionLabel = "Clear filters",
                    centered = false,
                    onAction = {
                        memberSearchQuery = ""
                        selectedPositionFilter = ""
                        selectedRoleFilter = ""
                        memberListPage = 0
                    }
                )
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        "Showing ${filteredMembers.size} of ${members.size} members",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        listOf("Name", "Team role", "Ministry").forEach { option ->
                            UnityHubFilterChip(
                                selected = memberSort == option,
                                onClick = { memberSort = option; memberListPage = 0 },
                                label = "Sort: $option"
                            )
                        }
                    }
                }
            }
            items(visibleMembers, key = { it.memberId }) { member ->
                TeamMemberProfileCard(
                    member = member,
                    isCurrentUser = member.userId == currentUserId,
                    assignedPositions = assignedPositionsByMember[member.memberId].orEmpty(),
                    canManagePositions = canManagePositions,
                    canManageMembers = TeamAccessRules.canManageMember(
                        isAdmin = canManageMembers,
                        currentUserId = currentUserId,
                        organizationOwnerId = organizationOwnerId,
                        targetUserId = member.userId
                    ),
                    isOrganizationOwner = member.userId == organizationOwnerId,
                    saving = saving,
                    onManagePositions = { selectedMember = member },
                    onManageAccess = { memberAccessTarget = member },
                    onOpenProfile = { onOpenMemberProfile(member) }
                )
            }
            if (memberListPages > 1) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Page ${memberListPage + 1} of $memberListPages",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row {
                            TextButton(
                                onClick = { memberListPage = (memberListPage - 1).coerceAtLeast(0) },
                                enabled = memberListPage > 0
                            ) { Text("Previous") }
                            TextButton(
                                onClick = { memberListPage = (memberListPage + 1).coerceAtMost(memberListPages - 1) },
                                enabled = memberListPage < memberListPages - 1
                            ) { Text("Next") }
                        }
                    }
                }
            }
        }

        if (TeamAccessRules.canTransferOwnership(
                currentUserId = currentUserId,
                organizationOwnerId = organizationOwnerId,
                targetUserId = members.firstOrNull { it.userId != currentUserId }?.userId.orEmpty()
            )) {
            item {
                UnityHubSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        UnityHubSectionHeader(title = "Organization ownership")
                        Text(
                            "The new owner becomes an administrator. Your account remains a Team Member.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = { ownershipTransferOpen = true }, enabled = !saving) {
                            Text("Transfer ownership")
                        }
                    }
                }
            }
        }

        if (canManagePositions || positions.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Assigned ministry positions", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "${positions.size} position${if (positions.size == 1) "" else "s"} across this team",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (canManagePositions && positions.isNotEmpty()) {
                        Button(onClick = { addPositionOpen = true }, enabled = !saving) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Text("Add")
                        }
                    }
                }
            }

            if (positions.isEmpty()) {
                item {
                    UnityHubEmptyState(
                        title = "No ministry positions yet",
                        description = if (canManagePositions) {
                            "Create the roles your team serves in, such as vocals, guitar, keys, drums or media."
                        } else {
                            "Ministry positions will appear here when an administrator creates them."
                        },
                        actionLabel = if (canManagePositions) "Add ministry position" else null,
                        centered = false,
                        onAction = if (canManagePositions) ({ addPositionOpen = true }) else null
                    )
                }
            } else {
                items(visibleManagementPositions, key = { it.id }) { position ->
                    val assignedMembers = memberPositions
                        .filter { it.positionId == position.id }
                        .mapNotNull { assignment ->
                            members.firstOrNull { it.memberId == assignment.memberId }?.displayName
                        }
                        .distinct()
                        .sortedBy { it.lowercase() }
                    UnityHubSurfaceCard(
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(position.name, fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (assignedMembers.isEmpty()) "No members assigned"
                                    else assignedMembers.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (canManagePositions) {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    IconButton(
                                        onClick = { editingPosition = position },
                                        enabled = !saving,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit ${position.name}")
                                    }
                                    IconButton(
                                        onClick = { deletingPosition = position },
                                        enabled = !saving,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Delete ${position.name}",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (positionListPages > 1) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                "Positions ${positionListPage + 1} of $positionListPages",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = { positionListPage = (positionListPage - 1).coerceAtLeast(0) },
                                enabled = positionListPage > 0
                            ) { Text("Previous") }
                            TextButton(
                                onClick = { positionListPage = (positionListPage + 1).coerceAtMost(positionListPages - 1) },
                                enabled = positionListPage < positionListPages - 1
                            ) { Text("Next") }
                        }
                    }
                }
            }
        }

        if (workspace.role == "admin") {
            item {
                Spacer(Modifier.height(4.dp))
                UnityHubSectionHeader(title = "Join requests", supportingText = "${workspace.pendingRequests.size} pending")
            }
            if (workspace.pendingRequests.isEmpty()) {
                item {
                    UnityHubEmptyState(
                        title = "No pending join requests",
                        description = "New requests to join this workspace will appear here.",
                        centered = false
                    )
                }
            } else {
                items(workspace.pendingRequests, key = { it.id }) { request ->
                    TeamJoinRequestCard(
                        request = request,
                        loading = saving,
                        onApprove = { role -> onReviewRequest(request.id, true, role) },
                        onDecline = { onReviewRequest(request.id, false, request.requestedRole) }
                    )
                }
            }
        }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun TeamMemberProfileCard(
    member: ServiceMemberOption,
    isCurrentUser: Boolean,
    assignedPositions: List<String>,
    canManagePositions: Boolean,
    canManageMembers: Boolean,
    isOrganizationOwner: Boolean,
    saving: Boolean,
    onManagePositions: () -> Unit,
    onManageAccess: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val avatarUrl = remember(member.avatarPath) {
        AccountRepository(SupabaseClientProvider.client).publicMediaUrl(member.avatarPath)
    }
    UnityHubSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UnityHubAvatar(
                    imageUrl = avatarUrl,
                    contentDescription = "${member.displayName} profile photo",
                    size = 48.dp
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        if (isCurrentUser) "${member.displayName} (You)" else member.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UnityHubStatusChip(
                            label = teamAccessLabel(member.teamRole),
                            tone = if (member.teamRole == "admin") UnityHubFeedbackTone.Success else UnityHubFeedbackTone.Neutral
                        )
                        if (isOrganizationOwner) UnityHubStatusChip(label = "Organization owner")
                    }
                }
            }

            if (assignedPositions.isEmpty()) {
                Text(
                    "No ministry position assigned",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                androidx.compose.foundation.layout.FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    assignedPositions.forEach { position ->
                        Row(
                            modifier = Modifier.clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MinistryPositionIcon(position)
                            Text(position, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                TextButton(
                    onClick = onOpenProfile,
                    enabled = !saving,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("View profile")
                }
                if (canManagePositions) {
                    TextButton(
                        onClick = onManagePositions,
                        enabled = !saving,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Positions")
                    }
                }
                if (canManageMembers && !isOrganizationOwner && !isCurrentUser) {
                    TextButton(
                        onClick = onManageAccess,
                        enabled = !saving,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Manage access")
                    }
                }
            }
        }
    }
}

@Composable
private fun ManageMemberAccessDialog(
    member: ServiceMemberOption,
    allowedRoles: List<String>,
    canRemove: Boolean,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSaveRole: (String) -> Unit,
    onRemove: () -> Unit
) {
    var selectedRole by rememberSaveable(member.memberId) { mutableStateOf(member.teamRole) }
    var roleMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage team access") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(member.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                UnityHubStatusChip(
                    label = "Current role · ${TeamAccessRules.roleLabel(member.teamRole)}"
                )
                Text("Change access role", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Box {
                    OutlinedButton(
                        onClick = { roleMenuExpanded = true },
                        enabled = !saving,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(TeamAccessRules.roleLabel(selectedRole))
                    }
                    DropdownMenu(expanded = roleMenuExpanded, onDismissRequest = { roleMenuExpanded = false }) {
                        allowedRoles.forEach { role ->
                            DropdownMenuItem(
                                text = { Text(TeamAccessRules.roleLabel(role)) },
                                onClick = { selectedRole = role; roleMenuExpanded = false },
                                enabled = !saving
                            )
                        }
                    }
                }
                Text(
                    TeamAccessRules.roleDescription(selectedRole),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (selectedRole == "admin" && member.teamRole != "admin") {
                    UnityHubInlineFeedback(
                        message = "Administrator access includes team-wide member management and approval controls.",
                        tone = UnityHubFeedbackTone.Warning
                    )
                }
                if (!canRemove) {
                    Text(
                        "This is the organization's last administrator. Assign another administrator before changing or removing this access.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                TextButton(onClick = onRemove, enabled = !saving && canRemove) { Text("Remove member from team") }
            }
        },
        confirmButton = {
            Button(onClick = { onSaveRole(selectedRole) }, enabled = !saving && selectedRole != member.teamRole) {
                if (saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Save role")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") } }
    )
}

@Composable
private fun TransferOrganizationOwnershipDialog(
    currentUserId: String,
    members: List<ServiceMemberOption>,
    saving: Boolean,
    onDismiss: () -> Unit,
    onTransfer: (ServiceMemberOption) -> Unit
) {
    val candidates = remember(members, currentUserId) { members.filter { it.userId != currentUserId } }
    var selectedUserId by rememberSaveable { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }
    val selectedMember = candidates.firstOrNull { it.userId == selectedUserId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Transfer organization ownership") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Choose an existing member to become the new organization owner.", style = MaterialTheme.typography.bodyMedium)
                Box {
                    OutlinedButton(
                        onClick = { menuExpanded = true },
                        enabled = !saving && candidates.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(selectedMember?.let {
                            "${it.displayName} · ${TeamAccessRules.roleLabel(it.teamRole)}"
                        } ?: "Choose a team member")
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        candidates.forEach { member ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(member.displayName)
                                        Text(TeamAccessRules.roleLabel(member.teamRole), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                },
                                onClick = { selectedUserId = member.userId; menuExpanded = false },
                                enabled = !saving
                            )
                        }
                    }
                }
                Text(
                    "The selected member becomes an Administrator and the new owner. Your account remains in the team as a Team Member. Only the new owner can transfer ownership again.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = { selectedMember?.let(onTransfer) }, enabled = !saving && selectedMember != null) {
                if (saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Transfer ownership")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") } }
    )
}

@Composable
private fun CreateMinistryPositionDialog(
    saving: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    val normalizedLength = name.trim().length
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("Add ministry position") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                UnityHubLabeledTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = "Position name",
                    placeholder = "Example: Electric Guitar",
                    singleLine = true,
                    enabled = !saving,
                    isError = normalizedLength > 0 && normalizedLength !in 2..60,
                    supportingText = "$normalizedLength/60 characters",
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words
                    )
                )
                Text(
                    "Use a name your team will recognize. You can assign multiple positions to a member.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name) },
                enabled = !saving && normalizedLength in 2..60
            ) {
                if (saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text("Create position")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") }
        }
    )
}

@Composable
private fun EditMinistryPositionDialog(
    position: MinistryPositionDto,
    positions: List<MinistryPositionDto>,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by rememberSaveable(position.id) { mutableStateOf(position.name) }
    val normalizedName = name.trim()
    val normalizedLength = normalizedName.length
    val duplicate = positions.any { other ->
        other.id != position.id &&
            other.name.trim().equals(normalizedName, ignoreCase = true)
    }
    val canSave = !saving && normalizedLength in 2..60 && !duplicate && normalizedName != position.name

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("Edit ministry position") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                UnityHubLabeledTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = "Position name",
                    singleLine = true,
                    enabled = !saving,
                    isError = normalizedLength !in 2..60 || duplicate,
                    supportingText = when {
                        duplicate -> "Another ministry position already uses this name."
                        else -> "$normalizedLength/60 characters"
                    },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words
                    )
                )
                Text(
                    "Renaming a position updates the label everywhere it appears in the team directory and service assignment lists.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(normalizedName) }, enabled = canSave) {
                if (saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text("Save changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") }
        }
    )
}

@Composable
private fun DeleteMinistryPositionDialog(
    position: MinistryPositionDto,
    assignedCount: Int,
    saving: Boolean,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    val assignedMemberLabel = if (assignedCount == 1) "member" else "members"
    UnityHubConfirmDialog(
        title = "Delete ministry position?",
        confirmLabel = "Delete position",
        onConfirm = onDelete,
        onDismissRequest = onDismiss,
        loading = saving,
        destructive = true
    ) {
        Text("Delete \"" + position.name + "\" from this team's ministry positions?")
        Text(
            if (assignedCount == 0) {
                "This position is not currently assigned to any team member."
            } else {
                "This position is assigned to $assignedCount team $assignedMemberLabel. Deleting it will also remove it from those member profiles."
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (assignedCount > 0) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "This action cannot be undone. Existing service assignments keep their saved role text.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ManageMemberPositionsDialog(
    member: ServiceMemberOption,
    positions: List<MinistryPositionDto>,
    currentPositionIds: Set<String>,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit
) {
    var selectedIds by remember(member.memberId, currentPositionIds) {
        mutableStateOf(currentPositionIds)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ministry positions") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    member.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (positions.isEmpty()) {
                    Text(
                        "Create at least one ministry position before assigning roles.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    positions.forEach { position ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .toggleable(
                                    value = position.id in selectedIds,
                                    enabled = !saving,
                                    role = Role.Checkbox
                                ) { checked ->
                                    selectedIds = if (checked) selectedIds + position.id
                                    else selectedIds - position.id
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = position.id in selectedIds,
                                onCheckedChange = null,
                                enabled = !saving
                            )
                            MinistryPositionIcon(position.name)
                            Text(position.name)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedIds) },
                enabled = !saving && positions.isNotEmpty()
            ) {
                if (saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text("Save positions")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") }
        }
    )
}

@Composable
private fun TeamJoinRequestCard(
    request: OrganizationJoinRequestDto,
    loading: Boolean,
    onApprove: (String) -> Unit,
    onDecline: () -> Unit
) {
    var selectedRole by rememberSaveable(request.id) {
        mutableStateOf(TeamAccessRules.normalizeRequestedRole(request.requestedRole))
    }
    var roleMenuExpanded by rememberSaveable(request.id) { mutableStateOf(false) }
    UnityHubSurfaceCard(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                request.requesterDisplayName.ifBlank { "UnityHub member" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "Requested: ${TeamAccessRules.roleLabel(request.requestedRole)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (request.message.isNotBlank()) {
                Text(request.message, style = MaterialTheme.typography.bodyMedium)
            }
            Box {
                OutlinedButton(
                    onClick = { roleMenuExpanded = true },
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Approve as ${TeamAccessRules.roleLabel(selectedRole)}")
                        Text("⌄")
                    }
                }
                DropdownMenu(
                    expanded = roleMenuExpanded,
                    onDismissRequest = { roleMenuExpanded = false }
                ) {
                    TeamAccessRules.joinRequestRoles.forEach { role ->
                        DropdownMenuItem(
                            text = { Text(TeamAccessRules.roleLabel(role)) },
                            onClick = {
                                selectedRole = role
                                roleMenuExpanded = false
                            },
                            enabled = !loading
                        )
                    }
                }
            }
            Text(
                TeamAccessRules.roleDescription(selectedRole),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onApprove(selectedRole) },
                    enabled = !loading,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Approve")
                }
                TextButton(onClick = onDecline, enabled = !loading, modifier = Modifier.weight(1f)) {
                    Text("Decline")
                }
            }
        }
    }
}


@Composable
private fun MinistryPositionIcon(name: String, modifier: Modifier = Modifier) {
    val normalized = name.trim().lowercase()
    val image = when {
        listOf("vocal", "singer", "voice", "worship leader").any(normalized::contains) -> Icons.Default.Mic
        listOf("guitar", "bass", "drum", "keyboard", "piano", "instrument", "musician").any(normalized::contains) -> Icons.Default.MusicNote
        listOf("sound", "audio", "mix", "foh").any(normalized::contains) -> Icons.Default.GraphicEq
        listOf("video", "media", "stream", "camera", "photography").any(normalized::contains) -> Icons.Default.Videocam
        listOf("photo", "visual").any(normalized::contains) -> Icons.Default.CameraAlt
        listOf("light", "lighting").any(normalized::contains) -> Icons.Default.Lightbulb
        listOf("dance", "dancer", "movement").any(normalized::contains) -> Icons.Default.DirectionsRun
        else -> Icons.Default.Groups
    }
    Icon(
        image,
        contentDescription = "$name ministry icon",
        tint = MaterialTheme.colorScheme.primary,
        modifier = modifier.size(18.dp)
    )
}

private fun teamAccessLabel(role: String): String = TeamAccessRules.roleLabel(role)
