package com.unityhub.app.ui

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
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
import com.unityhub.app.data.SongSetlistDto
import com.unityhub.app.data.SongSetlistItemDto
import com.unityhub.app.data.SongSetlistRepository
import com.unityhub.app.data.SongSetlistRules
import com.unityhub.app.data.SongSetlistFilter
import com.unityhub.app.data.SongSetlistSort
import com.unityhub.app.data.SongArtworkRepository
import com.unityhub.app.data.SongArtworkRules
import com.unityhub.app.data.SupabaseClientProvider
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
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
    val artworkRepository = remember { SongArtworkRepository(SupabaseClientProvider.client) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var setlists by remember(organizationId) { mutableStateOf<List<SongSetlistDto>>(emptyList()) }
    var bookmarkedSetlistIds by remember(organizationId, userId) { mutableStateOf<Set<String>>(emptySet()) }
    var bookmarkingSetlistIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var setlistArtworkUrls by remember(organizationId) { mutableStateOf<Map<String, String>>(emptyMap()) }
    var setlistSearch by rememberSaveable(organizationId) { mutableStateOf("") }
    var setlistFilter by rememberSaveable(organizationId) { mutableStateOf(SongSetlistFilter.ALL) }
    var setlistSort by rememberSaveable(organizationId) { mutableStateOf(SongSetlistSort.RECENTLY_UPDATED) }
    var setlistSortMenuExpanded by remember { mutableStateOf(false) }
    var itemsBySetlist by remember(organizationId) {
        mutableStateOf<Map<String, List<SongSetlistItemDto>>>(emptyMap())
    }
    var selectedSetlist by remember { mutableStateOf<SongSetlistDto?>(null) }
    var selectedItems by remember { mutableStateOf<List<SongSetlistItemDto>>(emptyList()) }
    var draggedItemId by remember { mutableStateOf<String?>(null) }
    var notesEditingItem by remember { mutableStateOf<SongSetlistItemDto?>(null) }
    val setlistListState = remember(selectedSetlist?.id) { LazyListState() }
    var loading by remember(organizationId) { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    var createDialogOpen by rememberSaveable { mutableStateOf(false) }
    var addSongsDialogOpen by rememberSaveable { mutableStateOf(false) }
    var renameDialogOpen by rememberSaveable { mutableStateOf(false) }
    var instructionsDialogOpen by rememberSaveable { mutableStateOf(false) }
    var duplicateDialogOpen by rememberSaveable { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<SongSetlistDto?>(null) }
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

    val setlistArtworkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val target = selectedSetlist
        if (uri != null && target != null) {
            scope.launch {
                saving = true
                errorMessage = ""
                var uploadedPath: String? = null
                try {
                    val mimeType = context.contentResolver.getType(uri)
                        ?.substringBefore(';')
                        ?.trim()
                        ?.lowercase()
                        ?: error("The selected image type could not be identified.")
                    val fileName = setlistArtworkDisplayName(context.contentResolver, uri)
                    val bytes = context.contentResolver.openInputStream(uri)?.use {
                        readSetlistArtworkBytes(it)
                    } ?: error("The selected artwork image could not be opened.")
                    SongArtworkRules.validate(fileName, mimeType, bytes)
                    uploadedPath = artworkRepository.uploadArtwork(
                        organizationId = organizationId,
                        ownerType = SongArtworkRepository.SETLIST_FOLDER,
                        ownerId = target.id,
                        fileName = fileName,
                        mimeType = mimeType,
                        bytes = bytes
                    )
                    repository.updateArtworkPath(target.id, organizationId, uploadedPath)
                    target.artworkPath?.takeIf { it != uploadedPath }?.let {
                        runCatching { artworkRepository.deleteArtwork(it) }
                    }
                    reloadData(selectedId = target.id)
                } catch (exception: CancellationException) {
                    throw exception
                } catch (exception: Exception) {
                    uploadedPath?.let { runCatching { artworkRepository.deleteArtwork(it) } }
                    errorMessage = exception.message ?: "The setlist artwork could not be saved."
                } finally {
                    saving = false
                }
            }
        }
    }

    LaunchedEffect(setlists) {
        setlistArtworkUrls = buildMap {
            setlists.forEach { setlist ->
                val path = setlist.artworkPath
                if (!path.isNullOrBlank()) {
                    runCatching { artworkRepository.createSignedUrl(path) }
                        .onSuccess { put(setlist.id, it) }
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
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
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
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Text(
                    errorMessage,
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (selectedSetlist == null) {
            if (setlists.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.LibraryMusic,
                        contentDescription = null,
                        modifier = Modifier.size(34.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("No setlists yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (canManage) {
                            "Create a setlist and choose at least two songs from your team library. You can reorder or update it later."
                        } else {
                            "Your team’s saved song collections will appear here."
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (canManage) {
                        Button(onClick = ::openCreateDialog, enabled = !saving) {
                            Icon(Icons.Default.PlaylistAdd, contentDescription = null)
                            Text("Create setlist")
                        }
                    }
                }
            } else {
                LazyColumn(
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = setlistFilter == SongSetlistFilter.ALL,
                                    onClick = { setlistFilter = SongSetlistFilter.ALL },
                                    label = { Text("All") }
                                )
                                FilterChip(
                                    selected = setlistFilter == SongSetlistFilter.WITH_COVER,
                                    onClick = { setlistFilter = SongSetlistFilter.WITH_COVER },
                                    label = { Text("With cover") }
                                )
                                FilterChip(
                                    selected = setlistFilter == SongSetlistFilter.WITHOUT_COVER,
                                    onClick = { setlistFilter = SongSetlistFilter.WITHOUT_COVER },
                                    label = { Text("No cover") }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = setlistFilter == SongSetlistFilter.FIVE_OR_MORE_SONGS,
                                    onClick = { setlistFilter = SongSetlistFilter.FIVE_OR_MORE_SONGS },
                                    label = { Text("5+ songs") }
                                )
                                FilterChip(
                                    selected = setlistFilter == SongSetlistFilter.BOOKMARKED,
                                    onClick = { setlistFilter = SongSetlistFilter.BOOKMARKED },
                                    label = { Text("Bookmarked") }
                                )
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
                            Text(
                                "No setlists match these filters. Try another filter or clear your search.",
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(visibleSetlists, key = { it.id }) { setlist ->
                        val count = itemsBySetlist[setlist.id].orEmpty().size
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) {
                                selectedSetlist = setlist
                                selectedItems = itemsBySetlist[setlist.id].orEmpty()
                                errorMessage = ""
                            },
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(Modifier.size(76.dp).clip(RoundedCornerShape(12.dp))) {
                                    val artworkUrl = setlistArtworkUrls[setlist.id]
                                    if (artworkUrl != null) {
                                        AsyncImage(
                                            model = artworkUrl,
                                            contentDescription = "${setlist.name} artwork",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Surface(
                                            modifier = Modifier.fillMaxSize(),
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                            }
                                        }
                                    }
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(
                                        setlist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (setlist.description.isNotBlank()) {
                                        Text(setlist.description, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                                IconButton(
                                    onClick = { toggleBookmark(setlist) },
                                    enabled = setlist.id !in bookmarkingSetlistIds
                                ) {
                                    Icon(
                                        imageVector = if (setlist.id in bookmarkedSetlistIds) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                        contentDescription = if (setlist.id in bookmarkedSetlistIds) "Remove bookmark" else "Bookmark setlist",
                                        tint = if (setlist.id in bookmarkedSetlistIds) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(20.dp)) }
                }
            }
        } else {
            val currentSetlist = selectedSetlist!!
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

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(Modifier.size(112.dp).clip(RoundedCornerShape(14.dp))) {
                    val artworkUrl = setlistArtworkUrls[currentSetlist.id]
                    if (artworkUrl != null) {
                        AsyncImage(
                            model = artworkUrl,
                            contentDescription = "${currentSetlist.name} artwork",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.LibraryMusic, contentDescription = null, modifier = Modifier.size(34.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                        }
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(currentSetlist.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        currentSetlist.description.ifBlank { "${selectedItems.size} songs in this collection" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (canManage) {
                        OutlinedButton(
                            onClick = { setlistArtworkLauncher.launch(arrayOf("image/jpeg", "image/png", "image/webp")) },
                            enabled = !saving
                        ) { Text(if (currentSetlist.artworkPath.isNullOrBlank()) "Add cover" else "Change cover") }
                        if (!currentSetlist.artworkPath.isNullOrBlank()) {
                            TextButton(
                                onClick = {
                                    performAction(
                                        action = {
                                            repository.updateArtworkPath(currentSetlist.id, organizationId, null)
                                            artworkRepository.deleteArtwork(currentSetlist.artworkPath)
                                        },
                                        selectIdAfter = currentSetlist.id
                                    )
                                },
                                enabled = !saving
                            ) { Text("Remove cover") }
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            ) { Text(if (currentSetlist.instructions.isBlank()) "Add" else "Edit") }
                        }
                    }
                    Text(
                        currentSetlist.instructions.ifBlank { "No setlist-wide instructions added yet." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (currentSetlist.instructions.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (!canManage) {
                Text(
                    "Read-only access",
                    modifier = Modifier.padding(horizontal = 20.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall
                )
            }

            if (selectedItems.isEmpty()) {
                Text(
                    "This setlist has no songs yet.",
                    modifier = Modifier.padding(20.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                .then(
                                    if (canManage) {
                                        Modifier.pointerInput(item.id, currentSetlist.id) {
                                            var dragOrder = selectedItems.toMutableList()
                                            var originalItems = selectedItems.toList()
                                            var originalOrder = selectedItems.map { it.id }
                                            var draggedCenterY = 0f
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { touchOffset ->
                                                    draggedItemId = item.id
                                                    dragOrder = selectedItems.toMutableList()
                                                    originalItems = dragOrder.toList()
                                                    originalOrder = dragOrder.map { it.id }
                                                    val info = setlistListState.layoutInfo.visibleItemsInfo
                                                        .firstOrNull { it.key == item.id }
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
                                                            repository.reorderItems(
                                                                currentSetlist.id,
                                                                organizationId,
                                                                dragOrder.map { it.id }
                                                            )
                                                        })
                                                    }
                                                },
                                                onDragCancel = {
                                                    selectedItems = originalItems
                                                    draggedItemId = null
                                                }
                                            )
                                        }
                                    } else Modifier
                                )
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
                                    Icon(
                                        Icons.Default.DragHandle,
                                        contentDescription = "Hold any part of this row to drag and reorder",
                                        modifier = Modifier.size(24.dp)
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
                                        enabled = linkedSong != null || item.chordproSnapshot.isNotBlank(),
                                        role = Role.Button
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
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { notesEditingItem = item },
                                            enabled = !saving,
                                            modifier = Modifier.size(36.dp)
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
                                                performAction({
                                                    repository.moveItem(currentSetlist.id, organizationId, index, -1)
                                                })
                                            },
                                            enabled = !saving && index > 0,
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move ${item.title} up")
                                        }
                                        IconButton(
                                            onClick = {
                                                performAction({
                                                    repository.moveItem(currentSetlist.id, organizationId, index, 1)
                                                })
                                            },
                                            enabled = !saving && index < selectedItems.lastIndex,
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move ${item.title} down")
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            performAction({
                                                repository.removeItem(item.id, currentSetlist.id, organizationId)
                                            })
                                        },
                                        enabled = !saving && SongSetlistRules.canRemoveSong(selectedItems.size),
                                        modifier = Modifier.size(48.dp)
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

    if (notesEditingItem != null) {
        val itemToEdit = notesEditingItem!!
        SongSetlistItemNotesDialog(
            item = itemToEdit,
            saving = saving,
            onDismiss = { if (!saving) notesEditingItem = null },
            onSave = { updatedNotes ->
                scope.launch {
                    saving = true
                    errorMessage = ""
                    try {
                        val currentSetlistId = selectedSetlist?.id
                            ?: error("The selected setlist is no longer available.")
                        repository.updateItemNotes(
                            itemId = itemToEdit.id,
                            setlistId = currentSetlistId,
                            organizationId = organizationId,
                            notes = updatedNotes
                        )
                        notesEditingItem = null
                        reloadData(selectedId = currentSetlistId)
                    } catch (exception: CancellationException) {
                        throw exception
                    } catch (exception: Exception) {
                        errorMessage = exception.message
                            ?: "The arrangement notes could not be saved."
                    } finally {
                        saving = false
                    }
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
                        performAction({ repository.updateInstructions(current.id, organizationId, instructionsDraft) })
                        instructionsDialogOpen = false
                    },
                    enabled = !saving && instructionsDraft.length <= SongSetlistRules.MAX_INSTRUCTIONS_LENGTH
                ) { Text("Save instructions") }
            },
            dismissButton = {
                TextButton(onClick = { instructionsDialogOpen = false }, enabled = !saving) { Text("Cancel") }
            }
        )
    }

    if (renameDialogOpen && selectedSetlist != null) {
        AlertDialog(
            onDismissRequest = { if (!saving) renameDialogOpen = false },
            title = { Text("Edit setlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = setlistNameDraft,
                        onValueChange = { setlistNameDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Setlist name") },
                        singleLine = true,
                        enabled = !saving
                    )
                    OutlinedTextField(
                        value = setlistDescriptionDraft,
                        onValueChange = { setlistDescriptionDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Notes (optional)") },
                        minLines = 2,
                        maxLines = 4,
                        enabled = !saving,
                        supportingText = { Text("${setlistDescriptionDraft.length}/500") }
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
                    OutlinedTextField(
                        value = duplicateNameDraft,
                        onValueChange = { duplicateNameDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("New setlist name") },
                        singleLine = true,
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
        AlertDialog(
            onDismissRequest = { if (!saving) deleteCandidate = null },
            title = { Text("Delete setlist?") },
            text = { Text("\"${candidate.name}\" and its song order will be deleted. The songs in your team library will not be affected.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        performAction(
                            action = {
                                candidate.artworkPath?.let { artworkRepository.deleteArtwork(it) }
                                repository.deleteSetlist(candidate.id, organizationId)
                            },
                            selectIdAfter = if (selectedSetlist?.id == candidate.id) null else selectedSetlist?.id
                        )
                        if (selectedSetlist?.id == candidate.id) {
                            selectedSetlist = null
                            selectedItems = emptyList()
                        }
                        deleteCandidate = null
                    },
                    enabled = !saving
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }, enabled = !saving) {
                    Text("Cancel")
                }
            }
        )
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
                    OutlinedTextField(
                        value = name,
                        onValueChange = onNameChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Setlist name *") },
                        singleLine = true,
                        enabled = !saving
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = onDescriptionChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Notes / theme (optional)") },
                        minLines = 2,
                        maxLines = 3,
                        enabled = !saving,
                        supportingText = { Text("${description.length}/500") }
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
                OutlinedTextField(
                    value = search,
                    onValueChange = onSearchChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Search songs") },
                    singleLine = true,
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

private fun setlistArtworkDisplayName(
    resolver: android.content.ContentResolver,
    uri: Uri
): String {
    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0) cursor.getString(index)?.takeIf(String::isNotBlank)?.let { return it }
        }
    }
    return uri.lastPathSegment.orEmpty().substringAfterLast('/').ifBlank { "setlist-artwork" }
}

private fun readSetlistArtworkBytes(input: java.io.InputStream): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(8 * 1024)
    var totalBytes = 0
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        totalBytes += count
        require(totalBytes <= SongArtworkRules.MAX_FILE_SIZE_BYTES) {
            "Artwork images must be 5 MB or smaller."
        }
        output.write(buffer, 0, count)
    }
    return output.toByteArray()
}
