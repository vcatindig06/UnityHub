package com.unityhub.app.data

/**
 * Short-lived metadata for the organization-wide Shared Files library.
 *
 * Never store signed URLs, file bytes, chat attachments, or private member data
 * in this snapshot. Opening a file must still request a fresh signed URL.
 */
internal data class SharedFilesPageSnapshot(
    val files: List<ChatSharedFileDto>,
    val uploaderNames: Map<String, String>
)

internal object SharedFilesPageCacheInvalidator {
    /** Clear locally cached library metadata for every user in the affected organization. */
    fun organizationAccessChanged(organizationId: String) {
        if (organizationId.isNotBlank()) {
            WorkspacePageMemoryCache.invalidateOrganizationPages(
                organizationId,
                SharedFilesPageCacheRules.PAGE_KEY
            )
        }
    }
}

internal object SharedFilesPageCacheRules {
    const val PAGE_KEY = "shared-files"

    fun createSnapshot(
        organizationId: String,
        files: List<ChatSharedFileDto>,
        uploaderNames: Map<String, String>
    ): SharedFilesPageSnapshot {
        if (organizationId.isBlank()) {
            return SharedFilesPageSnapshot(emptyList(), emptyMap())
        }

        // Keep only team-library rows for this organization. Conversation files
        // and other organizations are never retained by the workspace page cache.
        val cacheableFiles = files.filter { file ->
            file.organizationId == organizationId &&
                file.sharedToTeam &&
                file.conversationId == null
        }
        val visibleUploaderIds = cacheableFiles.map { it.uploaderId }.toSet()
        val cacheableUploaderNames = uploaderNames
            .filterKeys { it in visibleUploaderIds }
            .filterValues { it.isNotBlank() }

        return SharedFilesPageSnapshot(
            files = cacheableFiles,
            uploaderNames = cacheableUploaderNames
        )
    }
}
