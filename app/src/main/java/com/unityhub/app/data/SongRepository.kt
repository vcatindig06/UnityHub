package com.unityhub.app.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlin.time.Duration.Companion.minutes
import java.util.UUID
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val MAX_CHORDPRO_CHARACTERS = 1_048_576
private const val SONG_REFERENCE_AUDIO_BUCKET = "song-reference-audio"
private const val MAX_REFERENCE_AUDIO_BYTES = 20 * 1024 * 1024

@Serializable
data class SongDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    val title: String,
    val artist: String,
    @SerialName("key_signature") val keySignature: String,
    val tempo: Int? = null,
    @SerialName("time_signature") val timeSignature: String,
    val chordpro: String,
    val notes: String,
    @SerialName("created_by") val createdBy: String,
    @SerialName("updated_by") val updatedBy: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("reference_audio_path") val referenceAudioPath: String? = null,
    @SerialName("reference_youtube_url") val referenceYoutubeUrl: String? = null,
    @SerialName("artwork_path") val artworkPath: String? = null
)

@Serializable
private data class SongBookmarkDto(
    @SerialName("user_id") val userId: String,
    @SerialName("song_id") val songId: String,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
private data class NewSongBookmarkDto(
    @SerialName("user_id") val userId: String,
    @SerialName("song_id") val songId: String
)

@Serializable
private data class NewSong(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    val title: String,
    val artist: String,
    @SerialName("key_signature") val keySignature: String,
    val tempo: Int?,
    @SerialName("time_signature") val timeSignature: String,
    val chordpro: String,
    val notes: String,
    @SerialName("created_by") val createdBy: String,
    @SerialName("updated_by") val updatedBy: String,
    @SerialName("reference_audio_path") val referenceAudioPath: String?,
    @SerialName("reference_youtube_url") val referenceYoutubeUrl: String?,
    @SerialName("artwork_path") val artworkPath: String?
)

class SongRepository(private val client: SupabaseClient) {
    suspend fun loadSongs(organizationId: String): List<SongDto> =
        client.from("songs").select {
            filter { eq("organization_id", organizationId) }
        }.decodeList<SongDto>().sortedBy { it.title.lowercase() }

    suspend fun loadBookmarkedSongIds(userId: String): Set<String> {
        require(userId.isNotBlank()) { "A signed-in user is required to load bookmarks." }
        return client.from("song_favorites").select {
            filter { eq("user_id", userId) }
        }.decodeList<SongBookmarkDto>().mapTo(linkedSetOf()) { it.songId }
    }

    suspend fun addSongBookmark(userId: String, songId: String) {
        require(userId.isNotBlank() && songId.isNotBlank()) {
            "A signed-in user and song are required to save a bookmark."
        }
        client.from("song_favorites").insert(
            NewSongBookmarkDto(userId = userId, songId = songId)
        )
    }

    suspend fun removeSongBookmark(userId: String, songId: String) {
        require(userId.isNotBlank() && songId.isNotBlank()) {
            "A signed-in user and song are required to remove a bookmark."
        }
        client.from("song_favorites").delete {
            filter {
                eq("user_id", userId)
                eq("song_id", songId)
            }
        }
    }

    suspend fun uploadReferenceAudio(
        organizationId: String,
        songId: String,
        fileName: String,
        data: ByteArray
    ): String {
        require(organizationId.isNotBlank() && songId.isNotBlank()) {
            "A team and saved song are required before uploading reference audio."
        }
        require(data.isNotEmpty() && data.size <= MAX_REFERENCE_AUDIO_BYTES) {
            "Reference MP3 files must be between 1 byte and 20 MB."
        }
        val safeName = fileName.substringAfterLast('/')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(80)
            .ifBlank { "reference.mp3" }
        require(safeName.endsWith(".mp3", ignoreCase = true)) {
            "Only MP3 reference audio is supported."
        }
        val path = "$organizationId/$songId/${UUID.randomUUID()}_$safeName"
        client.storage[SONG_REFERENCE_AUDIO_BUCKET].upload(path, data) {
            upsert = false
            contentType = ContentType.Audio.MPEG
        }
        return path
    }

    suspend fun createReferenceAudioSignedUrl(path: String): String {
        require(path.isNotBlank()) { "A reference audio path is required." }
        return client.storage[SONG_REFERENCE_AUDIO_BUCKET].createSignedUrl(
            path = path,
            expiresIn = 60.minutes
        )
    }

    suspend fun deleteReferenceAudio(path: String) {
        if (path.isBlank()) return
        client.storage[SONG_REFERENCE_AUDIO_BUCKET].delete(path)
    }

    suspend fun saveSong(
        organizationId: String,
        userId: String,
        existingId: String?,
        songId: String,
        title: String,
        artist: String,
        keySignature: String,
        tempo: Int?,
        timeSignature: String,
        chordpro: String,
        notes: String,
        referenceAudioPath: String?,
        referenceYoutubeUrl: String?,
        artworkPath: String?
    ) {
        require(title.trim().length in 1..200) { "Enter a song title (up to 200 characters)." }
        require(tempo == null || tempo in 20..300) { "Tempo must be between 20 and 300 BPM." }
        require(chordpro.length <= MAX_CHORDPRO_CHARACTERS) {
            "ChordPro charts must be 1 MB or smaller."
        }
        require(songId.isNotBlank()) { "A song ID is required." }

        if (existingId == null) {
            client.from("songs").insert(
                NewSong(
                    id = songId,
                    organizationId = organizationId,
                    title = title.trim(),
                    artist = artist.trim(),
                    keySignature = keySignature.trim(),
                    tempo = tempo,
                    timeSignature = timeSignature.trim(),
                    chordpro = chordpro,
                    notes = notes.trim(),
                    createdBy = userId,
                    updatedBy = userId,
                    referenceAudioPath = referenceAudioPath,
                    referenceYoutubeUrl = referenceYoutubeUrl,
                    artworkPath = artworkPath
                )
            )
        } else {
            client.from("songs").update({
                set("title", title.trim())
                set("artist", artist.trim())
                set("key_signature", keySignature.trim())
                set("tempo", tempo)
                set("time_signature", timeSignature.trim())
                set("chordpro", chordpro)
                set("notes", notes.trim())
                set("updated_by", userId)
                set("reference_audio_path", referenceAudioPath)
                set("reference_youtube_url", referenceYoutubeUrl)
                set("artwork_path", artworkPath)
            }) {
                filter {
                    eq("id", existingId)
                    eq("organization_id", organizationId)
                }
            }
        }
    }

    suspend fun deleteSong(songId: String, organizationId: String) {
        client.from("songs").delete {
            filter {
                eq("id", songId)
                eq("organization_id", organizationId)
            }
        }
    }
}
