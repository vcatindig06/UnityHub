package com.unityhub.app.ui

import com.unityhub.app.ui.components.unityHubSmoothFlingBehavior

import com.unityhub.app.ui.components.UnityHubConfirmDialog

import com.unityhub.app.ui.components.UnityHubLabeledTextField

import com.unityhub.app.ui.components.UnityHubEmptyState
import com.unityhub.app.ui.components.UnityHubFeedbackTone
import com.unityhub.app.ui.components.UnityHubInlineFeedback
import com.unityhub.app.ui.components.UnityHubSetlistSkeleton
import com.unityhub.app.ui.components.UnityHubSearchField
import com.unityhub.app.ui.components.UnityHubStatusChip
import com.unityhub.app.ui.components.UnityHubSurfaceCard
import com.unityhub.app.ui.components.UnityHubBookmarkIconButton
import com.unityhub.app.ui.components.UnityHubUndoRedoBar
import com.unityhub.app.ui.UndoRedoController
import com.unityhub.app.ui.UndoRedoMutation

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.unityhub.app.data.SongDto
import com.unityhub.app.data.SongArtworkRepository
import com.unityhub.app.data.SongSetlistDto
import com.unityhub.app.data.SongSetlistItemDto
import com.unityhub.app.data.SongSetlistRepository
import com.unityhub.app.data.SongSetlistRules
import com.unityhub.app.data.SongSetlistFilter
import com.unityhub.app.data.SongSetlistSort
import com.unityhub.app.data.SupabaseClientProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalMaterial3Api::class)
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
    var bookmarkedSetlistIds by remember(organizationId, userId) { mutableStateOf<Set<String>>(emptySet()) }
    var bookmarkingSetlistIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var setlistSearch by rememberSaveable(organizationId) { mutableStateOf("") }
    var setlistFilter by rememberSaveable(organizationId) { mutableStateOf(SongSetlistFilter.ALL) }
    var setlistSort by rememberSaveable(organizationId) { mutableStateOf(SongSetlistSort.RECENTLY_UPDATED) }
    var setlistSortMenuExpanded by remember { mutableStateOf(false) }
    var setlistFiltersExpanded by rememberSaveable(organizationId) { mutableStateOf(false) }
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
    val undoRedo = remember(organizationId, userId, selectedSetlist?.id) { UndoRedoController() }
    var selectedItems by remember { mutableStateOf<List<SongSetlistItemDto>>(emptyList()) }
    var draggedItemId by remember { mutableStateOf<String?>(null) }
    var notesEditingItem by remember { mutableStateOf<SongSetlistItemDto?>(null) }
    val setlistListState = remember(selectedSetlist?.id) { LazyListState() }
    var loading by remember(organizationId) { mutableStateOf(true) }
    var refreshing by remember(organizationId, userId) { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    var createDialogOpen by rememberSaveable { mutableStateOf(false) }
    var addSongsDialogOpen by rememberSaveable { mutableStateOf(false) }
    var renameDialogOpen by rememberSaveable { mutableStateOf(false) }
    var instructionsDialogOpen by rememberSaveable { mutableStateOf(false) }
    var duplicateDialogOpen by rememberSaveable { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<SongSetlistDto?>(null) }
    var editingSetlist by remember { mutableStateOf<SongSetlistDto?>(null) }
    var duplicateCandidate by remember { mutableStateOf<SongSetlistDto?>(null) }
    var openDuplicatedSetlistAfterCreate by remember { mutableStateOf(false) }
    var artworkTargetSetlistId by remember { mutableStateOf<String?>(null) }
    var setlistNameDraft by rememberSaveable { mutableStateOf("") }
    var setlistDescriptionDraft by rememberSaveable { mutableStateOf("") }
    var instructionsDraft by rememberSaveable { mutableStateOf("") }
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
            val loadedBookmarks = repository.loadBookmarkedSetlistIds(organizationId, userId)
            val groupedItems = loadedItems.groupBy { it.setlistId }
                .mapValues { (_, rows) ->
                    rows.sortedWith(compareBy<SongSetlistItemDto> { it.itemOrder }
                        .thenBy { it.createdAt }
                        .thenBy { it.id })
                }
            setlists = loadedSetlists
            bookmarkedSetlistIds = loadedBookmarks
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

    fun refresh() {
        if (loading || !WorkspaceRefreshRules.canStart(refreshing, saving)) return
        scope.launch {
            refreshing = true
            try {
                reloadData(selectedId = selectedSetlist?.id)
            } finally {
                refreshing = false
            }
        }
    }

    fun toggleBookmark(setlist: SongSetlistDto) {
        if (setlist.id in bookmarkingSetlistIds) return
        bookmarkingSetlistIds = bookmarkingSetlistIds + setlist.id
        scope.launch {
            try {
                if (setlist.id in bookmarkedSetlistIds) {
                    repository.removeBookmark(organizationId, userId, setlist.id)
                    bookmarkedSetlistIds = bookmarkedSetlistIds - setlist.id
                } else {
                    repository.addBookmark(organizationId, userId, setlist.id)
                    bookmarkedSetlistIds = bookmarkedSetlistIds + setlist.id
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                errorMessage = exception.message ?: "The setlist bookmark could not be updated."
            } finally {
                bookmarkingSetlistIds = bookmarkingSetlistIds - setlist.id
            }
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
        useUpdatedSelection: Boolean = false,
        recentChange: UndoRedoMutation? = null
    ) {
        if (saving || undoRedo.isBusy) return
        scope.launch {
            if (saving || undoRedo.isBusy) return@launch
            saving = true
            errorMessage = ""
            try {
                action()
                recentChange?.let(undoRedo::record)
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
        val targetId = artworkTargetSetlistId
        val targetSetlist = targetId?.let { id -> setlists.firstOrNull { it.id == id } }
        artworkTargetSetlistId = null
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
                    reloadData(selectedId = selectedSetlist?.id)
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

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = { refresh() },
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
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
            if (selectedSetlist == null && canManage && setlists.isNotEmpty()) {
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

        if (loading && setlists.isEmpty()) {
            UnityHubSetlistSkeleton(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
            )
        } else if (selectedSetlist == null) {
            if (setlists.isEmpty() && errorMessage.isBlank()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        UnityHubEmptyState(
                            title = "No setlists yet",
                            description = if (canManage && songs.isEmpty()) {
                                "Add songs to your team library first, then organize them into reusable setlists."
                            } else if (canManage) {
                                "Create a setlist and choose at least two songs from your team library."
                            } else {
                                "Your team’s saved song collections will appear here."
                            },
                            actionLabel = when {
                                canManage && songs.isEmpty() -> "Add song"
                                canManage -> "Create setlist"
                                else -> null
                            },
                            onAction = when {
                                canManage && songs.isEmpty() -> onBackToSongs
                                canManage -> ::openCreateDialog
                                else -> null
                            }
                        )
                    }
                }
            } else if (setlists.isEmpty()) {
                UnityHubEmptyState(
                    title = "Setlists could not be loaded",
                    description = errorMessage,
                    actionLabel = "Retry",
                    centered = false,
                    onAction = {
                        scope.launch {
                            reloadData(selectedId = null, showLoader = true)
                        }
                    }
                )
            } else {
                LazyColumn(
                    flingBehavior = unityHubSmoothFlingBehavior(),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "setlist-search") {
                        OutlinedTextField(
                            value = setlistSearch,
                            onValueChange = { setlistSearch = it.take(100) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Search setlists") },
                            singleLine = true
                        )
                    }
                    item(key = "setlist-filters") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { setlistFiltersExpanded = !setlistFiltersExpanded }) {
                                    Text(if (setlistFiltersExpanded) "Hide filters" else "Filters")
                                }
                            }
                            AnimatedVisibility(visible = setlistFiltersExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = setlistFilter == SongSetlistFilter.ALL,
                                            onClick = { setlistFilter = SongSetlistFilter.ALL },
                                            label = { Text("All") }
                                        )
                                        FilterChip(
                                            selected = setlistFilter == SongSetlistFilter.BOOKMARKED,
                                            onClick = { setlistFilter = SongSetlistFilter.BOOKMARKED },
                                            label = { Text("Bookmarked") }
                                        )
                                        FilterChip(
                                            selected = setlistFilter == SongSetlistFilter.FIVE_OR_MORE_SONGS,
                                            onClick = { setlistFilter = SongSetlistFilter.FIVE_OR_MORE_SONGS },
                                            label = { Text("5+ songs") }
                                        )
                                        FilterChip(
                                            selected = setlistFilter == SongSetlistFilter.TEN_OR_MORE_SONGS,
                                            onClick = { setlistFilter = SongSetlistFilter.TEN_OR_MORE_SONGS },
                                            label = { Text("10+ songs") }
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Spacer(Modifier.weight(1f))
                                        Box {
                                            TextButton(onClick = { setlistSortMenuExpanded = true }) {
                                                Icon(Icons.Default.Sort, contentDescription = null)
                                                Text(
                                                    when (setlistSort) {
                                                        SongSetlistSort.RECENTLY_UPDATED -> "Recently updated"
                                                        SongSetlistSort.NAME -> "Name A–Z"
                                                        SongSetlistSort.MOST_SONGS -> "Most songs"
                                                    }
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = setlistSortMenuExpanded,
                                                onDismissRequest = { setlistSortMenuExpanded = false }
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text("Recently updated") },
                                                    onClick = {
                                                        setlistSort = SongSetlistSort.RECENTLY_UPDATED
                                                        setlistSortMenuExpanded = false
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Name A–Z") },
                                                    onClick = {
                                                        setlistSort = SongSetlistSort.NAME
                                                        setlistSortMenuExpanded = false
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Most songs") },
                                                    onClick = {
                                                        setlistSort = SongSetlistSort.MOST_SONGS
                                                        setlistSortMenuExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    val matchingSetlists = SongSetlistRules.filterAndSort(
                        setlists = setlists,
                        songCounts = itemsBySetlist.mapValues { it.value.size },
                        filter = setlistFilter,
                        sort = setlistSort,
                        bookmarkedSetlistIds = bookmarkedSetlistIds
                    )
                    val visibleSetlists = matchingSetlists.filter {
                        val query = setlistSearch.trim()
                        query.isBlank() ||
                            it.name.contains(query, ignoreCase = true) ||
                            it.description.contains(query, ignoreCase = true)
                    }
                    if (visibleSetlists.isEmpty()) {
                        item(key = "setlist-no-results") {
                            UnityHubEmptyState(
                                title = "No matching setlists",
                                description = "Clear the search and filters to return to your saved setlists.",
                                actionLabel = "Clear filters",
                                centered = false,
                                onAction = {
                                    setlistSearch = ""
                                    setlistFilter = SongSetlistFilter.ALL
                                }
                            )
                        }
                    }
                    items(visibleSetlists, key = { it.id }) { setlist ->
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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Open setlist",
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    UnityHubBookmarkIconButton(
                                        bookmarked = setlist.id in bookmarkedSetlistIds,
                                        onClick = { toggleBookmark(setlist) },
                                        enabled = setlist.id !in bookmarkingSetlistIds,
                                        contentDescription = if (setlist.id in bookmarkedSetlistIds) {
                                            "Remove bookmark from " + setlist.name
                                        } else {
                                            "Bookmark " + setlist.name
                                        }
                                    )
                                    if (canManage) {
                                        IconButton(
                                            onClick = {
                                                artworkTargetSetlistId = setlist.id
                                                setlistArtworkPicker.launch(arrayOf("image/jpeg", "image/png", "image/webp"))
                                            },
                                            enabled = !saving
                                        ) {
                                            Icon(
                                                Icons.Default.Image,
                                                contentDescription = if (setlist.artworkPath.isNullOrBlank()) {
                                                    "Add cover image to " + setlist.name
                                                } else {
                                                    "Change cover image for " + setlist.name
                                                }
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                editingSetlist = setlist
                                                setlistNameDraft = setlist.name
                                                setlistDescriptionDraft = setlist.description
                                                renameDialogOpen = true
                                            },
                                            enabled = !saving
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit " + setlist.name)
                                        }
                                        IconButton(
                                            onClick = {
                                                duplicateCandidate = setlist
                                                openDuplicatedSetlistAfterCreate = false
                                                duplicateNameDraft = setlist.name + " (copy)"
                                                duplicateDialogOpen = true
                                            },
                                            enabled = !saving
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate " + setlist.name)
                                        }
                                        IconButton(
                                            onClick = { deleteCandidate = setlist },
                                            enabled = !saving
                                        ) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = "Delete " + setlist.name,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    } else {
                                        IconButton(
                                            onClick = {
                                                duplicateCandidate = setlist
                                                openDuplicatedSetlistAfterCreate = false
                                                duplicateNameDraft = setlist.name + " (copy)"
                                                duplicateDialogOpen = true
                                            },
                                            enabled = !saving
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate " + setlist.name)
                                        }
                                    }
                                }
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
                Button(
                    onClick = ::openAddSongsDialog,
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                ) {
                    Icon(Icons.Default.PlaylistAdd, contentDescription = null)
                    Text("Add songs", maxLines = 1)
                }
            }

            if (canManage || currentSetlist.instructions.isNotBlank()) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    )
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Setlist instructions",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (canManage) {
                                TextButton(
                                    onClick = {
                                        instructionsDraft = currentSetlist.instructions
                                        instructionsDialogOpen = true
                                    },
                                    enabled = !saving
                                ) {
                                    Text(if (currentSetlist.instructions.isBlank()) "Add" else "Edit")
                                }
                            }
                        }
                        Text(
                            currentSetlist.instructions.ifBlank { "No team instructions have been added." },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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

            if (canManage && (undoRedo.hasHistory || undoRedo.statusMessage.isNotBlank())) {
                UnityHubUndoRedoBar(
                    controller = undoRedo,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            if (selectedItems.isEmpty()) {
                UnityHubEmptyState(
                    title = "This setlist is empty",
                    description = if (canManage && songs.isEmpty()) {
                        "Add songs to your team library before building this setlist."
                    } else if (canManage) {
                        "Choose songs from your library to build this setlist."
                    } else {
                        "Songs added to this setlist will appear here."
                    },
                    actionLabel = when {
                        canManage && songs.isEmpty() -> "Add song"
                        canManage -> "Add songs"
                        else -> null
                    },
                    centered = false,
                    onAction = when {
                        canManage && songs.isEmpty() -> onBackToSongs
                        canManage -> ({ openAddSongsDialog() })
                        else -> null
                    }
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
                        var dragOrder by remember(item.id) { mutableStateOf(selectedItems.toList()) }
                        var originalItems by remember(item.id) { mutableStateOf(selectedItems.toList()) }
                        var originalOrder by remember(item.id) { mutableStateOf(selectedItems.map { it.id }) }
                        var draggedCenterY by remember(item.id) { mutableStateOf(0f) }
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(
                                        enabled = linkedSong != null || item.chordproSnapshot.isNotBlank(),
                                        role = Role.Button,
                                        onClickLabel = "Open song chart ${item.title}"
                                    ) { onOpenSong(chartSong) }
                                    .then(
                                        if (canManage) Modifier.pointerInput(item.id) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { touchOffset ->
                                                    draggedItemId = item.id
                                                    dragOrder = selectedItems.toList()
                                                    originalItems = dragOrder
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
                                                        val reordered = dragOrder.toMutableList()
                                                        val moved = reordered.removeAt(fromIndex)
                                                        reordered.add(targetIndex, moved)
                                                        dragOrder = reordered
                                                        selectedItems = reordered
                                                    }
                                                },
                                                onDragEnd = {
                                                    draggedItemId = null
                                                    if (dragOrder.map { it.id } != originalOrder) {
                                                        val beforeOrder = originalItems.map { it.id }
                                                        val afterOrder = dragOrder.map { it.id }
                                                        val setlistId = currentSetlist.id
                                                        performAction(
                                                            action = {
                                                                try {
                                                                    repository.reorderItems(
                                                                        setlistId,
                                                                        organizationId,
                                                                        afterOrder,
                                                                        expectedCurrentOrder = beforeOrder
                                                                    )
                                                                } catch (failure: Exception) {
                                                                    // Restore the server-confirmed order if persistence fails.
                                                                    selectedItems = originalItems
                                                                    throw failure
                                                                }
                                                            },
                                                            recentChange = UndoRedoMutation(
                                                                label = "Song order in ${currentSetlist.name}",
                                                                undo = {
                                                                    repository.reorderItems(
                                                                        setlistId, organizationId, beforeOrder,
                                                                        expectedCurrentOrder = afterOrder
                                                                    )
                                                                    reloadData(selectedId = setlistId)
                                                                },
                                                                redo = {
                                                                    repository.reorderItems(
                                                                        setlistId, organizationId, afterOrder,
                                                                        expectedCurrentOrder = beforeOrder
                                                                    )
                                                                    reloadData(selectedId = setlistId)
                                                                }
                                                            )
                                                        )
                                                    }
                                                },
                                                onDragCancel = {
                                                    selectedItems = originalItems
                                                    draggedItemId = null
                                                }
                                            )
                                        } else Modifier
                                    )
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    (index + 1).toString().padStart(2, '0'),
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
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
                                    if (item.notes.isNotBlank()) {
                                        Text(
                                            item.notes,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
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
                                        onClick = { notesEditingItem = item },
                                        enabled = !saving,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = if (item.notes.isBlank()) {
                                                "Add arrangement notes for ${item.title}"
                                            } else {
                                                "Edit arrangement notes for ${item.title}"
                                            },
                                            tint = if (item.notes.isBlank()) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            }
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val setlistId = currentSetlist.id
                                            val change = UndoRedoMutation(
                                                label = "Removed ${item.title}",
                                                undo = {
                                                    repository.restoreItem(item)
                                                    reloadData(selectedId = setlistId)
                                                },
                                                redo = {
                                                    repository.removeItemIfUnchanged(item)
                                                    reloadData(selectedId = setlistId)
                                                }
                                            )
                                            performAction(
                                                action = {
                                                    repository.removeItem(item.id, setlistId, organizationId)
                                                },
                                                recentChange = change
                                            )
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
    }

    if (notesEditingItem != null) {
        val itemToEdit = notesEditingItem!!
        SongSetlistItemNotesDialog(
            item = itemToEdit,
            saving = saving,
            onDismiss = { if (!saving) notesEditingItem = null },
            onSave = { updatedNotes ->
                scope.launch {
                    if (saving || undoRedo.isBusy) return@launch
                    saving = true
                    errorMessage = ""
                    try {
                        val currentSetlistId = selectedSetlist?.id
                            ?: error("The selected setlist is no longer available.")
                        repository.updateItemNotesIfUnchanged(
                            itemId = itemToEdit.id,
                            setlistId = currentSetlistId,
                            organizationId = organizationId,
                            expectedNotes = itemToEdit.notes,
                            notes = updatedNotes
                        )
                        if (itemToEdit.notes != updatedNotes) {
                            val previousNotes = itemToEdit.notes
                            undoRedo.record(
                                UndoRedoMutation(
                                    label = "Arrangement notes for ${itemToEdit.title}",
                                    undo = {
                                        repository.updateItemNotesIfUnchanged(
                                            itemToEdit.id, currentSetlistId, organizationId,
                                            expectedNotes = updatedNotes,
                                            notes = previousNotes
                                        )
                                        reloadData(selectedId = currentSetlistId)
                                    },
                                    redo = {
                                        repository.updateItemNotesIfUnchanged(
                                            itemToEdit.id, currentSetlistId, organizationId,
                                            expectedNotes = previousNotes,
                                            notes = updatedNotes
                                        )
                                        reloadData(selectedId = currentSetlistId)
                                    }
                                )
                            )
                        }
                        notesEditingItem = null
                        reloadData(selectedId = currentSetlistId)
                    } catch (exception: CancellationException) {
                        throw exception
                    } catch (exception: Exception) {
                        errorMessage = exception.message ?: "The arrangement notes could not be saved."
                    } finally {
                        saving = false
                    }
                }
            }
        )
    }

    if (instructionsDialogOpen && selectedSetlist != null) {
        AlertDialog(
            onDismissRequest = { if (!saving) instructionsDialogOpen = false },
            title = { Text("Setlist instructions") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Give the whole team guidance for this setlist: worship flow, transitions, dynamics, cues, or preparation notes. These instructions are separate from individual song arrangement notes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = instructionsDraft,
                        onValueChange = { instructionsDraft = it.take(SongSetlistRules.MAX_INSTRUCTIONS_LENGTH) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Instructions") },
                        minLines = 4,
                        maxLines = 8,
                        enabled = !saving,
                        supportingText = { Text("${instructionsDraft.length}/${SongSetlistRules.MAX_INSTRUCTIONS_LENGTH}") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val current = selectedSetlist ?: return@Button
                        performAction({
                            repository.updateInstructions(current.id, organizationId, instructionsDraft)
                        })
                        instructionsDialogOpen = false
                    },
                    enabled = !saving && instructionsDraft.length <= SongSetlistRules.MAX_INSTRUCTIONS_LENGTH
                ) { Text("Save instructions") }
            },
            dismissButton = {
                TextButton(onClick = { instructionsDialogOpen = false }, enabled = !saving) {
                    Text("Cancel")
                }
            }
        )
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

    if (renameDialogOpen && editingSetlist != null) {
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
                        val current = editingSetlist ?: return@Button
                        performAction({
                            repository.renameSetlist(
                                current.id,
                                organizationId,
                                setlistNameDraft,
                                setlistDescriptionDraft
                            )
                        }, selectIdAfter = selectedSetlist?.id)
                        editingSetlist = null
                        renameDialogOpen = false
                    },
                    enabled = !saving && setlistNameDraft.trim().length in 2..100 &&
                        setlistDescriptionDraft.length <= 500
                ) { Text("Save changes") }
            },
            dismissButton = {
                TextButton(onClick = { renameDialogOpen = false; editingSetlist = null }, enabled = !saving) {
                    Text("Cancel")
                }
            }
        )
    }

    if (duplicateDialogOpen && duplicateCandidate != null) {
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
                        val current = duplicateCandidate ?: return@Button
                        val shouldOpenDuplicatedSetlist = openDuplicatedSetlistAfterCreate
                        performAction(
                            action = {
                                val duplicated = repository.duplicateSetlist(
                                    current.id,
                                    organizationId,
                                    userId,
                                    duplicateNameDraft
                                )
                                if (shouldOpenDuplicatedSetlist) selectedSetlist = duplicated
                            },
                            selectIdAfter = if (shouldOpenDuplicatedSetlist) null else selectedSetlist?.id,
                            useUpdatedSelection = shouldOpenDuplicatedSetlist
                        )
                        duplicateCandidate = null
                        duplicateDialogOpen = false
                    },
                    enabled = !saving && duplicateNameDraft.trim().length in 2..100
                ) { Text("Duplicate") }
            },
            dismissButton = {
                TextButton(onClick = { duplicateDialogOpen = false; duplicateCandidate = null }, enabled = !saving) {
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
private fun SongSetlistItemNotesDialog(
    item: SongSetlistItemDto,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var notes by rememberSaveable(item.id) { mutableStateOf(item.notes) }
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("Arrangement notes") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Add playing cues, transitions, dynamics or other notes for this song in this setlist. The song's original chart remains unchanged.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(SongSetlistRules.MAX_ITEM_NOTES_LENGTH) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Song arrangement notes") },
                    minLines = 3,
                    maxLines = 6,
                    enabled = !saving,
                    supportingText = { Text("${notes.length}/${SongSetlistRules.MAX_ITEM_NOTES_LENGTH}") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(notes) },
                enabled = !saving && notes.length <= SongSetlistRules.MAX_ITEM_NOTES_LENGTH
            ) {
                if (saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text("Save notes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") }
        }
    )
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
                    UnityHubEmptyState(
                        title = "No matching songs",
                        description = "Clear the search to browse your full song library.",
                        actionLabel = "Clear search",
                        centered = false,
                        onAction = { onSearchChange("") }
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
