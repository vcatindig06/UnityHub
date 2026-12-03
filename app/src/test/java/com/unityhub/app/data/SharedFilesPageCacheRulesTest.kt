package com.unityhub.app.data

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class SharedFilesPageCacheRulesTest {
    @After
    fun clearCache() {
        WorkspacePageMemoryCache.clearAll()
    }

    @Test
    fun snapshotKeepsOnlySharedLibraryMetadataForTheActiveOrganization() {
        val snapshot = SharedFilesPageCacheRules.createSnapshot(
            organizationId = "org-a",
            files = listOf(
                file(id = "library-a", organizationId = "org-a", sharedToTeam = true),
                file(id = "conversation-a", organizationId = "org-a", conversationId = "chat-1", sharedToTeam = true),
                file(id = "private-a", organizationId = "org-a", sharedToTeam = false),
                file(id = "other-org", organizationId = "org-b", sharedToTeam = true)
            ),
            uploaderNames = mapOf(
                "uploader-a" to "Member A",
                "uploader-b" to "Member B",
                "unrelated-user" to "Unrelated member",
                "blank-name" to " "
            )
        )

        assertEquals(listOf("library-a"), snapshot.files.map { it.id })
        assertEquals(mapOf("uploader-a" to "Member A"), snapshot.uploaderNames)
    }

    @Test
    fun blankOrganizationProducesAnEmptySnapshot() {
        val snapshot = SharedFilesPageCacheRules.createSnapshot(
            organizationId = "",
            files = listOf(file(id = "library-a", organizationId = "org-a", sharedToTeam = true)),
            uploaderNames = mapOf("uploader-a" to "Member A")
        )

        assertEquals(emptyList<ChatSharedFileDto>(), snapshot.files)
        assertEquals(emptyMap<String, String>(), snapshot.uploaderNames)
    }

    @Test
    fun membershipChangesCanInvalidateTheSharedFilesPageAcrossUsersWithoutTouchingOtherOrganizations() {
        val now = 1_800_000_000_000L
        val snapshot = SharedFilesPageSnapshot(emptyList(), emptyMap())
        WorkspacePageMemoryCache.write("user-a", "org-a", SharedFilesPageCacheRules.PAGE_KEY, snapshot, now)
        WorkspacePageMemoryCache.write("user-b", "org-a", SharedFilesPageCacheRules.PAGE_KEY, snapshot, now)
        WorkspacePageMemoryCache.write("user-a", "org-b", SharedFilesPageCacheRules.PAGE_KEY, snapshot, now)
        WorkspacePageMemoryCache.write("user-a", "org-a", "song-library", "unrelated", now)

        SharedFilesPageCacheInvalidator.organizationAccessChanged("org-a")
        SharedFilesPageCacheInvalidator.organizationAccessChanged(" ")

        assertEquals(
            null,
            WorkspacePageMemoryCache.read(
                "user-a", "org-a", SharedFilesPageCacheRules.PAGE_KEY,
                SharedFilesPageSnapshot::class.java, now
            )
        )
        assertEquals(
            null,
            WorkspacePageMemoryCache.read(
                "user-b", "org-a", SharedFilesPageCacheRules.PAGE_KEY,
                SharedFilesPageSnapshot::class.java, now
            )
        )
        assertEquals(
            snapshot,
            WorkspacePageMemoryCache.read(
                "user-a", "org-b", SharedFilesPageCacheRules.PAGE_KEY,
                SharedFilesPageSnapshot::class.java, now
            )
        )
        assertEquals(
            "unrelated",
            WorkspacePageMemoryCache.read(
                "user-a", "org-a", "song-library", String::class.java, now
            )
        )
    }

    private fun file(
        id: String,
        organizationId: String,
        conversationId: String? = null,
        sharedToTeam: Boolean
    ) = ChatSharedFileDto(
        id = id,
        organizationId = organizationId,
        conversationId = conversationId,
        uploaderId = "uploader-a",
        storagePath = "$organizationId/library/$id.pdf",
        fileName = "$id.pdf",
        mimeType = "application/pdf",
        fileSize = 128L,
        sharedToTeam = sharedToTeam,
        createdAt = "2026-12-03T00:00:00Z"
    )
}
