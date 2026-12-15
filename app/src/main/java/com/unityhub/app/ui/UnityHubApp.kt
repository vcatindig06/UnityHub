package com.unityhub.app.ui
import com.unityhub.app.ui.components.UnityHubPrimaryButton

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import com.unityhub.app.ui.components.WorkspaceAdaptiveContentFrame
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.unityhub.app.ui.components.UnityHubLoadingScreen
import com.unityhub.app.ui.components.UnityHubLogoMark
import com.unityhub.app.ui.components.UnityHubWordmark
import com.unityhub.app.ui.components.UnityHubSegmentedControl
import com.unityhub.app.data.OfflineWorkspaceCache
import com.unityhub.app.data.OfflineWorkspaceSnapshot
import com.unityhub.app.data.OrganizationDirectoryDto
import com.unityhub.app.data.OrganizationJoinRequestDto
import com.unityhub.app.data.OrganizationRepository
import com.unityhub.app.data.OrganizationWorkspace
import com.unityhub.app.data.ServiceMemberOption
import com.unityhub.app.data.NotificationRules
import com.unityhub.app.data.NotificationsRepository
import com.unityhub.app.data.SupabaseClientProvider
import com.unityhub.app.data.WorkspacePageMemoryCache
import com.unityhub.app.data.CommunityEventsCache
import com.unityhub.app.data.CommunityAvailabilityCache
import com.unityhub.app.data.CommunityChurchCache
import com.unityhub.app.data.CommunitySnapshotCacheLifecycle
import com.unityhub.app.data.TeamAccessRules
import com.unityhub.app.sync.OfflineSyncScheduler
import com.unityhub.app.push.UnityHubPushNavigation
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

private data class AppDestination(
    val label: String,
    val icon: ImageVector
)

private const val HOME_TAB_INDEX = 0
private const val WORSHIP_TAB_INDEX = 1
private const val STUDIO_TAB_INDEX = 2
private const val COMMUNITY_TAB_INDEX = 3

private val destinations = listOf(
    AppDestination("Home", Icons.Default.Home),
    AppDestination("Worship", Icons.Default.LibraryMusic),
    AppDestination("Studio", Icons.Default.Build),
    AppDestination("Community", Icons.Default.Groups)
)

@Composable
fun UnityHubApp(
    onSignOut: () -> Unit,
    pushNavigation: UnityHubPushNavigation? = null,
    onPushNavigationHandled: () -> Unit = {},
    themeMode: String = "system",
    onThemeModeChanged: (String) -> Unit = {},
    fontScale: Float = 1f,
    onFontScaleChanged: (Float) -> Unit = {}
) {
    val client = remember { SupabaseClientProvider.client }
    val userId = remember { client.auth.currentSessionOrNull()?.user?.id.orEmpty() }
    val initialRequestedRole = remember(userId) {
        val metadataRole = client.auth.currentUserOrNull()
            ?.userMetadata?.get("requested_role") as? JsonPrimitive
        TeamAccessRules.normalizeRequestedRole(metadataRole?.contentOrNull.orEmpty())
    }
    val repository = remember { OrganizationRepository(client) }
    val context = LocalContext.current
    val offlineWorkspaceCache = remember(context) { OfflineWorkspaceCache(context) }
    val communityEventsCache = remember(context) { CommunityEventsCache(context) }
    val communityAvailabilityCache = remember(context) { CommunityAvailabilityCache(context) }
    val communityChurchCache = remember(context) { CommunityChurchCache(context) }
    val communitySnapshotCacheLifecycle = remember(
        communityEventsCache, communityAvailabilityCache, communityChurchCache
    ) {
        CommunitySnapshotCacheLifecycle(
            events = communityEventsCache,
            availability = communityAvailabilityCache,
            church = communityChurchCache
        )
    }
    val scope = rememberCoroutineScope()

    fun clearLocalCommunitySnapshots() {
        communitySnapshotCacheLifecycle.clearAll()
    }

    fun handleSignOut() {
        WorkspacePageMemoryCache.clearAll()
        clearLocalCommunitySnapshots()
        onSignOut()
    }

    var workspace by remember { mutableStateOf<OrganizationWorkspace?>(null) }
    var offlineWorkspace by remember { mutableStateOf<OfflineWorkspaceSnapshot?>(null) }
    var cachedWorkspaceRole by remember { mutableStateOf<String?>(null) }
    var cachedWorkspaceUserId by remember { mutableStateOf<String?>(null) }
    var cachedWorkspaceOrganizationId by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var actionInProgress by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    fun reload() {
        scope.launch {
            loading = true
            errorMessage = ""
            try {
                val loadedWorkspace = repository.loadWorkspace(userId)
                workspace = loadedWorkspace
                offlineWorkspace = null
                val organization = loadedWorkspace.organization
                if (organization == null) {
                    offlineWorkspaceCache.clear(userId)
                } else {
                    offlineWorkspaceCache.save(userId, organization.id, organization.name)
                }
            } catch (_: Exception) {
                offlineWorkspace = offlineWorkspaceCache.load(userId)
                if (offlineWorkspace == null) {
                    errorMessage = "UnityHub could not load your team information. Check your internet connection and try again."
                }
            } finally {
                loading = false
            }
        }
    }

    fun runAction(action: suspend () -> Unit) {
        scope.launch {
            actionInProgress = true
            errorMessage = ""
            try {
                action()
                val refreshedWorkspace = repository.loadWorkspace(userId)
                workspace = refreshedWorkspace
                offlineWorkspace = null
                refreshedWorkspace.organization?.let { organization ->
                    offlineWorkspaceCache.save(userId, organization.id, organization.name)
                } ?: offlineWorkspaceCache.clear(userId)
            } catch (exception: Exception) {
                errorMessage = friendlyMessage(exception)
            } finally {
                actionInProgress = false
                loading = false
            }
        }
    }

    LaunchedEffect(userId) {
        if (userId.isBlank()) {
            errorMessage = "Your sign-in session could not be read. Please sign in again."
            loading = false
        } else {
            reload()
        }
    }

    LaunchedEffect(userId, workspace?.organization?.id, workspace?.role) {
        val activeOrganizationId = workspace?.organization?.id
        val activeRole = workspace?.role
        if (cachedWorkspaceRole != null && cachedWorkspaceRole != activeRole) {
            WorkspacePageMemoryCache.clearAll()
        }
        cachedWorkspaceRole = activeRole
        communitySnapshotCacheLifecycle.clearIfScopeChanged(
            previousUserId = cachedWorkspaceUserId,
            activeUserId = userId,
            previousOrganizationId = cachedWorkspaceOrganizationId,
            activeOrganizationId = activeOrganizationId
        )
        cachedWorkspaceUserId = userId.takeIf(String::isNotBlank)
        cachedWorkspaceOrganizationId = activeOrganizationId
        if (userId.isNotBlank() && !activeOrganizationId.isNullOrBlank()) {
            WorkspacePageMemoryCache.retainScope(userId, activeOrganizationId)
            OfflineSyncScheduler.schedule(context, userId, activeOrganizationId)
        } else {
            WorkspacePageMemoryCache.clearAll()
            if (workspace != null && userId.isNotBlank()) {
                OfflineSyncScheduler.cancel(context, userId)
            }
        }
    }

    when {
        loading && workspace == null -> LoadingScreen()
        workspace == null && offlineWorkspace != null -> OfflineWorkspaceScreen(
            organizationId = offlineWorkspace!!.organizationId,
            organizationName = offlineWorkspace!!.organizationName,
            userId = userId,
            onRetry = { reload() },
            onSignOut = ::handleSignOut
        )
        workspace == null -> ErrorScreen(
            message = errorMessage.ifBlank { "Your workspace could not be loaded." },
            onRetry = { reload() },
            onSignOut = ::handleSignOut
        )
        workspace?.organization == null -> OrganizationOnboardingScreen(
            workspace = workspace!!,
            loading = actionInProgress,
            errorMessage = errorMessage,
            onCreateOrganization = { name ->
                runAction { repository.createOrganization(name) }
            },
            initialRequestedRole = initialRequestedRole,
            onRequestToJoin = { organizationId, role ->
                runAction { repository.requestToJoin(organizationId, role) }
            },
            onRefresh = { reload() },
            onSignOut = ::handleSignOut
        )
        else -> WorkspaceDashboard(
            workspace = workspace!!,
            userId = userId,
            loading = actionInProgress,
            errorMessage = errorMessage,
            onReviewRequest = { requestId, approve, assignedRole ->
                val activeOrganizationId = workspace?.organization?.id.orEmpty()
                runAction {
                    repository.reviewJoinRequest(activeOrganizationId, requestId, approve, assignedRole)
                }
            },
            onRefresh = { reload() },
            onSignOut = ::handleSignOut,
            pushNavigation = pushNavigation,
            onPushNavigationHandled = onPushNavigationHandled,
            themeMode = themeMode,
            onThemeModeChanged = onThemeModeChanged,
            fontScale = fontScale,
            onFontScaleChanged = onFontScaleChanged
        )
    }
}

private fun friendlyMessage(exception: Exception): String {
    val message = exception.message.orEmpty().lowercase()
    return when {
        "already belongs" in message -> "This account already belongs to a worship team. Refresh the screen."
        "organization name" in message -> "Use a team name between 2 and 100 characters."
        "only an administrator" in message -> "Only an administrator can approve or decline requests."
        "request is not pending" in message -> "This request has already been reviewed. Refresh the screen."
        "organization not found" in message -> "That worship team is no longer available."
        else -> "The action could not be completed. Check your connection and try again."
    }
}

@Composable
private fun LoadingScreen() {
    UnityHubLoadingScreen()
}

@Composable
private fun ErrorScreen(
    message: String,
    onRetry: () -> Unit,
    onSignOut: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Unable to open UnityHub", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        UnityHubPrimaryButton(label = "Try again", onClick = onRetry)
        TextButton(onClick = onSignOut) { Text("Sign out") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrganizationOnboardingScreen(
    workspace: OrganizationWorkspace,
    loading: Boolean,
    errorMessage: String,
    initialRequestedRole: String,
    onCreateOrganization: (String) -> Unit,
    onRequestToJoin: (String, String) -> Unit,
    onRefresh: () -> Unit,
    onSignOut: () -> Unit
) {
    var step by rememberSaveable { mutableStateOf(1) }
    var selectedPath by rememberSaveable { mutableStateOf("") }
    var organizationName by rememberSaveable { mutableStateOf("") }
    var search by rememberSaveable { mutableStateOf("") }
    var requestedRole by rememberSaveable {
        mutableStateOf(TeamAccessRules.normalizeRequestedRole(initialRequestedRole))
    }
    var rolePickerExpanded by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = step > 1) {
        step = 1
        selectedPath = ""
    }

    val requestByOrganization = workspace.myRequests.associateBy { it.organizationId }
    val filteredOrganizations = workspace.directory
        .filter { it.name.contains(search.trim(), ignoreCase = true) }
        .sortedBy { it.name.lowercase() }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    UnityHubLogoMark(
                        modifier = Modifier.padding(start = 12.dp).size(34.dp),
                        contentDescription = null
                    )
                },
                title = {
                    Column {
                        Text("Set up your team", fontWeight = FontWeight.Bold)
                        Text(
                            "A few steps to your worship workspace",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    TextButton(onClick = onSignOut) { Text("Sign out") }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    "Welcome to UnityHub",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Connect your account to your church or worship team. You can create a new workspace or ask to join one that already exists.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(1, 2).forEach { number ->
                        val active = number <= step
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (active) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    "STEP $number",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (number == 1) "Choose an option" else "Complete setup",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            if (step == 1) {
                item {
                    Text(
                        "How would you like to get started?",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedPath = "create"
                                step = 2
                            },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Card(
                                shape = RoundedCornerShape(13.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            ) {
                                Icon(
                                    Icons.Default.Groups,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(12.dp).size(27.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text("Create a new church or team", fontWeight = FontWeight.Bold)
                                Text(
                                    "Start a workspace and become its first administrator.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text("›", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedPath = "join"
                                step = 2
                            },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Card(
                                shape = RoundedCornerShape(13.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            ) {
                                Icon(
                                    Icons.Default.Home,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(12.dp).size(27.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text("Join an existing church or team", fontWeight = FontWeight.Bold)
                                Text(
                                    "Find your team and send a request to its administrator.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text("›", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                item {
                    Text(
                        "Not sure? Ask your worship leader whether your church already has a UnityHub workspace.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                item {
                    TextButton(
                        onClick = {
                            step = 1
                            selectedPath = ""
                        },
                        enabled = !loading
                    ) {
                        Text("← Back to options")
                    }
                }

                if (selectedPath == "create") {
                    item {
                        Text(
                            "Create your workspace",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Enter the church or worship-team name exactly as your members will recognize it.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    item {
                        Card(shape = RoundedCornerShape(18.dp)) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Church or team details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                OutlinedTextField(
                                    value = organizationName,
                                    onValueChange = { organizationName = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Church / worship team name") },
                                    placeholder = { Text("e.g. Unity Worship Team") },
                                    singleLine = true,
                                    enabled = !loading,
                                    isError = organizationName.isNotBlank() && organizationName.trim().length !in 2..100,
                                    supportingText = {
                                        Text(
                                            if (organizationName.isBlank()) {
                                                "Use 2–100 characters."
                                            } else {
                                                "${organizationName.trim().length}/100 characters"
                                            }
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                                )
                                Text(
                                    "Your account will become the first administrator. You can invite members and approve their join requests from the Team section.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { onCreateOrganization(organizationName.trim()) },
                                    enabled = !loading && organizationName.trim().length in 2..100,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (loading) {
                                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Text("Create church workspace")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Text(
                            "Find your church or team",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Search the directory. When you request to join, an administrator must approve your membership before the workspace opens.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(
                                "Requested app role",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Box {
                                OutlinedButton(
                                    onClick = { rolePickerExpanded = true },
                                    enabled = !loading,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(TeamAccessRules.roleLabel(requestedRole))
                                        Text("⌄")
                                    }
                                }
                                DropdownMenu(
                                    expanded = rolePickerExpanded,
                                    onDismissRequest = { rolePickerExpanded = false }
                                ) {
                                    TeamAccessRules.joinRequestRoles.forEach { role ->
                                        DropdownMenuItem(
                                            text = {
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        TeamAccessRules.roleLabel(role),
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        TeamAccessRules.roleDescription(role),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            },
                                            onClick = {
                                                requestedRole = role
                                                rolePickerExpanded = false
                                            },
                                            enabled = !loading
                                        )
                                    }
                                }
                            }
                            Text(
                                "This is a role request, not an automatic permission grant. An administrator makes the final assignment. New workspace creators become Administrators automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Search church or team name") },
                            placeholder = { Text("Enter a team name") },
                            singleLine = true,
                            enabled = !loading
                        )
                    }
                    if (filteredOrganizations.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Text(
                                        if (workspace.directory.isEmpty()) {
                                            "No workspaces are listed yet"
                                        } else {
                                            "No matching teams found"
                                        },
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        if (workspace.directory.isEmpty()) {
                                            "Ask your church administrator to create a UnityHub workspace, or go back and create one for your team."
                                        } else {
                                            "Try a shorter search or check the spelling. You can also refresh the directory."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredOrganizations, key = { it.organizationId }) { organization ->
                            OrganizationDirectoryCard(
                                organization = organization,
                                request = requestByOrganization[organization.organizationId],
                                loading = loading,
                                onRequest = { onRequestToJoin(organization.organizationId, requestedRole) }
                            )
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = onRefresh,
                            enabled = !loading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Refresh team directory")
                        }
                    }
                }
            }

            if (errorMessage.isNotBlank()) {
                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Text(
                            errorMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrganizationDirectoryCard(
    organization: OrganizationDirectoryDto,
    request: OrganizationJoinRequestDto?,
    loading: Boolean,
    onRequest: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(organization.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            when (request?.status) {
                "pending" -> Text(
                    "Requested as ${TeamAccessRules.roleLabel(request.requestedRole)} · Waiting for administrator approval",
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.bodySmall
                )
                "rejected" -> Text(
                    "Your previous ${TeamAccessRules.roleLabel(request.requestedRole)} request was declined. You may submit a new request.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
                else -> Text(
                    "Send a membership request to this worship team.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Button(
                onClick = onRequest,
                enabled = !loading && request?.status != "pending",
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (request?.status == "pending") "Waiting for approval"
                    else if (request?.status == "rejected") "Request to join again"
                    else "Request to join"
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkspaceDashboard(
    workspace: OrganizationWorkspace,
    userId: String,
    loading: Boolean,
    errorMessage: String,
    onReviewRequest: (String, Boolean, String) -> Unit,
    onRefresh: () -> Unit,
    onSignOut: () -> Unit,
    pushNavigation: UnityHubPushNavigation?,
    onPushNavigationHandled: () -> Unit,
    themeMode: String,
    onThemeModeChanged: (String) -> Unit,
    fontScale: Float,
    onFontScaleChanged: (Float) -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(HOME_TAB_INDEX) }
    var worshipSection by rememberSaveable { mutableStateOf("songs") }
    var studioFilesRequestId by rememberSaveable { mutableIntStateOf(0) }
    var tabHistory by rememberSaveable { mutableStateOf(emptyList<Int>()) }
    var showNotifications by rememberSaveable { mutableStateOf(false) }
    var showTeamManagement by rememberSaveable { mutableStateOf(false) }
    var showPersonalProfile by rememberSaveable { mutableStateOf(false) }
    var showTeamChat by rememberSaveable { mutableStateOf(false) }
    var showSharedFiles by rememberSaveable { mutableStateOf(false) }
    var showCommunityHub by rememberSaveable { mutableStateOf(false) }
    var communityFeature by rememberSaveable { mutableStateOf<String?>(null) }
    var communityOverlayReturn by rememberSaveable { mutableStateOf(false) }
    var requestedChatConversationId by rememberSaveable { mutableStateOf<String?>(null) }
    var requestedChatMessageId by rememberSaveable { mutableStateOf<String?>(null) }
    var showMemberProfile by rememberSaveable { mutableStateOf(false) }
    var selectedMemberProfile by remember { mutableStateOf<ServiceMemberOption?>(null) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var chatReturnDestination by rememberSaveable { mutableStateOf("home") }
    var requestedServicePlanId by rememberSaveable { mutableStateOf<String?>(null) }
    var serviceNavigationRequestId by rememberSaveable { mutableStateOf<String?>(null) }
    var requestedRehearsalId by rememberSaveable { mutableStateOf<String?>(null) }
    var rehearsalNavigationRequestId by rememberSaveable { mutableStateOf<String?>(null) }
    var requestedChurchEventId by rememberSaveable { mutableStateOf<String?>(null) }
    var requestedChurchAnnouncementId by rememberSaveable { mutableStateOf<String?>(null) }
    var requestedLeaveRequestId by rememberSaveable { mutableStateOf<String?>(null) }
    var songEditorRequestId by rememberSaveable { mutableIntStateOf(0) }
    var createSetlistRequestId by rememberSaveable { mutableIntStateOf(0) }
    var createServiceRequestId by rememberSaveable { mutableIntStateOf(0) }
    val notificationsRepository = remember { NotificationsRepository(SupabaseClientProvider.client) }
    var unreadNotificationCount by remember(userId) { mutableStateOf(0) }
    val organization = workspace.organization ?: return
    val screenStateHolder = rememberSaveableStateHolder()
    val screenStateScopeKey = WorkspaceScreenStateRules.scopeKey(
        userId = userId,
        organizationId = organization.id,
        role = workspace.role
    )
    val screenDestination = WorkspaceScreenStateRules.destination(
        selectedTab = selectedTab,
        showSettings = showSettings,
        showNotifications = showNotifications,
        showMemberProfile = showMemberProfile,
        showPersonalProfile = showPersonalProfile,
        showTeamManagement = showTeamManagement,
        showTeamChat = showTeamChat,
        showSharedFiles = showSharedFiles,
        communityFeature = communityFeature,
        showCommunityHub = showCommunityHub
    )
    val screenStateKey = WorkspaceScreenStateRules.stateKey(
        screenStateScopeKey,
        if (selectedTab == WORSHIP_TAB_INDEX) {
            "$screenDestination-worship-$worshipSection"
        } else screenDestination
    )

    // Drop the previous identity's transient UI state if the signed-in
    // account, workspace or role changes while this dashboard remains composed.
    ClearStaleWorkspaceScreenStateOnScopeChange(screenStateHolder, screenStateScopeKey)

    fun clearWorkspaceScreenState() {
        removeWorkspaceScreenStatesForScope(screenStateHolder, screenStateScopeKey)
    }

    LaunchedEffect(userId) {
        if (userId.isBlank()) return@LaunchedEffect
        try {
            notificationsRepository.observeNotifications(userId).collect { incoming ->
                unreadNotificationCount = NotificationRules.unreadCount(incoming)
            }
        } catch (_: Exception) {
            runCatching { notificationsRepository.loadNotifications(userId) }
                .onSuccess { unreadNotificationCount = NotificationRules.unreadCount(it) }
        }
    }

    fun navigateToTab(destination: Int) {
        tabHistory = AppBackNavigationRules.recordTabChange(tabHistory, selectedTab, destination)
        selectedTab = destination
        showCommunityHub = destination == COMMUNITY_TAB_INDEX
        if (destination == WORSHIP_TAB_INDEX) worshipSection = "songs"
    }

    fun navigateToServices() {
        tabHistory = AppBackNavigationRules.recordTabChange(tabHistory, selectedTab, WORSHIP_TAB_INDEX)
        selectedTab = WORSHIP_TAB_INDEX
        worshipSection = "services"
        showCommunityHub = false
    }

    fun openStudioFiles() {
        showSharedFiles = false
        showCommunityHub = false
        communityOverlayReturn = false
        studioFilesRequestId += 1
        navigateToTab(STUDIO_TAB_INDEX)
    }

    fun returnFromTeamChat() {
        showTeamChat = false
        requestedChatConversationId = null
        requestedChatMessageId = null
        when (chatReturnDestination) {
            "team" -> showTeamManagement = true
            "notifications" -> showNotifications = true
            "community" -> showCommunityHub = true
            "profile" -> showPersonalProfile = true
        }
        chatReturnDestination = "home"
    }

    fun restoreCommunityIfNeeded() {
        if (communityOverlayReturn) {
            communityOverlayReturn = false
            showCommunityHub = true
        }
    }

    val backAction = WorkspaceBackNavigationRules.resolve(
        hasCommunityFeature = communityFeature != null,
        showMemberProfile = showMemberProfile,
        showTeamChat = showTeamChat,
        showSharedFiles = showSharedFiles,
        showCommunityHub = showCommunityHub,
        showSettings = showSettings,
        showPersonalProfile = showPersonalProfile,
        showTeamManagement = showTeamManagement,
        showNotifications = showNotifications,
        hasTabHistory = tabHistory.isNotEmpty(),
        selectedTab = selectedTab,
        homeTab = HOME_TAB_INDEX
    )

    fun performBackNavigation() {
        when (backAction) {
            WorkspaceBackAction.COMMUNITY_FEATURE -> {
                communityFeature = null
                showCommunityHub = true
            }
            WorkspaceBackAction.MEMBER_PROFILE -> showMemberProfile = false
            WorkspaceBackAction.TEAM_CHAT -> returnFromTeamChat()
            WorkspaceBackAction.SHARED_FILES -> {
                showSharedFiles = false
                restoreCommunityIfNeeded()
            }
            WorkspaceBackAction.COMMUNITY_HUB -> {
                showCommunityHub = false
                selectedTab = HOME_TAB_INDEX
            }
            WorkspaceBackAction.SETTINGS -> showSettings = false
            WorkspaceBackAction.PERSONAL_PROFILE -> {
                showPersonalProfile = false
                restoreCommunityIfNeeded()
            }
            WorkspaceBackAction.TEAM_MANAGEMENT -> {
                showTeamManagement = false
                restoreCommunityIfNeeded()
            }
            WorkspaceBackAction.NOTIFICATIONS -> showNotifications = false
            WorkspaceBackAction.PREVIOUS_TAB -> {
                val previousTab = AppBackNavigationRules.previousTab(selectedTab, tabHistory)
                if (previousTab != null) {
                    selectedTab = previousTab
                    tabHistory = AppBackNavigationRules.popHistory(tabHistory)
                }
            }
            WorkspaceBackAction.NONE -> Unit
        }
    }

    BackHandler(enabled = backAction != WorkspaceBackAction.NONE) {
        performBackNavigation()
    }

    LaunchedEffect(
        organization.id,
        pushNavigation?.notificationId,
        pushNavigation?.servicePlanId,
        pushNavigation?.rehearsalId,
        pushNavigation?.teamMessageId,
        pushNavigation?.organizationId,
        pushNavigation?.conversationId,
        pushNavigation?.eventId,
        pushNavigation?.announcementId,
        pushNavigation?.leaveRequestId
    ) {
        val navigation = pushNavigation ?: return@LaunchedEffect
        // A push request is a fresh navigation transaction. Clear every
        // nested destination and pending target before applying the new route
        // so state from a previously opened destination cannot leak through.
        showNotifications = false
        showSharedFiles = false
        showCommunityHub = false
        communityOverlayReturn = false
        showTeamManagement = false
        showPersonalProfile = false
        showTeamChat = false
        showMemberProfile = false
        showSettings = false
        communityFeature = null
        selectedMemberProfile = null
        requestedChatConversationId = null
        requestedChatMessageId = null
        requestedServicePlanId = null
        serviceNavigationRequestId = null
        requestedRehearsalId = null
        rehearsalNavigationRequestId = null
        requestedChurchEventId = null
        requestedChurchAnnouncementId = null
        requestedLeaveRequestId = null
        val target = WorkspaceDeepLinkRules.resolve(
            currentOrganizationId = organization.id,
            organizationId = navigation.organizationId,
            notificationId = navigation.notificationId,
            conversationId = navigation.conversationId,
            teamMessageId = navigation.teamMessageId,
            rehearsalId = navigation.rehearsalId,
            servicePlanId = navigation.servicePlanId,
            eventId = navigation.eventId,
            announcementId = navigation.announcementId,
            leaveRequestId = navigation.leaveRequestId
        )
        when (target.destination) {
            WorkspaceDeepLinkDestination.CHAT_MESSAGE -> {
                requestedServicePlanId = null
                serviceNavigationRequestId = null
                requestedRehearsalId = null
                rehearsalNavigationRequestId = null
                chatReturnDestination = "home"
                requestedChatConversationId = target.targetId
                requestedChatMessageId = target.secondaryId
                showTeamChat = true
            }
            WorkspaceDeepLinkDestination.REHEARSAL -> {
                requestedRehearsalId = target.targetId
                rehearsalNavigationRequestId = target.requestId
                navigateToServices()
            }
            WorkspaceDeepLinkDestination.SERVICE_PLAN -> {
                requestedServicePlanId = target.targetId
                serviceNavigationRequestId = target.requestId
                navigateToServices()
            }
            WorkspaceDeepLinkDestination.CHURCH_EVENT -> {
                requestedChurchEventId = target.targetId
                communityFeature = "events"
            }
            WorkspaceDeepLinkDestination.CHURCH_ANNOUNCEMENT -> {
                requestedChurchAnnouncementId = target.targetId
                communityFeature = "church"
            }
            WorkspaceDeepLinkDestination.LEAVE_REQUEST -> {
                requestedLeaveRequestId = target.targetId
                communityFeature = "availability"
            }
            WorkspaceDeepLinkDestination.NOTIFICATIONS -> showNotifications = true
        }
        onPushNavigationHandled()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (backAction != WorkspaceBackAction.NONE) {
                        IconButton(
                            onClick = ::performBackNavigation,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.size(10.dp))
                        Text(
                            when {
                                communityFeature == "church" -> "My Church"
                                communityFeature == "availability" -> "My Availability"
                                communityFeature == "events" -> "Events"
                                showNotifications -> "Notifications"
                                showSettings -> "Settings"
                                showPersonalProfile -> "Profile"
                                showTeamManagement -> "Team"
                                showTeamChat -> "Team Chat"
                                showSharedFiles -> "Shared files"
                                showCommunityHub -> "Community"
                                selectedTab == WORSHIP_TAB_INDEX -> "Worship"
                                selectedTab == STUDIO_TAB_INDEX -> "Studio"
                                else -> "Home"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    } else {
                        UnityHubLogoMark(
                            modifier = Modifier.padding(start = 4.dp).size(30.dp),
                            contentDescription = null
                        )
                        Spacer(Modifier.size(10.dp))
                        UnityHubWordmark(
                            baseColor = MaterialTheme.colorScheme.primary,
                            fontSize = MaterialTheme.typography.titleLarge.fontSize,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (WorkspaceNavigationChromeRules.showTopActions(
                        communityFeature = communityFeature,
                        showNotifications = showNotifications,
                        showMemberProfile = showMemberProfile,
                        showTeamManagement = showTeamManagement,
                        showTeamChat = showTeamChat,
                        showSharedFiles = showSharedFiles,
                        showCommunityHub = showCommunityHub,
                        showPersonalProfile = showPersonalProfile,
                        showSettings = showSettings
                    )) {
                        IconButton(
                            onClick = {
                                chatReturnDestination = "home"
                                showTeamChat = true
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Default.ChatBubbleOutline, contentDescription = "Team Chat", modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = { showNotifications = true },
                            modifier = Modifier.size(40.dp)
                        ) {
                            BadgedBox(
                                badge = {
                                    when {
                                        unreadNotificationCount > 0 -> Badge {
                                            Text(if (unreadNotificationCount > 99) "99+" else unreadNotificationCount.toString())
                                        }
                                        WhatsNewBadgeState.hasUnread.value -> Badge(containerColor = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = "Notifications", modifier = Modifier.size(20.dp))
                            }
                        }
                        IconButton(
                            onClick = { showSettings = true },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (WorkspaceNavigationChromeRules.showBottomNavigation(
                    selectedTab = selectedTab,
                    communityTab = COMMUNITY_TAB_INDEX,
                    communityFeature = communityFeature,
                    showNotifications = showNotifications,
                    showMemberProfile = showMemberProfile,
                    showTeamManagement = showTeamManagement,
                    showTeamChat = showTeamChat,
                    showSharedFiles = showSharedFiles,
                    showCommunityHub = showCommunityHub,
                    showPersonalProfile = showPersonalProfile,
                    showSettings = showSettings
                )) {
                WorkspaceBottomNavigationBar(
                    selectedTab = selectedTab,
                    onTabSelected = ::navigateToTab,
                    primaryActionLabel = when {
                        selectedTab == WORSHIP_TAB_INDEX && worshipSection == "songs" -> "Setlist"
                        selectedTab == WORSHIP_TAB_INDEX && worshipSection == "services" -> "Service"
                        else -> "Song"
                    },
                    onPrimaryAction = {
                        when {
                            selectedTab == WORSHIP_TAB_INDEX && worshipSection == "songs" -> {
                                createSetlistRequestId += 1
                            }
                            selectedTab == WORSHIP_TAB_INDEX && worshipSection == "services" -> {
                                createServiceRequestId += 1
                            }
                            else -> {
                                songEditorRequestId += 1
                                navigateToTab(WORSHIP_TAB_INDEX)
                            }
                        }
                    }
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        WorkspaceAdaptiveContentFrame(innerPadding = innerPadding) {
            WorkspaceScreenStateProvider(screenStateHolder, screenStateKey) {
            when {
            showSettings -> AccountSettingsScreen(
                organizationName = organization.name,
                role = roleLabel(workspace.role),
                onSignOut = {
                    clearWorkspaceScreenState()
                    onSignOut()
                },
                themeMode = themeMode,
                onThemeModeChanged = onThemeModeChanged,
                fontScale = fontScale,
                onFontScaleChanged = onFontScaleChanged,
                onOpenProfileDetails = {
                    showSettings = false
                    showPersonalProfile = true
                },
                modifier = Modifier
            )
            showNotifications -> NotificationsScreen(
                userId = userId,
                currentOrganizationId = organization.id,
                onOpenServicePlan = { notification ->
                    val servicePlanId = notification.servicePlanId
                    if (!servicePlanId.isNullOrBlank()) {
                        showNotifications = false
                        requestedServicePlanId = servicePlanId
                        serviceNavigationRequestId = notification.id
                        requestedRehearsalId = null
                        rehearsalNavigationRequestId = null
                        navigateToServices()
                    }
                },
                onOpenRehearsal = { notification ->
                    val rehearsalId = notification.rehearsalId
                    if (!rehearsalId.isNullOrBlank()) {
                        showNotifications = false
                        requestedRehearsalId = rehearsalId
                        rehearsalNavigationRequestId = notification.id
                        requestedServicePlanId = null
                        serviceNavigationRequestId = null
                        navigateToServices()
                    }
                },
                onOpenTeamChat = { notification ->
                    if (
                        notification.organizationId == organization.id &&
                        !notification.teamMessageId.isNullOrBlank() &&
                        !notification.conversationId.isNullOrBlank()
                    ) {
                        requestedServicePlanId = null
                        serviceNavigationRequestId = null
                        requestedRehearsalId = null
                        rehearsalNavigationRequestId = null
                        chatReturnDestination = "notifications"
                        requestedChatConversationId = notification.conversationId
                        requestedChatMessageId = notification.teamMessageId
                        showNotifications = false
                        showTeamChat = true
                    }
                },
                onOpenChurchAnnouncement = { notification ->
                    if (notification.organizationId == organization.id &&
                        !notification.announcementId.isNullOrBlank()
                    ) {
                        requestedChurchAnnouncementId = notification.announcementId
                        communityFeature = "church"
                        showNotifications = false
                    }
                },
                onOpenLeaveRequest = { notification ->
                    if (notification.organizationId == organization.id &&
                        !notification.leaveRequestId.isNullOrBlank()
                    ) {
                        requestedLeaveRequestId = notification.leaveRequestId
                        communityFeature = "availability"
                        showNotifications = false
                    }
                },
                modifier = Modifier
            )
            showMemberProfile -> selectedMemberProfile?.let { member ->
                MemberProfileScreen(
                    organizationId = organization.id,
                    member = member,
                    onBack = { showMemberProfile = false },
                    modifier = Modifier
                )
            }
            showPersonalProfile -> ProfileOverviewScreen(
                organizationId = organization.id,
                organizationName = organization.name,
                userId = userId,
                role = roleLabel(workspace.role),
                onOpenSettings = { showSettings = true },
                modifier = Modifier
            )
            showTeamManagement -> TeamManagementScreen(
                workspace = workspace,
                currentUserId = userId,
                onReviewRequest = onReviewRequest,
                errorMessage = errorMessage,
                onWorkspaceChanged = onRefresh,
                onOpenMemberProfile = { member ->
                    selectedMemberProfile = member
                    showMemberProfile = true
                },
                modifier = Modifier
            )
            showTeamChat -> TeamChatScreen(
                organizationId = organization.id,
                organizationName = organization.name,
                userId = userId,
                role = workspace.role,
                openConversationId = requestedChatConversationId,
                openMessageId = requestedChatMessageId,
                onOpenMemberProfile = { member ->
                    selectedMemberProfile = member
                    showMemberProfile = true
                },
                onBack = { returnFromTeamChat() },
                modifier = Modifier
            )
            showSharedFiles -> SharedFilesScreen(
                organizationId = organization.id,
                userId = userId,
                role = workspace.role,
                modifier = Modifier
            )
            communityFeature == "church" -> MyChurchScreen(
                organizationId = organization.id,
                organizationName = organization.name,
                userId = userId,
                role = workspace.role,
                memberCount = workspace.members.size,
                openAnnouncementId = requestedChurchAnnouncementId,
                onOpenMembers = {
                    communityFeature = null
                    showTeamManagement = true
                    communityOverlayReturn = true
                },
                onOpenServices = {
                    communityFeature = null
                    navigateToServices()
                },
                onOpenEvents = { communityFeature = "events" },
                onOpenFiles = {
                    communityFeature = null
                    openStudioFiles()
                },
                onOpenMember = { member ->
                    selectedMemberProfile = member
                    showMemberProfile = true
                },
                modifier = Modifier
            )
            communityFeature == "availability" -> MyAvailabilityScreen(
                organizationId = organization.id,
                userId = userId,
                role = workspace.role,
                openLeaveRequestId = requestedLeaveRequestId,
                modifier = Modifier
            )
            communityFeature == "events" -> ChurchEventsScreen(
                organizationId = organization.id,
                userId = userId,
                role = workspace.role,
                openEventId = requestedChurchEventId,
                onEventOpened = { requestedChurchEventId = null },
                onOpenSharedFiles = {
                    communityFeature = null
                    showTeamChat = false
                    openStudioFiles()
                },
                modifier = Modifier
            )
            showCommunityHub -> CommunityHubScreen(
                organizationId = organization.id,
                userId = userId,
                memberCount = workspace.members.size,
                onOpenTeam = {
                    communityOverlayReturn = true
                    showCommunityHub = false
                    showTeamManagement = true
                },
                onOpenChat = {
                    showCommunityHub = false
                    showSharedFiles = false
                    chatReturnDestination = "community"
                    showTeamChat = true
                },
                onOpenFiles = {
                    showCommunityHub = false
                    showTeamChat = false
                    openStudioFiles()
                },
                onOpenProfile = {
                    communityOverlayReturn = true
                    showCommunityHub = false
                    showPersonalProfile = true
                },
                onOpenServices = {
                    showCommunityHub = false
                    navigateToServices()
                },
                onOpenServicePlan = { planId ->
                    showCommunityHub = false
                    requestedServicePlanId = planId
                    serviceNavigationRequestId = null
                    navigateToServices()
                },
                onOpenMyChurch = {
                    communityFeature = "church"
                    showCommunityHub = false
                },
                onOpenAvailability = {
                    communityFeature = "availability"
                    showCommunityHub = false
                },
                onOpenEvents = {
                    communityFeature = "events"
                    showCommunityHub = false
                },
                modifier = Modifier
            )
            else -> when (selectedTab) {
                HOME_TAB_INDEX -> HomeDashboardScreen(
                    organizationId = organization.id,
                    organizationName = organization.name,
                    userId = userId,
                    role = workspace.role,
                    memberCount = workspace.members.size,
                    pendingCount = workspace.pendingRequests.size,
                    onOpenSongs = { navigateToTab(WORSHIP_TAB_INDEX) },
                    onOpenServices = {
                        requestedServicePlanId = null
                        serviceNavigationRequestId = null
                        navigateToServices()
                    },
                    onOpenServicePlan = { planId ->
                        requestedServicePlanId = planId
                        serviceNavigationRequestId = "dashboard-$planId"
                        navigateToServices()
                    },
                    onOpenRehearsal = { rehearsalId ->
                        requestedRehearsalId = rehearsalId
                        rehearsalNavigationRequestId = "dashboard-$rehearsalId"
                        requestedServicePlanId = null
                        serviceNavigationRequestId = null
                        navigateToServices()
                    },
                    onRefreshWorkspace = onRefresh,
                    onOpenTeam = {
                        showCommunityHub = false
                        showTeamManagement = true
                    },
                    onOpenChurch = {
                        communityFeature = "church"
                        showCommunityHub = false
                    },
                    onAddSong = {
                        songEditorRequestId += 1
                        navigateToTab(WORSHIP_TAB_INDEX)
                    },
                    onCreateSetlist = {
                        createSetlistRequestId += 1
                        navigateToTab(WORSHIP_TAB_INDEX)
                    },
                    modifier = Modifier
                )
                STUDIO_TAB_INDEX -> StudioScreen(
                    organizationId = organization.id,
                    userId = userId,
                    role = workspace.role,
                    openFilesRequestId = studioFilesRequestId,
                    modifier = Modifier
                )
                WORSHIP_TAB_INDEX -> Column(
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                ) {
                    UnityHubSegmentedControl(
                        options = listOf("Songs & setlists", "Services"),
                        selectedOption = if (worshipSection == "services") "Services" else "Songs & setlists",
                        onOptionSelected = { option ->
                            worshipSection = if (option == "Services") "services" else "songs"
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    if (worshipSection == "services") {
                        ServicePlanningScreen(
                            organizationId = organization.id,
                            userId = userId,
                            role = workspace.role,
                            openServicePlanId = requestedServicePlanId,
                            openServicePlanRequestId = serviceNavigationRequestId,
                            onOpenServicePlanHandled = {
                                requestedServicePlanId = null
                                serviceNavigationRequestId = null
                            },
                            openRehearsalId = requestedRehearsalId,
                            openRehearsalRequestId = rehearsalNavigationRequestId,
                            onOpenRehearsalHandled = {
                                requestedRehearsalId = null
                                rehearsalNavigationRequestId = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        SongLibraryScreen(
                            organizationId = organization.id,
                            userId = userId,
                            role = workspace.role,
                            openSongEditorRequestId = songEditorRequestId,
                            onSongEditorRequestHandled = { songEditorRequestId = 0 },
                            openCreateSetlistRequestId = createSetlistRequestId,
                            onCreateSetlistRequestHandled = { createSetlistRequestId = 0 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                else -> HomeDashboardScreen(
                    organizationId = organization.id,
                    organizationName = organization.name,
                    userId = userId,
                    role = workspace.role,
                    memberCount = workspace.members.size,
                    pendingCount = workspace.pendingRequests.size,
                    onOpenSongs = { navigateToTab(WORSHIP_TAB_INDEX) },
                    onOpenServices = { navigateToServices() },
                    onOpenServicePlan = { planId ->
                        requestedServicePlanId = planId
                        serviceNavigationRequestId = "dashboard-$planId"
                        navigateToServices()
                    },
                    onOpenRehearsal = { rehearsalId ->
                        requestedRehearsalId = rehearsalId
                        rehearsalNavigationRequestId = "dashboard-$rehearsalId"
                        requestedServicePlanId = null
                        serviceNavigationRequestId = null
                        navigateToServices()
                    },
                    onRefreshWorkspace = onRefresh,
                    onOpenTeam = {
                        showCommunityHub = false
                        showTeamManagement = true
                    },
                    onAddSong = {
                        songEditorRequestId += 1
                        navigateToTab(WORSHIP_TAB_INDEX)
                    },
                    onCreateSetlist = {
                        createSetlistRequestId += 1
                        navigateToTab(WORSHIP_TAB_INDEX)
                    },
                    modifier = Modifier
                )
            }
            }
        }
        }
    }
}
@Composable
internal fun WorkspaceBottomNavigationBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onPrimaryAction: () -> Unit,
    primaryActionLabel: String = if (selectedTab == WORSHIP_TAB_INDEX) "Setlist" else "Song",
    modifier: Modifier = Modifier
) {
    NavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp
    ) {
        NavigationBarItem(
            selected = selectedTab == HOME_TAB_INDEX,
            onClick = { onTabSelected(HOME_TAB_INDEX) },
            icon = { Icon(destinations[0].icon, contentDescription = null) },
            label = { Text(destinations[0].label) },
            alwaysShowLabel = true,
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        NavigationBarItem(
            selected = selectedTab == WORSHIP_TAB_INDEX,
            onClick = { onTabSelected(WORSHIP_TAB_INDEX) },
            icon = { Icon(destinations[1].icon, contentDescription = null) },
            label = { Text(destinations[1].label) },
            alwaysShowLabel = true,
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        Box(
            // Keep the center action constrained to the NavigationBar's compact row.
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            FloatingActionButton(
                onClick = onPrimaryAction,
                modifier = Modifier.size(72.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(27.dp)
                    )
                    Text(
                        primaryActionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        NavigationBarItem(
            selected = selectedTab == STUDIO_TAB_INDEX,
            onClick = { onTabSelected(STUDIO_TAB_INDEX) },
            icon = { Icon(destinations[2].icon, contentDescription = null) },
            label = { Text(destinations[2].label) },
            alwaysShowLabel = true,
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        NavigationBarItem(
            selected = selectedTab == COMMUNITY_TAB_INDEX,
            onClick = { onTabSelected(COMMUNITY_TAB_INDEX) },
            icon = { Icon(destinations[3].icon, contentDescription = null) },
            label = { Text(destinations[3].label) },
            alwaysShowLabel = true,
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
    }
}

@Composable
private fun HomeScreen(
    organizationName: String,
    memberCount: Int,
    pendingCount: Int,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Welcome to your workspace", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "Plan services, organize songs, and serve together.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text("YOUR WORSHIP TEAM", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f))
                    Spacer(Modifier.height(8.dp))
                    Text(organizationName, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text("Your team workspace is connected to the UnityHub database.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f))
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryCard("Members", memberCount.toString(), Modifier.weight(1f))
                SummaryCard("Pending requests", pendingCount.toString(), Modifier.weight(1f))
            }
        }
        item {
            Text("Getting started", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "Your organization is active. Open Team to review membership requests and see your current members.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TeamScreen(
    workspace: OrganizationWorkspace,
    loading: Boolean,
    onReviewRequest: (String, Boolean, String) -> Unit,
    errorMessage: String,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Team", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "Your membership and access roles.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            Text("Members (${workspace.members.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        items(workspace.members, key = { it.id }) { member ->
            Card(shape = RoundedCornerShape(14.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(roleLabel(member.role), fontWeight = FontWeight.SemiBold)
                        Text(
                            "Account · ${member.userId.takeLast(8)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (member.userId == workspace.members.firstOrNull { it.role == "admin" }?.userId) {
                        Text("Admin", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        if (workspace.role == "admin") {
            item {
                Spacer(Modifier.height(8.dp))
                Text("Join requests (${workspace.pendingRequests.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "Review each person's requested role and choose the access they should receive.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (workspace.pendingRequests.isEmpty()) {
                item {
                    Text("There are no pending join requests.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(workspace.pendingRequests, key = { it.id }) { request ->
                    JoinRequestCard(
                        request = request,
                        loading = loading,
                        onApprove = { role -> onReviewRequest(request.id, true, role) },
                        onDecline = { onReviewRequest(request.id, false, request.requestedRole) }
                    )
                }
            }
        } else {
            item {
                Text(
                    "Only organization administrators can approve or decline join requests.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        if (errorMessage.isNotBlank()) {
            item { Text(errorMessage, color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun JoinRequestCard(
    request: OrganizationJoinRequestDto,
    loading: Boolean,
    onApprove: (String) -> Unit,
    onDecline: () -> Unit
) {
    var selectedRole by rememberSaveable(request.id) {
        mutableStateOf(TeamAccessRules.normalizeRequestedRole(request.requestedRole))
    }
    var roleMenuExpanded by rememberSaveable(request.id) { mutableStateOf(false) }
    Card(shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(request.requesterDisplayName.ifBlank { "UnityHub member" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Account · ${request.userId.takeLast(8)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                Button(onClick = { onApprove(selectedRole) }, enabled = !loading, modifier = Modifier.weight(1f)) {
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
private fun SummaryCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String, description: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun roleLabel(role: String?): String = when (role) {
    "admin" -> "Administrator"
    "worship_leader" -> "Worship Leader"
    "song_editor" -> "Song Editor"
    "viewer" -> "Guest"
    "team_member" -> "Team Member"
    else -> "Team Member"
}
