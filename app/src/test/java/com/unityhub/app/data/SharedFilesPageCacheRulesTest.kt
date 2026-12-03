package com.unityhub.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SharedFilesPageCacheRulesTest {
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
