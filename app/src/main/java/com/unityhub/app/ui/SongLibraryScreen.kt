package com.unityhub.app.ui

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.unityhub.app.data.SongDto
import com.unityhub.app.data.SongEditorInputLimits
import com.unityhub.app.data.SongLibraryRules
import com.unityhub.app.data.SongSortOption
import com.unityhub.app.data.SongRepository
import com.unityhub.app.data.SongPracticeRules
import com.unityhub.app.data.SongArtworkRepository
import com.unityhub.app.data.SongArtworkRules
import com.unityhub.app.data.OfflineSongCache
import com.unityhub.app.data.SupabaseClientProvider
import com.unityhub.app.domain.chordpro.ChordProParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import coil.compose.AsyncImage
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID


private const val SAMPLE_CHORDPRO = """{title: Sample Worship Song}
{artist: UnityHub sample}
{key: G}
{tempo: 72}
{time: 4/4}
{start_of_verse}
[G]You are [D]faithful through the [Em]night
[C]Your love keeps [G]leading me
{end_of_verse}
{start_of_chorus}
[G]We will [D]sing, we will [Em]praise
[C]Your name is [G]worthy
{end_of_chorus}"""
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongLibraryScreen(
    organizationId: String,
    userId: String,
    role: String?,
    offlineOnly: Boolean = false,
    openSongEditorRequestId: Int = 0,
    onSongEditorRequestHandled: () -> Unit = {},
    openCreateSetlistRequestId: Int = 0,
    onCreateSetlistRequestHandled: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val repository = remember { SongRepository(SupabaseClientProvider.client) }
    val artworkRepository = remember { SongArtworkRepository(SupabaseClientProvider.client) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val offlineCache = remember(context) { OfflineSongCache(context) }
    var usingOfflineCopy by remember(organizationId, userId, offlineOnly) { mutableStateOf(offlineOnly) }
    var lastSyncedAtMillis by remember(organizationId, userId) { mutableStateOf<Long?>(null) }
    val canEdit = SongLibraryRules.canEditSongs(role, offlineOnly, usingOfflineCopy)

    var songs by remember { mutableStateOf<List<SongDto>>(emptyList()) }
    var filteredSongs by remember { mutableStateOf<List<SongDto>>(emptyList()) }
    var filteringSongs by remember { mutableStateOf(true) }
    var bookmarkedSongIds by remember(organizationId, userId) { mutableStateOf<Set<String>>(emptySet()) }
    var bookmarkedFilter by rememberSaveable { mutableStateOf(false) }
    var songSortOption by rememberSaveable { mutableStateOf(SongSortOption.TITLE) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var bookmarkSavingIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var bookmarkError by remember { mutableStateOf("") }
    var selectedSong by remember { mutableStateOf<SongDto?>(null) }
    var showSetlists by rememberSaveable(organizationId) { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    var editorOpen by rememberSaveable { mutableStateOf(false) }
    var editingSong by remember { mutableStateOf<SongDto?>(null) }
    var pendingSongId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteCandidate by remember { mutableStateOf<SongDto?>(null) }
    var title by rememberSaveable { mutableStateOf("") }
    var artist by rememberSaveable { mutableStateOf("") }
    var keySignature by rememberSaveable { mutableStateOf("") }
    var tempo by rememberSaveable { mutableStateOf("") }
    var lastTempoWasInvalid by remember { mutableStateOf(false) }
    val tempoInvalid = tempo.isNotBlank() && (tempo.toIntOrNull()?.let { it !in 20..300 } == true)
    var timeSignature by rememberSaveable { mutableStateOf("4/4") }
    var capo by rememberSaveable { mutableStateOf(0) }
    var category by rememberSaveable { mutableStateOf("") }
    var categoryFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var categoryFilterMenuExpanded by remember { mutableStateOf(false) }
    var chordpro by remember { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var referenceAudioPath by rememberSaveable { mutableStateOf<String?>(null) }
    var referenceAudioName by rememberSaveable { mutableStateOf("") }
    var referenceAudioBytes by remember { mutableStateOf<ByteArray?>(null) }
    var referenceYoutubeUrl by rememberSaveable { mutableStateOf("") }
    var songArtworkPath by rememberSaveable { mutableStateOf<String?>(null) }
    var songArtworkBytes by remember { mutableStateOf<ByteArray?>(null) }
    var songArtworkFileName by rememberSaveable { mutableStateOf("") }
    var songArtworkMimeType by rememberSaveable { mutableStateOf("") }
    var songArtworkPreviewUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var songArtworkUrls by remember(organizationId) { mutableStateOf<Map<String, String>>(emptyMap()) }
    var error by remember { mutableStateOf("") }
    var importMessage by remember { mutableStateOf("") }

    BackHandler(enabled = selectedSong != null || editorOpen || showSetlists) {
        when {
            selectedSong != null -> selectedSong = null
            editorOpen && !saving -> editorOpen = false
            showSetlists -> showSetlists = false
        }
    }

    fun reload(showIndicator: Boolean = false) {
        scope.launch {
            refreshing = showIndicator
            loading = true
            error = ""
            try {
                if (offlineOnly) {
                    val cached = offlineCache.loadSongs(userId, organizationId)
                    songs = cached.songs
                    bookmarkedSongIds = emptySet()
                    bookmarkedFilter = false
                    bookmarkError = "Bookmarks are available when you are online."
                    lastSyncedAtMillis = cached.syncedAtMillis
                    usingOfflineCopy = true
                    if (songs.isEmpty()) {
                        error = "No saved songs are available on this device yet. Connect to the internet to sync this team's library."
                    }
                } else {
                    try {
                        val remoteSongs = repository.loadSongs(organizationId)
                        songs = remoteSongs
                        usingOfflineCopy = false
                        bookmarkError = ""
                        bookmarkedSongIds = runCatching {
                            repository.loadBookmarkedSongIds(userId)
                        }.getOrElse {
                            bookmarkError = "Your bookmarks could not be loaded. Check your connection and refresh."
                            emptySet()
                        }
                        lastSyncedAtMillis = runCatching {
                            offlineCache.saveSongs(userId, organizationId, remoteSongs)
                        }.getOrNull()
                    } catch (_: Exception) {
                        val cached = offlineCache.loadSongs(userId, organizationId)
                        if (cached.songs.isNotEmpty()) {
                            songs = cached.songs
                            bookmarkedSongIds = emptySet()
                            bookmarkedFilter = false
                            bookmarkError = "Bookmarks are unavailable while using an offline copy."
                            lastSyncedAtMillis = cached.syncedAtMillis
                            usingOfflineCopy = true
                        } else {
                            songs = emptyList()
                            bookmarkedSongIds = emptySet()
                            bookmarkedFilter = false
                            usingOfflineCopy = false
                            error = "Could not load songs and no offline copy is saved. Check your internet connection."
                        }
                    }
                }
            } catch (_: Exception) {
                bookmarkedSongIds = emptySet()
                bookmarkedFilter = false
                error = "The saved song library could not be opened on this device."
            } finally {
                loading = false
                refreshing = false
            }
        }
    }

    fun startNewSong() {
        editingSong = null
        pendingSongId = null
        title = ""
        artist = ""
        keySignature = ""
        tempo = ""
        timeSignature = "4/4"
        capo = 0
        category = ""
        chordpro = ""
        notes = ""
        referenceAudioPath = null
        referenceAudioName = ""
        referenceAudioBytes = null
        referenceYoutubeUrl = ""
        songArtworkPath = null
        songArtworkBytes = null
        songArtworkFileName = ""
        songArtworkMimeType = ""
        songArtworkPreviewUri = null
        error = ""
        importMessage = ""
        editorOpen = true
    }

    LaunchedEffect(openSongEditorRequestId) {
        if (openSongEditorRequestId > 0) {
            if (canEdit) startNewSong()
            onSongEditorRequestHandled()
        }
    }

    LaunchedEffect(openCreateSetlistRequestId) {
        if (openCreateSetlistRequestId > 0) showSetlists = true
    }

    fun startEditing(song: SongDto) {
        editingSong = song
        pendingSongId = null
        title = song.title
        artist = song.artist
        keySignature = song.keySignature
        tempo = song.tempo?.toString().orEmpty()
        timeSignature = song.timeSignature
        capo = ChordProParser.parse(song.chordpro).capo ?: 0
        category = ChordProParser.parse(song.chordpro).category.orEmpty()
        chordpro = song.chordpro
        notes = song.notes
        referenceAudioPath = song.referenceAudioPath
        referenceAudioName = if (song.referenceAudioPath.isNullOrBlank()) "" else "Saved reference MP3"
        referenceAudioBytes = null
        referenceYoutubeUrl = song.referenceYoutubeUrl.orEmpty()
        songArtworkPath = song.artworkPath
        songArtworkBytes = null
        songArtworkFileName = ""
        songArtworkMimeType = ""
        songArtworkPreviewUri = null
        error = ""
        importMessage = ""
        editorOpen = true
    }

    fun toggleBookmark(song: SongDto) {
        if (offlineOnly || usingOfflineCopy || song.id in bookmarkSavingIds) return

        val wasBookmarked = song.id in bookmarkedSongIds
        bookmarkSavingIds = bookmarkSavingIds + song.id
        scope.launch {
            bookmarkError = ""
            try {
                if (wasBookmarked) {
                    repository.removeSongBookmark(userId, song.id)
                    bookmarkedSongIds = bookmarkedSongIds - song.id
                } else {
                    repository.addSongBookmark(userId, song.id)
                    bookmarkedSongIds = bookmarkedSongIds + song.id
                }
            } catch (_: Exception) {
                bookmarkError = "That bookmark could not be updated. Check your connection and try again."
            } finally {
                bookmarkSavingIds = bookmarkSavingIds - song.id
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                saving = true
                error = ""
                importMessage = ""
                try {
                    val source = context.contentResolver.openInputStream(uri)?.use(::readLimitedText)
                        ?: throw IllegalStateException("The selected file could not be opened.")
                    require(source.isNotBlank()) { "The selected file is empty." }
                    val document = withContext(Dispatchers.Default) {
                        ChordProParser.parse(source)
                    }
                    editingSong = null
                    pendingSongId = null
                    referenceAudioPath = null
                    referenceAudioName = ""
                    referenceAudioBytes = null
                    referenceYoutubeUrl = ""
                    songArtworkPath = null
                    songArtworkBytes = null
                    songArtworkFileName = ""
                    songArtworkMimeType = ""
                    songArtworkPreviewUri = null
                    title = SongEditorInputLimits.limit(
                        document.title ?: importedFileTitle(uri),
                        SongEditorInputLimits.MAX_TITLE_CHARACTERS
                    )
                    artist = SongEditorInputLimits.limit(
                        document.artist.orEmpty(),
                        SongEditorInputLimits.MAX_ARTIST_CHARACTERS
                    )
                    keySignature = SongEditorInputLimits.limit(
                        document.key.orEmpty(),
                        SongEditorInputLimits.MAX_KEY_SIGNATURE_CHARACTERS
                    )
                    tempo = document.tempo?.toString().orEmpty()
                    timeSignature = SongEditorInputLimits.limit(
                        document.timeSignature ?: "4/4",
                        SongEditorInputLimits.MAX_TIME_SIGNATURE_CHARACTERS
                    )
                    capo = document.capo ?: 0
                    category = document.category.orEmpty()
                    chordpro = source
                    notes = ""
                    importMessage = "File imported. Review the song details and chart before saving."
                    editorOpen = true
                } catch (exception: Exception) {
                    error = exception.message ?: "The ChordPro file could not be imported."
                } finally {
                    saving = false
                }
            }
        }
    }

    val referenceAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val fileName = contentDisplayName(context.contentResolver, uri)
                require(fileName.endsWith(".mp3", ignoreCase = true)) {
                    "Choose an MP3 file. Other audio formats are not supported yet."
                }
                val bytes = context.contentResolver.openInputStream(uri)?.use {
                    readLimitedBytes(it, SongEditorInputLimits.MAX_REFERENCE_AUDIO_BYTES)
                } ?: error("The selected MP3 file could not be opened.")
                require(bytes.isNotEmpty()) { "The selected MP3 file is empty." }
                referenceAudioBytes = bytes
                referenceAudioName = fileName
                error = ""
            }.onFailure {
                error = it.message ?: "The reference MP3 could not be read."
            }
        }
    }

    val songArtworkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val mimeType = context.contentResolver.getType(uri)
                    ?.substringBefore(';')
                    ?.trim()
                    ?.lowercase()
                    ?: error("The selected image type could not be identified.")
                val fileName = contentDisplayName(context.contentResolver, uri, "artwork")
                val bytes = context.contentResolver.openInputStream(uri)?.use {
                    readLimitedBytes(
                        it,
                        SongArtworkRules.MAX_FILE_SIZE_BYTES,
                        "Artwork images must be 5 MB or smaller."
                    )
                } ?: error("The selected artwork image could not be opened.")
                SongArtworkRules.validate(fileName, mimeType, bytes)
                songArtworkBytes = bytes
                songArtworkFileName = fileName
                songArtworkMimeType = mimeType
                songArtworkPreviewUri = uri
                error = ""
            }.onFailure {
                error = it.message ?: "The artwork image could not be read."
            }
        }
    }

    LaunchedEffect(songs, offlineOnly) {
        songArtworkUrls = if (offlineOnly) {
            emptyMap()
        } else {
            buildMap {
                songs.forEach { song ->
                    val path = song.artworkPath
                    if (!path.isNullOrBlank()) {
                        runCatching { artworkRepository.createSignedUrl(path) }
                            .onSuccess { put(song.id, it) }
                    }
                }
            }
        }
    }

    LaunchedEffect(organizationId, userId, offlineOnly) { reload() }

    LaunchedEffect(songs, search, bookmarkedFilter, bookmarkedSongIds, songSortOption, categoryFilter) {
        filteringSongs = true
        try {
            filteredSongs = withContext(Dispatchers.Default) {
                SongLibraryRules.filterSongs(
                    songs = songs,
                    searchQuery = search,
                    bookmarkedOnly = bookmarkedFilter,
                    bookmarkedSongIds = bookmarkedSongIds,
                    sortOption = songSortOption
                ).filter { song ->
                    categoryFilter == null || ChordProParser.parse(song.chordpro).category == categoryFilter
                }
            }
        } finally {
            filteringSongs = false
        }
    }

    selectedSong?.let { song ->
        key(song.id) {
            SongChartScreen(song = song, onBack = { selectedSong = null }, modifier = modifier)
        }
        return
    }

    if (showSetlists && !editorOpen) {
        SongSetlistsScreen(
            organizationId = organizationId,
            userId = userId,
            songs = songs,
            canManage = canEdit && !usingOfflineCopy,
            openCreateSetlistRequestId = openCreateSetlistRequestId,
            onCreateSetlistRequestHandled = onCreateSetlistRequestHandled,
            onBackToSongs = { showSetlists = false },
            onOpenSong = { selectedSong = it },
            modifier = modifier
        )
        return
    }

    if (deleteCandidate != null) {
        AlertDialog(
            onDismissRequest = { if (!saving) deleteCandidate = null },
            title = { Text("Delete song?") },
            text = { Text("“${deleteCandidate?.title}” will be removed from this team's song library. Existing service plans keep their own saved song snapshots.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val song = deleteCandidate ?: return@TextButton
                        deleteCandidate = null
                        scope.launch {
                            saving = true
                            try {
                                song.artworkPath?.let { path ->
                                    runCatching { artworkRepository.deleteArtwork(path) }
                                }
                                song.referenceAudioPath?.let { path ->
                                    runCatching { repository.deleteReferenceAudio(path) }
                                }
                                repository.deleteSong(song.id, organizationId)
                                reload()
                            } catch (_: Exception) {
                                error = "The song could not be deleted. It may already be used by a saved service."
                            } finally {
                                saving = false
                            }
                        }
                    },
                    enabled = !saving
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }, enabled = !saving) { Text("Cancel") }
            }
        )
    }

    if (editorOpen) {
        SongEditor(
            modifier = modifier,
            isEditing = editingSong != null,
            saving = saving,
            title = title,
            onTitleChange = {
                title = SongEditorInputLimits.limit(it, SongEditorInputLimits.MAX_TITLE_CHARACTERS)
            },
            artist = artist,
            onArtistChange = {
                artist = SongEditorInputLimits.limit(it, SongEditorInputLimits.MAX_ARTIST_CHARACTERS)
            },
            keySignature = keySignature,
            onKeyChange = {
                keySignature = SongEditorInputLimits.limit(it, SongEditorInputLimits.MAX_KEY_SIGNATURE_CHARACTERS)
            },
            tempo = tempo,
            tempoInvalid = tempoInvalid,
            onTempoChange = {
                val nextTempo = it.filter(Char::isDigit).take(SongEditorInputLimits.MAX_TEMPO_CHARACTERS)
                val nextValue = nextTempo.toIntOrNull()
                val invalid = nextTempo.isNotBlank() && nextValue != null && nextValue !in 20..300
                if (invalid && !lastTempoWasInvalid) {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                lastTempoWasInvalid = invalid
                tempo = nextTempo
            },
            timeSignature = timeSignature,
            onTimeSignatureChange = {
                timeSignature = SongEditorInputLimits.limit(it, SongEditorInputLimits.MAX_TIME_SIGNATURE_CHARACTERS)
            },
            capo = capo,
            onCapoChange = { capo = it },
            category = category,
            savedCategories = songs.mapNotNull { ChordProParser.parse(it.chordpro).category?.takeIf(String::isNotBlank) }.distinct().sorted(),
            onCategoryChange = { category = it.take(50).replace(Regex("[\\r\\n{}]"), "").trim() },
            chordpro = chordpro,
            onChordproChange = { value ->
                if (value.length > SongEditorInputLimits.MAX_CHORDPRO_CHARACTERS) {
                    chordpro = value.take(SongEditorInputLimits.MAX_CHORDPRO_CHARACTERS)
                    error = "ChordPro charts are limited to 1 MB. Remove some text before adding more."
                } else {
                    chordpro = value
                    if (error.startsWith("ChordPro charts are limited")) error = ""
                }
            },
            notes = notes,
            onNotesChange = {
                notes = SongEditorInputLimits.limit(it, SongEditorInputLimits.MAX_NOTES_CHARACTERS)
            },
            referenceAudioName = referenceAudioName,
            referenceAudioAttached = !referenceAudioPath.isNullOrBlank() || referenceAudioBytes != null,
            referenceYoutubeUrl = referenceYoutubeUrl,
            onReferenceYoutubeUrlChange = { referenceYoutubeUrl = it.take(500) },
            onPickReferenceAudio = { referenceAudioLauncher.launch(arrayOf("audio/mpeg", "audio/mp3")) },
            onRemoveReferenceAudio = {
                referenceAudioPath = null
                referenceAudioBytes = null
                referenceAudioName = ""
            },
            artworkPreviewUri = songArtworkPreviewUri,
            artworkUrl = editingSong?.let { songArtworkUrls[it.id] },
            artworkAttached = !songArtworkPath.isNullOrBlank() || songArtworkBytes != null,
            onPickArtwork = { songArtworkLauncher.launch(arrayOf("image/jpeg", "image/png", "image/webp")) },
            onRemoveArtwork = {
                songArtworkPath = null
                songArtworkBytes = null
                songArtworkFileName = ""
                songArtworkMimeType = ""
                songArtworkPreviewUri = null
            },
            error = error,
            importMessage = importMessage,
            onCancel = { editorOpen = false },
            onSave = {
                val normalizedYoutubeUrl = SongPracticeRules.normalizeYoutubeUrl(referenceYoutubeUrl)
                val parsedTempo = tempo.toIntOrNull()
                when {
                    referenceYoutubeUrl.isNotBlank() && normalizedYoutubeUrl == null -> {
                        error = "Enter a valid YouTube video link (youtube.com or youtu.be)."
                    }
                    tempoInvalid || (tempo.isNotBlank() && parsedTempo == null) -> {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    else -> {
                        scope.launch {
                            saving = true
                            error = ""
                            var newlyUploadedAudioPath: String? = null
                            var newlyUploadedArtworkPath: String? = null
                            val previousAudioPath = editingSong?.referenceAudioPath
                            val previousArtworkPath = editingSong?.artworkPath
                            val existingSongId = editingSong?.id ?: pendingSongId
                            val songId = existingSongId ?: UUID.randomUUID().toString()
                            val chart = updateChordProCategory(updateChordProCapo(chordpro, capo), category)
                            try {
                                // Persist the song row before uploading media so storage RLS can
                                // verify that the song belongs to this organization.
                                repository.saveSong(
                                    organizationId = organizationId,
                                    userId = userId,
                                    existingId = existingSongId,
                                    songId = songId,
                                    title = title,
                                    artist = artist,
                                    keySignature = keySignature,
                                    tempo = parsedTempo,
                                    timeSignature = timeSignature,
                                    chordpro = chart,
                                    notes = notes,
                                    referenceAudioPath = previousAudioPath,
                                    referenceYoutubeUrl = normalizedYoutubeUrl,
                                    artworkPath = previousArtworkPath
                                )
                                pendingSongId = songId

                                var nextAudioPath = referenceAudioPath
                                var nextArtworkPath = songArtworkPath
                                if (referenceAudioBytes != null) {
                                    nextAudioPath = repository.uploadReferenceAudio(
                                        organizationId = organizationId,
                                        songId = songId,
                                        fileName = referenceAudioName,
                                        data = referenceAudioBytes!!
                                    ).also { newlyUploadedAudioPath = it }
                                }
                                if (songArtworkBytes != null) {
                                    nextArtworkPath = artworkRepository.uploadArtwork(
                                        organizationId = organizationId,
                                        ownerType = SongArtworkRepository.SONG_FOLDER,
                                        ownerId = songId,
                                        fileName = songArtworkFileName,
                                        mimeType = songArtworkMimeType,
                                        bytes = songArtworkBytes!!
                                    ).also { newlyUploadedArtworkPath = it }
                                }

                                if (nextAudioPath != previousAudioPath || nextArtworkPath != previousArtworkPath) {
                                    repository.saveSong(
                                        organizationId = organizationId,
                                        userId = userId,
                                        existingId = songId,
                                        songId = songId,
                                        title = title,
                                        artist = artist,
                                        keySignature = keySignature,
                                        tempo = parsedTempo,
                                        timeSignature = timeSignature,
                                        chordpro = chart,
                                        notes = notes,
                                        referenceAudioPath = nextAudioPath,
                                        referenceYoutubeUrl = normalizedYoutubeUrl,
                                        artworkPath = nextArtworkPath
                                    )
                                }

                                if (!previousAudioPath.isNullOrBlank() && previousAudioPath != nextAudioPath) {
                                    runCatching { repository.deleteReferenceAudio(previousAudioPath) }
                                }
                                if (!previousArtworkPath.isNullOrBlank() && previousArtworkPath != nextArtworkPath) {
                                    runCatching { artworkRepository.deleteArtwork(previousArtworkPath) }
                                }

                                referenceAudioPath = nextAudioPath
                                referenceAudioBytes = null
                                songArtworkPath = nextArtworkPath
                                songArtworkBytes = null
                                songArtworkPreviewUri = null
                                pendingSongId = null
                                editorOpen = false
                                importMessage = ""
                                reload()
                            } catch (exception: Exception) {
                                newlyUploadedAudioPath?.let { path ->
                                    runCatching { repository.deleteReferenceAudio(path) }
                                }
                                newlyUploadedArtworkPath?.let { path ->
                                    runCatching { artworkRepository.deleteArtwork(path) }
                                }
                                if (editingSong == null) {
                                    editingSong = runCatching {
                                        repository.loadSongs(organizationId).firstOrNull { it.id == songId }
                                    }.getOrNull()
                                }
                                error = exception.message ?: "The song could not be saved."
                            } finally {
                                saving = false
                            }
                        }
                    }
                }
            }
        )
    } else {
        val bookmarkCount = songs.count { it.id in bookmarkedSongIds }

        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = { if (!offlineOnly && !loading && !saving) reload(showIndicator = true) },
            modifier = modifier.fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Song library", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${songs.size} songs in your team library",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (canEdit) {
                                Button(onClick = { startNewSong() }, enabled = !saving) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Text("Add")
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = true,
                                onClick = { showSetlists = false },
                                label = { Text("Songs") }
                            )
                            FilterChip(
                                selected = false,
                                onClick = { showSetlists = true },
                                label = { Text("Setlists") }
                            )
                        }
                        if (usingOfflineCopy) {
                            Spacer(Modifier.height(8.dp))
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            ) {
                                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("Offline copy · Read only", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                    Text(
                                        lastSyncedAtMillis?.let(::formatOfflineSyncTime)
                                            ?: "This device has a saved copy of the team's song library.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        "Song charts remain available without internet. Reconnect to edit or refresh.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                        if (canEdit) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { importLauncher.launch(arrayOf("text/*", "application/octet-stream")) },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !saving
                            ) {
                                Icon(Icons.Default.FileOpen, contentDescription = null)
                                Text("Import ChordPro file")
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Search songs, lyrics, chords, or notes") },
                            singleLine = true
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = !bookmarkedFilter,
                                onClick = { bookmarkedFilter = false },
                                label = { Text("All songs") }
                            )
                            FilterChip(
                                selected = bookmarkedFilter,
                                onClick = { bookmarkedFilter = true },
                                enabled = !usingOfflineCopy,
                                label = { Text("Bookmarks (" + bookmarkCount + ")") }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Box {
                                FilterChip(selected = categoryFilter != null, onClick = { categoryFilterMenuExpanded = true }, label = { Text(categoryFilter ?: "Categories") })
                                DropdownMenu(expanded = categoryFilterMenuExpanded, onDismissRequest = { categoryFilterMenuExpanded = false }) {
                                    DropdownMenuItem(text = { Text("All categories") }, onClick = { categoryFilter = null; categoryFilterMenuExpanded = false })
                                    songs.mapNotNull { ChordProParser.parse(it.chordpro).category?.takeIf(String::isNotBlank) }.distinct().sorted().forEach { option ->
                                        DropdownMenuItem(text = { Text(option) }, onClick = { categoryFilter = option; categoryFilterMenuExpanded = false })
                                    }
                                }
                            }
                            Box {
                                IconButton(onClick = { sortMenuExpanded = true }) {
                                    Icon(Icons.Default.Sort, contentDescription = "Sort songs: ${songSortOption.label}")
                                }
                                DropdownMenu(
                                    expanded = sortMenuExpanded,
                                    onDismissRequest = { sortMenuExpanded = false }
                                ) {
                                    SongSortOption.values().forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option.label) },
                                            onClick = {
                                                songSortOption = option
                                                sortMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        if (bookmarkError.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                bookmarkError,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (error.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
            }
            if (loading || filteringSongs) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(32.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(Modifier.size(28.dp))
                        Text(
                            if (loading) "Loading songs…" else "Searching song library…",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            } else if (filteredSongs.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(28.dp)) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            when {
                                songs.isEmpty() -> "Your song library is empty"
                                bookmarkedFilter -> "No bookmarked songs yet"
                                else -> "No matching songs"
                            }
                        )
                        Text(
                            when {
                                songs.isEmpty() && canEdit -> "Add a song manually or import a ChordPro file to start building your team's chart library."
                                songs.isEmpty() -> "A song editor or administrator can add songs for your team."
                                bookmarkedFilter -> "Tap the bookmark icon beside any song to save it to your bookmarks."
                                else -> "Try another title, artist, key, or time signature."
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                items(filteredSongs, key = { it.id }) { song ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            ) {
                                val artworkUrl = songArtworkUrls[song.id]
                                if (artworkUrl != null) {
                                    AsyncImage(
                                        model = artworkUrl,
                                        contentDescription = "${song.title} artwork",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Surface(
                                        modifier = Modifier.fillMaxSize(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                        }
                                    }
                                }
                            }
                            Column(Modifier.weight(1f).clickable(role = Role.Button) { selectedSong = song }) {
                                Text(song.title, modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    listOf(
                                        song.artist,
                                        song.keySignature.takeIf(String::isNotBlank)?.let { "Key $it" },
                                        song.tempo?.let { "$it BPM" },
                                        song.timeSignature.takeIf(String::isNotBlank)
                                    ).filterNotNull().filter(String::isNotBlank).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (song.chordpro.isNotBlank()) {
                                    Text(
                                        "Chord chart available",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Row {
                                androidx.compose.material3.IconButton(
                                    onClick = { toggleBookmark(song) },
                                    enabled = !usingOfflineCopy && song.id !in bookmarkSavingIds
                                ) {
                                    if (song.id in bookmarkedSongIds) {
                                        Icon(
                                            Icons.Filled.Bookmark,
                                            contentDescription = "Remove " + song.title + " from bookmarks",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        Icon(
                                            Icons.Outlined.BookmarkBorder,
                                            contentDescription = "Add " + song.title + " to bookmarks"
                                        )
                                    }
                                }
                                if (canEdit) {
                                    androidx.compose.material3.IconButton(onClick = { startEditing(song) }, enabled = !saving) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit song")
                                    }
                                    androidx.compose.material3.IconButton(onClick = { deleteCandidate = song }, enabled = !saving) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete song", tint = MaterialTheme.colorScheme.error)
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

@Composable
private fun SongEditor(
    modifier: Modifier = Modifier,
    isEditing: Boolean,
    saving: Boolean,
    title: String,
    onTitleChange: (String) -> Unit,
    artist: String,
    onArtistChange: (String) -> Unit,
    keySignature: String,
    onKeyChange: (String) -> Unit,
    tempo: String,
    tempoInvalid: Boolean,
    onTempoChange: (String) -> Unit,
    timeSignature: String,
    onTimeSignatureChange: (String) -> Unit,
    category: String,
    savedCategories: List<String>,
    onCategoryChange: (String) -> Unit,
    capo: Int,
    onCapoChange: (Int) -> Unit,
    chordpro: String,
    onChordproChange: (String) -> Unit,
    notes: String,
    onNotesChange: (String) -> Unit,
    referenceAudioName: String,
    referenceAudioAttached: Boolean,
    referenceYoutubeUrl: String,
    onReferenceYoutubeUrlChange: (String) -> Unit,
    onPickReferenceAudio: () -> Unit,
    onRemoveReferenceAudio: () -> Unit,
    artworkPreviewUri: Uri?,
    artworkUrl: String?,
    artworkAttached: Boolean,
    onPickArtwork: () -> Unit,
    onRemoveArtwork: () -> Unit,
    error: String,
    importMessage: String,
    onCancel: () -> Unit,
    onSave: () -> Unit
) {
    var keyMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var timeMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var guideExpanded by rememberSaveable { mutableStateOf(false) }
    var capoMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var categoryMenuExpanded by rememberSaveable { mutableStateOf(false) }
    val defaultCategories = listOf("Worship", "Praise", "Hymns", "Christmas", "Easter", "Communion", "Other")
    val categoryOptions = (defaultCategories + savedCategories + category.takeIf(String::isNotBlank).orEmpty()).distinct()
    val keyOptions = listOf("C", "C#", "Db", "D", "D#", "Eb", "E", "F", "F#", "Gb", "G", "G#", "Ab", "A", "A#", "Bb", "B")
    val timeOptions = listOf("4/4", "3/4", "6/8", "2/4", "2/2", "12/8")
    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            Surface(
                shadowElevation = 8.dp,
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (error.isNotBlank()) {
                        Text(
                            error,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TextButton(onClick = onCancel, enabled = !saving) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = onSave,
                            enabled = !saving && title.trim().length in 1..200,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (saving) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Text(if (isEditing) "Save changes" else "Save song")
                            }
                        }
                    }
                }
            }
        }
    ) { contentPadding ->
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "song-editor-item-0") {
            Column(Modifier.padding(20.dp)) {
                Text(if (isEditing) "Edit song" else "Add a song", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Song details and ChordPro chart",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        item(key = "song-editor-item-1") {
            OutlinedTextField(
                value = title,
                onValueChange = onTitleChange,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                label = { Text("Song title *") },
                singleLine = true,
                enabled = !saving,
                isError = title.trim().length > 200
            )
        }
        item(key = "song-editor-item-2") {
            OutlinedTextField(artist, onArtistChange, Modifier.fillMaxWidth().padding(horizontal = 20.dp), label = { Text("Artist") }, singleLine = true, enabled = !saving)
        }
        item(key = "song-editor-item-3") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f)) {
                    OutlinedButton(onClick = { keyMenuExpanded = true }, modifier = Modifier.fillMaxWidth(), enabled = !saving) {
                        Text(keySignature.ifBlank { "Key" }, maxLines = 1)
                    }
                    DropdownMenu(expanded = keyMenuExpanded, onDismissRequest = { keyMenuExpanded = false }) {
                        keyOptions.forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { onKeyChange(option); keyMenuExpanded = false }) }
                    }
                }
                OutlinedTextField(tempo, onTempoChange, Modifier.weight(1f), label = { Text("BPM (20–300)") }, singleLine = true, enabled = !saving, isError = tempoInvalid, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        }
        item(key = "song-editor-item-4") {
            Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                OutlinedButton(onClick = { timeMenuExpanded = true }, modifier = Modifier.fillMaxWidth(), enabled = !saving) {
                    Text("Time signature · $timeSignature")
                }
                DropdownMenu(expanded = timeMenuExpanded, onDismissRequest = { timeMenuExpanded = false }) {
                    timeOptions.forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { onTimeSignatureChange(option); timeMenuExpanded = false }) }
                }
            }
        }
        item(key = "song-editor-category") {
            Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                OutlinedButton(onClick = { categoryMenuExpanded = true }, modifier = Modifier.fillMaxWidth(), enabled = !saving) {
                    Text(if (category.isBlank()) "Category · None" else "Category · $category")
                }
                DropdownMenu(expanded = categoryMenuExpanded, onDismissRequest = { categoryMenuExpanded = false }) {
                    DropdownMenuItem(text = { Text("No category") }, onClick = { onCategoryChange(""); categoryMenuExpanded = false })
                    categoryOptions.forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { onCategoryChange(option); categoryMenuExpanded = false }) }
                }
            }
        }
        item(key = "song-editor-artwork") {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Song artwork", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(104.dp).clip(RoundedCornerShape(14.dp))
                    ) {
                        if (artworkPreviewUri != null || artworkUrl != null) {
                            AsyncImage(
                                model = artworkPreviewUri ?: artworkUrl,
                                contentDescription = "Song artwork preview",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                }
                            }
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(onClick = onPickArtwork, enabled = !saving) {
                            Text(if (artworkAttached) "Replace artwork" else "Add artwork")
                        }
                        if (artworkAttached) {
                            TextButton(onClick = onRemoveArtwork, enabled = !saving) {
                                Text("Remove artwork")
                            }
                        }
                        Text(
                            "JPG, PNG or WebP · 5 MB maximum",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item(key = "song-editor-reference-audio") {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Practice reference", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("MP3 reference", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (referenceAudioAttached) referenceAudioName.ifBlank { "Reference MP3 attached" }
                            else "Upload an MP3 so your team can practice with the same recording.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onPickReferenceAudio, enabled = !saving) {
                                Text(if (referenceAudioAttached) "Replace MP3" else "Choose MP3")
                            }
                            if (referenceAudioAttached) {
                                TextButton(onClick = onRemoveReferenceAudio, enabled = !saving) {
                                    Text("Remove")
                                }
                            }
                        }
                        Text("MP3 only · 20 MB maximum · available to members of this church", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                OutlinedTextField(
                    value = referenceYoutubeUrl,
                    onValueChange = onReferenceYoutubeUrlChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("YouTube reference link (optional)") },
                    placeholder = { Text("https://youtu.be/...") },
                    singleLine = true,
                    enabled = !saving,
                    supportingText = {
                        Text("Played with the official YouTube embedded player. UnityHub does not extract or download YouTube audio.")
                    }
                )
            }
        }
        item(key = "song-editor-capo") {
            Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                OutlinedButton(onClick = { capoMenuExpanded = true }, modifier = Modifier.fillMaxWidth(), enabled = !saving) {
                    Text(if (capo == 0) "Capo · None" else "Capo · Fret $capo")
                }
                DropdownMenu(expanded = capoMenuExpanded, onDismissRequest = { capoMenuExpanded = false }) {
                    (0..12).forEach { fret ->
                        DropdownMenuItem(text = { Text(if (fret == 0) "None" else "Fret $fret") }, onClick = { onCapoChange(fret); capoMenuExpanded = false })
                    }
                }
            }
        }
        item(key = "song-editor-item-5") {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text("ChordPro chart", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = { guideExpanded = !guideExpanded }, contentPadding = PaddingValues(0.dp)) {
                    Text(if (guideExpanded) "Hide ChordPro guide" else "Show ChordPro guide")
                }
                if (guideExpanded) {
                    Text(
                        "Place chords in square brackets before the syllable where they change. Use section tags for verses, choruses, intros and bridges.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "[G] = chord · [D/F#] = slash chord · {start_of_intro} / {end_of_intro} = intro · {start_of_verse} / {end_of_verse} = verse · {start_of_chorus} / {end_of_chorus} = chorus · {comment: ...} = stage note",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (chordpro.isBlank()) {
                    OutlinedButton(
                        onClick = { onChordproChange(SAMPLE_CHORDPRO) },
                        enabled = !saving,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Insert sample chords and lyrics")
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = chordpro,
                    onValueChange = onChordproChange,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
                    minLines = 8,
                    maxLines = 18,
                    label = { Text("Paste or type ChordPro text") },
                    placeholder = {
                        Text(
                            "[G]You are [D]faithful through the [Em]night\n[C]Your love keeps [G]leading me",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    supportingText = {
                        Text("${chordpro.length} / ${SongEditorInputLimits.MAX_CHORDPRO_CHARACTERS} characters · 1 MB maximum")
                    },
                    enabled = !saving
                )
                Spacer(Modifier.height(10.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Live chart preview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        ChordProPreview(source = chordpro, maxLines = 8)
                    }
                }
            }
        }
        item(key = "song-editor-item-7") {
            OutlinedTextField(notes, onNotesChange, Modifier.fillMaxWidth().padding(horizontal = 20.dp), label = { Text("Team notes (optional)") }, minLines = 2, maxLines = 6, enabled = !saving)
        }
        if (importMessage.isNotBlank()) {
            item(key = "song-editor-item-8") {
                Text(
                    importMessage,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        item(key = "song-editor-item-9") { Spacer(Modifier.height(16.dp)) }
    }
    }
}

private fun readLimitedBytes(
    input: InputStream,
    maximumBytes: Int,
    limitMessage: String = "Reference MP3 files must be 20 MB or smaller."
): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(8 * 1024)
    var totalBytes = 0
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        totalBytes += count
        require(totalBytes <= maximumBytes) { limitMessage }
        output.write(buffer, 0, count)
    }
    return output.toByteArray()
}

private fun contentDisplayName(
    resolver: android.content.ContentResolver,
    uri: Uri,
    fallbackName: String = "reference.mp3"
): String {
    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0) cursor.getString(index)?.takeIf(String::isNotBlank)?.let { return it }
        }
    }
    return uri.lastPathSegment.orEmpty().substringAfterLast('/').ifBlank { fallbackName }
}

private fun readLimitedText(input: InputStream): String {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(8 * 1024)
    var totalBytes = 0
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        totalBytes += count
        require(totalBytes <= SongEditorInputLimits.MAX_CHORDPRO_BYTES) { "ChordPro files must be 1 MB or smaller." }
        output.write(buffer, 0, count)
    }
    return output.toByteArray().toString(StandardCharsets.UTF_8)
}

private fun importedFileTitle(uri: Uri): String {
    val rawName = uri.lastPathSegment.orEmpty()
        .substringAfterLast('/')
        .substringAfterLast(':')
    val cleanName = rawName
        .substringBeforeLast('.', rawName)
        .replace('_', ' ')
        .replace('-', ' ')
        .trim()
    return cleanName.ifBlank { "Imported song" }
}


private fun formatOfflineSyncTime(timestamp: Long): String {
    val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a", java.util.Locale.getDefault())
        .withZone(ZoneId.systemDefault())
    return "Last synced ${formatter.format(Instant.ofEpochMilli(timestamp))}"
}


private fun updateChordProCapo(source: String, capo: Int): String {
    val withoutCapo = source.lineSequence()
        .filterNot { line ->
            val directive = line.trim().removePrefix("{").removeSuffix("}")
            val separator = directive.indexOf(':')
            separator > 0 &&
                directive.substring(0, separator).trim().equals("capo", ignoreCase = true) &&
                directive.substring(separator + 1).trim().toIntOrNull() != null
        }
        .joinToString("\n")
    return if (capo == 0) withoutCapo else "{capo: $capo}" + if (withoutCapo.isBlank()) "" else "\n$withoutCapo"
}


private fun updateChordProCategory(source: String, category: String): String {
    val withoutCategory = source.lineSequence()
        .filterNot { it.trim().startsWith("{category:", ignoreCase = true) }
        .joinToString("\n")
    val safeCategory = category.trim().replace(Regex("[\\r\\n{}]"), "").take(50)
    return if (safeCategory.isBlank()) withoutCategory else
        "{category: $safeCategory}" + if (withoutCategory.isBlank()) "" else "\n$withoutCategory"
}
