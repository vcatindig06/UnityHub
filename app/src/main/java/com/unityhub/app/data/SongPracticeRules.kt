package com.unityhub.app.data

import com.unityhub.app.domain.chordpro.ChordProLine
import kotlin.math.roundToInt

data class SongPracticeSection(
    val label: String,
    val firstLineIndex: Int
)

object SongPracticeRules {
    fun sections(lines: List<ChordProLine>): List<SongPracticeSection> {
        val occurrences = mutableMapOf<String, Int>()
        val result = mutableListOf<SongPracticeSection>()

        lines.forEachIndexed { index, line ->
            val section = line.section?.trim()?.takeIf(String::isNotBlank)
            val isSectionMarker = section != null && line.lyrics.isBlank() && line.chords.isEmpty()
            if (isSectionMarker) {
                val label = section!!
                val occurrence = (occurrences[label] ?: 0) + 1
                occurrences[label] = occurrence
                result += SongPracticeSection(
                    label = if (occurrence == 1) label else "$label $occurrence",
                    firstLineIndex = index
                )
            }
        }
        return result
    }

    fun youtubeVideoId(value: String): String? {
        val uri = runCatching { java.net.URI(value.trim()) }.getOrNull() ?: return null
        val host = uri.host?.lowercase()?.removePrefix("www.") ?: return null
        val candidate = when {
            host == "youtu.be" -> uri.path.orEmpty().trim('/').substringBefore('/')
            host == "youtube.com" || host == "m.youtube.com" || host == "music.youtube.com" -> {
                when {
                    uri.path == "/watch" -> uri.getQueryParameter("v")
                    uri.path?.startsWith("/embed/") == true -> uri.path.substringAfter("/embed/").substringBefore('/')
                    uri.path?.startsWith("/shorts/") == true -> uri.path.substringAfter("/shorts/").substringBefore('/')
                    else -> null
                }
            }
            else -> null
        }
        return candidate?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{11}")) }
    }

    private fun java.net.URI.getQueryParameter(name: String): String? =
        rawQuery.orEmpty().split('&').firstNotNullOfOrNull { pair ->
            val key = pair.substringBefore('=')
            if (key == name) java.net.URLDecoder.decode(pair.substringAfter('=', ""), Charsets.UTF_8.name()) else null
        }
}

object TapTempoRules {
    const val MIN_BPM = 20
    const val MAX_BPM = 300
    private const val MIN_INTERVAL_MS = 200L
    private const val MAX_INTERVAL_MS = 3_000L
    private const val MAX_INTERVALS = 5

    fun calculateBpm(tapTimestampsMs: List<Long>): Int? {
        if (tapTimestampsMs.size < 2) return null
        val intervals = tapTimestampsMs.zipWithNext { first, next -> next - first }
            .filter { it in MIN_INTERVAL_MS..MAX_INTERVAL_MS }
            .takeLast(MAX_INTERVALS)
        if (intervals.isEmpty()) return null
        val sorted = intervals.sorted()
        val median = if (sorted.size % 2 == 1) {
            sorted[sorted.size / 2].toDouble()
        } else {
            (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        return (60_000.0 / median).roundToInt().coerceIn(MIN_BPM, MAX_BPM)
    }

    fun clampBpm(value: Int): Int = value.coerceIn(MIN_BPM, MAX_BPM)
}


/** Monotonic tick period for a tempo-controlled metronome. */
internal object MetronomeTimingRules {
    fun intervalNanos(bpm: Int): Long? =
        if (bpm in TapTempoRules.MIN_BPM..TapTempoRules.MAX_BPM) {
            60_000_000_000L / bpm
        } else {
            null
        }
}
