package com.unityhub.app.ui

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.unityhub.app.data.ChurchAnnouncementDto
import com.unityhub.app.data.ChurchProfileDto
import com.unityhub.app.data.ChurchServiceScheduleDto
import com.unityhub.app.data.CommunityFeatureRepository
import com.unityhub.app.data.CommunityChurchCache
import com.unityhub.app.data.CommunityChurchSnapshot
import com.unityhub.app.data.SupabaseClientProvider
import com.unityhub.app.ui.components.UnityHubEmptyState
import com.unityhub.app.ui.components.UnityHubFeedbackTone
import com.unityhub.app.ui.components.UnityHubInlineFeedback
import com.unityhub.app.ui.components.UnityHubLoadingState
import com.unityhub.app.ui.components.UnityHubSectionHeader
import com.unityhub.app.ui.components.UnityHubStatusChip
import com.unityhub.app.ui.components.UnityHubSurfaceCard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun MyChurchScreen(
    organizationId: String,
    organizationName: String,
    userId: String,
    role: String?,
    memberCount: Int,
    onOpenMembers: () -> Unit,
    onOpenServices: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val repository = remember { CommunityFeatureRepository(SupabaseClientProvider.client) }
    val churchCache = remember(context) { CommunityChurchCache(context) }
    val scope = rememberCoroutineScope()
    val canManage = role == "admin" || role == "worship_leader"

    var profile by remember(organizationId) { mutableStateOf<ChurchProfileDto?>(null) }
    var schedules by remember(organizationId) { mutableStateOf<List<ChurchServiceScheduleDto>>(emptyList()) }
    var announcements by remember(organizationId) { mutableStateOf<List<ChurchAnnouncementDto>>(emptyList()) }
    var loading by remember(organizationId) { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    fun openPublicUrl(value: String) {
        val trimmed = value.trim()
        if (trimmed.isBlank()) return
        val candidate = if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) trimmed else "https://$trimmed"
        val parsed = runCatching { Uri.parse(candidate) }.getOrNull()
        if (parsed == null ||
            (parsed.scheme != "https" && parsed.scheme != "http") ||
            parsed.host.isNullOrBlank()
        ) {
            error = "This public link is not a valid web address."
            return
        }
        runCatching { uriHandler.openUri(parsed.toString()) }
            .onFailure { error = "This link could not be opened on this device." }
    }
    var showingCachedSnapshot by remember(organizationId, userId) { mutableStateOf(false) }
    var cachedAtMillis by remember(organizationId, userId) { mutableStateOf<Long?>(null) }
    var editOpen by rememberSaveable(organizationId) { mutableStateOf(false) }
    var shortDescription by rememberSaveable(organizationId) { mutableStateOf("") }
    var bio by rememberSaveable(organizationId) { mutableStateOf("") }
    var vision by rememberSaveable(organizationId) { mutableStateOf("") }
    var mission by rememberSaveable(organizationId) { mutableStateOf("") }
    var address by rememberSaveable(organizationId) { mutableStateOf("") }
    var city by rememberSaveable(organizationId) { mutableStateOf("") }
    var region by rememberSaveable(organizationId) { mutableStateOf("") }
    var country by rememberSaveable(organizationId) { mutableStateOf("") }
    var phone by rememberSaveable(organizationId) { mutableStateOf("") }
    var email by rememberSaveable(organizationId) { mutableStateOf("") }
    var website by rememberSaveable(organizationId) { mutableStateOf("") }
    var facebook by rememberSaveable(organizationId) { mutableStateOf("") }
    var instagram by rememberSaveable(organizationId) { mutableStateOf("") }
    var youtube by rememberSaveable(organizationId) { mutableStateOf("") }

    fun beginEdit() {
        val current = profile
        shortDescription = current?.shortDescription.orEmpty()
        bio = current?.bio.orEmpty()
        vision = current?.vision.orEmpty()
        mission = current?.mission.orEmpty()
        address = current?.address.orEmpty()
        city = current?.city.orEmpty()
        region = current?.region.orEmpty()
        country = current?.country.orEmpty()
        phone = current?.phone.orEmpty()
        email = current?.publicEmail.orEmpty()
        website = current?.websiteUrl.orEmpty()
        facebook = current?.facebookUrl.orEmpty()
        instagram = current?.instagramUrl.orEmpty()
        youtube = current?.youtubeUrl.orEmpty()
        editOpen = true
    }

    fun reload() {
        scope.launch {
            loading = true
            error = ""
            if (profile == null && schedules.isEmpty() && announcements.isEmpty()) {
                churchCache.load(userId, organizationId)?.let { snapshot ->
                    profile = snapshot.profile
                    schedules = snapshot.schedules
                    announcements = snapshot.announcements
                    cachedAtMillis = snapshot.savedAtMillis
                    showingCachedSnapshot = true
                }
            }
            try {
                val freshProfile = repository.loadChurchProfile(organizationId)
                val freshSchedules = repository.loadServiceSchedules(organizationId)
                val freshAnnouncements = repository.loadAnnouncements(organizationId)
                profile = freshProfile
                schedules = freshSchedules
                announcements = freshAnnouncements
                val savedAt = System.currentTimeMillis()
                churchCache.saveScoped(
                    userId,
                    organizationId,
                    CommunityChurchSnapshot(freshProfile, freshSchedules, freshAnnouncements, savedAt)
                )
                cachedAtMillis = savedAt
                showingCachedSnapshot = false
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = if (showingCachedSnapshot) {
                    "Showing your last saved church information. Connect to refresh it."
                } else {
                    failure.message ?: "Church information could not be loaded."
                }
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(organizationId, userId) { reload() }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            UnityHubSectionHeader(
                title = "My Church",
                supportingText = "Church information and shared details."
            )
        }
        if (showingCachedSnapshot && cachedAtMillis != null) {
            item {
                Text(
                    "Offline copy · last updated " + java.text.DateFormat.getDateTimeInstance().format(java.util.Date(cachedAtMillis!!)),
                    style = MaterialTheme.typography.labelMedium,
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
                    onAction = ::reload
                )
            }
        }
        if (loading && !showingCachedSnapshot) {
            item { UnityHubLoadingState(label = "Loading church details") }
        } else {
            item {
                UnityHubSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(organizationName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            if (canManage) {
                                TextButton(onClick = ::beginEdit, enabled = !saving) {
                                    androidx.compose.material3.Icon(Icons.Default.Edit, contentDescription = null)
                                    Text("Edit")
                                }
                            }
                        }
                        if (!profile?.shortDescription.isNullOrBlank()) {
                            Text(profile!!.shortDescription, style = MaterialTheme.typography.bodyMedium)
                        } else if (profile == null) {
                            Text(
                                "Your church profile has not been set up yet.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (canManage) OutlinedButton(onClick = ::beginEdit) { Text("Set up church profile") }
                        }
                        if (!profile?.bio.isNullOrBlank()) Text(profile!!.bio, style = MaterialTheme.typography.bodySmall)
                        if (!profile?.vision.isNullOrBlank()) {
                            Text("Vision", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(profile!!.vision, style = MaterialTheme.typography.bodySmall)
                        }
                        if (!profile?.mission.isNullOrBlank()) {
                            Text("Mission", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(profile!!.mission, style = MaterialTheme.typography.bodySmall)
                        }
                        val location = listOf(profile?.address, profile?.city, profile?.region, profile?.country)
                            .mapNotNull { it?.trim()?.takeIf(String::isNotBlank) }
                            .joinToString(", ")
                        if (location.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                androidx.compose.material3.Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(location, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                TextButton(
                                    onClick = {
                                        openPublicUrl("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(location))
                                    }
                                ) { Text("Map") }
                            }
                        }
                        profile?.phone?.takeIf(String::isNotBlank)?.let {
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                androidx.compose.material3.Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(it, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        profile?.publicEmail?.takeIf(String::isNotBlank)?.let {
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                androidx.compose.material3.Icon(Icons.Default.MailOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(it, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        profile?.websiteUrl?.takeIf(String::isNotBlank)?.let {
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                androidx.compose.material3.Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                TextButton(onClick = { openPublicUrl(it) }) { Text("Website") }
                            }
                        }
                        val socialLinks = listOf(
                            "Facebook" to profile?.facebookUrl,
                            "Instagram" to profile?.instagramUrl,
                            "YouTube" to profile?.youtubeUrl
                        ).filter { !it.second.isNullOrBlank() }
                        if (socialLinks.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                socialLinks.forEach { (label, url) ->
                                    TextButton(onClick = { url?.let(::openPublicUrl) }) {
                                        Text(label)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                UnityHubSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        UnityHubSectionHeader(title = "Service schedule", actionLabel = "Services", onAction = onOpenServices)
                        if (schedules.isEmpty()) {
                            UnityHubEmptyState(
                                title = "No regular service schedule",
                                description = if (canManage) {
                                    "A leader can add regular service days and times when the church schedule is ready."
                                } else {
                                    "Regular service times will appear here when configured."
                                },
                                centered = false
                            )
                        } else {
                            schedules.forEach { schedule ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(schedule.title, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        buildString {
                                            append(dayName(schedule.dayOfWeek))
                                            append(" · ")
                                            append(formatChurchTime(schedule.startTime))
                                            schedule.endTime?.let { append("–" + formatChurchTime(it)) }
                                            append(" · ")
                                            append(schedule.timeZone)
                                        },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (schedule.venue.isNotBlank()) {
                                        Text(schedule.venue, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                UnityHubSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        UnityHubSectionHeader(title = "Members", actionLabel = "View all", onAction = onOpenMembers)
                        Text("$memberCount people in this church workspace", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                UnityHubSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        UnityHubSectionHeader(title = "Announcements")
                        if (announcements.isEmpty()) {
                            UnityHubEmptyState(
                                title = "No current announcements",
                                description = "Published church announcements will appear here.",
                                centered = false
                            )
                        } else {
                            announcements.forEach { announcement ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(announcement.title, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                                        if (announcement.isPinned) UnityHubStatusChip(label = "Pinned", tone = UnityHubFeedbackTone.Warning)
                                    }
                                    Text(announcement.body, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        announcement.publishAt ?: announcement.createdAt,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (editOpen) {
        AlertDialog(
            onDismissRequest = { if (!saving) editOpen = false },
            title = { Text("Church profile") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Public details that members can see. Keep the short description under 280 characters.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ChurchEditField("Short description", shortDescription, { shortDescription = it }, 280)
                    ChurchEditField("About the church", bio, { bio = it }, 3_000, minLines = 3)
                    ChurchEditField("Vision", vision, { vision = it }, 1_000)
                    ChurchEditField("Mission", mission, { mission = it }, 1_000)
                    ChurchEditField("Address", address, { address = it }, 250)
                    ChurchEditField("City", city, { city = it }, 100)
                    ChurchEditField("Region", region, { region = it }, 100)
                    ChurchEditField("Country", country, { country = it }, 80)
                    ChurchEditField("Public phone", phone, { phone = it }, 40)
                    ChurchEditField("Public email", email, { email = it }, 160)
                    ChurchEditField("Website URL", website, { website = it }, 300)
                    ChurchEditField("Facebook URL", facebook, { facebook = it }, 300)
                    ChurchEditField("Instagram URL", instagram, { instagram = it }, 300)
                    ChurchEditField("YouTube URL", youtube, { youtube = it }, 300)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            saving = true
                            error = ""
                            try {
                                repository.saveChurchProfile(
                                    current = profile,
                                    organizationId = organizationId,
                                    userId = userId,
                                    shortDescription = shortDescription,
                                    bio = bio,
                                    vision = vision,
                                    mission = mission,
                                    address = address,
                                    city = city,
                                    region = region,
                                    country = country,
                                    phone = phone,
                                    email = email,
                                    website = website,
                                    facebook = facebook,
                                    instagram = instagram,
                                    youtube = youtube
                                )
                                editOpen = false
                                reload()
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (failure: Exception) {
                                error = failure.message ?: "Church profile could not be saved."
                            } finally {
                                saving = false
                            }
                        }
                    },
                    enabled = !saving && shortDescription.length <= 280 && bio.length <= 3_000
                ) {
                    if (saving) CircularProgressIndicator(Modifier.height(18.dp)) else Text("Save")
                }
            },
            dismissButton = { TextButton(onClick = { editOpen = false }, enabled = !saving) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ChurchEditField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    maxLength: Int,
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.take(maxLength)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        minLines = minLines,
        maxLines = if (minLines > 1) 5 else 1,
        supportingText = { Text(value.length.toString() + "/" + maxLength) }
    )
}

private fun dayName(dayOfWeek: Int): String =
    runCatching { DayOfWeek.of(dayOfWeek).getDisplayName(java.time.format.TextStyle.FULL, Locale.getDefault()) }
        .getOrDefault("Day $dayOfWeek")

private fun formatChurchTime(value: String): String =
    runCatching {
        java.time.LocalTime.parse(value).format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
    }.getOrDefault(value)
