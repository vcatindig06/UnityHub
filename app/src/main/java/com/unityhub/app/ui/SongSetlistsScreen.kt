package com.unityhub.app.ui

import com.unityhub.app.ui.components.UnityHubConfirmDialog

import com.unityhub.app.ui.components.UnityHubLabeledTextField

import com.unityhub.app.ui.components.UnityHubEmptyState
import com.unityhub.app.ui.components.UnityHubFeedbackTone
import com.unityhub.app.ui.components.UnityHubInlineFeedback
import com.unityhub.app.ui.components.UnityHubLoadingState
import com.unityhub.app.ui.components.UnityHubSearchField
import com.unityhub.app.ui.components.UnityHubStatusChip
import com.unityhub.app.ui.components.UnityHubSurfaceCard

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.unityhub.app.data.SongDto
import com.unityhub.app.data.SongArtworkRepository
import com.unityhub.app.data.SongSetlistDto
import com.unityhub.app.data.SongSetlistItemDto
import com.unityhub.app.data.SongSetlistRepository
import com.unityhub.app.data.SongSetlistRules
import com.unityhub.app.data.SupabaseClientProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@Composable
fun SongSetlistsScreen(
    organizationId: String,
    userId: String,
    songs: List<SongDto>,
    canManage: Boolean,
    openCreateSetlistRequestId: Int = 0,
    onCreateSetlistRequestHandled: () -> Unit = {},
    onBackToSongs: () -> Unit,
    onOpenSong: (SongDto) -> Unit,
    modifier: Modifier = Modifier
) {
    val repository = remember(organizationId) {
        SongSetlistRepository(SupabaseClientProvider.client)
    }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val artworkRepository = remember(organizationId) { SongArtworkRepository(SupabaseClientProvider.client) }
    var artworkUrls by remember(organizationId) { mutableStateOf<Map<String, String>>(emptyMap()) }

    var setlists by remember(organizationId) { mutableStateOf<List<SongSetlistDto>>(emptyList()) }
    LaunchedEffect(setlists.map { it.id to it.artworkPath }) {
        val urls = mutableMapOf<String, String>()
        setlists.forEach { setlist ->
            val path = setlist.artworkPath
            if (!path.isNullOrBlank()) {
                runCatching { artworkRepository.createSignedUrl(path) }
                    .onSuccess { urls[setlist.id] = it }
            }
        }
        artworkUrls = urls
    }
    var itemsBySetlist by remember(organizationId) {
        mutableStateOf<Map<String, List<SongSetlistItemDto>>>(emptyMap())
    }
    var selectedSetlist by remember { mutableStateOf<SongSetlistDto?>(null) }
    var selectedItems by remember { mutableStateOf<List<SongSetlistItemDto>>(emptyList()) }
    var draggedItemId by remember { mutableStateOf<String?>(null) }
    val setlistListState = remember(selectedSetlist?.id) { LazyListState() }
    var loading by remember(organizationId) { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    var createDialogOpen by rememberSaveable { mutableStateOf(false) }
    var addSongsDialogOpen by rememberSaveable { mutableStateOf(false) }
    var renameDialogOpen by rememberSaveable { mutableStateOf(false) }
    var duplicateDialogOpen by rememberSaveable { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<SongSetlistDto?>(null) }
    var setlistNameDraft by rememberSaveable { mutableStateOf("") }
    var setlistDescriptionDraft by rememberSaveable { mutableStateOf("") }
    var duplicateNameDraft by rememberSaveable { mutableStateOf("") }
    var pickerSearch by rememberSaveable { mutableStateOf("") }
    var selectedSongIds by remember { mutableStateOf<Set<String>>(emptySet()) }


    suspend fun reloadData(
        selectedId: String? = selectedSetlist?.id,
        showLoader: Boolean = false
    ) {
        if (showLoader) loading = true
        errorMessage = ""
        try {
            val loadedSetlists = repository.loadSetlists(organizationId)
            val loadedItems = repository.loadAllItems(organizationId)
            val groupedItems = loadedItems.groupBy { it.setlistId }
                .mapValues { (_, rows) ->
                    rows.sortedWith(compareBy<SongSetlistItemDto> { it.itemOrder }
                        .thenBy { it.createdAt }
                        .thenBy { it.id })
                }
            setlists = loadedSetlists
            itemsBySetlist = groupedItems
            selectedSetlist = selectedId?.let { id -> loadedSetlists.firstOrNull { it.id == id } }
            selectedItems = selectedSetlist?.let { groupedItems[it.id].orEmpty() }.orEmpty()
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            errorMessage = exception.message
                ?: "Setlists could not be loaded. Check your connection and try again."
        } finally {
            if (showLoader) loading = false
        }
    }

    fun openCreateDialog() {
        setlistNameDraft = ""
        setlistDescriptionDraft = ""
        selectedSongIds = emptySet()
        pickerSearch = ""
        errorMessage = ""
        createDialogOpen = true
    }

    fun openAddSongsDialog() {
        selectedSongIds = emptySet()
        pickerSearch = ""
        errorMessage = ""
        addSongsDialogOpen = true
    }

    fun performAction(
        action: suspend () -> Unit,
        selectIdAfter: String? = selectedSetlist?.id,
        useUpdatedSelection: Boolean = false
    ) {
        scope.launch {
            saving = true
            errorMessage = ""
            try {
                action()
                val refreshedSelection = if (useUpdatedSelection) selectedSetlist?.id else selectIdAfter
                reloadData(selectedId = refreshedSelection)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                errorMessage = exception.message ?: "The setlist could not be updated."
            } finally {
                saving = false
            }
        }
    }

    val setlistArtworkPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val targetSetlist = selectedSetlist
        if (uri != null && targetSetlist != null && canManage) {
            scope.launch {
                saving = true
                errorMessage = ""
                try {
                    val mimeType = context.contentResolver.getType(uri).orEmpty()
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            val output = ByteArrayOutputStream()
                            val buffer = ByteArray(8 * 1024)
                            var total = 0
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= SongArtworkRepository.MAX_ARTWORK_BYTES) { "Image must be 5 MB or smaller." }
                                output.write(buffer, 0, count)
                            }
                            output.toByteArray()
                        } ?: error("The selected image could not be opened.")
                    }
                    val fileName = uri.lastPathSegment.orEmpty().substringAfterLast('/').substringAfterLast(':').ifBlank { "setlist-cover" }
                    val path = artworkRepository.uploadSetlistArtwork(
                        organizationId = organizationId,
                        setlistId = targetSetlist.id,
                        fileName = fileName,
                        mimeType = mimeType,
                        bytes = bytes
                    )
                    artworkRepository.updateSetlistArtwork(organizationId, targetSetlist.id, path)
                    reloadData(selectedId = targetSetlist.id)
                } catch (exception: CancellationException) {
                    throw exception
                } catch (exception: Exception) {
                    errorMessage = exception.message ?: "The setlist cover could not be saved."
                } finally {
                    saving = false
                }
            }
        }
    }

    LaunchedEffect(organizationId) {
        reloadData(selectedId = null, showLoader = true)
    }

    LaunchedEffect(openCreateSetlistRequestId) {
        if (openCreateSetlistRequestId > 0) {
            openCreateDialog()
            onCreateSetlistRequestHandled()
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(onClick = if (selectedSetlist == null) onBackToSongs else {
                {
                    selectedSetlist = null
                    selectedItems = emptyList()
                    errorMessage = ""
                }
            }) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = if (selectedSetlist == null) "Back to songs" else "Back to setlists"
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    selectedSetlist?.name ?: "Setlists",
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (selectedSetlist == null) {
                        "Organize multiple songs into reusable song collections."
                    } else {
                        "${selectedItems.size} songs · Independent from service schedules"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selectedSetlist == null && canManage) {
                Button(onClick = ::openCreateDialog, enabled = !saving) {
                    Icon(Icons.Default.PlaylistAdd, contentDescription = null)
                    Text("New")
                }
            }
        }

        if (errorMessage.isNotBlank()) {
            UnityHubInlineFeedback(
                message = errorMessage,
                modifier = Modifier.padding(horizontal = 20.dp),
                tone = UnityHubFeedbackTone.Error
            )
        }

        if (loading) {
            UnityHubLoadingState(
                label = "Loading setlists",
                modifier = Modifier.fillMaxSize(),
                centered = true
            )
        } else if (selectedSetlist == null) {
            if (setlists.isEmpty()) {
                UnityHubEmptyState(
                    title = "No setlists yet",
                    description = if (canManage) {
                        "Create a setlist and choose at least two songs from your team library."
                    } else {
                        "Your team’s saved song collections will appear here."
                    },
                    actionLabel = if (canManage) "Create setlist" else null,
                    onAction = if (canManage) ::openCreateDialog else null
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(setlists, key = { it.id }) { setlist ->
                        val count = itemsBySetlist[setlist.id].orEmpty().size
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedSetlist = setlist
                                selectedItems = itemsBySetlist[setlist.id].orEmpty()
                                errorMessage = ""
                            },
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                artworkUrls[setlist.id]?.let { coverUrl ->
                                    AsyncImage(
                                        model = coverUrl,
                                        contentDescription = "${setlist.name} cover image",
                                        modifier = Modifier.fillMaxWidth().height(124.dp).clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Text(
                                    setlist.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (setlist.description.isNotBlank()) {
                                    Text(setlist.description, style = MaterialTheme.typography.bodySmall)
                                }
                                Text(
                                    "$count songs · Updated ${setlist.updatedAt.take(10)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "Open setlist",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    item { Spacer(Modifier.height(20.dp)) }
                }
            }
        } else {
            val currentSetlist = selectedSetlist!!
            artworkUrls[currentSetlist.id]?.let { coverUrl ->
                AsyncImage(
                    model = coverUrl,
                    contentDescription = "${currentSetlist.name} cover image",
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(150.dp).clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            if (canManage) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { setlistArtworkPicker.launch(arrayOf("image/jpeg", "image/png", "image/webp")) },
                        enabled = !saving,
                        modifier = Modifier.weight(1f)
                    ) { Text(if (currentSetlist.artworkPath.isNullOrBlank()) "Add cover image" else "Change cover image") }
                    if (!currentSetlist.artworkPath.isNullOrBlank()) {
                        TextButton(
                            onClick = { performAction({ artworkRepository.updateSetlistArtwork(organizationId, currentSetlist.id, null) }, selectIdAfter = currentSetlist.id) },
                            enabled = !saving
                        ) { Text("Remove") }
                    }
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (canManage) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = ::openAddSongsDialog, enabled = !saving, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.PlaylistAdd, contentDescription = null)
                            Text("Add songs", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                setlistNameDraft = currentSetlist.name
                                setlistDescriptionDraft = currentSetlist.description
                                renameDialogOpen = true
                            },
                            enabled = !saving,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null)
                            Text("Edit")
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                duplicateNameDraft = currentSetlist.name + " (copy)"
                                duplicateDialogOpen = true
                            },
                            enabled = !saving,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null)
                            Text("Duplicate", maxLines = 1)
                        }
                        IconButton(onClick = { deleteCandidate = currentSetlist }, enabled = !saving) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete setlist", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            duplicateNameDraft = currentSetlist.name + " (copy)"
                            duplicateDialogOpen = true
                        },
                        enabled = !saving,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null)
                        Text("Duplicate")
                    }
                }
            }

            if (!canManage) {
                UnityHubStatusChip(
                    label = "Read-only access",
                    modifier = Modifier.padding(horizontal = 20.dp),
                    tone = UnityHubFeedbackTone.Neutral
                )
            }

            if (selectedItems.isEmpty()) {
                UnityHubEmptyState(
                    title = "This setlist is empty",
                    description = if (canManage) "Add songs from your team library to build this setlist." else "Songs added to this setlist will appear here.",
                    centered = false
                )
            } else {
                LazyColumn(
                    state = setlistListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(selectedItems, key = { it.id }) { item ->
                        val index = selectedItems.indexOfFirst { it.id == item.id }
                        val linkedSong = songs.firstOrNull { it.id == item.songId }
                        val chartSong = linkedSong ?: SongDto(
                            id = "setlist-snapshot-${item.id}",
                            organizationId = organizationId,
                            title = item.title,
                            artist = item.artist,
                            keySignature = item.keySignature,
                            tempo = null,
                            timeSignature = "",
                            chordpro = item.chordproSnapshot,
                            notes = "",
                            createdBy = userId,
                            updatedBy = userId,
                            createdAt = item.createdAt,
                            updatedAt = item.createdAt
                        )
                        val isDragged = draggedItemId == item.id
                        val dragScale by animateFloatAsState(
                            targetValue = if (isDragged) 1.035f else 1f,
                            label = "setlistDraggedScale"
                        )
                        val dragElevation by animateDpAsState(
                            targetValue = if (isDragged) 16.dp else 1.dp,
                            label = "setlistDraggedElevation"
                        )
                        Card(
                            modifier = Modifier
                                .animateItem()
                                .graphicsLayer {
                                    scaleX = dragScale
                                    scaleY = dragScale
                                    shadowElevation = dragElevation.toPx()
                                }
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (canManage) {
                                    var dragOrder by remember(item.id) {
                                        mutableStateOf(selectedItems.toMutableList())
                                    }
                                    var originalItems by remember(item.id) {
                                        mutableStateOf(selectedItems.toList())
                                    }
                                    var originalOrder by remember(item.id) {
                                        mutableStateOf(selectedItems.map { it.id })
                                    }
                                    var draggedCenterY by remember(item.id) {
                                        mutableStateOf(0f)
                                    }
                                    Icon(
                                        Icons.Default.DragHandle,
                                        contentDescription = "Hold and drag to reorder",
                                        modifier = Modifier
                                            .size(24.dp)
                                            .pointerInput(item.id) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = { touchOffset ->
                                                        draggedItemId = item.id
                                                        dragOrder = selectedItems.toMutableList()
                                                        originalItems = dragOrder.toList()
                                                        originalOrder = dragOrder.map { it.id }
                                                        val info = setlistListState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == item.id }
                                                        draggedCenterY = (info?.offset ?: 0) + touchOffset.y
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        draggedCenterY += dragAmount.y
                                                        val targetInfo = setlistListState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                                            draggedCenterY >= info.offset && draggedCenterY <= info.offset + info.size
                                                        }
                                                        val targetId = targetInfo?.key as? String
                                                        val fromIndex = dragOrder.indexOfFirst { it.id == item.id }
                                                        val targetIndex = dragOrder.indexOfFirst { it.id == targetId }
                                                        if (fromIndex >= 0 && targetIndex >= 0 && fromIndex != targetIndex) {
                                                            val moved = dragOrder.removeAt(fromIndex)
                                                            dragOrder.add(targetIndex, moved)
                                                            selectedItems = dragOrder.toList()
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        draggedItemId = null
                                                        if (dragOrder.map { it.id } != originalOrder) {
                                                            performAction({
                                                                repository.reorderItems(currentSetlist.id, organizationId, dragOrder.map { it.id })
                                                            })
                                                        }
                                                    },
                                                    onDragCancel = { selectedItems = originalItems; draggedItemId = null }
                                                )
                                            }
                                    )
                                }
                                Text(
                                    (index + 1).toString().padStart(2, '0'),
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Column(
                                    modifier = Modifier.weight(1f).clickable(
                                        enabled = linkedSong != null || item.chordproSnapshot.isNotBlank()
                                    ) {
                                        onOpenSong(chartSong)
                                    },
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(item.title, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        listOf(item.artist, item.keySignature.takeIf(String::isNotBlank)?.let { "Key $it" })
                                            .filterNotNull()
                                            .filter(String::isNotBlank)
                                            .joinToString(" · ")
                                            .ifBlank { "Song chart snapshot" },
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (item.songId == null) {
                                        Text(
                                            "Original library song removed · open saved chart snapshot",
                                            color = MaterialTheme.colorScheme.secondary,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                                if (canManage) {
                                    IconButton(
                                        onClick = {
                                            performAction({
                                                repository.removeItem(item.id, currentSetlist.id, organizationId)
                                            })
                                        },
                                        enabled = !saving && SongSetlistRules.canRemoveSong(selectedItems.size),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Remove song from setlist",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (selectedItems.size == SongSetlistRules.MIN_SONGS) {
                        item {
                            Text(
                                "A setlist must keep at least two songs.",
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }

    if (createDialogOpen) {
        SongSetlistSongPickerDialog(
            title = "Create setlist",
            songs = songs,
            selectedSongIds = selectedSongIds,
            alreadyInSetlistIds = emptySet(),
            minimumSelections = SongSetlistRules.MIN_SONGS,
            includeSetlistDetails = true,
            name = setlistNameDraft,
            onNameChange = { setlistNameDraft = it },
            description = setlistDescriptionDraft,
            onDescriptionChange = { setlistDescriptionDraft = it },
            search = pickerSearch,
            onSearchChange = { pickerSearch = it },
            saving = saving,
            errorMessage = errorMessage,
            confirmLabel = "Create setlist",
            onToggleSong = { songId, checked ->
                selectedSongIds = if (checked) selectedSongIds + songId else selectedSongIds - songId
            },
            onDismiss = { if (!saving) createDialogOpen = false },
            onConfirm = {
                val selectedSongs = songs.filter { it.id in selectedSongIds }
                performAction(
                    action = {
                        val created = repository.createSetlist(
                            organizationId = organizationId,
                            userId = userId,
                            name = setlistNameDraft,
                            description = setlistDescriptionDraft,
                            songs = selectedSongs
                        )
                        selectedSetlist = created
                    },
                    selectIdAfter = null,
                    useUpdatedSelection = true
                )
                createDialogOpen = false
            }
        )
    }

    if (addSongsDialogOpen && selectedSetlist != null) {
        val currentSetlist = selectedSetlist!!
        val existingIds = selectedItems.mapNotNullTo(mutableSetOf()) { it.songId }
        SongSetlistSongPickerDialog(
            title = "Add songs",
            songs = songs,
            selectedSongIds = selectedSongIds,
            alreadyInSetlistIds = existingIds,
            minimumSelections = 1,
            includeSetlistDetails = false,
            name = "",
            onNameChange = {},
            description = "",
            onDescriptionChange = {},
            search = pickerSearch,
            onSearchChange = { pickerSearch = it },
            saving = saving,
            errorMessage = errorMessage,
            confirmLabel = "Add selected songs",
            onToggleSong = { songId, checked ->
                selectedSongIds = if (checked) selectedSongIds + songId else selectedSongIds - songId
            },
            onDismiss = { if (!saving) addSongsDialogOpen = false },
            onConfirm = {
                val selectedSongs = songs.filter { it.id in selectedSongIds }
                performAction(
                    action = {
                        repository.addSongs(currentSetlist.id, organizationId, selectedSongs)
                    },
                    selectIdAfter = currentSetlist.id
                )
                addSongsDialogOpen = false
            }
        )
    }

    if (renameDialogOpen && selectedSetlist != null) {
        AlertDialog(
            onDismissRequest = { if (!saving) renameDialogOpen = false },
            title = { Text("Edit setlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UnityHubLabeledTextField(
                        value = setlistNameDraft,
                        onValueChange = { setlistNameDraft = it },
                        label = "Setlist name",
                        enabled = !saving
                    )
                    UnityHubLabeledTextField(
                        value = setlistDescriptionDraft,
                        onValueChange = { setlistDescriptionDraft = it },
                        label = "Notes (optional)",
                        minLines = 2,
                        maxLines = 4,
                        singleLine = false,
                        enabled = !saving,
                        supportingText = "${setlistDescriptionDraft.length}/500"
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val current = selectedSetlist ?: return@Button
                        performAction({
                            repository.renameSetlist(
                                current.id,
                                organizationId,
                                setlistNameDraft,
                                setlistDescriptionDraft
                            )
                        })
                        renameDialogOpen = false
                    },
                    enabled = !saving && setlistNameDraft.trim().length in 2..100 &&
                        setlistDescriptionDraft.length <= 500
                ) { Text("Save changes") }
            },
            dismissButton = {
                TextButton(onClick = { renameDialogOpen = false }, enabled = !saving) {
                    Text("Cancel")
                }
            }
        )
    }

    if (duplicateDialogOpen && selectedSetlist != null) {
        AlertDialog(
            onDismissRequest = { if (!saving) duplicateDialogOpen = false },
            title = { Text("Duplicate setlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Create another setlist with the same songs and order.")
                    UnityHubLabeledTextField(
                        value = duplicateNameDraft,
                        onValueChange = { duplicateNameDraft = it },
                        label = "New setlist name",
                        enabled = !saving
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val current = selectedSetlist ?: return@Button
                        performAction(
                            action = {
                                val duplicated = repository.duplicateSetlist(
                                    current.id,
                                    organizationId,
                                    userId,
                                    duplicateNameDraft
                                )
                                selectedSetlist = duplicated
                            },
                            selectIdAfter = null,
                            useUpdatedSelection = true
                        )
                        duplicateDialogOpen = false
                    },
                    enabled = !saving && duplicateNameDraft.trim().length in 2..100
                ) { Text("Duplicate") }
            },
            dismissButton = {
                TextButton(onClick = { duplicateDialogOpen = false }, enabled = !saving) {
                    Text("Cancel")
                }
            }
        )
    }

    deleteCandidate?.let { candidate ->
        UnityHubConfirmDialog(
            title = "Delete setlist?",
            confirmLabel = "Delete",
            onConfirm = {
                performAction(
                    action = { repository.deleteSetlist(candidate.id, organizationId) },
                    selectIdAfter = if (selectedSetlist?.id == candidate.id) null else selectedSetlist?.id
                )
                if (selectedSetlist?.id == candidate.id) {
                    selectedSetlist = null
                    selectedItems = emptyList()
                }
                deleteCandidate = null
            },
            onDismissRequest = { deleteCandidate = null },
            loading = saving,
            destructive = true
        ) {
            Text("\"${candidate.name}\" and its song order will be deleted. The songs in your team library will not be affected.")
        }
    }
}

@Composable
private fun SongSetlistSongPickerDialog(
    title: String,
    songs: List<SongDto>,
    selectedSongIds: Set<String>,
    alreadyInSetlistIds: Set<String>,
    minimumSelections: Int,
    includeSetlistDetails: Boolean,
    name: String,
    onNameChange: (String) -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
    search: String,
    onSearchChange: (String) -> Unit,
    saving: Boolean,
    errorMessage: String,
    confirmLabel: String,
    onToggleSong: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val filteredSongs = remember(songs, search) {
        val query = search.trim().lowercase()
        if (query.isBlank()) songs
        else songs.filter {
            it.title.lowercase().contains(query) ||
                it.artist.lowercase().contains(query) ||
                it.keySignature.lowercase().contains(query)
        }
    }
    val selectedCount = selectedSongIds.count { it !in alreadyInSetlistIds }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (includeSetlistDetails) {
                    UnityHubLabeledTextField(
                        value = name,
                        onValueChange = onNameChange,
                        label = "Setlist name *",
                        enabled = !saving
                    )
                    UnityHubLabeledTextField(
                        value = description,
                        onValueChange = onDescriptionChange,
                        label = "Notes / theme (optional)",
                        minLines = 2,
                        maxLines = 3,
                        singleLine = false,
                        enabled = !saving,
                        supportingText = "${description.length}/500"
                    )
                }
                Text(
                    if (minimumSelections == 2) {
                        "Select at least two songs. You can reorder them after creating the setlist."
                    } else {
                        "Choose songs to add. Songs already in this setlist are marked."
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
                UnityHubSearchField(
                    value = search,
                    onValueChange = onSearchChange,
                    label = "Search songs",
                    enabled = !saving
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(filteredSongs, key = { it.id }) { song ->
                        val exists = song.id in alreadyInSetlistIds
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable(
                                enabled = !saving && !exists
                            ) {
                                onToggleSong(song.id, song.id !in selectedSongIds)
                            }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = exists || song.id in selectedSongIds,
                                onCheckedChange = { checked ->
                                    if (!exists) onToggleSong(song.id, checked)
                                },
                                enabled = !saving && !exists
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(song.title, fontWeight = FontWeight.Medium)
                                Text(
                                    listOf(song.artist, song.keySignature.takeIf(String::isNotBlank)?.let { "Key $it" })
                                        .filterNotNull()
                                        .filter(String::isNotBlank)
                                        .joinToString(" · ")
                                        .ifBlank { "No artist or key entered" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (exists) {
                                Text(
                                    "Added",
                                    modifier = Modifier.padding(end = 8.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                Text(
                    if (minimumSelections == 2) {
                        "$selectedCount selected · minimum 2"
                    } else {
                        "$selectedCount selected"
                    },
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (filteredSongs.isEmpty()) {
                    Text(
                        "No matching songs in your library.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (errorMessage.isNotBlank()) {
                    Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !saving && selectedCount >= minimumSelections &&
                    (!includeSetlistDetails || name.trim().length in 2..100 && description.length <= 500)
            ) {
                if (saving) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(confirmLabel)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) {
                Text("Cancel")
            }
        }
    )
}
