package com.unityhub.app.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID
import kotlin.time.Duration.Companion.minutes

private const val MAX_CHORDPRO_CHARACTERS = 1_048_576
private const val MAX_REFERENCE_AUDIO_BYTES = 20 * 1024 * 1024
private const val SONG_MEDIA_BUCKET = "song-reference-audio"
private val SUPPORTED_REFERENCE_AUDIO_MIME_TYPES = setOf("audio/mpeg", "audio/mp3")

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
private data class SongFavoriteDto(
    @SerialName("user_id") val userId: String,
    @SerialName("song_id") val songId: String,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
private data class NewSongFavoriteDto(
    @SerialName("user_id") val userId: String,
    @SerialName("song_id") val songId: String
)

@Serializable
private data class NewSong(
    @SerialName("organization_id") val organizationId: String,
    val title: String,
    val artist: String,
    @SerialName("key_signature") val keySignature: String,
    val tempo: Int?,
    @SerialName("time_signature") val timeSignature: String,
    val chordpro: String,
    val notes: String,
    @SerialName("created_by") val createdBy: String,
    @SerialName("updated_by") val updatedBy: String
)

class SongRepository(private val client: SupabaseClient) {
    suspend fun loadSongs(organizationId: String): List<SongDto> =
        client.from("songs").select {
            filter { eq("organization_id", organizationId) }
        }.decodeList<SongDto>().sortedBy { it.title.lowercase() }

    suspend fun loadFavoriteSongIds(userId: String): Set<String> {
        require(userId.isNotBlank()) { "A signed-in user is required to load favorites." }
        return client.from("song_favorites").select {
            filter { eq("user_id", userId) }
        }.decodeList<SongFavoriteDto>().mapTo(linkedSetOf()) { it.songId }
    }

    suspend fun addSongFavorite(userId: String, songId: String) {
        require(userId.isNotBlank() && songId.isNotBlank()) {
            "A signed-in user and song are required to save a favorite."
        }
        client.from("song_favorites").insert(
            NewSongFavoriteDto(userId = userId, songId = songId)
        )
    }

    suspend fun removeSongFavorite(userId: String, songId: String) {
        require(userId.isNotBlank() && songId.isNotBlank()) {
            "A signed-in user and song are required to remove a favorite."
        }
        client.from("song_favorites").delete {
            filter {
                eq("user_id", userId)
                eq("song_id", songId)
            }
        }
    }

    suspend fun saveSong(
        organizationId: String,
        userId: String,
        existingId: String?,
        title: String,
        artist: String,
        keySignature: String,
        tempo: Int?,
        timeSignature: String,
        chordpro: String,
        notes: String
    ) {
        require(title.trim().length in 1..200) { "Enter a song title (up to 200 characters)." }
        require(tempo == null || tempo in 20..300) { "Tempo must be between 20 and 300 BPM." }
        require(chordpro.length <= MAX_CHORDPRO_CHARACTERS) {
            "ChordPro charts must be 1 MB or smaller."
        }

        if (existingId == null) {
            client.from("songs").insert(
                NewSong(
                    organizationId = organizationId,
                    title = title.trim(),
                    artist = artist.trim(),
                    keySignature = keySignature.trim(),
                    tempo = tempo,
                    timeSignature = timeSignature.trim(),
                    chordpro = chordpro,
                    notes = notes.trim(),
                    createdBy = userId,
                    updatedBy = userId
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
            }) {
                filter {
                    eq("id", existingId)
                    eq("organization_id", organizationId)
                }
            }
        }
        WorkspacePageMemoryCache.invalidateOrganizationPages(
            organizationId, "song-library", "home-getting-started"
        )
    }

    suspend fun uploadReferenceAudio(
        organizationId: String,
        songId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): String {
        require(organizationId.isNotBlank() && songId.isNotBlank())
        require(bytes.isNotEmpty() && bytes.size <= MAX_REFERENCE_AUDIO_BYTES) {
            "Choose an MP3 file smaller than 20 MB."
        }
        val normalizedMime = mimeType.lowercase().trim()
        require(normalizedMime in SUPPORTED_REFERENCE_AUDIO_MIME_TYPES) {
            "Only MP3 reference recordings are supported by this team's media storage."
        }
        val extension = "mp3"
        val safeBaseName = fileName.substringBeforeLast('.', fileName)
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .take(60)
            .ifBlank { "reference" }
        val path = organizationId + "/" + songId + "/reference/" + UUID.randomUUID() + "_" + safeBaseName + "." + extension
        client.storage[SONG_MEDIA_BUCKET].upload(path, bytes) {
            upsert = false
            contentType = ContentType.parse(normalizedMime)
        }
        return path
    }

    suspend fun createReferenceAudioUrl(path: String): String {
        require(!path.startsWith("/") && path.split('/').size >= 4) {
            "The saved reference audio path is invalid."
        }
        return client.storage[SONG_MEDIA_BUCKET].createSignedUrl(path = path, expiresIn = 60.minutes)
    }

    suspend fun updatePracticeReference(
        organizationId: String,
        songId: String,
        userId: String,
        referenceAudioPath: String?,
        referenceYoutubeUrl: String?
    ) {
        require(organizationId.isNotBlank() && songId.isNotBlank() && userId.isNotBlank())
        val normalizedYoutubeUrl = referenceYoutubeUrl?.trim()?.takeIf(String::isNotBlank)
        require(normalizedYoutubeUrl == null || SongPracticeRules.youtubeVideoId(normalizedYoutubeUrl) != null) {
            "Enter a valid YouTube video link."
        }
        val updated = client.from("songs").update({
            set("reference_audio_path", referenceAudioPath?.takeIf(String::isNotBlank))
            set("reference_youtube_url", normalizedYoutubeUrl)
            set("updated_by", userId)
        }) {
            select()
            filter {
                eq("id", songId)
                eq("organization_id", organizationId)
            }
        }.decodeList<SongDto>()
        check(updated.isNotEmpty()) { "The song practice reference could not be saved." }
        WorkspacePageMemoryCache.invalidateOrganizationPages(
            organizationId, "song-library", "home-getting-started"
        )
    }

    suspend fun updateSongTempo(organizationId: String, songId: String, userId: String, tempo: Int) {
        require(organizationId.isNotBlank() && songId.isNotBlank() && userId.isNotBlank())
        require(tempo in 20..300) { "Tempo must be between 20 and 300 BPM." }
        val updated = client.from("songs").update({
            set("tempo", tempo)
            set("updated_by", userId)
        }) {
            select()
            filter {
                eq("id", songId)
                eq("organization_id", organizationId)
            }
        }.decodeList<SongDto>()
        check(updated.isNotEmpty()) { "The song tempo could not be saved." }
        WorkspacePageMemoryCache.invalidateOrganizationPages(
            organizationId, "song-library", "home-getting-started"
        )
    }
    suspend fun deleteSong(songId: String, organizationId: String) {
        client.from("songs").delete {
            filter {
                eq("id", songId)
                eq("organization_id", organizationId)
            }
        }
        WorkspacePageMemoryCache.invalidateOrganizationPages(
            organizationId, "song-library", "home-getting-started"
        )
    }
}
