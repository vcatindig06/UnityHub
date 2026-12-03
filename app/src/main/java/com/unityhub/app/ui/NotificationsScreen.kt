package com.unityhub.app.ui

import com.unityhub.app.ui.components.unityHubSmoothFlingBehavior
import com.unityhub.app.ui.components.UnityHubEmptyState
import com.unityhub.app.ui.components.UnityHubFeedbackTone
import com.unityhub.app.ui.components.UnityHubInlineFeedback
import com.unityhub.app.ui.components.UnityHubLoadingState
import com.unityhub.app.ui.components.UnityHubStatusChip
import com.unityhub.app.ui.components.UnityHubSurfaceCard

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.unityhub.app.data.NotificationDto
import com.unityhub.app.data.NotificationRules
import com.unityhub.app.data.NotificationsRepository
import com.unityhub.app.data.SupabaseClientProvider
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    userId: String,
    currentOrganizationId: String? = null,
    onOpenServicePlan: (NotificationDto) -> Unit = {},
    onOpenRehearsal: (NotificationDto) -> Unit = {},
    onOpenTeamChat: (NotificationDto) -> Unit = {},
    onOpenChurchAnnouncement: (NotificationDto) -> Unit = {},
    onOpenLeaveRequest: (NotificationDto) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val repository = remember { NotificationsRepository(SupabaseClientProvider.client) }
    val scope = rememberCoroutineScope()
    var notifications by remember(userId) { mutableStateOf<List<NotificationDto>>(emptyList()) }
    var loading by remember(userId) { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }
    var savingIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var savingAll by remember { mutableStateOf(false) }
    var unreadOnly by remember(userId) { mutableStateOf(false) }
    var filterDialogOpen by remember { mutableStateOf(false) }

    fun reload() {
        scope.launch {
            loading = true
            errorMessage = ""
            try {
                notifications = repository.loadNotifications(userId)
            } catch (_: Exception) {
                errorMessage = "Your notifications could not be loaded. Check your connection and try again."
            } finally {
                loading = false
            }
        }
    }

    fun markRead(notification: NotificationDto) {
        if (!NotificationRules.isUnread(notification) || notification.id in savingIds) return
        scope.launch {
            savingIds = savingIds + notification.id
            try {
                repository.markAsRead(notification.id, userId)
                notifications = notifications.map {
                    if (it.id == notification.id) it.copy(readAt = Instant.now().toString()) else it
                }
            } catch (_: Exception) {
                errorMessage = "This notification could not be marked as read. Please try again."
            } finally {
                savingIds = savingIds - notification.id
            }
        }
    }

    fun markAllRead() {
        if (savingAll || savingIds.isNotEmpty()) return
        val unreadIds = notifications
            .filter { notification ->
                NotificationRules.isUnread(notification) &&
                    !(
                        NotificationRules.hasTeamChatMessage(notification) &&
                            notification.organizationId == currentOrganizationId
                    )
            }
            .map { it.id }
        if (unreadIds.isEmpty()) return

        scope.launch {
            savingAll = true
            errorMessage = ""
            try {
                repository.markAllAsRead(unreadIds, userId)
                val readAt = Instant.now().toString()
                val markedIds = unreadIds.toSet()
                notifications = notifications.map { notification ->
                    if (notification.id in markedIds) notification.copy(readAt = readAt)
                    else notification
                }
            } catch (_: Exception) {
                errorMessage = "Some notifications could not be marked as read. Refresh to check their latest status."
                runCatching {
                    notifications = repository.loadNotifications(userId)
                }
            } finally {
                savingAll = false
            }
        }
    }

    LaunchedEffect(userId) {
        try {
            // selectAsFlow emits the initial recipient-scoped rows before streaming changes.
            repository.observeNotifications(userId).collect { incoming ->
                notifications = NotificationRules.newestFirst(incoming)
                loading = false
                errorMessage = ""
            }
        } catch (_: Exception) {
            try {
                notifications = repository.loadNotifications(userId)
                errorMessage = "Live updates are unavailable. Notifications were loaded once; use Refresh to check again."
            } catch (_: Exception) {
                errorMessage = "Your notifications could not be loaded. Check your connection and try again."
            } finally {
                loading = false
            }
        }
    }

    val unreadCount = NotificationRules.unreadCount(notifications)
    val unreadTeamChatCount = notifications.count { notification ->
        NotificationRules.isUnread(notification) &&
            NotificationRules.hasTeamChatMessage(notification) &&
            notification.organizationId == currentOrganizationId
    }
    val canMarkOtherNotificationsRead = notifications.any { notification ->
        NotificationRules.isUnread(notification) &&
            !(
                NotificationRules.hasTeamChatMessage(notification) &&
                    notification.organizationId == currentOrganizationId
            )
    }
    val visibleNotifications = NotificationRules.filterNotifications(
        notifications = notifications,
        unreadOnly = unreadOnly
    )

    PullToRefreshBox(
        isRefreshing = loading && notifications.isNotEmpty(),
        onRefresh = { reload() },
        modifier = modifier.fillMaxSize()
    ) {
    LazyColumn(
        flingBehavior = unityHubSmoothFlingBehavior(),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Notifications", modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = { filterDialogOpen = true }) {
                    Icon(Icons.Default.FilterList, contentDescription = "Notification filters")
                }
            }
        }

        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (unreadCount > 0 && canMarkOtherNotificationsRead) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(
                            onClick = { markAllRead() },
                            enabled = !loading && !savingAll && savingIds.isEmpty()
                        ) {
                            if (savingAll) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                            else Text(if (unreadTeamChatCount > 0) "Mark other read" else "Mark all read")
                        }
                    }
                }
            }
        }

        if (errorMessage.isNotBlank()) {
            item {
                UnityHubInlineFeedback(
                    title = "Couldn't load notifications",
                    message = errorMessage,
                    tone = UnityHubFeedbackTone.Error
                )
            }
        }

        if (loading && notifications.isEmpty()) {
            item {
                UnityHubLoadingState(
                    label = "Loading notifications",
                    modifier = Modifier.padding(vertical = 12.dp),
                    centered = true
                )
            }
        } else if (visibleNotifications.isEmpty()) {
            item {
                UnityHubEmptyState(
                    title = if (unreadOnly) "No unread notifications" else "No notifications yet",
                    centered = false
                )
            }
        } else {
            items(visibleNotifications, key = { it.id }) { notification ->
                NotificationCard(
                    notification = notification,
                    saving = notification.id in savingIds,
                    bulkSaving = savingAll,
                    onMarkRead = { markRead(notification) },
                    onOpenServicePlan = { onOpenServicePlan(notification) },
                    onOpenRehearsal = { onOpenRehearsal(notification) },
                    canOpenTeamChat = notification.organizationId == currentOrganizationId,
                    canOpenCommunity = notification.organizationId == currentOrganizationId,
                    onOpenTeamChat = { onOpenTeamChat(notification) },
                    onOpenChurchAnnouncement = { onOpenChurchAnnouncement(notification) },
                    onOpenLeaveRequest = { onOpenLeaveRequest(notification) }
                )
            }
        }

    }
    }
    if (filterDialogOpen) {
        AlertDialog(
            onDismissRequest = { filterDialogOpen = false },
            title = { Text("Notification filters") },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !unreadOnly,
                        onClick = { unreadOnly = false },
                        label = { Text("All (${notifications.size})") }
                    )
                    FilterChip(
                        selected = unreadOnly,
                        onClick = { unreadOnly = true },
                        label = { Text("Unread ($unreadCount)") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { filterDialogOpen = false }) { Text("Done") }
            }
        )
    }
}

private fun formatNotificationDateTime(value: String): String {
    val instant = runCatching { Instant.parse(value) }.getOrNull() ?: return value
    return DateTimeFormatter.ofPattern("MM-dd-yyyy hh-mm a", Locale.US)
        .withZone(ZoneId.systemDefault())
        .format(instant)
}

@Composable
private fun NotificationCard(
    notification: NotificationDto,
    saving: Boolean,
    bulkSaving: Boolean,
    onMarkRead: () -> Unit,
    onOpenServicePlan: () -> Unit,
    onOpenRehearsal: () -> Unit,
    canOpenTeamChat: Boolean,
    canOpenCommunity: Boolean,
    onOpenTeamChat: () -> Unit,
    onOpenChurchAnnouncement: () -> Unit,
    onOpenLeaveRequest: () -> Unit
) {
    val unread = NotificationRules.isUnread(notification)
    val requiresConversationRead = NotificationRules.hasTeamChatMessage(notification) && canOpenTeamChat
    UnityHubSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (unread) MaterialTheme.colorScheme.surface
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        NotificationRules.typeLabel(notification.notificationType),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (unread) {
                    UnityHubStatusChip(label = "Unread", tone = UnityHubFeedbackTone.Success)
                }
            }
            Text(
                listOf(notification.title, notification.message)
                    .filter(String::isNotBlank)
                    .joinToString(" · "),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    formatNotificationDateTime(notification.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (unread && !requiresConversationRead) {
                    TextButton(onClick = onMarkRead, enabled = !saving && !bulkSaving) {
                        if (saving) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                        else {
                            Icon(Icons.Default.Done, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Mark read")
                        }
                    }
                }
            }
            if (NotificationRules.hasServicePlan(notification)) {
                TextButton(onClick = onOpenServicePlan, enabled = !saving) {
                    Text("View service")
                }
            }
            if (NotificationRules.hasRehearsal(notification)) {
                TextButton(onClick = onOpenRehearsal, enabled = !saving) {
                    Text("View rehearsal")
                }
            }
            if (NotificationRules.hasTeamChatMessage(notification) && canOpenTeamChat) {
                TextButton(onClick = onOpenTeamChat, enabled = !saving && !bulkSaving) {
                    Text("Open Team Chat")
                }
            }
            if (NotificationRules.hasChurchAnnouncement(notification) && canOpenCommunity) {
                TextButton(onClick = onOpenChurchAnnouncement, enabled = !saving && !bulkSaving) {
                    Text("Open announcement")
                }
            }
            if (NotificationRules.hasLeaveRequest(notification) && canOpenCommunity) {
                TextButton(onClick = onOpenLeaveRequest, enabled = !saving && !bulkSaving) {
                    Text("Open My Availability")
                }
            }
        }
    }
}
