package com.unityhub.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.unityhub.app.data.ChatFileRepository
import com.unityhub.app.data.ChatSharedFileDto
import com.unityhub.app.data.ServiceAssignmentRepository
import com.unityhub.app.data.ServiceMemberOption
import com.unityhub.app.data.SharedFileCategory
import com.unityhub.app.data.SharedFileLibraryRules
import com.unityhub.app.data.SharedFilePreviewRules
import com.unityhub.app.data.TeamAccessRules
import com.unityhub.app.data.SupabaseClientProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedFilesScreen(
    organizationId: String,
    userId: String,
    role: String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fileRepository = remember { ChatFileRepository(SupabaseClientProvider.client) }
    val memberRepository = remember { ServiceAssignmentRepository(SupabaseClientProvider.client) }
    val canParticipate = TeamAccessRules.canParticipate(role)

    var files by remember(organizationId) { mutableStateOf<List<ChatSharedFileDto>>(emptyList()) }
    var membersByUserId by remember(organizationId) {
        mutableStateOf<Map<String, ServiceMemberOption>>(emptyMap())
    }
    var loading by remember(organizationId) { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var uploading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var searchQuery by rememberSaveable(organizationId) { mutableStateOf("") }
    var selectedCategory by rememberSaveable(organizationId) {
        mutableStateOf(SharedFileLibraryRules.ALL_CATEGORIES)
    }
    var sortOrder by rememberSaveable(organizationId) {
        mutableStateOf(SharedFileLibraryRules.SORT_NEWEST)
    }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var showUploadDialog by rememberSaveable(organizationId) { mutableStateOf(false) }
    var uploadCategory by rememberSaveable(organizationId) {
        mutableStateOf(SharedFileCategory.OTHER.key)
    }
    var preview by remember { mutableStateOf<Pair<ChatSharedFileDto, String>?>(null) }
    var fileMenuId by remember { mutableStateOf<String?>(null) }
    var editingFile by remember { mutableStateOf<ChatSharedFileDto?>(null) }
    var editFileName by remember { mutableStateOf("") }
    var editCategory by remember { mutableStateOf(SharedFileCategory.OTHER.key) }
    var savingFile by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<ChatSharedFileDto?>(null) }
    var deletingFileId by remember { mutableStateOf<String?>(null) }
    var openingFileId by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf("") }
    val uploaderNames = remember(membersByUserId) {
        membersByUserId.mapValues { (_, member) -> member.displayName }
    }
    val visibleFiles = remember(files, searchQuery, selectedCategory, sortOrder, uploaderNames) {
        SharedFileLibraryRules.filterAndSort(
            files = files,
            searchQuery = searchQuery,
            selectedCategory = selectedCategory,
            sortOrder = sortOrder,
            uploaderNames = uploaderNames
        )
    }
    val categoryCounts = remember(files) { files.groupingBy { it.category }.eachCount() }
    val sortOptions = listOf(
        SharedFileLibraryRules.SORT_NEWEST to "Newest",
        SharedFileLibraryRules.SORT_OLDEST to "Oldest",
        SharedFileLibraryRules.SORT_NAME to "Name A–Z"
    )

    fun refresh(showIndicator: Boolean = false) {
        scope.launch {
            refreshing = showIndicator
            loading = true
            errorMessage = ""
            statusMessage = ""
            try {
                val loadedFiles = fileRepository.loadSharedFiles(organizationId)
                val members = memberRepository.loadTeamMembers(organizationId)
                files = loadedFiles
                membersByUserId = members.associateBy { it.userId }
            } catch (error: Exception) {
                errorMessage = error.message ?: "Shared files could not be loaded. Try again."
            } finally {
                loading = false
                refreshing = false
            }
        }
    }

    fun upload(uri: Uri, category: SharedFileCategory) {
        if (!canParticipate || uploading) return
        scope.launch {
            uploading = true
            errorMessage = ""
            try {
                val picked = withContext(Dispatchers.IO) {
                    readPickedSharedFile(context, uri)
                }
                fileRepository.uploadSharedLibraryFile(
                    organizationId = organizationId,
                    uploaderId = userId,
                    fileName = picked.fileName,
                    mimeType = picked.mimeType,
                    bytes = picked.bytes,
                    category = category
                )
                files = fileRepository.loadSharedFiles(organizationId)
                selectedCategory = category.key
                searchQuery = ""
                sortOrder = SharedFileLibraryRules.SORT_NEWEST
                statusMessage = "File uploaded."
            } catch (error: Exception) {
                errorMessage = error.message ?: "The file could not be uploaded. Try again."
            } finally {
                uploading = false
            }
        }
    }

    fun openExternally(file: ChatSharedFileDto, signedUrl: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(signedUrl), file.mimeType.ifBlank { "*/*" })
            }
            context.startActivity(intent)
        }.onFailure { error ->
            errorMessage = error.message ?: "No compatible app could open this file."
        }
    }

    fun openFile(file: ChatSharedFileDto) {
        scope.launch {
            openingFileId = file.id
            errorMessage = ""
            try {
                val signedUrl = fileRepository.createSignedUrl(file.storagePath)
                if (SharedFilePreviewRules.supportsInlinePreview(file.mimeType)) {
                    preview = file to signedUrl
                } else {
                    openExternally(file, signedUrl)
                }
            } catch (error: Exception) {
                errorMessage = error.message ?: "This file is not available to your account."
            } finally {
                openingFileId = null
            }
        }
    }

    fun saveFileChanges() {
        if (!canParticipate) return
        val file = editingFile ?: return
        if (role != "admin" && !SharedFilePreviewRules.canManage(file, userId)) return
        scope.launch {
            savingFile = true
            errorMessage = ""
            statusMessage = ""
            try {
                fileRepository.updateSharedLibraryFile(
                    fileId = file.id,
                    fileName = editFileName,
                    category = SharedFileCategory.fromKey(editCategory)
                )
                files = fileRepository.loadSharedFiles(organizationId)
                selectedCategory = editCategory
                searchQuery = ""
                editingFile = null
                statusMessage = "File details updated."
            } catch (error: Exception) {
                errorMessage = error.message ?: "The file details could not be updated."
            } finally {
                savingFile = false
            }
        }
    }

    fun deletePendingFile() {
        if (!canParticipate) return
        val file = pendingDelete ?: return
        if (role != "admin" && !SharedFilePreviewRules.canManage(file, userId)) return
        scope.launch {
            deletingFileId = file.id
            errorMessage = ""
            statusMessage = ""
            try {
                fileRepository.deleteSharedLibraryFile(
                    fileId = file.id,
                    storagePath = file.storagePath
                )
                files = fileRepository.loadSharedFiles(organizationId)
                pendingDelete = null
                statusMessage = "File deleted."
            } catch (error: Exception) {
                errorMessage = error.message ?: "The file could not be deleted."
            } finally {
                deletingFileId = null
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) upload(uri, SharedFileCategory.fromKey(uploadCategory))
    }

    LaunchedEffect(organizationId) {
        refresh()
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = { refresh(showIndicator = true) },
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            "Files",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Shared documents and media for this organization",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (canParticipate) Button(
                        onClick = { showUploadDialog = true },
                        enabled = !uploading
                    ) {
                        if (uploading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Default.UploadFile, contentDescription = null)
                        }
                        Spacer(Modifier.size(6.dp))
                        Text(if (uploading) "Uploading" else "Upload")
                    }
                }
            }

            if (files.isNotEmpty()) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Search files or uploader") },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        }
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == SharedFileLibraryRules.ALL_CATEGORIES,
                            onClick = { selectedCategory = SharedFileLibraryRules.ALL_CATEGORIES },
                            label = { Text("All ${files.size}") }
                        )
                        SharedFileCategory.values().forEach { category ->
                            val count = categoryCounts[category.key] ?: 0
                            FilterChip(
                                selected = selectedCategory == category.key,
                                onClick = { selectedCategory = category.key },
                                label = { Text("${category.label} $count") }
                            )
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${visibleFiles.size} of ${files.size} files",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box {
                            IconButton(
                                onClick = { sortMenuExpanded = true },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Default.Sort,
                                    contentDescription = "Sort files by ${sortOptions.first { it.first == sortOrder }.second}"
                                )
                            }
                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false }
                            ) {
                                sortOptions.forEach { (value, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        onClick = {
                                            sortOrder = value
                                            sortMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (errorMessage.isNotBlank()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                        TextButton(onClick = { refresh() }) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Text("Try again")
                        }
                    }
                }
            }

            if (statusMessage.isNotBlank()) {
                item {
                    Text(
                        statusMessage,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (loading && files.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (!loading && files.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.InsertDriveFile,
                                contentDescription = null,
                                modifier = Modifier.size(34.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "No shared files yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Upload a document, song reference, rehearsal guide, or photo for your team.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (visibleFiles.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(
                                "No matching files",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Try another search or category.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = {
                                searchQuery = ""
                                selectedCategory = SharedFileLibraryRules.ALL_CATEGORIES
                            }) {
                                Text("Clear filters")
                            }
                        }
                    }
                }
            } else {
                items(visibleFiles, key = { it.id }) { file ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { openFile(file) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(42.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.InsertDriveFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(25.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    file.fileName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2
                                )
                                Text(
                                    "${SharedFileCategory.fromKey(file.category).label} · ${formatSharedFileSize(file.fileSize)} · ${membersByUserId[file.uploaderId]?.displayName ?: "Team member"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                            if (canParticipate && (role == "admin" || SharedFilePreviewRules.canManage(file, userId))) {
                                Box {
                                    IconButton(onClick = { fileMenuId = file.id }) {
                                        Icon(
                                            Icons.Default.MoreVert,
                                            contentDescription = "Manage ${file.fileName}"
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = fileMenuId == file.id,
                                        onDismissRequest = { fileMenuId = null }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Rename or change category") },
                                            leadingIcon = {
                                                Icon(Icons.Default.Edit, contentDescription = null)
                                            },
                                            onClick = {
                                                fileMenuId = null
                                                editFileName = file.fileName
                                                editCategory = SharedFileCategory.fromKey(file.category).key
                                                editingFile = file
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Delete file") },
                                            leadingIcon = {
                                                Icon(Icons.Default.Delete, contentDescription = null)
                                            },
                                            onClick = {
                                                fileMenuId = null
                                                pendingDelete = file
                                            }
                                        )
                                    }
                                }
                            } else if (openingFileId == file.id) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    Icons.Default.OpenInNew,
                                    contentDescription = "Open ${file.fileName}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingFile != null && canParticipate) {
        AlertDialog(
            onDismissRequest = { if (!savingFile) editingFile = null },
            title = { Text("Edit shared file") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = editFileName,
                        onValueChange = { editFileName = it.take(255) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("File name") },
                        singleLine = true,
                        supportingText = { Text("${editFileName.length}/255") }
                    )
                    Text("Category", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        SharedFileCategory.values().forEach { category ->
                            FilterChip(
                                selected = editCategory == category.key,
                                onClick = { editCategory = category.key },
                                label = { Text(category.label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { saveFileChanges() },
                    enabled = !savingFile && editFileName.isNotBlank()
                ) {
                    if (savingFile) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingFile = null }, enabled = !savingFile) {
                    Text("Cancel")
                }
            }
        )
    }

    if (pendingDelete != null && canParticipate) {
        AlertDialog(
            onDismissRequest = { if (deletingFileId == null) pendingDelete = null },
            title = { Text("Delete shared file?") },
            text = {
                Text(
                    "“${pendingDelete?.fileName.orEmpty()}” will be removed from the team library. This cannot be undone."
                )
            },
            confirmButton = {
                TextButton(onClick = { deletePendingFile() }, enabled = deletingFileId == null) {
                    if (deletingFileId != null) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }, enabled = deletingFileId == null) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showUploadDialog && canParticipate) {
        AlertDialog(
            onDismissRequest = { showUploadDialog = false },
            title = { Text("Upload team file") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Choose where your team should find this file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        SharedFileCategory.values().forEach { category ->
                            FilterChip(
                                selected = uploadCategory == category.key,
                                onClick = { uploadCategory = category.key },
                                label = { Text(category.label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUploadDialog = false
                        filePicker.launch(arrayOf("*/*"))
                    },
                    enabled = !uploading
                ) {
                    Text("Choose file")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUploadDialog = false }) { Text("Cancel") }
            }
        )
    }

    preview?.let { (file, signedUrl) ->
        SharedFilePreviewDialog(
            file = file,
            signedUrl = signedUrl,
            onDismiss = { preview = null },
            onOpenExternally = { openExternally(file, signedUrl) }
        )
    }
}

private data class PickedSharedFile(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray
)

private fun readPickedSharedFile(context: Context, uri: Uri): PickedSharedFile {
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
    return PickedSharedFile(fileName, mimeType, bytes)
}

private fun formatSharedFileSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024f * 1024f))
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "${bytes} B"
}
