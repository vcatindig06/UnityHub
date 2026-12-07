package com.unityhub.app.ui

import com.unityhub.app.ui.components.unityHubSmoothFlingBehavior

import com.unityhub.app.ui.components.UnityHubEmptyState
import com.unityhub.app.ui.components.UnityHubFeedbackTone
import com.unityhub.app.ui.components.UnityHubFilterChip
import com.unityhub.app.ui.components.UnityHubInlineFeedback
import com.unityhub.app.ui.components.UnityHubLoadingState
import com.unityhub.app.ui.components.UnityHubMetricCard
import com.unityhub.app.ui.components.UnityHubSearchField
import com.unityhub.app.ui.components.UnityHubStatusChip
import com.unityhub.app.ui.components.UnityHubSurfaceCard
import com.unityhub.app.ui.components.UnityHubSectionHeader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.unityhub.app.data.ServiceAssignmentOverviewEntry
import com.unityhub.app.data.ServiceAssignmentRepository
import com.unityhub.app.data.SupabaseClientProvider
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignmentOverviewScreen(
    organizationId: String,
    onBack: () -> Unit,
    onOpenServicePlan: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val repository = remember { ServiceAssignmentRepository(SupabaseClientProvider.client) }
    val scope = rememberCoroutineScope()
    var entries by remember { mutableStateOf<List<ServiceAssignmentOverviewEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(AssignmentResponseFilter.ALL) }
    var filterDialogOpen by rememberSaveable { mutableStateOf(false) }

    fun reload() {
        scope.launch {
            loading = true
            error = ""
            try {
                entries = repository.loadOrganizationAssignments(organizationId)
            } catch (_: Exception) {
                error = "The team assignment overview could not be loaded. Check your connection and try again."
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(organizationId) { reload() }

    val today = LocalDate.now()
    val upcomingEntries = remember(entries, today) {
        AssignmentOverviewRules.upcoming(entries, today)
    }
    val visibleEntries = remember(upcomingEntries, selectedFilter, searchQuery) {
        AssignmentOverviewRules.filter(upcomingEntries, selectedFilter, searchQuery)
    }
    val awaitingCount = upcomingEntries.count { it.assignment.responseStatus == "pending" }
    val confirmedCount = upcomingEntries.count { it.assignment.responseStatus == "confirmed" }
    val declinedCount = upcomingEntries.count { it.assignment.responseStatus == "declined" }

    PullToRefreshBox(
        isRefreshing = loading && entries.isNotEmpty(),
        onRefresh = { reload() },
        modifier = modifier.fillMaxSize()
    ) {
    LazyColumn(
        flingBehavior = unityHubSmoothFlingBehavior(),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back to service planning")
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Assignment overview",
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = { filterDialogOpen = true }) {
                    Icon(Icons.Default.FilterList, contentDescription = "Assignment filters")
                }
            }
        }

        item {
            UnityHubSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    UnityHubSectionHeader(
                        title = "Response summary",
                        supportingText = "${upcomingEntries.size} upcoming assigned roles"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AssignmentSummaryValue("Awaiting", awaitingCount, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                        AssignmentSummaryValue("Confirmed", confirmedCount, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        AssignmentSummaryValue("Can't serve", declinedCount, MaterialTheme.colorScheme.error, Modifier.weight(1f))
                    }
                }
            }
        }

        if (loading && entries.isEmpty()) {
            item {
                UnityHubLoadingState(
                    label = "Loading assignments",
                    modifier = Modifier.padding(vertical = 18.dp),
                    centered = true
                )
            }
        } else if (error.isNotBlank() && entries.isEmpty()) {
            item {
                UnityHubInlineFeedback(
                    message = error,
                    tone = UnityHubFeedbackTone.Error,
                    actionLabel = "Try again",
                    onAction = { reload() }
                )
            }
        } else if (upcomingEntries.isEmpty()) {
            item {
                UnityHubEmptyState(
                    title = "No upcoming assignments",
                    description = "New team assignments will appear here.",
                    centered = false
                )
            }
        } else if (visibleEntries.isEmpty()) {
            item {
                UnityHubEmptyState(
                    title = "No matching assignments",
                    description = "Clear the search and response filter to see all upcoming team assignments.",
                    actionLabel = "Clear filters",
                    centered = false,
                    onAction = {
                        searchQuery = ""
                        selectedFilter = AssignmentResponseFilter.ALL
                    }
                )
            }
        } else {
            items(visibleEntries, key = { it.assignment.id }) { entry ->
                AssignmentOverviewCard(
                    entry = entry,
                    onClick = { onOpenServicePlan(entry.servicePlan.id) }
                )
            }
        }

        if (error.isNotBlank() && entries.isNotEmpty()) {
            item {
                UnityHubInlineFeedback(
                    message = error,
                    tone = UnityHubFeedbackTone.Error,
                    actionLabel = "Retry",
                    onAction = { reload() }
                )
            }
        }
    }
    if (filterDialogOpen) {
        AlertDialog(
            onDismissRequest = { filterDialogOpen = false },
            title = { Text("Assignment filters") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    UnityHubSearchField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = "Search member, role or service"
                    )
                    AssignmentResponseFilter.values().forEach { filter ->
                        UnityHubFilterChip(
                            label = filter.label,
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { filterDialogOpen = false }) { Text("Done") }
            },
            dismissButton = {
                TextButton(onClick = {
                    searchQuery = ""
                    selectedFilter = AssignmentResponseFilter.ALL
                }) { Text("Clear") }
            }
        )
    }
}

}

@Composable
private fun AssignmentSummaryValue(
    label: String,
    value: Int,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    UnityHubMetricCard(
        label = label,
        value = value.toString(),
        accentColor = color,
        modifier = modifier
    )
}

@Composable
private fun AssignmentOverviewCard(
    entry: ServiceAssignmentOverviewEntry,
    onClick: () -> Unit
) {
    val responseStatus = entry.assignment.responseStatus
    val responseLabel = when (responseStatus) {
        "confirmed" -> "Confirmed"
        "declined" -> "Can't serve"
        else -> "Awaiting response"
    }
    val responseTone = when (responseStatus) {
        "confirmed" -> UnityHubFeedbackTone.Success
        "declined" -> UnityHubFeedbackTone.Error
        else -> UnityHubFeedbackTone.Warning
    }

    UnityHubSurfaceCard(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick),
        contentPadding = PaddingValues(15.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    entry.servicePlan.title,
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                UnityHubStatusChip(label = responseLabel, tone = responseTone)
            }
            Text(
                "${entry.memberDisplayName} · ${entry.assignment.roleLabel}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                assignmentDateTimeLabel(entry.servicePlan.serviceDate, entry.servicePlan.startTime),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (responseStatus == "declined" && entry.assignment.responseNote.isNotBlank()) {
                Text(
                    "Member note",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(entry.assignment.responseNote, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    }

private fun assignmentDateTimeLabel(dateValue: String?, timeValue: String?): String {
    val date = dateValue?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?: return "Date to be confirmed"
    val dateLabel = date.format(DateTimeFormatter.ofPattern("MM-dd-yyyy", Locale.US))
    val timeLabel = timeValue?.let {
        runCatching {
            LocalTime.parse(it).format(DateTimeFormatter.ofPattern("hh-mm a", Locale.US))
        }.getOrNull()
    }
    return if (timeLabel.isNullOrBlank()) dateLabel else "$dateLabel · $timeLabel"
}
