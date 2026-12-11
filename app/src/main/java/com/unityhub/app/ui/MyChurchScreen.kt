package com.unityhub.app.ui

import com.unityhub.app.ui.components.unityHubSmoothFlingBehavior

import android.app.DatePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import coil.compose.AsyncImage
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.unityhub.app.data.AccountRepository
import com.unityhub.app.data.ChurchAnnouncementDto
import com.unityhub.app.data.ChurchAnnouncementExpiryRules
import com.unityhub.app.data.ChurchContactDto
import com.unityhub.app.data.ServiceAssignmentRepository
import com.unityhub.app.data.TeamManagementRepository
import com.unityhub.app.data.TeamDirectoryRules
import com.unityhub.app.data.MemberMinistryPositionDto
import com.unityhub.app.data.MinistryPositionDto
import com.unityhub.app.data.ServiceMemberOption
import com.unityhub.app.data.CommunityAssetRepository
import com.unityhub.app.data.ChurchProfileDto
import com.unityhub.app.data.ChurchServiceScheduleDto
import com.unityhub.app.data.CommunityFeatureRepository
import com.unityhub.app.data.CommunityChurchCache
import com.unityhub.app.data.CommunityMutationCacheInvalidator
import com.unityhub.app.data.CommunityChurchSnapshot
import com.unityhub.app.data.SupabaseClientProvider
import com.unityhub.app.ui.components.UnityHubAvatar
import com.unityhub.app.ui.components.UnityHubEmptyState
import com.unityhub.app.ui.components.UnityHubFeedbackTone
import com.unityhub.app.ui.components.UnityHubInlineFeedback
import com.unityhub.app.ui.components.UnityHubLoadingState
import com.unityhub.app.ui.components.UnityHubSectionHeader
import com.unityhub.app.ui.components.UnityHubStatusChip
import com.unityhub.app.ui.components.UnityHubSurfaceCard
import com.unityhub.app.ui.components.UnityHubUndoRedoBar
import com.unityhub.app.ui.UndoRedoController
import com.unityhub.app.ui.UndoRedoMutation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyChurchScreen(
    organizationId: String,
    organizationName: String,
    userId: String,
    role: String?,
    memberCount: Int,
    openAnnouncementId: String? = null,
    onOpenMembers: () -> Unit,
    onOpenServices: () -> Unit,
    onOpenEvents: () -> Unit = {},
    onOpenFiles: () -> Unit = {},
    onOpenMember: (ServiceMemberOption) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accountRepository = remember { AccountRepository(SupabaseClientProvider.client) }
    val teamRepository = remember { ServiceAssignmentRepository(SupabaseClientProvider.client) }
    val managementRepository = remember { TeamManagementRepository(SupabaseClientProvider.client) }
    val churchCache = remember(context) { CommunityChurchCache(context) }
    val mutationCacheInvalidator = remember(churchCache) {
        CommunityMutationCacheInvalidator(
            invalidateChurchSnapshots = churchCache::invalidateOrganization
        )
    }
    val assetRepository = remember(mutationCacheInvalidator) {
        CommunityAssetRepository(SupabaseClientProvider.client, mutationCacheInvalidator)
    }
    val repository = remember(mutationCacheInvalidator) {
        CommunityFeatureRepository(SupabaseClientProvider.client, mutationCacheInvalidator)
    }
    val scope = rememberCoroutineScope()
    val canManage = role == "admin" || role == "worship_leader"
    val undoRedo = remember(organizationId, userId) { UndoRedoController() }
    var profile by remember(organizationId) { mutableStateOf<ChurchProfileDto?>(null) }
    var schedules by remember(organizationId) { mutableStateOf<List<ChurchServiceScheduleDto>>(emptyList()) }
    var announcements by remember(organizationId) { mutableStateOf<List<ChurchAnnouncementDto>>(emptyList()) }
    var readAnnouncementIds by remember(organizationId, userId) {
        mutableStateOf<Set<String>>(emptySet())
    }
    var announcementReadStateAvailable by remember(organizationId, userId) {
        mutableStateOf(false)
    }
    var markingAnnouncementReadIds by remember(organizationId, userId) {
        mutableStateOf<Set<String>>(emptySet())
    }
    var announcementReadError by remember(organizationId, userId) { mutableStateOf("") }
    var contacts by remember(organizationId) { mutableStateOf<List<ChurchContactDto>>(emptyList()) }
    var members by remember(organizationId) { mutableStateOf<List<ServiceMemberOption>>(emptyList()) }
    var ministryPositions by remember(organizationId) { mutableStateOf<List<MinistryPositionDto>>(emptyList()) }
    var memberMinistryAssignments by remember(organizationId) { mutableStateOf<List<MemberMinistryPositionDto>>(emptyList()) }
    var loading by remember(organizationId) { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    fun launchChurchAction(target: ChurchExternalAction) {
        try {
            context.startActivity(Intent(target.intentAction, Uri.parse(target.uri)))
        } catch (_: ActivityNotFoundException) {
            error = "No app is available to " + target.label.lowercase() + " this church detail."
        } catch (_: Exception) {
            error = "Could not open this church detail. Check the saved value and try again."
        }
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
    var memberSearch by rememberSaveable(organizationId) { mutableStateOf("") }
    var memberRoleFilter by rememberSaveable(organizationId) { mutableStateOf("all") }
    var memberMinistryFilter by rememberSaveable(organizationId) { mutableStateOf("") }
    var memberFiltersDialogOpen by rememberSaveable(organizationId) { mutableStateOf(false) }
    var contactDialogOpen by rememberSaveable(organizationId) { mutableStateOf(false) }
    var editingContact by remember { mutableStateOf<ChurchContactDto?>(null) }
    var contactName by rememberSaveable { mutableStateOf("") }
    var contactRole by rememberSaveable { mutableStateOf("") }
    var contactType by rememberSaveable { mutableStateOf("email") }
    var contactValue by rememberSaveable { mutableStateOf("") }
    var contactVisibility by rememberSaveable { mutableStateOf("members") }
    var scheduleDialogOpen by rememberSaveable(organizationId) { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<ChurchServiceScheduleDto?>(null) }
    var scheduleTitle by rememberSaveable { mutableStateOf("Sunday Worship") }
    var scheduleType by rememberSaveable { mutableStateOf("Sunday service") }
    var scheduleDay by rememberSaveable { mutableStateOf("7") }
    var scheduleStart by rememberSaveable { mutableStateOf("10:00") }
    var scheduleEnd by rememberSaveable { mutableStateOf("12:00") }
    var scheduleZone by rememberSaveable { mutableStateOf(java.time.ZoneId.systemDefault().id) }
    var scheduleVenue by rememberSaveable { mutableStateOf("") }
    var announcementDialogOpen by rememberSaveable(organizationId) { mutableStateOf(false) }
    var editingAnnouncement by remember { mutableStateOf<ChurchAnnouncementDto?>(null) }
    var announcementTitle by rememberSaveable { mutableStateOf("") }
    var announcementBody by rememberSaveable { mutableStateOf("") }
    var announcementAudience by rememberSaveable { mutableStateOf("organization") }
    var announcementStatus by rememberSaveable { mutableStateOf("published") }
    var announcementPinned by rememberSaveable { mutableStateOf(false) }
    var announcementExpiryDate by rememberSaveable(organizationId) { mutableStateOf<String?>(null) }
    var announcementAttachmentPath by rememberSaveable { mutableStateOf<String?>(null) }
    var announcementPublicationFilter by rememberSaveable(organizationId, userId) {
        mutableStateOf("all")
    }
    var announcementReadFilter by rememberSaveable(organizationId, userId) {
        mutableStateOf("all")
    }
    var pendingImageTarget by remember { mutableStateOf("") }
    var uploadingMedia by remember { mutableStateOf(false) }
    var logoUrl by remember(organizationId) { mutableStateOf<String?>(null) }
    var coverUrl by remember(organizationId) { mutableStateOf<String?>(null) }
    val assignedPositionsByMember = remember(memberMinistryAssignments, ministryPositions) {
        val positionsById = ministryPositions.associateBy { it.id }
        memberMinistryAssignments
            .groupBy { it.memberId }
            .mapValues { (_, assignments) ->
                assignments.mapNotNull { positionsById[it.positionId]?.name }
                    .distinct()
                    .sortedBy { it.lowercase() }
            }
    }

    val churchImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val target = pendingImageTarget
        if (uri != null && target in setOf("logo", "cover")) {
            scope.launch {
                uploadingMedia = true
                error = ""
                try {
                    val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            val output = ByteArrayOutputStream()
                            val buffer = ByteArray(16 * 1024)
                            var total = 0
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= CommunityAssetRepository.MAX_ASSET_BYTES) {
                                    "Choose an image smaller than 10 MB."
                                }
                                output.write(buffer, 0, count)
                            }
                            output.toByteArray()
                        } ?: error("The selected image could not be opened.")
                    }
                    val path = assetRepository.uploadChurchImage(
                        organizationId, target, uri.lastPathSegment.orEmpty(), mime, bytes
                    )
                    assetRepository.updateChurchImagePath(organizationId, userId, target, path)
                    profile = repository.loadChurchProfile(organizationId)
                    schedules = repository.loadServiceSchedules(organizationId)
                    announcements = repository.loadAnnouncements(organizationId, includeDrafts = canManage)
                    contacts = repository.loadChurchContacts(organizationId)
                    members = teamRepository.loadTeamMembers(organizationId)
                    ministryPositions = managementRepository.loadMinistryPositions(organizationId)
                    memberMinistryAssignments = managementRepository.loadMemberPositions(organizationId)
                    showingCachedSnapshot = false
                    cachedAtMillis = System.currentTimeMillis()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    error = failure.message ?: "The church image could not be uploaded."
                } finally {
                    uploadingMedia = false
                }
            }
        }
    }

    val announcementAttachmentPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                uploadingMedia = true
                error = ""
                try {
                    val mime = context.contentResolver.getType(uri) ?: "application/pdf"
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            val output = ByteArrayOutputStream()
                            val buffer = ByteArray(16 * 1024)
                            var total = 0
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= CommunityAssetRepository.MAX_ASSET_BYTES) {
                                    "Choose an attachment smaller than 10 MB."
                                }
                                output.write(buffer, 0, count)
                            }
                            output.toByteArray()
                        } ?: error("The selected attachment could not be opened.")
                    }
                    announcementAttachmentPath = assetRepository.uploadAnnouncementAttachment(
                        organizationId, editingAnnouncement?.id ?: "drafts",
                        uri.lastPathSegment.orEmpty(), mime, bytes
                    )
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    error = failure.message ?: "The announcement attachment could not be uploaded."
                } finally {
                    uploadingMedia = false
                }
            }
        }
    }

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
                val freshAnnouncements = repository.loadAnnouncements(organizationId, includeDrafts = canManage)
                val freshAnnouncementReadIds = try {
                    repository.loadReadAnnouncementIds(organizationId, userId)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
                val freshContacts = repository.loadChurchContacts(organizationId)
                val freshMembers = teamRepository.loadTeamMembers(organizationId)
                val freshMinistryPositions = managementRepository.loadMinistryPositions(organizationId)
                val freshMemberAssignments = managementRepository.loadMemberPositions(organizationId)
                profile = freshProfile
                schedules = freshSchedules
                announcements = freshAnnouncements
                announcementReadStateAvailable = freshAnnouncementReadIds != null
                if (freshAnnouncementReadIds != null) {
                    readAnnouncementIds = freshAnnouncementReadIds
                    announcementReadError = ""
                } else {
                    announcementReadFilter = "all"
                    announcementReadError = "Personal read status is unavailable. Reconnect to refresh it."
                }
                contacts = freshContacts
                members = freshMembers
                ministryPositions = freshMinistryPositions
                memberMinistryAssignments = freshMemberAssignments
                val savedAt = System.currentTimeMillis()
                churchCache.saveScoped(
                    userId,
                    organizationId,
                    CommunityChurchSnapshot(freshProfile, freshSchedules.filter { it.isActive }, freshAnnouncements.filter { it.status == "published" && it.audience == "organization" }, savedAt)
                )
                cachedAtMillis = savedAt
                showingCachedSnapshot = false

                val openedAnnouncement = openAnnouncementId?.let { targetId ->
                    freshAnnouncements.firstOrNull {
                        it.id == targetId && it.status == "published"
                    }
                }
                if (
                    openedAnnouncement != null &&
                    freshAnnouncementReadIds != null &&
                    openedAnnouncement.id !in freshAnnouncementReadIds
                ) {
                    try {
                        repository.markAnnouncementRead(
                            organizationId = organizationId,
                            announcementId = openedAnnouncement.id,
                            userId = userId
                        )
                        readAnnouncementIds = readAnnouncementIds + openedAnnouncement.id
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        announcementReadError = "This announcement could not be marked as read."
                    }
                }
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

    LaunchedEffect(organizationId, userId, openAnnouncementId) { reload() }

    LaunchedEffect(profile?.logoPath, profile?.coverPath, organizationId) {
        logoUrl = profile?.logoPath?.let { runCatching { assetRepository.createSignedUrl(organizationId, it) }.getOrNull() }
        coverUrl = profile?.coverPath?.let { runCatching { assetRepository.createSignedUrl(organizationId, it) }.getOrNull() }
    }

    fun beginContactEdit(contact: ChurchContactDto? = null) {
        error = ""
        editingContact = contact
        contactName = contact?.fullName.orEmpty()
        contactRole = contact?.roleLabel.orEmpty()
        contactType = contact?.contactType ?: "email"
        contactValue = contact?.contactValue.orEmpty()
        contactVisibility = contact?.visibility ?: "members"
        contactDialogOpen = true
    }

    fun beginScheduleEdit(schedule: ChurchServiceScheduleDto? = null) {
        error = ""
        editingSchedule = schedule
        scheduleTitle = schedule?.title ?: "Sunday Worship"
        scheduleType = schedule?.serviceType ?: "Sunday service"
        scheduleDay = (schedule?.dayOfWeek ?: 7).toString()
        scheduleStart = schedule?.startTime?.take(5) ?: "10:00"
        scheduleEnd = schedule?.endTime?.take(5) ?: "12:00"
        scheduleZone = schedule?.timeZone ?: java.time.ZoneId.systemDefault().id
        scheduleVenue = schedule?.venue.orEmpty()
        scheduleDialogOpen = true
    }

    fun beginAnnouncementEdit(announcement: ChurchAnnouncementDto? = null) {
        editingAnnouncement = announcement
        announcementTitle = announcement?.title.orEmpty()
        announcementBody = announcement?.body.orEmpty()
        announcementAudience = announcement?.audience ?: "organization"
        announcementStatus = announcement?.status ?: "published"
        announcementPinned = announcement?.isPinned ?: false
        announcementExpiryDate = ChurchAnnouncementExpiryRules.dateForExpiry(
            announcement?.expiresAt, ZoneId.systemDefault()
        )?.toString()
        announcementAttachmentPath = announcement?.attachmentPath
        announcementDialogOpen = true
    }

    fun markAnnouncementAsRead(announcement: ChurchAnnouncementDto) {
        if (
            !announcementReadStateAvailable ||
            announcement.status != "published" ||
            announcement.id in readAnnouncementIds ||
            announcement.id in markingAnnouncementReadIds
        ) return

        markingAnnouncementReadIds = markingAnnouncementReadIds + announcement.id
        scope.launch {
            try {
                repository.markAnnouncementRead(
                    organizationId = organizationId,
                    announcementId = announcement.id,
                    userId = userId
                )
                readAnnouncementIds = readAnnouncementIds + announcement.id
                announcementReadError = ""
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                announcementReadError = "Read status could not be saved. Try again."
            } finally {
                markingAnnouncementReadIds = markingAnnouncementReadIds - announcement.id
            }
        }
    }

    suspend fun persistAnnouncementSnapshot(
        snapshot: ChurchAnnouncementDto,
        expectedCurrent: ChurchAnnouncementDto
    ) {
        val latest = repository.loadAnnouncements(
            organizationId = organizationId,
            includeDrafts = true
        ).firstOrNull { it.id == snapshot.id }
        check(latest == expectedCurrent) {
            "This announcement changed elsewhere. Refresh it before undoing or redoing this edit."
        }
        repository.saveAnnouncement(
            organizationId = organizationId,
            userId = userId,
            announcementId = snapshot.id,
            title = snapshot.title,
            body = snapshot.body,
            audience = snapshot.audience,
            status = snapshot.status,
            pinned = snapshot.isPinned,
            publishAt = snapshot.publishAt,
            expiresAt = snapshot.expiresAt,
            attachmentPath = snapshot.attachmentPath
        )
        reload()
    }

    fun pickAnnouncementExpiryDate() {
        val zone = ZoneId.systemDefault()
        val initialDate = announcementExpiryDate?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        } ?: LocalDate.now(zone).plusDays(7)
        DatePickerDialog(
            context,
            { _, year, month, day ->
                announcementExpiryDate = LocalDate.of(year, month + 1, day).toString()
            },
            initialDate.year,
            initialDate.monthValue - 1,
            initialDate.dayOfMonth
        ).apply {
            datePicker.minDate = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        }.show()
    }

    fun saveContact(form: ChurchContactEditorForm) {
        if (saving) return
        scope.launch {
            saving = true
            error = ""
            try {
                repository.saveChurchContact(
                    organizationId, userId, editingContact?.id, form.fullName, form.roleLabel,
                    form.contactType, form.contactValue, form.visibility
                )
                contactDialogOpen = false
                reload()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = failure.message ?: "The church contact could not be saved."
            } finally {
                saving = false
            }
        }
    }

    fun saveSchedule(form: ChurchServiceScheduleEditorForm) {
        if (saving) return
        scope.launch {
            saving = true
            error = ""
            try {
                repository.saveServiceSchedule(
                    organizationId, userId, editingSchedule?.id, form.title, form.serviceType,
                    form.dayOfWeek, form.startTime, form.endTime.takeIf(String::isNotBlank),
                    form.timeZone.trim(), form.venue
                )
                scheduleDialogOpen = false
                reload()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = failure.message ?: "The service schedule could not be saved."
            } finally {
                saving = false
            }
        }
    }

    fun saveAnnouncement() {
        if (saving || undoRedo.isBusy) return
        scope.launch {
            if (saving || undoRedo.isBusy) return@launch
            saving = true
            error = ""
            try {
                val previousAnnouncement = editingAnnouncement
                val now = java.time.Instant.now()
                val publishAt = when {
                    announcementStatus != "published" -> null
                    previousAnnouncement?.status == "published" ->
                        previousAnnouncement.publishAt ?: now.toString()
                    else -> now.toString()
                }
                val expiresAt = announcementExpiryDate?.let { date ->
                    ChurchAnnouncementExpiryRules.expiresAtForDate(
                        LocalDate.parse(date), ZoneId.systemDefault()
                    ).toString()
                }
                repository.saveAnnouncement(
                    organizationId = organizationId,
                    userId = userId,
                    announcementId = previousAnnouncement?.id,
                    title = announcementTitle,
                    body = announcementBody,
                    audience = announcementAudience,
                    status = announcementStatus,
                    pinned = announcementPinned,
                    publishAt = publishAt,
                    expiresAt = expiresAt,
                    attachmentPath = announcementAttachmentPath
                )
                if (previousAnnouncement != null) {
                    val updatedAnnouncement = previousAnnouncement.copy(
                        title = announcementTitle.trim(),
                        body = announcementBody.trim(),
                        audience = announcementAudience,
                        status = announcementStatus,
                        isPinned = announcementPinned,
                        publishAt = publishAt,
                        expiresAt = expiresAt,
                        attachmentPath = announcementAttachmentPath
                    )
                    if (previousAnnouncement != updatedAnnouncement) {
                        undoRedo.record(
                            UndoRedoMutation(
                                label = "Announcement: ${previousAnnouncement.title}",
                                undo = {
                                    persistAnnouncementSnapshot(previousAnnouncement, updatedAnnouncement)
                                },
                                redo = {
                                    persistAnnouncementSnapshot(updatedAnnouncement, previousAnnouncement)
                                }
                            )
                        )
                    }
                }
                announcementDialogOpen = false
                reload()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = failure.message ?: "The announcement could not be saved."
            } finally {
                saving = false
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = loading && (profile != null || schedules.isNotEmpty() || announcements.isNotEmpty()),
        onRefresh = { reload() },
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
        flingBehavior = unityHubSmoothFlingBehavior(),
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
        if (!openAnnouncementId.isNullOrBlank()) {
            item {
                val focusedAnnouncement = announcements.firstOrNull { announcement ->
                    announcement.id == openAnnouncementId &&
                        (canManage || !ChurchAnnouncementExpiryRules.isExpired(
                            announcement.expiresAt, java.time.Instant.now()
                        ))
                }
                when {
                    focusedAnnouncement != null -> UnityHubSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            UnityHubStatusChip(label = "Opened from notification", tone = UnityHubFeedbackTone.Success)
                            Text(focusedAnnouncement.title, style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold)
                            Text(focusedAnnouncement.body, style = MaterialTheme.typography.bodyMedium)
                            focusedAnnouncement.attachmentPath?.let {
                                Text("Attachment included", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    loading -> UnityHubLoadingState(label = "Opening announcement")
                    else -> Text(
                        "This announcement is no longer available to your account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (showingCachedSnapshot && cachedAtMillis != null) {
            item {
                Text(
                    "Offline copy · last updated " + java.time.format.DateTimeFormatter.ofPattern("MM-dd-yyyy hh-mm a", Locale.US).withZone(ZoneId.systemDefault()).format(java.time.Instant.ofEpochMilli(cachedAtMillis!!)),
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
                        if (coverUrl != null) {
                            AsyncImage(
                                model = coverUrl,
                                contentDescription = "Church cover image",
                                modifier = Modifier.fillMaxWidth().height(112.dp),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                            )
                        }
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (logoUrl != null) {
                                AsyncImage(
                                    model = logoUrl,
                                    contentDescription = "Church logo",
                                    modifier = Modifier.height(64.dp),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Fit
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(organizationName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                if (!profile?.shortDescription.isNullOrBlank()) {
                                    Text(profile!!.shortDescription, style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (canManage) {
                                IconButton(onClick = ::beginEdit, enabled = !saving) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit church profile")
                                }
                            }
                        }
                        if (canManage) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { pendingImageTarget = "logo"; churchImagePicker.launch(arrayOf("image/jpeg","image/png","image/webp")) },
                                    enabled = !uploadingMedia
                                ) { Icon(Icons.Default.Image, contentDescription = null); Text("Logo") }
                                OutlinedButton(
                                    onClick = { pendingImageTarget = "cover"; churchImagePicker.launch(arrayOf("image/jpeg","image/png","image/webp")) },
                                    enabled = !uploadingMedia
                                ) { Icon(Icons.Default.Image, contentDescription = null); Text("Cover") }
                                if (uploadingMedia) CircularProgressIndicator(Modifier.height(18.dp))
                            }
                        }
                        if (profile == null) {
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
                            val directions = ChurchContactActionRules.mapTarget(location)
                            ChurchExternalActionRow(
                                value = location,
                                actionLabel = directions?.label,
                                icon = Icons.Default.LocationOn,
                                onClick = directions?.let { target -> { launchChurchAction(target) } }
                            )
                        }
                        profile?.phone?.takeIf(String::isNotBlank)?.let { value ->
                            val action = ChurchContactActionRules.phoneTarget(value)
                            ChurchExternalActionRow(
                                value = value,
                                actionLabel = action?.label,
                                icon = Icons.Default.Phone,
                                onClick = action?.let { target -> { launchChurchAction(target) } }
                            )
                        }
                        profile?.publicEmail?.takeIf(String::isNotBlank)?.let { value ->
                            val action = ChurchContactActionRules.emailTarget(value)
                            ChurchExternalActionRow(
                                value = value,
                                actionLabel = action?.label,
                                icon = Icons.Default.MailOutline,
                                onClick = action?.let { target -> { launchChurchAction(target) } }
                            )
                        }
                        profile?.websiteUrl?.takeIf(String::isNotBlank)?.let { value ->
                            val action = ChurchContactActionRules.websiteTarget(value)
                            ChurchExternalActionRow(
                                value = value,
                                actionLabel = action?.label,
                                icon = Icons.Default.Language,
                                onClick = action?.let { target -> { launchChurchAction(target) } }
                            )
                        }
                        profile?.facebookUrl?.takeIf(String::isNotBlank)?.let { value ->
                            val action = ChurchContactActionRules.websiteTarget(value)
                            ChurchExternalActionRow(
                                value = "Facebook",
                                actionLabel = action?.label,
                                icon = Icons.Default.Language,
                                onClick = action?.let { target -> { launchChurchAction(target) } }
                            )
                        }
                        profile?.instagramUrl?.takeIf(String::isNotBlank)?.let { value ->
                            val action = ChurchContactActionRules.websiteTarget(value)
                            ChurchExternalActionRow(
                                value = "Instagram",
                                actionLabel = action?.label,
                                icon = Icons.Default.Language,
                                onClick = action?.let { target -> { launchChurchAction(target) } }
                            )
                        }
                        profile?.youtubeUrl?.takeIf(String::isNotBlank)?.let { value ->
                            val action = ChurchContactActionRules.websiteTarget(value)
                            ChurchExternalActionRow(
                                value = "YouTube",
                                actionLabel = action?.label,
                                icon = Icons.Default.Language,
                                onClick = action?.let { target -> { launchChurchAction(target) } }
                            )
                        }
                    }
                }
            }
            item {
                UnityHubSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()) {
                            Text("Service schedule", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = onOpenServices) { Text("Services") }
                                if (canManage && schedules.isNotEmpty()) IconButton(onClick = { beginScheduleEdit() }) {
                                    Icon(Icons.Default.Add, contentDescription = "Add service schedule")
                                }
                            }
                        }
                        if (schedules.isEmpty() && error.isBlank()) {
                            UnityHubEmptyState(
                                title = "No regular service schedule",
                                description = if (canManage) {
                                    "Add your church's regular service days and times so members know when to gather."
                                } else {
                                    "Regular service times will appear here when configured."
                                },
                                actionLabel = if (canManage) "Add service schedule" else null,
                                centered = false,
                                onAction = if (canManage) ({ beginScheduleEdit() }) else null
                            )
                        } else {
                            schedules.forEach { schedule ->
                                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                                    if (canManage) {
                                        IconButton(onClick = { beginScheduleEdit(schedule) }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit ${schedule.title}")
                                        }
                                        IconButton(onClick = {
                                            scope.launch {
                                                saving = true
                                                try {
                                                    repository.deleteServiceSchedule(organizationId, schedule.id)
                                                    reload()
                                                } catch (failure: Exception) {
                                                    error = failure.message ?: "Service schedule could not be removed."
                                                } finally { saving = false }
                                            }
                                        }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Remove ${schedule.title}")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (contacts.isNotEmpty() || canManage) {
                item {
                    UnityHubSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Church contacts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                if (canManage && contacts.isNotEmpty()) IconButton(onClick = { beginContactEdit() }) {
                                    Icon(Icons.Default.Add, contentDescription = "Add church contact")
                                }
                            }
                            if (contacts.isEmpty() && error.isBlank()) {
                                UnityHubEmptyState(
                                    title = "No church contacts yet",
                                    description = "Add a pastoral, ministry or office contact so members know who to reach.",
                                    actionLabel = if (canManage) "Add contact" else null,
                                    centered = false,
                                    onAction = if (canManage) ({ beginContactEdit() }) else null
                                )
                            } else {
                                contacts.forEach { contact ->
                                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(contact.fullName, fontWeight = FontWeight.SemiBold)
                                            if (contact.roleLabel.isNotBlank()) {
                                                Text(contact.roleLabel, style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            val contactAction = ChurchContactActionRules.contactTarget(
                                                contact.contactType,
                                                contact.contactValue
                                            )
                                            ChurchExternalActionRow(
                                                value = contact.contactValue,
                                                actionLabel = contactAction?.label,
                                                onClick = contactAction?.let { target -> { launchChurchAction(target) } }
                                            )
                                            if (contact.visibility == "leaders") {
                                                UnityHubStatusChip(label = "Leaders only", tone = UnityHubFeedbackTone.Warning)
                                            }
                                        }
                                        if (canManage) {
                                            IconButton(onClick = { beginContactEdit(contact) }) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit ${contact.fullName}")
                                            }
                                            IconButton(onClick = {
                                                scope.launch {
                                                    saving = true
                                                    try {
                                                        repository.deleteChurchContact(organizationId, contact.id)
                                                        reload()
                                                    } catch (failure: Exception) {
                                                        error = failure.message ?: "The church contact could not be removed."
                                                    } finally { saving = false }
                                                }
                                            }) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove ${contact.fullName}")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                UnityHubSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Members", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("$memberCount people in this church workspace", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = onOpenMembers) { Text("Manage") }
                            IconButton(onClick = { memberFiltersDialogOpen = true }) {
                                Icon(Icons.Default.FilterList, contentDescription = "Member filters")
                            }
                        }
                        val visibleMembers = TeamDirectoryRules.filterChurchMembers(
                            members = members,
                            assignedPositionsByMember = assignedPositionsByMember,
                            searchQuery = memberSearch,
                            selectedGroup = memberRoleFilter,
                            selectedPosition = memberMinistryFilter
                        )
                        if (visibleMembers.isEmpty() && error.isBlank()) {
                            UnityHubEmptyState(
                                title = if (members.isEmpty()) "No members yet" else "No matching members",
                                description = if (members.isEmpty()) {
                                    "Approved members of this church workspace will appear here."
                                } else {
                                    "Clear the current name, role and ministry filters to see all members."
                                },
                                actionLabel = if (members.isNotEmpty()) "Clear filters" else null,
                                centered = false,
                                onAction = if (members.isNotEmpty()) {
                                    {
                                        memberSearch = ""
                                        memberRoleFilter = "all"
                                        memberMinistryFilter = ""
                                    }
                                } else null
                            )
                        } else {
                            visibleMembers.take(10).forEach { member ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { onOpenMember(member) }.padding(vertical = 5.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                ) {
                                    UnityHubAvatar(
                                        imageUrl = accountRepository.publicMediaUrl(member.avatarPath),
                                        contentDescription = "${member.displayName} profile photo",
                                        size = 40.dp,
                                        initials = TeamDirectoryRules.memberInitials(member.displayName)
                                    )
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(member.displayName, fontWeight = FontWeight.Medium)
                                        Text(
                                            when (member.teamRole) {
                                                "admin" -> "Administrator"
                                                "worship_leader" -> "Worship leader"
                                                "song_editor" -> "Song editor"
                                                "viewer", "guest" -> "Guest"
                                                else -> "Team member"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        assignedPositionsByMember[member.memberId]
                                            ?.takeIf { it.isNotEmpty() }
                                            ?.let { positions ->
                                                Text(
                                                    positions.joinToString(" · "),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                    }
                                    TextButton(onClick = { onOpenMember(member) }) { Text("Profile") }
                                }
                            }
                            if (visibleMembers.size > 10) {
                                TextButton(onClick = onOpenMembers) { Text("View all ${visibleMembers.size} members") }
                            }
                        }
                    }
                }
            }
            if (ministryPositions.isNotEmpty()) {
                item {
                    UnityHubSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Leadership & ministries", style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold)
                            ministryPositions.forEach { position ->
                                val assignedMemberIds = memberMinistryAssignments
                                    .filter { it.positionId == position.id }
                                    .map { it.memberId }
                                    .toSet()
                                val assignedMembers = members.filter { it.memberId in assignedMemberIds }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(position.name, fontWeight = FontWeight.Medium)
                                        Text("${assignedMembers.size} assigned", style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (assignedMembers.isNotEmpty()) {
                                        Text(
                                            assignedMembers.joinToString(" · ") { it.displayName },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        Text("No members assigned yet.", style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            if (canManage) {
                                TextButton(onClick = onOpenMembers) { Text("Manage team and ministry assignments") }
                            }
                        }
                    }
                }
            }
            item {
                UnityHubSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Church workspace", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onOpenEvents, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Event, contentDescription = null)
                                Text("Events")
                            }
                            OutlinedButton(onClick = onOpenFiles, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null)
                                Text("Shared files")
                            }
                        }
                    }
                }
            }
            item {
                UnityHubSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Announcements", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            if (canManage && announcements.isNotEmpty()) IconButton(onClick = { beginAnnouncementEdit() }) {
                                Icon(Icons.Default.Add, contentDescription = "Create announcement")
                            }
                        }
                        if (canManage && (undoRedo.hasHistory || undoRedo.statusMessage.isNotBlank())) {
                            UnityHubUndoRedoBar(controller = undoRedo)
                        }
                        val unfilteredAnnouncements = announcements.filter { announcement ->
                            canManage || !ChurchAnnouncementExpiryRules.isExpired(
                                announcement.expiresAt, java.time.Instant.now()
                            )
                        }
                        ChurchAnnouncementFilters(
                            canManage = canManage,
                            readStateAvailable = announcementReadStateAvailable,
                            publicationFilter = announcementPublicationFilter,
                            onPublicationFilterChange = { announcementPublicationFilter = it },
                            readFilter = announcementReadFilter,
                            onReadFilterChange = { announcementReadFilter = it }
                        )
                        if (announcementReadError.isNotBlank()) {
                            Text(
                                announcementReadError,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        val visibleAnnouncements = ChurchAnnouncementListRules.filter(
                            announcements = unfilteredAnnouncements,
                            canManage = canManage,
                            publicationFilter = announcementPublicationFilter,
                            readFilter = if (announcementReadStateAvailable) announcementReadFilter else "all",
                            readAnnouncementIds = readAnnouncementIds
                        )
                        if (visibleAnnouncements.isEmpty() && error.isBlank()) {
                            val emptyTitle = when {
                                unfilteredAnnouncements.isEmpty() -> "No current announcements"
                                announcementReadStateAvailable && announcementReadFilter == "unread" -> "You're all caught up"
                                announcementReadStateAvailable && announcementReadFilter == "read" -> "No read announcements"
                                announcementPublicationFilter == "draft" -> "No drafts"
                                announcementPublicationFilter == "archived" -> "No archived announcements"
                                announcementPublicationFilter == "published" -> "No published announcements"
                                else -> "No announcements match these filters"
                            }
                            val canCreateFromEmpty = canManage &&
                                unfilteredAnnouncements.isEmpty() &&
                                announcementPublicationFilter == "all" &&
                                announcementReadFilter == "all"
                            UnityHubEmptyState(
                                title = emptyTitle,
                                description = if (unfilteredAnnouncements.isEmpty()) {
                                    if (canManage) {
                                        "Share an update with church members or leaders."
                                    } else {
                                        "Published church announcements will appear here."
                                    }
                                } else {
                                    "Change the filters to see other announcements."
                                },
                                actionLabel = if (canCreateFromEmpty) "Create announcement" else null,
                                centered = false,
                                onAction = if (canCreateFromEmpty) ({ beginAnnouncementEdit() }) else null
                            )
                        } else {
                            visibleAnnouncements.forEach { announcement ->
                                val isUnread = announcementReadStateAvailable &&
                                    announcement.status == "published" &&
                                    announcement.id !in readAnnouncementIds
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                    ) {
                                        Text(
                                            announcement.title,
                                            modifier = Modifier.weight(1f),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (isUnread) {
                                            UnityHubStatusChip(label = "New", tone = UnityHubFeedbackTone.Neutral)
                                        }
                                        if (announcement.isPinned) {
                                            UnityHubStatusChip(label = "Pinned", tone = UnityHubFeedbackTone.Warning)
                                        }
                                        when (announcement.status) {
                                            "draft" -> UnityHubStatusChip(label = "Draft", tone = UnityHubFeedbackTone.Neutral)
                                            "archived" -> UnityHubStatusChip(label = "Archived", tone = UnityHubFeedbackTone.Neutral)
                                        }
                                        if (canManage) IconButton(onClick = { beginAnnouncementEdit(announcement) }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit announcement")
                                        }
                                    }
                                    Text(announcement.body, style = MaterialTheme.typography.bodySmall)
                                    if (!announcement.attachmentPath.isNullOrBlank()) {
                                        Text(
                                            "Attachment included",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    val expiryDate = ChurchAnnouncementExpiryRules.dateForExpiry(
                                        announcement.expiresAt, ZoneId.systemDefault()
                                    )
                                    if (canManage && ChurchAnnouncementExpiryRules.isExpired(
                                            announcement.expiresAt, java.time.Instant.now()
                                        )
                                    ) {
                                        UnityHubStatusChip(label = "Expired", tone = UnityHubFeedbackTone.Warning)
                                    } else if (expiryDate != null) {
                                        Text(
                                            "Expires " + expiryDate.format(
                                                DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                    ) {
                                        Text(
                                            announcement.publishAt ?: announcement.createdAt,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (isUnread) {
                                            TextButton(
                                                onClick = { markAnnouncementAsRead(announcement) },
                                                enabled = announcement.id !in markingAnnouncementReadIds
                                            ) {
                                                Text(
                                                    if (announcement.id in markingAnnouncementReadIds) {
                                                        "Saving…"
                                                    } else {
                                                        "Mark as read"
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (editOpen) {
        ChurchProfileEditor(
            form = ChurchProfileForm(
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
            ),
            saving = saving,
            canSave = shortDescription.length <= 280 && bio.length <= 3_000,
            errorMessage = error,
            onFormChange = { changed ->
                shortDescription = changed.shortDescription
                bio = changed.bio
                vision = changed.vision
                mission = changed.mission
                address = changed.address
                city = changed.city
                region = changed.region
                country = changed.country
                phone = changed.phone
                email = changed.email
                website = changed.website
                facebook = changed.facebook
                instagram = changed.instagram
                youtube = changed.youtube
            },
            onDismiss = { editOpen = false },
            onSave = { submitted ->
                scope.launch {
                    saving = true
                    error = ""
                    try {
                        repository.saveChurchProfile(
                            current = profile,
                            organizationId = organizationId,
                            userId = userId,
                            shortDescription = submitted.shortDescription,
                            bio = submitted.bio,
                            vision = submitted.vision,
                            mission = submitted.mission,
                            address = submitted.address,
                            city = submitted.city,
                            region = submitted.region,
                            country = submitted.country,
                            phone = submitted.phone,
                            email = submitted.email,
                            website = submitted.website,
                            facebook = submitted.facebook,
                            instagram = submitted.instagram,
                            youtube = submitted.youtube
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
            }
        )
    }

    if (contactDialogOpen) {
        ChurchContactEditor(
            form = ChurchContactEditorForm(
                fullName = contactName,
                roleLabel = contactRole,
                contactType = contactType,
                contactValue = contactValue,
                visibility = contactVisibility
            ),
            editing = editingContact != null,
            saving = saving,
            errorMessage = error,
            onFormChange = { changed ->
                contactName = changed.fullName
                contactRole = changed.roleLabel
                contactType = changed.contactType
                contactValue = changed.contactValue
                contactVisibility = changed.visibility
            },
            onDismiss = { if (!saving) contactDialogOpen = false },
            onSave = ::saveContact
        )
    }

    if (scheduleDialogOpen) {
        ChurchServiceScheduleEditor(
            form = ChurchServiceScheduleEditorForm(
                title = scheduleTitle,
                serviceType = scheduleType,
                dayOfWeek = scheduleDay.toIntOrNull() ?: 0,
                startTime = scheduleStart,
                endTime = scheduleEnd,
                timeZone = scheduleZone,
                venue = scheduleVenue
            ),
            editing = editingSchedule != null,
            saving = saving,
            errorMessage = error,
            onFormChange = { changed ->
                scheduleTitle = changed.title
                scheduleType = changed.serviceType
                scheduleDay = changed.dayOfWeek.toString()
                scheduleStart = changed.startTime
                scheduleEnd = changed.endTime
                scheduleZone = changed.timeZone
                scheduleVenue = changed.venue
            },
            onDismiss = { if (!saving) scheduleDialogOpen = false },
            onSave = ::saveSchedule
        )
    }

    if (announcementDialogOpen) {
        AlertDialog(
            onDismissRequest = { if (!saving && !uploadingMedia) announcementDialogOpen = false },
            title = { Text(if (editingAnnouncement == null) "New announcement" else "Edit announcement") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 500.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChurchEditField("Title", announcementTitle, { announcementTitle = it }, 180)
                    ChurchEditField("Announcement", announcementBody, { announcementBody = it }, 8_000, minLines = 4)
                    Text("Audience", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = announcementAudience == "organization", onClick = { announcementAudience = "organization" }, label = { Text("Church") })
                        FilterChip(selected = announcementAudience == "leaders", onClick = { announcementAudience = "leaders" }, label = { Text("Leaders") })
                    }
                    Text("Publication", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = announcementStatus == "draft", onClick = { announcementStatus = "draft" }, label = { Text("Save draft") })
                        FilterChip(selected = announcementStatus == "published", onClick = { announcementStatus = "published" }, label = { Text("Publish") })
                        FilterChip(selected = announcementStatus == "archived", onClick = { announcementStatus = "archived" }, label = { Text("Archive") })
                    }
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        androidx.compose.material3.Checkbox(checked = announcementPinned, onCheckedChange = { announcementPinned = it })
                        Text("Pin announcement")
                    }
                    Text("Expiry", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = ::pickAnnouncementExpiryDate,
                            enabled = !uploadingMedia,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                announcementExpiryDate?.let { "Through $it" } ?: "No expiry date"
                            )
                        }
                        if (announcementExpiryDate != null) {
                            TextButton(
                                onClick = { announcementExpiryDate = null },
                                enabled = !uploadingMedia
                            ) { Text("Clear") }
                        }
                    }
                    Text(
                        "The selected date is inclusive. Members stop seeing the announcement after midnight in this device's time zone.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { announcementAttachmentPicker.launch(arrayOf("image/jpeg","image/png","image/webp","application/pdf")) },
                        enabled = !uploadingMedia
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null)
                        Text(if (announcementAttachmentPath == null) "Add attachment" else "Replace attachment")
                    }
                    if (announcementAttachmentPath != null) {
                        Text("An attachment is ready to publish.", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary)
                    }
                    if (uploadingMedia) CircularProgressIndicator(Modifier.height(18.dp))
                    Text("Only church leaders can publish or moderate announcements. Audience is enforced by database policies.",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(
                    onClick = ::saveAnnouncement,
                    enabled = !saving && !uploadingMedia && !undoRedo.isBusy &&
                        announcementTitle.trim().length >= 2 && announcementBody.isNotBlank()
                ) {
                    if (saving) CircularProgressIndicator(Modifier.height(18.dp)) else Text("Save announcement")
                }
            },
            dismissButton = { TextButton(onClick = { announcementDialogOpen = false }, enabled = !saving && !uploadingMedia) { Text("Cancel") } }
        )
    }
    if (memberFiltersDialogOpen) {
        AlertDialog(
            onDismissRequest = { memberFiltersDialogOpen = false },
            title = { Text("Member filters") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = memberSearch,
                        onValueChange = { memberSearch = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Search name, role or ministry") },
                        singleLine = true
                    )
                    Text("Member group", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("all", "leaders", "members").forEach { roleFilter ->
                            FilterChip(
                                selected = memberRoleFilter == roleFilter,
                                onClick = { memberRoleFilter = roleFilter },
                                label = {
                                    Text(
                                        when (roleFilter) {
                                            "all" -> "All"
                                            "leaders" -> "Leaders"
                                            else -> "Members"
                                        }
                                    )
                                }
                            )
                        }
                    }
                    if (ministryPositions.isNotEmpty()) {
                        Text("Ministry position", style = MaterialTheme.typography.labelLarge)
                        FilterChip(
                            selected = memberMinistryFilter.isBlank(),
                            onClick = { memberMinistryFilter = "" },
                            label = { Text("All ministries") }
                        )
                        ministryPositions.sortedBy { it.name.lowercase() }.forEach { position ->
                            FilterChip(
                                selected = memberMinistryFilter.equals(position.name, ignoreCase = true),
                                onClick = {
                                    memberMinistryFilter =
                                        if (memberMinistryFilter.equals(position.name, ignoreCase = true)) "" else position.name
                                },
                                label = { Text(position.name) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { memberFiltersDialogOpen = false }) { Text("Done") }
            },
            dismissButton = {
                TextButton(onClick = {
                    memberSearch = ""
                    memberRoleFilter = "all"
                    memberMinistryFilter = ""
                }) { Text("Clear") }
            }
        )
    }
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
        java.time.LocalTime.parse(value).format(DateTimeFormatter.ofPattern("hh-mm a", Locale.US))
    }.getOrDefault(value)
