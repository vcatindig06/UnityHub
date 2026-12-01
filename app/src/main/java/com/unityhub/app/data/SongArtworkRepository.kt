package com.unityhub.app.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID
import kotlin.time.Duration.Companion.minutes

private const val SONG_ARTWORK_BUCKET = "song-artwork"
private const val MAX_SONG_ARTWORK_BYTES = 5 * 1024 * 1024
private val SUPPORTED_SONG_ARTWORK_TYPES = setOf("image/jpeg", "image/png", "image/webp")

@Serializable
private data class SongArtworkRecord(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("artwork_path") val artworkPath: String? = null,
    @SerialName("updated_by") val updatedBy: String? = null
)

@Serializable
private data class SetlistArtworkRecord(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("artwork_path") val artworkPath: String? = null
)

/**
 * Song and setlist artwork stored in the deployed private song-artwork bucket.
 * Paths intentionally follow the existing RLS contract:
 * orgId/songs/songId/file and orgId/setlists/setlistId/file.
 */
class SongArtworkRepository(private val client: SupabaseClient) {
    suspend fun uploadSongArtwork(
        organizationId: String,
        songId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): String = uploadArtwork(
        organizationId = organizationId,
        parentFolder = "songs",
        parentId = songId,
        fileName = fileName,
        mimeType = mimeType,
        bytes = bytes
    )

    suspend fun uploadSetlistArtwork(
        organizationId: String,
        setlistId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): String = uploadArtwork(
        organizationId = organizationId,
        parentFolder = "setlists",
        parentId = setlistId,
        fileName = fileName,
        mimeType = mimeType,
        bytes = bytes
    )

    private suspend fun uploadArtwork(
        organizationId: String,
        parentFolder: String,
        parentId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): String {
        require(organizationId.isNotBlank() && parentId.isNotBlank())
        require(parentFolder == "songs" || parentFolder == "setlists")
        require(bytes.isNotEmpty() && bytes.size <= MAX_SONG_ARTWORK_BYTES) {
            "Choose an image smaller than 5 MB."
        }
        val normalizedMime = mimeType.lowercase().trim()
        require(normalizedMime in SUPPORTED_SONG_ARTWORK_TYPES) {
            "Choose a JPG, PNG or WebP image."
        }
        val extension = when (normalizedMime) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> "jpg"
        }
        val safeName = fileName.substringBeforeLast('.', fileName)
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .take(60)
            .ifBlank { "artwork" }
        val path = "$organizationId/$parentFolder/$parentId/${UUID.randomUUID()}_$safeName.$extension"
        client.storage[SONG_ARTWORK_BUCKET].upload(path, bytes) {
            upsert = false
            contentType = ContentType.parse(normalizedMime)
        }
        return path
    }

    suspend fun createSignedUrl(path: String): String {
        require(path.startsWith("/") == false && path.split('/').size == 4) {
            "The artwork path is invalid."
        }
        return client.storage[SONG_ARTWORK_BUCKET].createSignedUrl(path = path, expiresIn = 60.minutes)
    }

    suspend fun updateSongArtwork(
        organizationId: String,
        songId: String,
        userId: String,
        artworkPath: String?
    ) {
        require(organizationId.isNotBlank() && songId.isNotBlank() && userId.isNotBlank())
        val existing = client.from("songs").select {
            filter {
                eq("id", songId)
                eq("organization_id", organizationId)
            }
        }.decodeList<SongArtworkRecord>().firstOrNull()
            ?: error("The saved song could not be found.")
        val updated = client.from("songs").update({
            set("artwork_path", artworkPath?.takeIf(String::isNotBlank))
            set("updated_by", userId)
        }) {
            select()
            filter {
                eq("id", songId)
                eq("organization_id", organizationId)
            }
        }.decodeList<SongArtworkRecord>()
        check(updated.isNotEmpty()) { "The song artwork could not be saved." }
        existing.artworkPath?.takeIf { it != artworkPath }?.let { oldPath ->
            runCatching { client.storage[SONG_ARTWORK_BUCKET].delete(oldPath) }
        }
    }

    suspend fun updateSetlistArtwork(
        organizationId: String,
        setlistId: String,
        artworkPath: String?
    ) {
        require(organizationId.isNotBlank() && setlistId.isNotBlank())
        val existing = client.from("song_setlists").select {
            filter {
                eq("id", setlistId)
                eq("organization_id", organizationId)
            }
        }.decodeList<SetlistArtworkRecord>().firstOrNull()
            ?: error("The selected setlist could not be found.")
        val updated = client.from("song_setlists").update({
            set("artwork_path", artworkPath?.takeIf(String::isNotBlank))
            set("updated_at", java.time.Instant.now().toString())
        }) {
            select()
            filter {
                eq("id", setlistId)
                eq("organization_id", organizationId)
            }
        }.decodeList<SetlistArtworkRecord>()
        check(updated.isNotEmpty()) { "The setlist cover could not be saved." }
        existing.artworkPath?.takeIf { it != artworkPath }?.let { oldPath ->
            runCatching { client.storage[SONG_ARTWORK_BUCKET].delete(oldPath) }
        }
    }

    companion object {
        const val MAX_ARTWORK_BYTES = MAX_SONG_ARTWORK_BYTES
    }
}
