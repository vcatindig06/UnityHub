package com.unityhub.app.ui
import com.unityhub.app.ui.components.UnityHubEmptyState
import com.unityhub.app.ui.components.UnityHubFeedbackTone
import com.unityhub.app.ui.components.UnityHubInlineFeedback
import com.unityhub.app.ui.components.UnityHubLoadingState
import com.unityhub.app.ui.components.UnityHubListItem
import com.unityhub.app.ui.components.UnityHubSelectableCard
import com.unityhub.app.ui.components.UnityHubStatusChip

import android.content.Context
import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.media.MediaPlayer
import android.os.Build
import android.os.SystemClock
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.unityhub.app.data.AccountRepository
import com.unityhub.app.data.ChatConversationSummary
import com.unityhub.app.data.ChatFileRepository
import com.unityhub.app.data.ChatMessageAttachment
import com.unityhub.app.data.NotificationRules
import com.unityhub.app.data.NotificationsRepository
import com.unityhub.app.data.ServiceAssignmentRepository
import com.unityhub.app.data.ServiceMemberOption
import com.unityhub.app.data.SupabaseClientProvider
import com.unityhub.app.data.TeamChatMessageDto
import com.unityhub.app.data.TeamChatReadStateDto
import com.unityhub.app.data.TeamChatReactionDto
import com.unityhub.app.data.TeamChatRealtimeEvent
import com.unityhub.app.data.TeamChatRepository
import com.unityhub.app.data.TeamChatRules
import com.unityhub.app.data.TeamAccessRules
import com.unityhub.app.data.GroupChatPermissionRules
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TeamChatScreen(
    organizationId: String,
    organizationName: String,
    userId: String,
    role: String? = "team_member",
    openConversationId: String? = null,
    openMessageId: String? = null,
    onOpenMemberProfile: (ServiceMemberOption) -> Unit = {},
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val client = remember { SupabaseClientProvider.client }
    val repository = remember { TeamChatRepository(client) }
    val memberRepository = remember { ServiceAssignmentRepository(client) }
    val notificationsRepository = remember { NotificationsRepository(client) }
    val fileRepository = remember { ChatFileRepository(client) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val canParticipateInChat = TeamAccessRules.canParticipateInChat(role)

    var conversations by remember(organizationId) { mutableStateOf<List<ChatConversationSummary>>(emptyList()) }
    var unreadByConversation by remember(organizationId) { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var activeConversationId by remember(organizationId) { mutableStateOf<String?>(null) }
    var showConversationList by rememberSaveable(organizationId) { mutableStateOf(true) }
    var showNewConversationDialog by rememberSaveable(organizationId) { mutableStateOf(false) }
    var showConversationDetails by rememberSaveable(organizationId) { mutableStateOf(false) }
    var showAddGroupMemberDialog by rememberSaveable(organizationId) { mutableStateOf(false) }
    var pendingGroupRemoval by remember { mutableStateOf<ServiceMemberOption?>(null) }
    var changingGroupMemberId by remember { mutableStateOf<String?>(null) }
    var groupTitleDraft by remember(activeConversationId) { mutableStateOf("") }
    var uploadingAttachment by remember { mutableStateOf(false) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var voiceRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingFile by remember { mutableStateOf<File?>(null) }
    var voicePreviewReady by remember { mutableStateOf(false) }
    var recordingStartedAt by remember { mutableStateOf(0L) }
    var recordingElapsedMs by remember { mutableStateOf(0L) }
    var recordingWaveformLevels by remember { mutableStateOf<List<Float>>(emptyList()) }
    var isVoicePreviewPrepared by remember { mutableStateOf(false) }
    var voicePreviewPositionMs by remember { mutableStateOf(0) }
    var voicePreviewDurationMs by remember { mutableStateOf(0) }
    var isVoicePreviewPlaying by remember { mutableStateOf(false) }
    var recordingDragDistance by remember { mutableStateOf(0f) }
    var voicePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var activeVoiceMessageId by remember { mutableStateOf<String?>(null) }
    var isVoicePlaying by remember { mutableStateOf(false) }
    var isVoicePreparing by remember { mutableStateOf(false) }
    var voiceDurationMs by remember { mutableStateOf(0) }
    var voicePositionMs by remember { mutableStateOf(0) }
    var messages by remember(organizationId) { mutableStateOf<List<TeamChatMessageDto>>(emptyList()) }
    var readStates by remember(organizationId) { mutableStateOf<List<TeamChatReadStateDto>>(emptyList()) }
    var reactions by remember(organizationId) { mutableStateOf<List<TeamChatReactionDto>>(emptyList()) }
    var allPinnedMessages by remember(organizationId) { mutableStateOf<List<TeamChatMessageDto>>(emptyList()) }
    var loadingPinnedMessages by remember { mutableStateOf(false) }
    var pinnedMessagesError by remember { mutableStateOf("") }
    var replyToMessageId by remember(organizationId) { mutableStateOf<String?>(null) }
    var editingMessageId by remember(organizationId) { mutableStateOf<String?>(null) }
    var membersByUserId by remember(organizationId) { mutableStateOf<Map<String, ServiceMemberOption>>(emptyMap()) }
    var draft by remember(organizationId) { mutableStateOf("") }
    var loading by remember(organizationId) { mutableStateOf(true) }
    var loadedConversationId by remember(organizationId) { mutableStateOf<String?>(null) }
    var loadingOlder by remember(organizationId) { mutableStateOf(false) }
    var hasMoreOlder by remember(organizationId) { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var hasPositionedChatList by remember(organizationId) { mutableStateOf(false) }
    var pendingAnchorMessageId by remember { mutableStateOf<String?>(null) }
    var pendingAnchorOffset by remember { mutableStateOf(0) }
    var lastMarkedMessageId by remember(organizationId) { mutableStateOf<String?>(null) }

    fun refreshConversationUnreadCounts() {
        scope.launch {
            runCatching { notificationsRepository.loadNotifications(userId) }
                .onSuccess { notifications ->
                    unreadByConversation = NotificationRules.unreadByConversation(
                        notifications,
                        organizationId
                    )
                }
        }
    }

    fun playVoiceMessage(path: String, messageId: String) {
        if (activeVoiceMessageId == messageId && voicePlayer != null) {
            val player = voicePlayer
            if (player?.isPlaying == true) {
                player.pause()
                isVoicePlaying = false
            } else {
                runCatching { player?.start() }
                isVoicePlaying = true
            }
            return
        }
        scope.launch {
            runCatching {
                voicePlayer?.release()
                voicePlayer = null
                isVoicePlaying = false
                isVoicePreparing = true
                activeVoiceMessageId = messageId
                val signedUrl = fileRepository.createSignedUrl(path)
                val player = MediaPlayer()
                voicePlayer = player
                player.setOnPreparedListener {
                    voiceDurationMs = it.duration.coerceAtLeast(0)
                    voicePositionMs = 0
                    isVoicePreparing = false
                    it.start()
                    isVoicePlaying = true
                }
                player.setOnCompletionListener {
                    isVoicePlaying = false
                    isVoicePreparing = false
                    activeVoiceMessageId = null
                    voicePlayer?.release()
                    voicePlayer = null
                }
                player.setOnErrorListener { mediaPlayer, _, _ ->
                    isVoicePlaying = false
                    isVoicePreparing = false
                    activeVoiceMessageId = null
                    runCatching { mediaPlayer.release() }
                    voicePlayer = null
                    errorMessage = "This voice message could not be played."
                    true
                }
                player.setDataSource(signedUrl)
                player.prepareAsync()
            }.onFailure { error ->
                voicePlayer?.release()
                voicePlayer = null
                activeVoiceMessageId = null
                isVoicePlaying = false
                isVoicePreparing = false
                errorMessage = error.message ?: "This voice message could not be loaded."
            }
        }
    }

    fun openStorageFile(path: String, mimeType: String) {
        scope.launch {
            runCatching { fileRepository.createSignedUrl(path) }
                .onSuccess { signedUrl ->
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(Uri.parse(signedUrl), mimeType.ifBlank { "*/*" })
                        }
                        context.startActivity(intent)
                    }.onFailure { error ->
                        errorMessage = error.message ?: "No compatible app could open this file."
                    }
                }
                .onFailure { error ->
                    errorMessage = error.message ?: "This file is not available to your account."
                }
        }
    }

    fun uploadPickedFile(uri: Uri) {
        if (uploadingAttachment) return
        val conversationId = activeConversationId
        if (conversationId.isNullOrBlank()) {
            errorMessage = "Open a conversation before attaching a file."
            return
        }
        scope.launch {
            uploadingAttachment = true
            sending = true
            errorMessage = ""
            try {
                val picked = withContext(Dispatchers.IO) { readPickedChatFile(context, uri) }
                val file = fileRepository.uploadChatAttachment(
                    organizationId = organizationId,
                    conversationId = conversationId,
                    uploaderId = userId,
                    fileName = picked.fileName,
                    mimeType = picked.mimeType,
                    bytes = picked.bytes,
                    sharedToTeam = false
                )
                repository.sendMessage(
                    organizationId = organizationId,
                    conversationId = conversationId,
                    senderId = userId,
                    content = draft.trim().ifBlank { "Shared an attachment" },
                    replyToMessageId = replyToMessageId,
                    attachment = ChatMessageAttachment(
                        id = file.id,
                        storagePath = file.storagePath,
                        fileName = file.fileName,
                        mimeType = file.mimeType,
                        fileSize = file.fileSize
                    )
                )
                draft = ""
                replyToMessageId = null
                runCatching { repository.loadLatestMessages(organizationId, conversationId) }
                    .onSuccess { page -> messages = TeamChatRules.mergeMessages(messages, page.messages) }
            } catch (error: Exception) {
                errorMessage = error.message ?: "The file could not be uploaded. Try again."
            } finally {
                uploadingAttachment = false
                sending = false
            }
        }
    }

    @Suppress("DEPRECATION")
    fun beginVoiceRecording() {
        if (activeConversationId.isNullOrBlank()) {
            errorMessage = "Open a conversation before recording a voice message."
            return
        }
        if (isRecordingVoice || uploadingAttachment || sending) return
        val output = File(context.cacheDir, "unityhub_voice_${System.currentTimeMillis()}.m4a")
        var createdRecorder: MediaRecorder? = null
        try {
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                MediaRecorder()
            }
            createdRecorder = recorder
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioEncodingBitRate(96_000)
            recorder.setAudioSamplingRate(44_100)
            recorder.setOutputFile(output.absolutePath)
            recorder.prepare()
            recorder.start()
            voiceRecorder = recorder
            recordingFile = output
            isRecordingVoice = true
            voicePreviewReady = false
            recordingStartedAt = SystemClock.elapsedRealtime()
            recordingElapsedMs = 0L
            recordingWaveformLevels = emptyList()
            recordingDragDistance = 0f
            errorMessage = ""
        } catch (error: Exception) {
            runCatching { createdRecorder?.release() }
            voiceRecorder = null
            output.delete()
            recordingFile = null
            isRecordingVoice = false
            errorMessage = error.message ?: "The microphone could not start. Check microphone access and try again."
        }
    }

    fun discardVoiceRecording() {
        runCatching { voiceRecorder?.stop() }
        runCatching { voiceRecorder?.release() }
        runCatching { voicePlayer?.release() }
        recordingFile?.delete()
        voiceRecorder = null
        voicePlayer = null
        recordingFile = null
        isRecordingVoice = false
        voicePreviewReady = false
        isVoicePreviewPlaying = false
        recordingElapsedMs = 0L
        voicePreviewDurationMs = 0
        voicePreviewPositionMs = 0
        isVoicePreviewPrepared = false
        recordingWaveformLevels = emptyList()
        recordingDragDistance = 0f
    }

    fun prepareVoicePreviewPlayer(output: File) {
        runCatching { voicePlayer?.release() }
        voicePlayer = null
        isVoicePreviewPrepared = false
        isVoicePreviewPlaying = false
        voicePreviewPositionMs = 0
        try {
            val preview = MediaPlayer()
            voicePlayer = preview
            preview.setOnPreparedListener { player ->
                voicePreviewDurationMs = player.duration.coerceAtLeast(0)
                voicePreviewPositionMs = 0
                isVoicePreviewPrepared = true
            }
            preview.setOnCompletionListener { player ->
                isVoicePreviewPlaying = false
                voicePreviewPositionMs = 0
                runCatching { player.seekTo(0) }
            }
            preview.setOnErrorListener { player, _, _ ->
                isVoicePreviewPlaying = false
                isVoicePreviewPrepared = false
                runCatching { player.release() }
                voicePlayer = null
                errorMessage = "The recording preview could not be played."
                true
            }
            preview.setDataSource(output.absolutePath)
            preview.prepareAsync()
        } catch (error: Exception) {
            runCatching { voicePlayer?.release() }
            voicePlayer = null
            isVoicePreviewPrepared = false
            errorMessage = error.message ?: "The recording preview could not be prepared."
        }
    }

    fun stopVoiceRecordingForPreview() {
        val recorder = voiceRecorder ?: return
        val output = recordingFile ?: return
        try {
            recorder.stop()
            runCatching { recorder.release() }
            voiceRecorder = null
            isRecordingVoice = false
            if (!output.exists() || output.length() <= 0L) {
                output.delete()
                recordingFile = null
                errorMessage = "The recording is empty. Please try again."
                return
            }
            voicePreviewReady = true
            prepareVoicePreviewPlayer(output)
        } catch (error: Exception) {
            runCatching { recorder.release() }
            output.delete()
            recordingFile = null
            voiceRecorder = null
            isRecordingVoice = false
            voicePreviewReady = false
            errorMessage = error.message ?: "The recording could not be saved. Please try again."
        }
    }

    fun toggleVoicePreview() {
        val player = voicePlayer
        if (!isVoicePreviewPrepared || player == null) return
        if (isVoicePreviewPlaying) {
            runCatching { player.pause() }
            isVoicePreviewPlaying = false
        } else {
            runCatching {
                if (voicePreviewPositionMs >= voicePreviewDurationMs && voicePreviewDurationMs > 0) {
                    player.seekTo(0)
                    voicePreviewPositionMs = 0
                }
                player.start()
                isVoicePreviewPlaying = true
            }.onFailure {
                errorMessage = "The recording preview could not be played."
            }
        }
    }

    fun seekVoicePreview(fraction: Float) {
        val player = voicePlayer ?: return
        if (!isVoicePreviewPrepared || voicePreviewDurationMs <= 0) return
        val target = (fraction.coerceIn(0f, 1f) * voicePreviewDurationMs).toInt()
        runCatching { player.seekTo(target) }
        voicePreviewPositionMs = target
    }

    fun sendVoicePreview() {
        val output = recordingFile ?: return
        val conversationId = activeConversationId ?: run {
            discardVoiceRecording()
            errorMessage = "Open a conversation before sending a voice message."
            return
        }
        val voiceWaveform = recordingWaveformLevels.map { it.coerceIn(0f, 1f) }
        runCatching { voicePlayer?.release() }
        voicePlayer = null
        isVoicePreviewPlaying = false
        isVoicePreviewPrepared = false
        voicePreviewPositionMs = 0
        voicePreviewReady = false
        recordingFile = null
        scope.launch {
            uploadingAttachment = true
            sending = true
            errorMessage = ""
            try {
                val bytes = withContext(Dispatchers.IO) { output.readBytes() }
                val fileName = "voice_message_${System.currentTimeMillis()}.m4a"
                val uploaded = fileRepository.uploadChatAttachment(
                    organizationId = organizationId,
                    conversationId = conversationId,
                    uploaderId = userId,
                    fileName = fileName,
                    mimeType = "audio/mp4",
                    bytes = bytes,
                    sharedToTeam = false
                )
                repository.sendMessage(
                    organizationId = organizationId,
                    conversationId = conversationId,
                    senderId = userId,
                    content = draft.trim().ifBlank { "Voice message" },
                    replyToMessageId = replyToMessageId,
                    attachment = ChatMessageAttachment(
                        id = uploaded.id,
                        storagePath = uploaded.storagePath,
                        fileName = uploaded.fileName,
                        mimeType = uploaded.mimeType,
                        fileSize = uploaded.fileSize
                    ),
                    attachmentWaveform = voiceWaveform
                )
                draft = ""
                replyToMessageId = null
                recordingElapsedMs = 0L
                voicePreviewDurationMs = 0
                runCatching { repository.loadLatestMessages(organizationId, conversationId) }
                    .onSuccess { page -> messages = TeamChatRules.mergeMessages(messages, page.messages) }
            } catch (error: Exception) {
                errorMessage = error.message ?: "The voice message could not be sent. Try again."
                recordingFile = output
                voicePreviewReady = true
                prepareVoicePreviewPlayer(output)
            } finally {
                if (!voicePreviewReady) {
                    output.delete()
                    recordingFile = null
                }
                uploadingAttachment = false
                sending = false
            }
        }
    }

    val microphonePermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) beginVoiceRecording()
        else errorMessage = "Microphone permission is needed to record a voice message."
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) uploadPickedFile(uri)
    }
    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) uploadPickedFile(uri)
    }

    fun reload() {
        val conversationId = activeConversationId ?: return
        scope.launch {
            loading = true
            errorMessage = ""
            try {
                val hadLoadedMessages = messages.isNotEmpty()
                val page = repository.loadLatestMessages(organizationId, conversationId)
                messages = TeamChatRules.mergeMessages(messages, page.messages)
                if (!hadLoadedMessages) hasMoreOlder = page.hasMore
                readStates = repository.loadReadStates(organizationId, conversationId)
                reactions = repository.loadReactions(organizationId)
                membersByUserId = memberRepository.loadTeamMembers(organizationId)
                    .associateBy { it.userId }
            } catch (_: Exception) {
                errorMessage = "This conversation could not load. Check your connection and membership, then try again."
            } finally {
                loadedConversationId = conversationId
                loading = false
            }
        }
    }

    fun loadOlderMessages() {
        val oldest = messages.firstOrNull() ?: return
        if (loadingOlder || !hasMoreOlder) return

        val visibleMessage = listState.layoutInfo.visibleItemsInfo.firstNotNullOfOrNull { item ->
            val id = item.key as? String
            messages.firstOrNull { it.id == id }?.let { item to it }
        }
        pendingAnchorMessageId = visibleMessage?.second?.id
        pendingAnchorOffset = visibleMessage?.first?.let { item ->
            if (item.index == listState.firstVisibleItemIndex) {
                listState.firstVisibleItemScrollOffset
            } else {
                -item.offset
            }
        } ?: 0

        scope.launch {
            loadingOlder = true
            errorMessage = ""
            try {
                val conversationId = activeConversationId ?: return@launch
                val page = repository.loadOlderMessages(organizationId, conversationId, oldest)
                messages = TeamChatRules.mergeMessages(page.messages, messages)
                hasMoreOlder = page.hasMore
            } catch (_: Exception) {
                pendingAnchorMessageId = null
                errorMessage = "Older messages could not be loaded. Check your connection and try again."
            } finally {
                loadingOlder = false
            }
        }
    }

    fun openPinnedMessage(target: TeamChatMessageDto) {
        val conversationId = activeConversationId ?: return
        showConversationDetails = false
        pendingAnchorMessageId = target.id
        pendingAnchorOffset = 0
        if (messages.any { it.id == target.id }) return

        scope.launch {
            loadingOlder = true
            errorMessage = ""
            try {
                // Keep fetching older pages until the selected pin is present.
                // The pinned-message list itself is not limited by this paging.
                while (messages.none { it.id == target.id } && hasMoreOlder) {
                    val oldest = messages.firstOrNull() ?: break
                    val page = repository.loadOlderMessages(organizationId, conversationId, oldest)
                    if (page.messages.isEmpty()) {
                        hasMoreOlder = false
                        break
                    }
                    messages = TeamChatRules.mergeMessages(page.messages, messages)
                    hasMoreOlder = page.hasMore
                }
                if (messages.none { it.id == target.id }) {
                    pendingAnchorMessageId = null
                    errorMessage = "That pinned message is no longer available in this conversation."
                }
            } catch (error: Exception) {
                pendingAnchorMessageId = null
                errorMessage = error.message ?: "The pinned message could not be opened."
            } finally {
                loadingOlder = false
            }
        }
    }

    fun sendDraft() {
        val content = draft.trim()
        if (
            content.isEmpty() ||
            content.length > TeamChatRules.MAX_MESSAGE_LENGTH ||
            sending
        ) return

        val conversationId = activeConversationId ?: return
        scope.launch {
            sending = true
            errorMessage = ""
            try {
                val activeEditId = editingMessageId
                if (activeEditId != null) {
                    repository.editMessage(
                        organizationId = organizationId,
                        messageId = activeEditId,
                        senderId = userId,
                        content = content
                    )
                } else {
                    repository.sendMessage(
                        organizationId = organizationId,
                        conversationId = conversationId,
                        senderId = userId,
                        content = content,
                        replyToMessageId = replyToMessageId
                    )
                }
                draft = ""
                editingMessageId = null
                replyToMessageId = null
                // Realtime supplies the inserted message. Refresh is only a
                // fallback and must not turn a successful send into an error.
                runCatching {
                    repository.loadLatestMessages(organizationId, conversationId)
                }.onSuccess { page ->
                    messages = TeamChatRules.mergeMessages(messages, page.messages)
                }
            } catch (_: Exception) {
                errorMessage = "Your message could not be sent. Check your connection and try again."
            } finally {
                sending = false
            }
        }
    }

    LaunchedEffect(organizationId, userId) {
        try {
            notificationsRepository.observeNotifications(userId).collect { incoming ->
                unreadByConversation = NotificationRules.unreadByConversation(
                    incoming,
                    organizationId
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            refreshConversationUnreadCounts()
        }
    }

    LaunchedEffect(organizationId, userId) {
        try {
            val loadedMembers = memberRepository.loadTeamMembers(organizationId)
            membersByUserId = loadedMembers.associateBy { it.userId }
            val loadedConversations = repository.loadConversations(organizationId)
            conversations = loadedConversations
            refreshConversationUnreadCounts()
            val defaultConversationId = loadedConversations.firstOrNull {
                it.conversation.conversationType == "organization"
            }?.conversation?.id ?: loadedConversations.firstOrNull()?.conversation?.id
            if (activeConversationId == null) activeConversationId = defaultConversationId
        } catch (_: CancellationException) {
            throw CancellationException()
        } catch (_: Exception) {
            errorMessage = "Conversations could not load. Check your connection and try again."
        }
    }

    LaunchedEffect(openConversationId, conversations) {
        val requestedId = openConversationId ?: return@LaunchedEffect
        if (conversations.any { it.conversation.id == requestedId }) {
            activeConversationId = requestedId
            showConversationList = false
        }
    }

    LaunchedEffect(organizationId, openConversationId, openMessageId, activeConversationId) {
        val targetConversationId = openConversationId ?: return@LaunchedEffect
        val targetMessageId = openMessageId ?: return@LaunchedEffect
        // Do not mistake the previous conversation's messages for this destination.
        if (loadedConversationId != targetConversationId || loading) {
            snapshotFlow { loadedConversationId to loading }
                .first { (loadedId, isLoading) ->
                    loadedId == targetConversationId && !isLoading
                }
        }

        var pagesLoaded = 0
        while (messages.none { it.id == targetMessageId } && hasMoreOlder && pagesLoaded < 100) {
            val oldest = messages.firstOrNull() ?: break
            val page = try {
                repository.loadOlderMessages(organizationId, targetConversationId, oldest)
            } catch (_: Exception) {
                errorMessage = "The linked message could not be loaded. You can still browse this conversation."
                break
            }
            if (page.messages.isEmpty()) break
            messages = TeamChatRules.mergeMessages(page.messages, messages)
            hasMoreOlder = page.hasMore
            pagesLoaded++
        }

        if (messages.any { it.id == targetMessageId }) {
            pendingAnchorMessageId = targetMessageId
            pendingAnchorOffset = 0
            showConversationList = false
        } else {
            errorMessage = "The linked message is no longer available, but the conversation is open."
        }
    }

    LaunchedEffect(isRecordingVoice, recordingStartedAt) {
        while (isRecordingVoice) {
            recordingElapsedMs = (SystemClock.elapsedRealtime() - recordingStartedAt).coerceAtLeast(0L)
            val amplitude = runCatching { voiceRecorder?.maxAmplitude ?: 0 }.getOrDefault(0)
            val normalized = if (amplitude <= 0) {
                0.06f
            } else {
                (kotlin.math.ln(1f + amplitude.toFloat()) / kotlin.math.ln(32768f)).coerceIn(0.06f, 1f)
            }
            val capturedLevels = recordingWaveformLevels + normalized
            recordingWaveformLevels = if (capturedLevels.size <= 64) {
                capturedLevels
            } else {
                capturedLevels.chunked(2).map { bucket -> bucket.maxOrNull() ?: 0.06f }
            }
            delay(120)
        }
    }

    LaunchedEffect(activeVoiceMessageId, isVoicePlaying) {
        while (activeVoiceMessageId != null && isVoicePlaying) {
            val player = voicePlayer ?: break
            voicePositionMs = runCatching { player.currentPosition }.getOrDefault(voicePositionMs)
            delay(200)
        }
    }

    LaunchedEffect(voicePreviewReady, isVoicePreviewPlaying) {
        while (voicePreviewReady && isVoicePreviewPlaying) {
            val player = voicePlayer ?: break
            voicePreviewPositionMs = runCatching { player.currentPosition }.getOrDefault(voicePreviewPositionMs)
            delay(150)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { voicePlayer?.release() }
            voicePlayer = null
            isVoicePlaying = false
        }
    }

    LaunchedEffect(organizationId, activeConversationId) {
        runCatching { voicePlayer?.release() }
        voicePlayer = null
        activeVoiceMessageId = null
        isVoicePlaying = false
        isVoicePreparing = false
        voiceDurationMs = 0
        voicePositionMs = 0
        if (isRecordingVoice || voicePreviewReady) discardVoiceRecording()
        val conversationId = activeConversationId ?: return@LaunchedEffect
        messages = emptyList()
        loadedConversationId = null
        readStates = emptyList()
        reactions = emptyList()
        allPinnedMessages = emptyList()
        pinnedMessagesError = ""
        draft = ""
        replyToMessageId = null
        editingMessageId = null
        hasMoreOlder = false
        hasPositionedChatList = false
        lastMarkedMessageId = null
        loading = true
        reload()
    }

    LaunchedEffect(organizationId, activeConversationId) {
        val conversationId = activeConversationId ?: return@LaunchedEffect
        try {
            repository.observeNewMessages(conversationId).collect { event ->
                when (event) {
                    TeamChatRealtimeEvent.Connected -> reload()
                    is TeamChatRealtimeEvent.MessageReceived -> {
                        messages = TeamChatRules.mergeMessages(messages, listOf(event.message))
                        loading = false
                        errorMessage = ""
                    }
                    is TeamChatRealtimeEvent.MessageUpdated -> {
                        messages = TeamChatRules.mergeMessages(messages, listOf(event.message))
                        allPinnedMessages = if (event.message.pinnedAt == null) {
                            allPinnedMessages.filterNot { it.id == event.message.id }
                        } else {
                            (allPinnedMessages.filterNot { it.id == event.message.id } + event.message)
                                .sortedWith(
                                    compareByDescending<TeamChatMessageDto> { it.pinnedAt }
                                        .thenByDescending { it.createdAt }
                                )
                        }
                    }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (messages.isEmpty()) {
                errorMessage = "Live updates are unavailable. Loading messages once without the live connection."
            } else {
                errorMessage = "Live updates are temporarily unavailable. Your loaded messages remain available."
            }
            reload()
        }
    }

    LaunchedEffect(organizationId, activeConversationId) {
        val conversationId = activeConversationId ?: return@LaunchedEffect
        try {
            repository.observeReactions(organizationId).collect { incoming ->
                reactions = incoming
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            runCatching { repository.loadReactions(organizationId) }
                .onSuccess { reactions = it }
        }
    }

    LaunchedEffect(organizationId, activeConversationId) {
        val conversationId = activeConversationId ?: return@LaunchedEffect
        try {
            repository.observeReadStates(organizationId, conversationId).collect { incoming ->
                readStates = incoming
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            runCatching { repository.loadReadStates(organizationId, conversationId) }
                .onSuccess { readStates = it }
        }
    }

    LaunchedEffect(showConversationDetails, organizationId, activeConversationId) {
        if (!showConversationDetails) return@LaunchedEffect
        val conversationId = activeConversationId ?: return@LaunchedEffect
        loadingPinnedMessages = true
        pinnedMessagesError = ""
        try {
            allPinnedMessages = repository.loadPinnedMessages(organizationId, conversationId)
        } catch (error: Exception) {
            pinnedMessagesError = error.message ?: "Pinned messages could not be loaded."
        } finally {
            loadingPinnedMessages = false
        }
    }

    LaunchedEffect(pendingAnchorMessageId, messages.size, hasMoreOlder) {
        val anchorId = pendingAnchorMessageId ?: return@LaunchedEffect
        val messageIndex = messages.indexOfFirst { it.id == anchorId }
        if (messageIndex >= 0) {
            listState.scrollToItem(
                index = messageIndex + if (hasMoreOlder) 1 else 0,
                scrollOffset = pendingAnchorOffset
            )
            pendingAnchorMessageId = null
            hasPositionedChatList = true
        }
    }

    LaunchedEffect(organizationId, activeConversationId, messages.size, messages.lastOrNull()?.id, hasMoreOlder) {
        if (messages.isEmpty() || pendingAnchorMessageId != null) return@LaunchedEffect

        val messageById = messages.withIndex().associate { it.value.id to it.index }
        val lastVisibleMessageIndex = listState.layoutInfo.visibleItemsInfo
            .mapNotNull { item -> (item.key as? String)?.let(messageById::get) }
            .maxOrNull() ?: -1
        if (
            TeamChatRules.shouldFollowLatest(
                lastVisibleItemIndex = lastVisibleMessageIndex,
                totalItemCount = messages.size,
                hasPositionedList = hasPositionedChatList
            )
        ) {
            listState.animateScrollToItem(messages.lastIndex + if (hasMoreOlder) 1 else 0)
        }
        hasPositionedChatList = true
    }

    // The highest chronological message currently visible becomes the member's
    // read cursor. The database rejects backward cursor movement.
    LaunchedEffect(organizationId, activeConversationId, userId) {
        snapshotFlow {
            val messageById = messages.associateBy { it.id }
            listState.layoutInfo.visibleItemsInfo
                .mapNotNull { item -> (item.key as? String)?.let(messageById::get) }
                .maxWithOrNull(compareBy<TeamChatMessageDto> { it.createdAt }.thenBy { it.id })
                ?.id
        }.distinctUntilChanged().collect { visibleMessageId ->
            val visibleMessage = messages.firstOrNull { it.id == visibleMessageId } ?: return@collect
            if (visibleMessage.id == lastMarkedMessageId) return@collect

            val ownCursor = readStates.firstOrNull { it.userId == userId }
            val readThroughMessageId = if (
                ownCursor != null && TeamChatRules.hasReadMessage(ownCursor, visibleMessage)
            ) {
                // Use the persisted cursor itself when it is already ahead of
                // the visible row, so upgrade cleanup reaches every stale alert.
                ownCursor.lastReadMessageId
            } else {
                val readResult = runCatching {
                    repository.markAsRead(activeConversationId ?: return@collect, userId, visibleMessage.id)
                }
                if (readResult.isFailure) return@collect
                visibleMessage.id
            }

            // Also reconcile notifications when an existing cursor is already
            // ahead of this message; older app versions could leave alerts for
            // history that was outside their loaded page.
            lastMarkedMessageId = visibleMessage.id
            runCatching {
                notificationsRepository.markTeamChatNotificationsReadThrough(
                    organizationId = organizationId,
                    throughMessageId = readThroughMessageId,
                    userId = userId
                )
            }
            refreshConversationUnreadCounts()
        }
    }

    val normalizedDraft = draft.trim()
    val currentUserReadState = readStates.firstOrNull { it.userId == userId }
    val recentUnreadCount = TeamChatRules.unreadCount(messages, currentUserReadState, userId)
    val currentMemberIds = membersByUserId.keys

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val activeSummary = conversations.firstOrNull {
            it.conversation.id == activeConversationId
        }
        val activeConversation = activeSummary?.conversation
        val activeTitle = when (activeConversation?.conversationType) {
            "organization" -> organizationName
            "direct" -> activeSummary.members.firstOrNull { it.userId != userId }
                ?.let { membersByUserId[it.userId]?.displayName } ?: "Direct message"
            else -> activeConversation?.title ?: "Group chat"
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = {
                if (!showConversationList) showConversationList = true else onBack()
            }) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    if (showConversationList) "Messages" else activeTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                )
                Text(
                    if (showConversationList) organizationName else when (activeConversation?.conversationType) {
                        "organization" -> "Church-wide conversation"
                        "direct" -> "Private direct message"
                        else -> "${activeSummary?.members?.size ?: 0} group members"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!showConversationList && activeSummary != null) {
                IconButton(onClick = { showConversationDetails = true }) {
                    Icon(Icons.Default.Info, contentDescription = "Conversation details")
                }
            }
            if (showConversationList && canParticipateInChat) {
                IconButton(
                    onClick = { showNewConversationDialog = true },
                    enabled = membersByUserId.isNotEmpty()
                ) {
                    Icon(Icons.Default.Add, contentDescription = "New message or group")
                }
            }
        }

        if (recentUnreadCount > 0) {
            Text(
                "$recentUnreadCount unread messages in the loaded history",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        val pinnedMessages = messages.filter { it.pinnedAt != null }
        if (pinnedMessages.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Pinned messages · ${pinnedMessages.size}", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary)
                pinnedMessages.forEach { pinnedMessage ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("📌")
                            Text(pinnedMessage.content.ifBlank { "Attachment" }, modifier = Modifier.weight(1f),
                                maxLines = 2, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        if (errorMessage.isNotBlank()) {
            UnityHubInlineFeedback(
                message = errorMessage,
                tone = UnityHubFeedbackTone.Warning
            )
        }

        if (showConversationList) {
            if (conversations.isEmpty()) {
                UnityHubLoadingState(
                    label = "Loading conversations",
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    centered = true
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(conversations, key = { it.conversation.id }) { entry ->
                        val conversation = entry.conversation
                        val title = when (conversation.conversationType) {
                            "organization" -> organizationName
                            "direct" -> entry.members.firstOrNull { it.userId != userId }
                                ?.let { membersByUserId[it.userId]?.displayName } ?: "Direct message"
                            else -> conversation.title ?: "Group chat"
                        }
                        val subtitle = when (conversation.conversationType) {
                            "organization" -> "Everyone in the organization"
                            "direct" -> "Direct message"
                            else -> entry.members.mapNotNull { membersByUserId[it.userId]?.displayName }
                                .take(4).joinToString(" · ")
                        }
                        val unreadCount = unreadByConversation[conversation.id] ?: 0
                        UnityHubSelectableCard(
                            selected = conversation.id == activeConversationId,
                            onClick = {
                                activeConversationId = conversation.id
                                showConversationList = false
                            },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                        ) {
                            UnityHubListItem(
                                title = title,
                                subtitle = subtitle,
                                trailingContent = if (unreadCount > 0) {
                                    {
                                        UnityHubStatusChip(
                                            label = if (unreadCount > 99) "99+" else unreadCount.toString(),
                                            tone = UnityHubFeedbackTone.Success
                                        )
                                    }
                                } else null
                            )
                        }
                    }
                }
            }
        } else if (loading && messages.isEmpty()) {
            UnityHubLoadingState(
                label = "Loading messages",
                modifier = Modifier.weight(1f).fillMaxWidth(),
                centered = true
            )
        } else if (messages.isEmpty()) {
            UnityHubEmptyState(
                title = "Start the conversation",
                description = "Share an update, ask a question, or encourage your worship team.",
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasMoreOlder) {
                    item(key = "load-older-messages") {
                        TextButton(
                            onClick = { loadOlderMessages() },
                            enabled = !loadingOlder,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            if (loadingOlder) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.size(8.dp))
                                Text("Loading older messages")
                            } else {
                                Text("Load older messages")
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { message ->
                    val member = membersByUserId[message.senderId]
                    TeamChatMessageBubble(
                        message = message,
                        isOwnMessage = message.senderId == userId,
                        senderName = if (message.senderId == userId) "You" else member?.displayName ?: "Team member",
                        avatarUrl = AccountRepository(client).publicMediaUrl(member?.avatarPath),
                        readByCount = TeamChatRules.readByCount(
                            message = message,
                            readStates = readStates,
                            currentMemberIds = currentMemberIds
                        ),
                        reactions = reactions.filter { it.messageId == message.id },
                        currentUserId = userId,
                        canInteract = canParticipateInChat,
                        replyPreview = message.replyToMessageId?.let { replyId ->
                            messages.firstOrNull { it.id == replyId }?.let { parent ->
                                "${membersByUserId[parent.senderId]?.displayName ?: "Team member"}: ${parent.content}"
                            } ?: "Earlier message"
                        },
                        onOpenProfile = { member?.let(onOpenMemberProfile) },
                        onReply = {
                            editingMessageId = null
                            replyToMessageId = message.id
                        },
                        onEdit = {
                            editingMessageId = message.id
                            replyToMessageId = null
                            draft = message.content
                        },
                        onDelete = {
                            scope.launch {
                                val conversationId = activeConversationId ?: return@launch
                                runCatching {
                                    repository.deleteMessage(organizationId, message.id, userId)
                                    val page = repository.loadLatestMessages(organizationId, conversationId)
                                    messages = TeamChatRules.mergeMessages(messages, page.messages)
                                }.onFailure {
                                    errorMessage = "This message could not be deleted. Try again."
                                }
                            }
                        },
                        onPin = { shouldPin ->
                            scope.launch {
                                val conversationId = activeConversationId ?: return@launch
                                runCatching {
                                    repository.setPinned(organizationId, message.id, userId, shouldPin)
                                    val page = repository.loadLatestMessages(organizationId, conversationId)
                                    messages = TeamChatRules.mergeMessages(messages, page.messages)
                                    allPinnedMessages = repository.loadPinnedMessages(organizationId, conversationId)
                                }.onFailure { error ->
                                    errorMessage = error.message ?: "The pin change could not be saved."
                                }
                            }
                        },
                        onReact = { emoji ->
                            scope.launch {
                                runCatching {
                                    repository.toggleReaction(organizationId, message.id, userId, emoji)
                                }.onFailure {
                                    errorMessage = "Your reaction could not be saved. Try again."
                                }
                            }
                        },
                        onOpenAttachment = {
                            val path = message.attachmentPath
                            if (!path.isNullOrBlank()) {
                                openStorageFile(path, message.attachmentMimeType ?: "*/*")
                            }
                        },
                        onPlayVoice = {
                            val path = message.attachmentPath
                            if (!path.isNullOrBlank()) playVoiceMessage(path, message.id)
                        },
                        isVoicePlaying = activeVoiceMessageId == message.id && isVoicePlaying,
                        isVoicePreparing = activeVoiceMessageId == message.id && isVoicePreparing,
                        voiceProgress = if (activeVoiceMessageId == message.id && voiceDurationMs > 0)
                            voicePositionMs.toFloat() / voiceDurationMs.toFloat() else 0f,
                        voicePositionMs = if (activeVoiceMessageId == message.id) voicePositionMs else 0,
                        voiceDurationMs = if (activeVoiceMessageId == message.id) voiceDurationMs else 0,
                        onSeekVoice = { fraction ->
                            val player = voicePlayer
                            if (player != null && voiceDurationMs > 0) {
                                val target = (fraction * voiceDurationMs).toInt().coerceIn(0, voiceDurationMs)
                                runCatching { player.seekTo(target) }
                                voicePositionMs = target
                            }
                        }
                    )
                }
            }
        }

        if (!showConversationList && canParticipateInChat) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (editingMessageId != null || replyToMessageId != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (editingMessageId != null) "Editing your message"
                        else "Replying to ${messages.firstOrNull { it.id == replyToMessageId }?.let { "message from " + (membersByUserId[it.senderId]?.displayName ?: "team member") } ?: "an earlier message"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(onClick = {
                        editingMessageId = null
                        replyToMessageId = null
                        draft = ""
                    }) { Text("Cancel") }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (draft.isBlank() && editingMessageId == null && !isRecordingVoice) {
                    IconButton(onClick = { documentPicker.launch(arrayOf("*/*")) },
                        enabled = !sending && !uploadingAttachment) {
                        Icon(Icons.Default.AttachFile, contentDescription = "Attach a file")
                    }
                    IconButton(onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }, enabled = !sending && !uploadingAttachment) {
                        Icon(Icons.Default.Image, contentDescription = "Choose a photo")
                    }
                }
                if (isRecordingVoice) {
                    Row(
                        modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                            .pointerInput(isRecordingVoice) {
                                detectHorizontalDragGestures(
                                    onHorizontalDrag = { _, dragAmount ->
                                        recordingDragDistance = (recordingDragDistance + dragAmount).coerceAtMost(0f)
                                    },
                                    onDragEnd = {
                                        if (recordingDragDistance < -120f) discardVoiceRecording()
                                        recordingDragDistance = 0f
                                    },
                                    onDragCancel = { recordingDragDistance = 0f }
                                )
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (recordingDragDistance < -24f) "Release to cancel" else "‹ Swipe left to cancel",
                            color = if (recordingDragDistance < -24f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall
                        )
                        Spacer(Modifier.weight(1f))
                        VoiceWaveform(
                            levels = recordingWaveformLevels,
                            progress = 1f,
                            modifier = Modifier.weight(1f).height(30.dp)
                        )
                        Text(formatVoiceTime(recordingElapsedMs.toInt()), style = MaterialTheme.typography.labelLarge)
                    }
                    IconButton(onClick = { discardVoiceRecording() }) {
                        Icon(Icons.Default.Close, contentDescription = "Discard recording")
                    }
                    IconButton(onClick = { stopVoiceRecordingForPreview() }, enabled = !sending && !uploadingAttachment) {
                        Icon(Icons.Default.Stop, contentDescription = "Finish recording and preview")
                    }
                } else if (voicePreviewReady) {
                    IconButton(
                        onClick = { toggleVoicePreview() },
                        enabled = !sending && !uploadingAttachment && isVoicePreviewPrepared
                    ) {
                        if (!isVoicePreviewPrepared) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                if (isVoicePreviewPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isVoicePreviewPlaying) "Pause preview" else "Play preview"
                            )
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("Voice preview", style = MaterialTheme.typography.labelMedium)
                        VoiceWaveform(
                            levels = recordingWaveformLevels,
                            progress = if (voicePreviewDurationMs > 0)
                                voicePreviewPositionMs.toFloat() / voicePreviewDurationMs else 0f,
                            modifier = Modifier.fillMaxWidth().height(24.dp)
                        )
                        Slider(
                            value = if (voicePreviewDurationMs > 0)
                                (voicePreviewPositionMs.toFloat() / voicePreviewDurationMs).coerceIn(0f, 1f) else 0f,
                            onValueChange = { seekVoicePreview(it) },
                            enabled = isVoicePreviewPrepared
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(formatVoiceTime(voicePreviewPositionMs), style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatVoiceTime(voicePreviewDurationMs.takeIf { it > 0 } ?: recordingElapsedMs.toInt()),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { discardVoiceRecording() }) {
                        Icon(Icons.Default.Close, contentDescription = "Discard voice preview")
                    }
                    Button(onClick = { sendVoicePreview() }, enabled = !sending && !uploadingAttachment) {
                        Text(if (sending || uploadingAttachment) "Sending" else "Send")
                    }
                } else if (draft.isBlank() && editingMessageId == null) {
                    IconButton(
                        onClick = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                PackageManager.PERMISSION_GRANTED
                            ) {
                                beginVoiceRecording()
                            } else {
                                microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        enabled = !sending && !uploadingAttachment && editingMessageId == null
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = "Record a voice message")
                    }
                }
                if (!isRecordingVoice) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= TeamChatRules.MAX_MESSAGE_LENGTH) draft = it },
                        modifier = Modifier.weight(1f).animateContentSize(),
                        placeholder = { Text(if (editingMessageId != null) "Edit message…" else "Message…") },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(onSend = { sendDraft() }),
                        minLines = 1,
                        maxLines = 5,
                        enabled = !sending
                    )
                    IconButton(
                        onClick = { sendDraft() },
                        enabled = normalizedDraft.isNotEmpty() &&
                            normalizedDraft.length <= TeamChatRules.MAX_MESSAGE_LENGTH &&
                            !sending
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = if (editingMessageId != null) "Save edited message" else "Send message"
                        )
                    }
    
                }
            }
        } else if (!showConversationList) {
            Text(
                "Guest access · You can read messages and open shared attachments, but sending, reacting and editing are disabled.",
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    
    if (showConversationDetails) {
        val detailConversation = conversations.firstOrNull {
            it.conversation.id == activeConversationId
        }
        if (detailConversation != null) {
            val conversation = detailConversation.conversation
            val isGroup = conversation.conversationType == "group"
            val isGroupOwner = canParticipateInChat && (
                role?.trim()?.lowercase() == "admin" || detailConversation.members.any {
                    it.userId == userId && it.memberRole == "owner"
                }
            )
            val isGroupModerator = canParticipateInChat && detailConversation.members.any {
                it.userId == userId && it.memberRole == "moderator"
            }
            val canManageGroupMembers = isGroupOwner || isGroupModerator
            val detailTitle = when (conversation.conversationType) {
                "organization" -> organizationName
                "direct" -> detailConversation.members.firstOrNull { it.userId != userId }
                    ?.let { membersByUserId[it.userId]?.displayName } ?: "Direct message"
                else -> conversation.title ?: "Group chat"
            }
            AlertDialog(
                onDismissRequest = { showConversationDetails = false },
                title = { Text(detailTitle) },
                text = {
                    Column(
                        modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            when (conversation.conversationType) {
                                "organization" -> "Organization-wide conversation"
                                "direct" -> "Private direct conversation"
                                else -> "Group conversation"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Pinned messages", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.weight(1f))
                            Text(
                                allPinnedMessages.size.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        when {
                            loadingPinnedMessages -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                                }
                            }
                            pinnedMessagesError.isNotBlank() -> {
                                Text(
                                    pinnedMessagesError,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            allPinnedMessages.isEmpty() -> {
                                Text(
                                    "No pinned messages yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            else -> {
                                allPinnedMessages.forEach { pinned ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            openPinnedMessage(pinned)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.PushPin,
                                                contentDescription = "Pinned message",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    pinned.content.ifBlank {
                                                        pinned.attachmentName ?: "Shared an attachment"
                                                    },
                                                    maxLines = 3,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                                val pinnerName = pinned.pinnedBy
                                                    ?.let { membersByUserId[it]?.displayName }
                                                    ?: if (pinned.pinnedBy == userId) "You" else "A team member"
                                                Text(
                                                    "Pinned by $pinnerName · ${formatChatTime(pinned.pinnedAt ?: pinned.createdAt)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (isGroup && isGroupOwner) {
                            OutlinedTextField(
                                value = groupTitleDraft.ifBlank { detailTitle },
                                onValueChange = { if (it.length <= 80) groupTitleDraft = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("Group name") }
                            )
                            TextButton(
                                onClick = {
                                    val newTitle = groupTitleDraft.trim()
                                    scope.launch {
                                        runCatching { repository.renameGroupConversation(conversation.id, newTitle) }
                                            .onSuccess {
                                                conversations = repository.loadConversations(organizationId)
                                                groupTitleDraft = ""
                                            }
                                            .onFailure { errorMessage = it.message ?: "Group name could not be updated." }
                                    }
                                },
                                enabled = groupTitleDraft.trim().length in 2..80 && groupTitleDraft.trim() != detailTitle
                            ) { Text("Save group name") }
                        }
                        Text(
                            if (detailConversation.members.size == 1) "1 member" else "${detailConversation.members.size} members",
                            style = MaterialTheme.typography.labelLarge
                        )
                        if (isGroup && canManageGroupMembers) {
                            TextButton(onClick = { showAddGroupMemberDialog = true }) {
                                Text("Add member")
                            }
                            if (isGroupModerator && !isGroupOwner) {
                                Text(
                                    "Moderators can add members and remove regular members.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        detailConversation.members
                            .sortedBy { membersByUserId[it.userId]?.displayName?.lowercase().orEmpty() }
                            .forEach { member ->
                                val memberProfile = membersByUserId[member.userId]
                                val memberName = memberProfile?.displayName
                                    ?: if (member.userId == userId) "You" else "Team member"
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(memberName, style = MaterialTheme.typography.bodyMedium)
                                        val memberRoleLabel = when (member.memberRole) {
                                            "owner" -> "Owner"
                                            "moderator" -> "Moderator"
                                            else -> "Member"
                                        }
                                        Text(
                                            if (member.userId == userId) "You · $memberRoleLabel" else memberRoleLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (memberProfile != null && member.userId != userId) {
                                            TextButton(onClick = { onOpenMemberProfile(memberProfile) }) {
                                                Text("Profile")
                                            }
                                        }
                                        if (isGroup && isGroupOwner && member.userId != userId &&
                                            member.memberRole != "owner"
                                        ) {
                                            var roleMenuExpanded by remember(member.userId) { mutableStateOf(false) }
                                            Box {
                                                TextButton(
                                                    onClick = { roleMenuExpanded = true },
                                                    enabled = changingGroupMemberId != member.userId
                                                ) {
                                                    Text(if (changingGroupMemberId == member.userId) "Updating" else "Role")
                                                }
                                                DropdownMenu(
                                                    expanded = roleMenuExpanded,
                                                    onDismissRequest = { roleMenuExpanded = false }
                                                ) {
                                                    listOf("moderator", "member").forEach { targetRole ->
                                                        DropdownMenuItem(
                                                            text = {
                                                                Text(if (targetRole == "moderator") "Make moderator" else "Make member")
                                                            },
                                                            enabled = member.memberRole != targetRole &&
                                                                GroupChatPermissionRules.canChangeMemberRole("owner", member.memberRole) &&
                                                                changingGroupMemberId == null,
                                                            onClick = {
                                                                roleMenuExpanded = false
                                                                if (!GroupChatPermissionRules.canChangeMemberRole("owner", member.memberRole)) {
                                                                    errorMessage = "Only a group owner can change member permissions."
                                                                    return@DropdownMenuItem
                                                                }
                                                                changingGroupMemberId = member.userId
                                                                scope.launch {
                                                                    runCatching {
                                                                        repository.setGroupMemberRole(conversation.id, member.userId, targetRole)
                                                                    }.onSuccess {
                                                                        conversations = repository.loadConversations(organizationId)
                                                                    }.onFailure {
                                                                        errorMessage = it.message ?: "Member permissions could not be updated."
                                                                    }
                                                                    changingGroupMemberId = null
                                                                }
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        val actorRole = if (isGroupOwner) "owner" else if (isGroupModerator) "moderator" else "member"
                                        val canRemoveThisMember = GroupChatPermissionRules.canRemoveMember(actorRole, member.memberRole)
                                        if (isGroup && canRemoveThisMember && memberProfile != null &&
                                            member.userId != userId
                                        ) {
                                            TextButton(onClick = { pendingGroupRemoval = memberProfile }) {
                                                Text("Remove", color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showConversationDetails = false }) { Text("Done") }
                }
            )
        }
    }

    if (showAddGroupMemberDialog && canParticipateInChat) {
        val currentGroup = conversations.firstOrNull { it.conversation.id == activeConversationId }
        val currentIds = currentGroup?.members?.map { it.userId }?.toSet().orEmpty()
        val currentActorRole = if (role?.trim()?.lowercase() == "admin") "owner"
            else currentGroup?.members?.firstOrNull { it.userId == userId }?.memberRole.orEmpty()
        AlertDialog(
            onDismissRequest = { showAddGroupMemberDialog = false },
            title = { Text("Add group member") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    membersByUserId.values
                        .filter { it.userId !in currentIds }
                        .sortedBy { it.displayName.lowercase() }
                        .forEach { candidate ->
                            TextButton(
                                onClick = {
                                    val conversationId = activeConversationId ?: return@TextButton
                                    if (!GroupChatPermissionRules.canManageMembers(currentActorRole)) {
                                        errorMessage = "You do not have permission to add group members."
                                        return@TextButton
                                    }
                                    scope.launch {
                                        runCatching { repository.addGroupMember(conversationId, candidate.userId) }
                                            .onSuccess {
                                                conversations = repository.loadConversations(organizationId)
                                                showAddGroupMemberDialog = false
                                            }
                                            .onFailure { errorMessage = it.message ?: "Member could not be added." }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(candidate.displayName) }
                        }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddGroupMemberDialog = false }) { Text("Done") }
            }
        )
    }

    if (canParticipateInChat) pendingGroupRemoval?.let { memberToRemove ->
        AlertDialog(
            onDismissRequest = { pendingGroupRemoval = null },
            title = { Text("Remove ${memberToRemove.displayName}?") },
            text = { Text("They will no longer be able to view or send messages in this group.") },
            confirmButton = {
                TextButton(onClick = {
                    val conversationId = activeConversationId
                    val currentGroup = conversations.firstOrNull {
                        it.conversation.id == conversationId
                    } ?: return@TextButton
                    val targetRole = currentGroup.members.firstOrNull {
                        it.userId == memberToRemove.userId
                    }?.memberRole ?: return@TextButton
                    val actorRole = if (role?.trim()?.lowercase() == "admin") "owner"
                        else currentGroup.members.firstOrNull { it.userId == userId }?.memberRole.orEmpty()
                    if (!GroupChatPermissionRules.canRemoveMember(actorRole, targetRole)) {
                        errorMessage = "You do not have permission to remove this group member."
                        return@TextButton
                    }
                    pendingGroupRemoval = null
                    if (conversationId != null) {
                        scope.launch {
                            runCatching { repository.removeGroupMember(conversationId, memberToRemove.userId) }
                                .onSuccess {
                                    conversations = repository.loadConversations(organizationId)
                                    if (memberToRemove.userId == userId) {
                                        activeConversationId = conversations.firstOrNull()?.conversation?.id
                                    }
                                }
                                .onFailure { errorMessage = it.message ?: "Member could not be removed." }
                        }
                    }
                }) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { pendingGroupRemoval = null }) { Text("Cancel") }
            }
        )
    }

    if (showNewConversationDialog && canParticipateInChat) {
        NewChatConversationDialog(
            members = membersByUserId.values.sortedBy { it.displayName.lowercase() },
            currentUserId = userId,
            onDismiss = { showNewConversationDialog = false },
            onOpenDirect = { otherUserId ->
                scope.launch {
                    runCatching {
                        repository.getOrCreateDirectConversation(organizationId, otherUserId)
                    }.onSuccess { conversationId ->
                        conversations = repository.loadConversations(organizationId)
                        activeConversationId = conversationId
                        showConversationList = false
                        showNewConversationDialog = false
                    }.onFailure { error ->
                        errorMessage = error.message ?: "The direct message could not be opened."
                    }
                }
            },
            onCreateGroup = { title, selectedUserIds ->
                scope.launch {
                    runCatching {
                        repository.createGroupConversation(organizationId, title, selectedUserIds)
                    }.onSuccess { conversationId ->
                        conversations = repository.loadConversations(organizationId)
                        activeConversationId = conversationId
                        showConversationList = false
                        showNewConversationDialog = false
                    }.onFailure { error ->
                        errorMessage = error.message ?: "The group could not be created."
                    }
                }
            }
        )
    }
}

@Composable
private fun NewChatConversationDialog(
    members: List<ServiceMemberOption>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onOpenDirect: (String) -> Unit,
    onCreateGroup: (String, List<String>) -> Unit
) {
    var mode by remember { mutableStateOf("Direct message") }
    var groupType by remember { mutableStateOf("Musicians") }
    var customTitle by remember { mutableStateOf("") }
    var selectedMembers by remember { mutableStateOf<Set<String>>(emptySet()) }
    val groupTypes = listOf("Musicians", "Instrumentalists", "Singers", "Dancers", "Multimedia", "Custom")
    val groupTitle = if (groupType == "Custom") customTitle.trim() else groupType

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New conversation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == "Direct message",
                        onClick = { mode = "Direct message" },
                        label = { Text("Direct") }
                    )
                    FilterChip(
                        selected = mode == "Group chat",
                        onClick = { mode = "Group chat" },
                        label = { Text("Group") }
                    )
                }
                if (mode == "Direct message") {
                    Text("Choose a team member to start or reopen your private conversation.")
                    Column(
                        modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        members.filter { it.userId != currentUserId }.forEach { member ->
                            TextButton(
                                onClick = { onOpenDirect(member.userId) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(member.displayName)
                                    Text("Message", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                } else {
                    Text("Choose a ministry group or create a custom group.")
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        groupTypes.forEach { option ->
                            FilterChip(
                                selected = groupType == option,
                                onClick = { groupType = option },
                                label = { Text(option) }
                            )
                        }
                    }
                    if (groupType == "Custom") {
                        OutlinedTextField(
                            value = customTitle,
                            onValueChange = { if (it.length <= 80) customTitle = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Group name") }
                        )
                    }
                    Text("Select group members", style = MaterialTheme.typography.labelLarge)
                    Column(
                        modifier = Modifier.heightIn(max = 250.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        members.filter { it.userId != currentUserId }.forEach { member ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    selectedMembers = if (member.userId in selectedMembers) {
                                        selectedMembers - member.userId
                                    } else {
                                        selectedMembers + member.userId
                                    }
                                },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = member.userId in selectedMembers,
                                    onCheckedChange = { checked ->
                                        selectedMembers = if (checked) selectedMembers + member.userId
                                        else selectedMembers - member.userId
                                    }
                                )
                                Text(member.displayName)
                            }
                        }
                    }
                    Text(
                        "You will be included as the group creator.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            if (mode == "Group chat") {
                TextButton(
                    onClick = { onCreateGroup(groupTitle, selectedMembers.toList()) },
                    enabled = groupTitle.length in 2..80 && selectedMembers.isNotEmpty()
                ) { Text("Create group") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private data class TeamChatEmojiOption(
    val emoji: String,
    val keywords: String
)

private data class TeamChatEmojiGroup(
    val label: String,
    val emojis: List<TeamChatEmojiOption>
)

private fun emojiOptions(vararg entries: Pair<String, String>) =
    entries.map { (emoji, keywords) -> TeamChatEmojiOption(emoji, keywords) }

private val TEAM_CHAT_EMOJI_GROUPS = listOf(
    TeamChatEmojiGroup(
        "Smileys",
        emojiOptions(
            "😀" to "grinning smile happy", "😃" to "smile happy open mouth",
            "😄" to "smile happy eyes", "😁" to "grin smile", "😆" to "laugh squint",
            "😂" to "laugh tears joy", "🤣" to "rolling laugh funny", "😊" to "blush smile",
            "😇" to "angel halo", "🙂" to "slight smile", "😉" to "wink",
            "😍" to "heart eyes love", "🥰" to "smiling hearts love", "😘" to "kiss",
            "😋" to "yum delicious", "🤗" to "hug", "🤔" to "think wondering",
            "😎" to "cool sunglasses", "🥲" to "smile tear", "😭" to "cry sob",
            "😢" to "sad cry", "😅" to "sweat smile", "🙄" to "eye roll",
            "😴" to "sleep tired", "😤" to "frustrated", "😡" to "angry",
            "🤯" to "mind blown shocked", "🥹" to "touched grateful"
        )
    ),
    TeamChatEmojiGroup(
        "People",
        emojiOptions(
            "👍" to "thumbs up like approve", "👎" to "thumbs down dislike",
            "👏" to "clap applause", "🙌" to "raised hands praise",
            "🙏" to "prayer pray thanks", "👌" to "ok perfect",
            "🤝" to "handshake agree", "💪" to "strong muscle",
            "👋" to "wave hello goodbye", "🫶" to "heart hands love",
            "✌️" to "peace victory", "🤟" to "love you sign",
            "🤲" to "palms up prayer", "🖐️" to "raised hand",
            "👊" to "fist bump", "💃" to "dance", "🕺" to "dancing",
            "👐" to "open hands", "🤗" to "hug"
        )
    ),
    TeamChatEmojiGroup(
        "Hearts",
        emojiOptions(
            "❤️" to "red heart love", "🧡" to "orange heart", "💛" to "yellow heart",
            "💚" to "green heart", "💙" to "blue heart", "💜" to "purple heart",
            "🖤" to "black heart", "🤍" to "white heart", "🤎" to "brown heart",
            "💔" to "broken heart", "💕" to "two hearts", "💞" to "revolving hearts",
            "💓" to "beating heart", "💗" to "growing heart", "💖" to "sparkling heart",
            "💘" to "heart arrow", "💝" to "heart ribbon", "❤️‍🔥" to "heart fire",
            "❤️‍🩹" to "mending heart"
        )
    ),
    TeamChatEmojiGroup(
        "Celebration",
        emojiOptions(
            "🎉" to "party celebration", "🎊" to "confetti", "🥳" to "party face",
            "🎂" to "birthday cake", "🏆" to "trophy winner", "🌟" to "glowing star",
            "⭐" to "star", "✨" to "sparkles shine", "🔥" to "fire hot",
            "💯" to "hundred perfect", "🎶" to "music notes", "🎸" to "guitar",
            "🎤" to "microphone singing", "🎹" to "piano keyboard", "🎧" to "headphones",
            "🌈" to "rainbow", "☀️" to "sun", "🌻" to "sunflower",
            "🌿" to "leaf green", "🕊️" to "dove peace"
        )
    ),
    TeamChatEmojiGroup(
        "Faith",
        emojiOptions(
            "✝️" to "cross christian faith", "🙏" to "prayer pray worship",
            "🕊️" to "dove holy spirit peace", "📖" to "bible scripture word",
            "🙌" to "praise worship hands", "🎵" to "music worship song",
            "🎶" to "music worship", "🤍" to "white heart", "✨" to "glory shine",
            "🌅" to "sunrise morning hope", "🌱" to "growth new life", "🕯️" to "candle light"
        )
    )
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun TeamChatMessageBubble(
    message: TeamChatMessageDto,
    isOwnMessage: Boolean,
    senderName: String,
    avatarUrl: String?,
    readByCount: Int,
    reactions: List<TeamChatReactionDto>,
    currentUserId: String,
    canInteract: Boolean,
    replyPreview: String?,
    onOpenProfile: () -> Unit,
    onReply: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPin: (Boolean) -> Unit,
    onReact: (String) -> Unit,
    onOpenAttachment: () -> Unit,
    onPlayVoice: () -> Unit,
    isVoicePlaying: Boolean,
    isVoicePreparing: Boolean,
    voiceProgress: Float,
    voicePositionMs: Int,
    voiceDurationMs: Int,
    onSeekVoice: (Float) -> Unit
) {
    var menuExpanded by remember(message.id) { mutableStateOf(false) }
    val context = LocalContext.current
    var showQuickReactionTray by remember(message.id) { mutableStateOf(false) }
    var showMessageActions by remember(message.id) { mutableStateOf(false) }
    var swipeOffsetPx by remember(message.id) { mutableFloatStateOf(0f) }
    val animatedSwipeOffset by animateFloatAsState(
        targetValue = swipeOffsetPx,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "chat-reply-swipe"
    )
    var showEmojiPicker by remember(message.id) { mutableStateOf(false) }
    var showDeleteConfirmation by remember(message.id) { mutableStateOf(false) }
    var emojiSearch by remember(message.id) { mutableStateOf("") }
    var selectedEmojiCategory by remember(message.id) { mutableStateOf("Smileys") }
    val isDeleted = message.deletedAt != null
    val isPinned = message.pinnedAt != null
    val groupedReactions = reactions.groupBy { it.emoji }.toSortedMap()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isOwnMessage) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!isOwnMessage) {
            Box(
                modifier = Modifier.padding(end = 7.dp, bottom = 3.dp).size(34.dp)
                    .clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(onClick = onOpenProfile),
                contentAlignment = Alignment.Center
            ) {
                if (!avatarUrl.isNullOrBlank()) {
                    AsyncImage(model = avatarUrl, contentDescription = "${senderName} profile photo",
                        modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                } else Text(senderName.take(1).uppercase(), color = MaterialTheme.colorScheme.primary)
            }
        }

        Box {
            Column(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .graphicsLayer { translationX = animatedSwipeOffset }
                    .pointerInput(message.id, canInteract, isDeleted) {
                        var horizontalDrag = 0f
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, dragAmount ->
                                horizontalDrag += dragAmount
                                swipeOffsetPx = (swipeOffsetPx + dragAmount).coerceIn(-88f, 88f)
                                change.consume()
                            },
                            onDragEnd = {
                                if (canInteract && kotlin.math.abs(horizontalDrag) > 72f && !isDeleted) onReply()
                                swipeOffsetPx = 0f
                            },
                            onDragCancel = { swipeOffsetPx = 0f }
                        )
                    }
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = {
                                showQuickReactionTray = false
                                showMessageActions = false
                            },
                            onLongClick = {
                                if (canInteract && !isDeleted) {
                                    showQuickReactionTray = true
                                    showMessageActions = true
                                }
                            }
                        ),
                    shape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomEnd = if (isOwnMessage) 4.dp else 16.dp,
                        bottomStart = if (isOwnMessage) 16.dp else 4.dp
                    ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isOwnMessage) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (!isOwnMessage) {
                            Text(
                                senderName,
                                modifier = Modifier.clickable(onClick = onOpenProfile),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (!replyPreview.isNullOrBlank()) {
                            Text(
                                "↪ $replyPreview",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 2
                            )
                        }
                        if (message.content.isNotBlank()) {
                            Text(
                                message.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isDeleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (!isDeleted && !message.attachmentPath.isNullOrBlank() &&
                            message.attachmentMimeType?.startsWith("audio/") == true
                        ) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    IconButton(onClick = onPlayVoice, enabled = !isVoicePreparing) {
                                        if (isVoicePreparing) {
                                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(
                                                imageVector = if (isVoicePlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = if (isVoicePlaying) "Pause voice message" else "Play voice message"
                                            )
                                        }
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Voice message", style = MaterialTheme.typography.labelLarge)
                                        val voiceWaveformLevels = remember(message.id, message.attachmentWaveform) {
                                            message.attachmentWaveform.ifEmpty {
                                                List(32) { index ->
                                                    0.22f + 0.78f *
                                                        kotlin.math.abs(kotlin.math.sin(index * 1.17f)) *
                                                        (0.55f + 0.45f * kotlin.math.abs(kotlin.math.cos(index * 0.39f)))
                                                }
                                            }
                                        }
                                        VoiceWaveform(
                                            levels = voiceWaveformLevels,
                                            progress = voiceProgress,
                                            modifier = Modifier.fillMaxWidth().height(30.dp)
                                        )
                                        Slider(
                                            value = voiceProgress.coerceIn(0f, 1f),
                                            onValueChange = onSeekVoice,
                                            enabled = voiceDurationMs > 0 && !isVoicePreparing
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(formatVoiceTime(voicePositionMs), style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(formatVoiceTime(voiceDurationMs), style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        } else if (!isDeleted && !message.attachmentPath.isNullOrBlank()) {
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenAttachment),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            message.attachmentName ?: "Attachment",
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 2
                                        )
                                        Text(
                                            "${message.attachmentMimeType ?: "File"} · ${formatChatFileSize(message.attachmentSize ?: 0L)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        "Open",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        val receipt = buildString {
                            append(formatChatTime(message.createdAt))
                            if (message.editedAt != null && !isDeleted) append(" · Edited")
                            if (isOwnMessage && readByCount > 0) append(" · Seen by $readByCount")
                            if (isPinned) append(" · Pinned")
                        }
                        Text(
                            receipt,
                            modifier = Modifier.align(Alignment.End),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (canInteract && !isDeleted && showQuickReactionTray) {
                    Card(
                        modifier = Modifier.padding(top = 5.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            listOf("❤️", "😆", "😮", "😢", "😡", "👍").forEach { emoji ->
                                TextButton(
                                    onClick = {
                                        showQuickReactionTray = false
                                        onReact(emoji)
                                    },
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                    modifier = Modifier.heightIn(min = 32.dp)
                                ) { Text(emoji) }
                            }
                            TextButton(
                                onClick = {
                                    showQuickReactionTray = false
                                    showEmojiPicker = true
                                },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 5.dp, vertical = 0.dp),
                                modifier = Modifier.heightIn(min = 32.dp)
                            ) { Text("+") }
                        }
                    }
                }
                if (groupedReactions.isNotEmpty()) {
                    Row(
                        modifier = Modifier.padding(top = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        groupedReactions.forEach { (emoji, rows) ->
                            if (canInteract) {
                                TextButton(
                                    onClick = { onReact(emoji) },
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 7.dp, vertical = 0.dp),
                                    modifier = Modifier.heightIn(min = 28.dp)
                                ) {
                                    Text("$emoji ${rows.size}", style = MaterialTheme.typography.labelSmall)
                                    if (rows.any { it.userId == currentUserId }) {
                                        Text(" ✓", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            } else {
                                Text(
                                    "$emoji ${rows.size}",
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (canInteract && !isDeleted) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        horizontalArrangement = if (isOwnMessage) Arrangement.End else Arrangement.Start
                    ) {
                        Card(
                            modifier = Modifier.clickable { menuExpanded = true },
                            shape = CircleShape,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Default.MoreHoriz,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text("More", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            DropdownMenu(
                expanded = menuExpanded && canInteract,
                onDismissRequest = { menuExpanded = false }
            ) {
                if (!isDeleted && canInteract) {
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Default.Reply, contentDescription = null) },
                        text = { Text("Reply") },
                        onClick = { menuExpanded = false; onReply() }
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                        text = { Text("Copy") },
                        onClick = {
                            menuExpanded = false
                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                as? android.content.ClipboardManager
                            clipboard?.setPrimaryClip(
                                android.content.ClipData.newPlainText("Message", message.content)
                            )
                        },
                        enabled = message.content.isNotBlank()
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                        text = { Text(if (isPinned) "Pinned message" else "Pin message") },
                        onClick = {
                            menuExpanded = false
                            if (!isPinned) onPin(true)
                        },
                        enabled = !isPinned
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Default.EmojiEmotions, contentDescription = null) },
                        text = { Text("Add reaction") },
                        onClick = { menuExpanded = false; showEmojiPicker = true }
                    )
                    if (isOwnMessage) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            text = { Text("Edit") },
                            onClick = { menuExpanded = false; onEdit() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                            text = { Text("Delete") },
                            onClick = { menuExpanded = false; showDeleteConfirmation = true }
                        )
                    }
                    if (isPinned && message.pinnedBy == currentUserId) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                            text = { Text("Unpin message") },
                            onClick = { menuExpanded = false; onPin(false) }
                        )
                    }
                }
            }
        }
    }

    if (showMessageActions && canInteract && !isDeleted) {
        ModalBottomSheet(
            onDismissRequest = {
                showMessageActions = false
                showQuickReactionTray = false
            },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChatMessageActionButton(
                    label = "Reply",
                    icon = Icons.Default.Reply,
                    onClick = {
                        showMessageActions = false
                        showQuickReactionTray = false
                        onReply()
                    }
                )
                ChatMessageActionButton(
                    label = "Copy",
                    icon = Icons.Default.ContentCopy,
                    onClick = {
                        showMessageActions = false
                        showQuickReactionTray = false
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE)
                            as? android.content.ClipboardManager
                        clipboard?.setPrimaryClip(
                            android.content.ClipData.newPlainText("Message", message.content)
                        )
                    },
                    enabled = message.content.isNotBlank()
                )
                if (isOwnMessage) {
                    ChatMessageActionButton(
                        label = "Delete",
                        icon = Icons.Default.Delete,
                        onClick = {
                            showMessageActions = false
                            showQuickReactionTray = false
                            showDeleteConfirmation = true
                        },
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                ChatMessageActionButton(
                    label = "More",
                    icon = Icons.Default.MoreHoriz,
                    onClick = {
                        showMessageActions = false
                        showQuickReactionTray = false
                        menuExpanded = true
                    }
                )
            }
        }
    }

    if (showEmojiPicker && canInteract) {
        val selectedGroup = TEAM_CHAT_EMOJI_GROUPS.firstOrNull {
            it.label == selectedEmojiCategory
        } ?: TEAM_CHAT_EMOJI_GROUPS.first()
        val matchingEmojis = if (emojiSearch.isBlank()) {
            selectedGroup.emojis
        } else {
            TEAM_CHAT_EMOJI_GROUPS.flatMap { it.emojis }
                .filter { option ->
                    option.keywords.contains(emojiSearch.trim(), ignoreCase = true) ||
                        option.emoji.contains(emojiSearch.trim())
                }
                .distinctBy { it.emoji }
        }
        AlertDialog(
            onDismissRequest = { showEmojiPicker = false },
            title = { Text("Choose a reaction") },
            text = {
                Column(
                    modifier = Modifier.widthIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = emojiSearch,
                        onValueChange = { emojiSearch = it.take(32) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Search emoji") }
                    )
                    if (emojiSearch.isBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TEAM_CHAT_EMOJI_GROUPS.forEach { group ->
                                FilterChip(
                                    selected = selectedEmojiCategory == group.label,
                                    onClick = { selectedEmojiCategory = group.label },
                                    label = { Text(group.label) }
                                )
                            }
                        }
                    } else {
                        Text(
                            "${matchingEmojis.size} matches",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (matchingEmojis.isEmpty()) {
                        Text(
                            "No matching emoji. Try another search, or type an emoji with your keyboard.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(6),
                            modifier = Modifier.fillMaxWidth().heightIn(max = 250.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(matchingEmojis, key = { it.emoji }) { option ->
                                TextButton(
                                    onClick = {
                                        showEmojiPicker = false
                                        onReact(option.emoji)
                                    },
                                    modifier = Modifier.heightIn(min = 44.dp),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                                ) {
                                    Text(option.emoji, style = MaterialTheme.typography.titleLarge)
                                }
                            }
                        }
                    }
                    TextButton(
                        onClick = {
                            val typedEmoji = emojiSearch.trim()
                            showEmojiPicker = false
                            if (typedEmoji.isNotEmpty()) onReact(typedEmoji)
                        },
                        enabled = emojiSearch.trim().any { it.code > 0x7F }
                    ) {
                        Text("Use typed emoji")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showEmojiPicker = false }) { Text("Done") }
            }
        )
    }

    if (showDeleteConfirmation && canInteract) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete message?") },
            text = { Text("This message will be replaced with a deleted-message notice for everyone in the conversation.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirmation = false
                    onDelete()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ChatMessageActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary
) {
    Column(
        modifier = Modifier
            .width(72.dp)
            .heightIn(min = 64.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(25.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private data class PickedChatFile(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray
)

private fun readPickedChatFile(context: Context, uri: Uri): PickedChatFile {
    val fileName = context.contentResolver.query(
        uri,
        arrayOf(OpenableColumns.DISPLAY_NAME),
        null,
        null,
        null
    )?.use { cursor ->
        if (cursor.moveToFirst()) {
            cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
        } else {
            null
        }
    }?.takeIf(String::isNotBlank)
        ?: uri.lastPathSegment?.substringAfterLast('/')
        ?: "attachment"

    val extension = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
    val detectedMime = context.contentResolver.getType(uri)?.lowercase(Locale.ROOT)
    val mimeType = detectedMime
        ?.takeIf { it != "application/octet-stream" }
        ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
        ?: "application/octet-stream"

    require(ChatFileRepository.isSupportedMimeType(mimeType)) {
        "This file type is not supported. Choose an image, PDF, Office document, text file, or audio recording."
    }

    val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            require(total <= ChatFileRepository.MAX_FILE_SIZE_BYTES) {
                "Files must be 25 MB or smaller."
            }
            output.write(buffer, 0, count)
        }
        output.toByteArray()
    } ?: error("The selected file could not be opened.")

    require(bytes.isNotEmpty()) { "The selected file is empty." }
    return PickedChatFile(fileName, mimeType, bytes)
}

@Composable
private fun VoiceWaveform(
    levels: List<Float>,
    progress: Float,
    modifier: Modifier = Modifier
) {
    val playedColor = MaterialTheme.colorScheme.primary
    val remainingColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
    Canvas(modifier = modifier) {
        val count = levels.size.coerceAtLeast(1)
        val gap = size.width / (count * 1.45f)
        val barWidth = (gap * 0.66f).coerceAtLeast(2f)
        for (index in 0 until count) {
            val level = levels.getOrNull(index)?.coerceIn(0.04f, 1f) ?: 0.08f
            val barHeight = size.height * (0.14f + level * 0.86f)
            val left = index * gap + (gap - barWidth) / 2f
            val top = (size.height - barHeight) / 2f
            val fraction = if (count <= 1) 1f else index.toFloat() / (count - 1)
            drawRoundRect(
                color = if (fraction <= progress.coerceIn(0f, 1f)) playedColor else remainingColor,
                topLeft = androidx.compose.ui.geometry.Offset(left, top),
                size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f)
            )
        }
    }
}

private fun formatVoiceTime(milliseconds: Int): String {
    val totalSeconds = milliseconds.coerceAtLeast(0) / 1000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

private fun formatChatFileSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024f * 1024f))
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "$bytes B"
}

private fun formatChatTime(value: String): String {
    val instant = runCatching { Instant.parse(value) }.getOrNull() ?: return value
    return DateTimeFormatter.ofPattern("MM-dd-yyyy hh-mm a", Locale.US)
        .withZone(ZoneId.systemDefault())
        .format(instant)
}
