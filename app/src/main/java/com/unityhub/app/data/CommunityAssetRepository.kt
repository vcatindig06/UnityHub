package com.unityhub.app.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.serialization.Serializable
import java.util.UUID
import kotlin.time.Duration.Companion.minutes

private const val COMMUNITY_ASSET_BUCKET = "community-assets"
private const val MAX_COMMUNITY_ASSET_BYTES = 10 * 1024 * 1024
private val COMMUNITY_IMAGE_TYPES = setOf("image/jpeg", "image/png", "image/webp")
private val COMMUNITY_ASSET_TYPES = COMMUNITY_IMAGE_TYPES + "application/pdf"

@Serializable
private data class ChurchMediaRecord(
    @kotlinx.serialization.SerialName("organization_id") val organizationId: String,
    @kotlinx.serialization.SerialName("logo_path") val logoPath: String? = null,
    @kotlinx.serialization.SerialName("cover_path") val coverPath: String? = null,
    @kotlinx.serialization.SerialName("updated_by") val updatedBy: String? = null
)

/**
 * Private Community media. Every object path is rooted at the organization UUID,
 * matching the Storage RLS policies installed by the Community completion migration.
 */
class CommunityAssetRepository(
    private val client: SupabaseClient,
    private val mutationCacheInvalidator: CommunityMutationCacheInvalidator = CommunityMutationCacheInvalidator()
) {
    suspend fun uploadChurchImage(
        organizationId: String,
        target: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): String {
        require(target == "logo" || target == "cover")
        require(mimeType.lowercase() in COMMUNITY_IMAGE_TYPES) {
            "Choose a JPG, PNG or WebP image."
        }
        return upload(organizationId, "church/$target", fileName, mimeType, bytes)
    }

    suspend fun uploadAnnouncementAttachment(
        organizationId: String,
        announcementId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): String {
        require(announcementId.isNotBlank())
        return upload(organizationId, "announcements/$announcementId", fileName, mimeType, bytes)
    }

    suspend fun uploadEventBanner(
        organizationId: String,
        eventId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): String {
        require(eventId.isNotBlank())
        require(mimeType.lowercase() in COMMUNITY_IMAGE_TYPES) {
            "Choose a JPG, PNG or WebP image."
        }
        return upload(organizationId, "events/$eventId", fileName, mimeType, bytes)
    }

    private suspend fun upload(
        organizationId: String,
        folder: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): String {
        require(organizationId.isNotBlank())
        require(bytes.isNotEmpty() && bytes.size <= MAX_COMMUNITY_ASSET_BYTES) {
            "Choose a file smaller than 10 MB."
        }
        val normalizedMime = mimeType.lowercase().trim()
        require(normalizedMime in COMMUNITY_ASSET_TYPES) {
            "Choose an image or PDF attachment."
        }
        val extension = when (normalizedMime) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            "application/pdf" -> "pdf"
            else -> "jpg"
        }
        val safeName = fileName.substringBeforeLast('.', fileName)
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .take(48)
            .ifBlank { "community-file" }
        val path = "$organizationId/$folder/${UUID.randomUUID()}_$safeName.$extension"
        client.storage[COMMUNITY_ASSET_BUCKET].upload(path, bytes) {
            upsert = false
            contentType = ContentType.parse(normalizedMime)
        }
        return path
    }

    suspend fun createSignedUrl(organizationId: String, path: String): String {
        require(path.startsWith("$organizationId/") && path.split('/').size >= 3) {
            "The Community media path does not belong to this church."
        }
        return client.storage[COMMUNITY_ASSET_BUCKET].createSignedUrl(path, 60.minutes)
    }

    suspend fun deleteAsset(organizationId: String, path: String) {
        require(path.startsWith("$organizationId/")) {
            "The Community media path does not belong to this church."
        }
        client.storage[COMMUNITY_ASSET_BUCKET].delete(path)
    }

    suspend fun updateChurchImagePath(
        organizationId: String,
        userId: String,
        target: String,
        path: String?
    ) {
        require(target == "logo" || target == "cover")
        val existing = client.from("church_profiles").select {
            filter { eq("organization_id", organizationId) }
        }.decodeList<ChurchMediaRecord>().firstOrNull()
            ?: error("Set up the church profile before adding an image.")
        val updated = client.from("church_profiles").update({
            if (target == "logo") set("logo_path", path) else set("cover_path", path)
            set("updated_by", userId)
        }) {
            select()
            filter { eq("organization_id", organizationId) }
        }.decodeList<ChurchMediaRecord>()
        check(updated.isNotEmpty()) { "The church image could not be saved." }
        mutationCacheInvalidator.churchChanged(organizationId)
        WorkspacePageMemoryCache.invalidateOrganizationPages(
            organizationId, "home-church", "community-overview"
        )
        val oldPath = if (target == "logo") existing.logoPath else existing.coverPath
        oldPath?.takeIf { it != path }?.let { runCatching { deleteAsset(organizationId, it) } }
    }

    companion object {
        const val MAX_ASSET_BYTES = MAX_COMMUNITY_ASSET_BYTES
    }
}
