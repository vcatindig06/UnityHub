package com.unityhub.app.ui

import com.unityhub.app.ui.components.unityHubSmoothFlingBehavior
import com.unityhub.app.ui.components.UnityHubEmptyState
import com.unityhub.app.ui.components.UnityHubFeedbackTone
import com.unityhub.app.ui.components.UnityHubInlineFeedback
import com.unityhub.app.ui.components.UnityHubLoadingState
import com.unityhub.app.ui.components.UnityHubStatusChip
import com.unityhub.app.ui.components.UnityHubSurfaceCard

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.clip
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

    var openingReadCompleted by remember(userId) { mutableStateOf(false) }

    suspend fun markOpenedNotificationsRead(incoming: List<NotificationDto>) {
        if (openingReadCompleted) return
        openingReadCompleted = true
        val unreadIds = incoming.filter(NotificationRules::isUnread).map { it.id }
        if (unreadIds.isEmpty()) return
        runCatching {
            repository.markAllAsRead(unreadIds, userId)
        }.onSuccess {
            val readAt = Instant.now().toString()
            val readIds = unreadIds.toSet()
            notifications = notifications.map { item ->
                if (item.id in readIds) item.copy(readAt = readAt) else item
            }
        }.onFailure {
            errorMessage = "Some notifications could not be marked as viewed. Refresh to check again."
        }
    }

    LaunchedEffect(userId) {
        try {
            // The first list emission is the view event: mark every unread notification as read.
            repository.observeNotifications(userId).collect { incoming ->
                notifications = NotificationRules.newestFirst(incoming)
                loading = false
                errorMessage = ""
                markOpenedNotificationsRead(incoming)
            }
        } catch (_: Exception) {
            try {
                val loaded = repository.loadNotifications(userId)
                notifications = loaded
                markOpenedNotificationsRead(loaded)
                errorMessage = "Live updates are unavailable. Notifications were loaded once; use Refresh to check again."
            } catch (_: Exception) {
                errorMessage = "Your notifications could not be loaded. Check your connection and try again."
            } finally {
                loading = false
            }
        }
    }

    val unreadCount = NotificationRules.unreadCount(notifications)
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
    return DateTimeFormatter.ofPattern("MMM d · h:mm a", Locale.getDefault())
        .withZone(ZoneId.systemDefault())
        .format(instant)
}

@Composable
private fun NotificationCard(
    notification: NotificationDto,
    onOpenServicePlan: () -> Unit,
    onOpenRehearsal: () -> Unit,
    canOpenTeamChat: Boolean,
    canOpenCommunity: Boolean,
    onOpenTeamChat: () -> Unit,
    onOpenChurchAnnouncement: () -> Unit,
    onOpenLeaveRequest: () -> Unit
) {
    val unread = NotificationRules.isUnread(notification)
    UnityHubSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (unread) MaterialTheme.colorScheme.surface
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (unread) {
                        androidx.compose.foundation.layout.Box(
                            Modifier.size(7.dp).clip(androidx.compose.foundation.shape.CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                    Text(
                        NotificationRules.typeLabel(notification.notificationType),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    formatNotificationDateTime(notification.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                notification.title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (notification.message.isNotBlank()) {
                Text(
                    notification.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val hasAction = NotificationRules.hasServicePlan(notification) ||
                NotificationRules.hasRehearsal(notification) ||
                (NotificationRules.hasTeamChatMessage(notification) && canOpenTeamChat) ||
                (NotificationRules.hasChurchAnnouncement(notification) && canOpenCommunity) ||
                (NotificationRules.hasLeaveRequest(notification) && canOpenCommunity)
            if (hasAction) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (NotificationRules.hasServicePlan(notification)) {
                        TextButton(onClick = onOpenServicePlan, contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp)) {
                            Text("Service", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (NotificationRules.hasRehearsal(notification)) {
                        TextButton(onClick = onOpenRehearsal, contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp)) {
                            Text("Rehearsal", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (NotificationRules.hasTeamChatMessage(notification) && canOpenTeamChat) {
                        TextButton(onClick = onOpenTeamChat, contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp)) {
                            Text("Chat", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (NotificationRules.hasChurchAnnouncement(notification) && canOpenCommunity) {
                        TextButton(onClick = onOpenChurchAnnouncement, contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp)) {
                            Text("Announcement", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (NotificationRules.hasLeaveRequest(notification) && canOpenCommunity) {
                        TextButton(onClick = onOpenLeaveRequest, contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp)) {
                            Text("Availability", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
