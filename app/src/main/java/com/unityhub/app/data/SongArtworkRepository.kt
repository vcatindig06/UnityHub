package com.unityhub.app.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlin.time.Duration.Companion.minutes
import java.util.UUID

internal object SongArtworkRules {
    const val MAX_FILE_SIZE_BYTES = 5 * 1024 * 1024

    private val extensionsByMimeType = mapOf(
        "image/jpeg" to "jpg",
        "image/png" to "png",
        "image/webp" to "webp"
    )

    fun normalizedMimeType(value: String?): String? =
        value?.substringBefore(';')?.trim()?.lowercase()
            ?.takeIf(extensionsByMimeType::containsKey)

    fun extensionForMimeType(value: String): String =
        extensionsByMimeType[value] ?: error("Use a JPG, PNG, or WebP image.")

    fun validate(fileName: String, mimeType: String, bytes: ByteArray) {
        require(fileName.isNotBlank()) { "Choose an image file." }
        require(normalizedMimeType(mimeType) != null) {
            "Only JPG, PNG, and WebP artwork images are supported."
        }
        require(bytes.isNotEmpty() && bytes.size <= MAX_FILE_SIZE_BYTES) {
            "Artwork images must be between 1 byte and 5 MB."
        }
    }
}

class SongArtworkRepository(private val client: SupabaseClient) {
    suspend fun uploadArtwork(
        organizationId: String,
        ownerType: String,
        ownerId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): String {
        require(organizationId.isNotBlank() && ownerId.isNotBlank())
        require(ownerType == SONG_FOLDER || ownerType == SETLIST_FOLDER) {
            "Artwork must belong to a saved song or setlist."
        }
        val normalizedMimeType = SongArtworkRules.normalizedMimeType(mimeType)
            ?: error("Only JPG, PNG, and WebP artwork images are supported.")
        SongArtworkRules.validate(fileName, normalizedMimeType, bytes)
        val extension = SongArtworkRules.extensionForMimeType(normalizedMimeType)
        val safeName = fileName.substringAfterLast('/')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(70)
            .ifBlank { "artwork" }
            .substringBeforeLast('.', missingDelimiterValue = "artwork")
        val path = "$organizationId/$ownerType/$ownerId/${UUID.randomUUID()}_$safeName.$extension"
        client.storage[BUCKET].upload(path, bytes) {
            upsert = false
            contentType = ContentType.parse(normalizedMimeType)
        }
        return path
    }

    suspend fun createSignedUrl(path: String): String {
        require(path.isNotBlank()) { "An artwork path is required." }
        return client.storage[BUCKET].createSignedUrl(path = path, expiresIn = 60.minutes)
    }

    suspend fun deleteArtwork(path: String) {
        if (path.isBlank()) return
        client.storage[BUCKET].delete(path)
    }

    companion object {
        const val BUCKET = "song-artwork"
        const val SONG_FOLDER = "songs"
        const val SETLIST_FOLDER = "setlists"
    }
}
