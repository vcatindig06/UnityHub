package com.unityhub.app.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.unityhub.app.data.ChurchEventDto
import com.unityhub.app.data.CommunityFeatureRepository
import com.unityhub.app.data.CommunityEventsCache
import com.unityhub.app.data.CommunityEventsSnapshot
import com.unityhub.app.data.SupabaseClientProvider
import com.unityhub.app.data.TeamAccessRules
import com.unityhub.app.ui.components.UnityHubEmptyState
import com.unityhub.app.ui.components.UnityHubFeedbackTone
import com.unityhub.app.ui.components.UnityHubInlineFeedback
import com.unityhub.app.ui.components.UnityHubLoadingState
import com.unityhub.app.ui.components.UnityHubSectionHeader
import com.unityhub.app.ui.components.UnityHubStatusChip
import com.unityhub.app.ui.components.UnityHubSurfaceCard
import com.unityhub.app.ui.components.UnityHubSearchField
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ChurchEventsScreen(
    organizationId: String,
    userId: String,
    role: String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { CommunityFeatureRepository(SupabaseClientProvider.client) }
    val eventsCache = remember(context) { CommunityEventsCache(context) }
    val zone = remember { ZoneId.systemDefault() }
    val canManage = role == "admin" || role == "worship_leader"
    val canRespond = TeamAccessRules.canParticipate(role)

    var events by remember(organizationId, userId) { mutableStateOf<List<ChurchEventDto>>(emptyList()) }
    val myRsvps = remember(organizationId, userId) { mutableStateMapOf<String, String>() }
    var loading by remember(organizationId, userId) { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var showingCachedEvents by remember(organizationId, userId) { mutableStateOf(false) }
    var cachedEventsAtMillis by remember(organizationId, userId) { mutableStateOf<Long?>(null) }
    var filter by rememberSaveable { mutableStateOf("upcoming") }
    var eventSearch by rememberSaveable(organizationId) { mutableStateOf("") }
    var categoryFilter by rememberSaveable(organizationId) { mutableStateOf<String?>(null) }
    var eventDateFrom by rememberSaveable(organizationId) { mutableStateOf<String?>(null) }
    var eventDateTo by rememberSaveable(organizationId) { mutableStateOf<String?>(null) }
    var createDialogOpen by rememberSaveable { mutableStateOf(false) }

    var title by rememberSaveable { mutableStateOf("") }
    var summary by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Church") }
    var startDate by rememberSaveable { mutableStateOf(LocalDate.now().plusDays(7)) }
    var endDate by rememberSaveable { mutableStateOf(LocalDate.now().plusDays(7)) }
    var startTime by rememberSaveable { mutableStateOf("09:00") }
    var endTime by rememberSaveable { mutableStateOf("12:00") }
    var venue by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var meetingUrl by rememberSaveable { mutableStateOf("") }
    var audience by rememberSaveable { mutableStateOf("organization") }

    fun reload() {
        scope.launch {
            loading = true
            error = ""
            if (events.isEmpty() && !showingCachedEvents) {
                eventsCache.load(userId, organizationId)?.let { snapshot ->
                    events = snapshot.events
                    cachedEventsAtMillis = snapshot.savedAtMillis
                    showingCachedEvents = true
                }
            }
            try {
                val loadedEvents = repository.loadEvents(organizationId)
                val loadedRsvps = repository.loadMyEventRsvps(organizationId, userId)
                events = loadedEvents
                val savedAt = System.currentTimeMillis()
                eventsCache.saveScoped(
                    userId,
                    organizationId,
                    CommunityEventsSnapshot(loadedEvents, savedAt)
                )
                cachedEventsAtMillis = savedAt
                showingCachedEvents = false
                myRsvps.clear()
                loadedRsvps.forEach { myRsvps[it.eventId] = it.response }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = if (showingCachedEvents) {
                    "Showing saved church events. Connect to refresh the list."
                } else {
                    failure.message ?: "Events could not be loaded. Check your connection and retry."
                }
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(organizationId, userId) { reload() }

    fun pickDate(initial: LocalDate, onChosen: (LocalDate) -> Unit) {
        DatePickerDialog(
            context,
            { _, year, month, day -> onChosen(LocalDate.of(year, month + 1, day)) },
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth
        ).show()
    }

    fun toInstant(date: LocalDate, time: String): String {
        val parsed = LocalTime.parse(time)
        return date.atTime(parsed).atZone(zone).toInstant().toString()
    }

    fun saveEvent() {
        if (title.trim().isEmpty()) {
            error = "Enter an event title."
            return
        }
        if (endDate.isBefore(startDate) || (endDate == startDate &&
                runCatching { LocalTime.parse(endTime).isAfter(LocalTime.parse(startTime)) }.getOrDefault(false).not()
            )
        ) {
            error = "Choose an end date and time after the start."
            return
        }
        scope.launch {
            saving = true
            error = ""
            try {
                repository.createEvent(
                    organizationId = organizationId,
                    userId = userId,
                    title = title,
                    summary = summary,
                    description = description,
                    category = category,
                    startsAt = toInstant(startDate, startTime),
                    endsAt = toInstant(endDate, endTime),
                    timeZone = zone.id,
                    venue = venue,
                    address = address,
                    meetingUrl = meetingUrl,
                    audience = audience
                )
                createDialogOpen = false
                title = ""
                summary = ""
                description = ""
                reload()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = failure.message ?: "Event draft could not be saved."
            } finally {
                saving = false
            }
        }
    }

    fun changeStatus(event: ChurchEventDto, status: String) {
        scope.launch {
            saving = true
            error = ""
            try {
                repository.updateEventStatus(organizationId, event.id, status)
                reload()
            } catch (failure: Exception) {
                error = failure.message ?: "Event status could not be updated."
            } finally {
                saving = false
            }
        }
    }

    fun saveRsvp(event: ChurchEventDto, response: String) {
        scope.launch {
            saving = true
            error = ""
            try {
                repository.saveEventRsvp(organizationId, event.id, userId, response)
                myRsvps[event.id] = response
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                // A network interruption can happen after the server committed the RSVP.
                // Re-read this user's row before telling them the action failed.
                val confirmedResponse = try {
                    repository.loadMyEventRsvps(organizationId, userId)
                        .firstOrNull { it.eventId == event.id }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
                if (confirmedResponse?.response == response) {
                    myRsvps[event.id] = response
                    error = "Your response was saved and has been checked with the server."
                } else {
                    error = failure.message ?: "Your RSVP could not be confirmed. Your previous response is unchanged."
                }
            } finally {
                saving = false
            }
        }
    }

    val today = LocalDate.now(zone)
    val eventDateFromValue = eventDateFrom?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val eventDateToValue = eventDateTo?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val eventCategories = remember(events) {
        events.map { it.category.trim() }.filter(String::isNotBlank).distinct().sorted()
    }
    val filtered = events.filter { event ->
        val day = runCatching { java.time.Instant.parse(event.startsAt).atZone(zone).toLocalDate() }.getOrNull()
        val matchesStatus = when (filter) {
            "past" -> day != null && day.isBefore(today)
            "draft" -> canManage && event.status == "draft"
            "cancelled" -> event.status == "cancelled"
            else -> day == null || !day.isBefore(today) && event.status == "published"
        }
        val query = eventSearch.trim().lowercase(Locale.ROOT)
        val searchableText = listOf(event.title, event.summary, event.description, event.category, event.venue, event.address)
            .joinToString(" ").lowercase(Locale.ROOT)
        val matchesDateRange = if (eventDateFromValue == null && eventDateToValue == null) {
            true
        } else {
            day != null &&
                (eventDateFromValue == null || !day.isBefore(eventDateFromValue)) &&
                (eventDateToValue == null || !day.isAfter(eventDateToValue))
        }
        matchesStatus &&
            matchesDateRange &&
            (query.isBlank() || searchableText.contains(query)) &&
            (categoryFilter == null || event.category.equals(categoryFilter, ignoreCase = true))
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            UnityHubSectionHeader(
                title = "Events",
                supportingText = "Discover church events and manage your responses.",
                actionLabel = if (canManage) "Create" else null,
                onAction = { createDialogOpen = true }
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("upcoming", "past", "cancelled").forEach { key ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(key.replaceFirstChar(Char::uppercase)) }
                    )
                }
                if (canManage) {
                    FilterChip(selected = filter == "draft", onClick = { filter = "draft" }, label = { Text("Drafts") })
                }
            }
        }
        item {
            UnityHubSearchField(
                value = eventSearch,
                onValueChange = { eventSearch = it },
                label = "Search events"
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = categoryFilter == null,
                    onClick = { categoryFilter = null },
                    label = { Text("All categories") }
                )
                eventCategories.forEach { category ->
                    FilterChip(
                        selected = categoryFilter == category,
                        onClick = { categoryFilter = if (categoryFilter == category) null else category },
                        label = { Text(category) }
                    )
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            pickDate(eventDateFromValue ?: today) { chosen ->
                                eventDateFrom = chosen.toString()
                                if (eventDateToValue?.isBefore(chosen) == true) eventDateTo = null
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(eventDateFromValue?.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())) ?: "From date")
                    }
                    OutlinedButton(
                        onClick = {
                            pickDate(eventDateToValue ?: eventDateFromValue ?: today) { chosen ->
                                eventDateTo = chosen.toString()
                                if (eventDateFromValue?.isAfter(chosen) == true) eventDateFrom = null
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(eventDateToValue?.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())) ?: "To date")
                    }
                }
                if (eventDateFromValue != null || eventDateToValue != null) {
                    TextButton(onClick = { eventDateFrom = null; eventDateTo = null }) {
                        Text("Clear date range")
                    }
                }
            }
        }
        if (showingCachedEvents && cachedEventsAtMillis != null) {
            item {
                Text(
                    "Offline copy · last updated " + java.text.DateFormat.getDateTimeInstance()
                        .format(java.util.Date(cachedEventsAtMillis!!)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (error.isNotBlank()) {
            item {
                UnityHubInlineFeedback(
                    message = error,
                    tone = if (error.startsWith("Your response was saved")) UnityHubFeedbackTone.Success else UnityHubFeedbackTone.Error,
                    actionLabel = "Retry",
                    onAction = ::reload
                )
            }
        }
        if (loading && !showingCachedEvents) {
            item { UnityHubLoadingState(label = "Loading events") }
        } else if (filtered.isEmpty()) {
            item {
                UnityHubEmptyState(
                    title = "No " + filter + " events",
                    description = if (canManage && filter == "draft") {
                        "Event drafts you create will appear here before publication."
                    } else {
                        "Published church events will appear here when they are available."
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { event ->
                UnityHubSurfaceCard(contentPadding = PaddingValues(15.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(event.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(event.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            UnityHubStatusChip(
                                label = event.status.replaceFirstChar(Char::uppercase),
                                tone = when (event.status) {
                                    "published" -> UnityHubFeedbackTone.Success
                                    "completed" -> UnityHubFeedbackTone.Warning
                                    "cancelled", "archived" -> UnityHubFeedbackTone.Error
                                    else -> UnityHubFeedbackTone.Neutral
                                }
                            )
                        }
                        Text(
                            formatEventDate(event.startsAt, zone, event.timeZone),
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (event.venue.isNotBlank()) Text(event.venue, style = MaterialTheme.typography.bodySmall)
                        if (event.address.isNotBlank()) Text(event.address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (event.summary.isNotBlank()) Text(event.summary, style = MaterialTheme.typography.bodySmall)
                        if (event.description.isNotBlank()) Text(event.description, style = MaterialTheme.typography.bodySmall)
                        if (event.meetingUrl.isNotBlank()) Text(event.meetingUrl, style = MaterialTheme.typography.labelSmall)
                        if (event.status == "published" && canRespond) {
                            Text("Your response", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf("going", "maybe", "not_going").forEach { response ->
                                    FilterChip(
                                        selected = myRsvps[event.id] == response,
                                        onClick = { saveRsvp(event, response) },
                                        enabled = !saving,
                                        label = { Text(response.replace("_", " ").replaceFirstChar(Char::uppercase)) }
                                    )
                                }
                            }
                        }
                        if (canManage) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (event.status == "draft") {
                                    TextButton(onClick = { changeStatus(event, "published") }, enabled = !saving) { Text("Publish") }
                                } else if (event.status == "published") {
                                    TextButton(onClick = { changeStatus(event, "cancelled") }, enabled = !saving) { Text("Cancel event") }
                                } else if (event.status == "cancelled") {
                                    TextButton(onClick = { changeStatus(event, "published") }, enabled = !saving) { Text("Republish") }
                                }
                                TextButton(onClick = { changeStatus(event, "archived") }, enabled = !saving) { Text("Archive") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (createDialogOpen) {
        AlertDialog(
            onDismissRequest = { if (!saving) createDialogOpen = false },
            title = { Text("Create event draft") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("New events are saved as drafts. Publish when the details are ready.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(title, { title = it.take(180) }, label = { Text("Event title *") }, singleLine = true)
                    OutlinedTextField(category, { category = it.take(80) }, label = { Text("Category") }, singleLine = true)
                    OutlinedTextField(summary, { summary = it.take(280) }, label = { Text("Short summary") }, minLines = 2, maxLines = 3)
                    OutlinedTextField(description, { description = it.take(8_000) }, label = { Text("Description") }, minLines = 3, maxLines = 6)
                    OutlinedButton(onClick = { pickDate(startDate) { startDate = it; if (endDate.isBefore(it)) endDate = it } }, modifier = Modifier.fillMaxWidth()) {
                        Text("Start date · " + startDate)
                    }
                    OutlinedTextField(startTime, { startTime = it }, label = { Text("Start time (HH:mm)") }, singleLine = true)
                    OutlinedButton(onClick = { pickDate(endDate) { endDate = it } }, modifier = Modifier.fillMaxWidth()) {
                        Text("End date · " + endDate)
                    }
                    OutlinedTextField(endTime, { endTime = it }, label = { Text("End time (HH:mm)") }, singleLine = true)
                    OutlinedTextField(venue, { venue = it.take(250) }, label = { Text("Venue") }, singleLine = true)
                    OutlinedTextField(address, { address = it.take(400) }, label = { Text("Address") }, singleLine = true)
                    OutlinedTextField(meetingUrl, { meetingUrl = it.take(500) }, label = { Text("Online meeting URL") }, singleLine = true)
                    Text("Audience", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = audience == "organization", onClick = { audience = "organization" }, label = { Text("Everyone") })
                        FilterChip(selected = audience == "leaders", onClick = { audience = "leaders" }, label = { Text("Leaders") })
                    }
                }
            },
            confirmButton = { Button(onClick = ::saveEvent, enabled = !saving && title.isNotBlank()) { Text(if (saving) "Saving…" else "Save draft") } },
            dismissButton = { TextButton(onClick = { createDialogOpen = false }, enabled = !saving) { Text("Close") } }
        )
    }
}

private fun formatEventDate(value: String, zone: ZoneId, displayTimeZone: String): String =
    runCatching {
        java.time.Instant.parse(value).atZone(zone)
            .format(DateTimeFormatter.ofPattern("EEE, MMM d · h:mm a", Locale.getDefault())) +
            " · " + displayTimeZone
    }.getOrDefault(value)
