package com.unityhub.app.data

import java.net.URI
import java.net.URLDecoder
import kotlin.math.roundToInt

object SongPracticeRules {
    private val videoIdPattern = Regex("^[A-Za-z0-9_-]{11}$")

    fun youtubeVideoId(rawUrl: String): String? {
        val value = rawUrl.trim()
        if (value.isBlank()) return null
        val uri = runCatching { URI(value) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        val host = uri.host?.lowercase()?.removePrefix("www.") ?: return null
        val candidate = when {
            host == "youtu.be" -> uri.path.trim('/').substringBefore('/')
            host == "youtube.com" || host == "m.youtube.com" || host == "youtube-nocookie.com" -> {
                val path = uri.path.orEmpty()
                when {
                    path == "/watch" -> uri.rawQuery.orEmpty()
                        .split('&')
                        .firstOrNull { it.substringBefore('=') == "v" }
                        ?.substringAfter('=', "")
                        ?.let { URLDecoder.decode(it, "UTF-8") }
                    path.startsWith("/embed/") -> path.removePrefix("/embed/").substringBefore('/')
                    path.startsWith("/shorts/") -> path.removePrefix("/shorts/").substringBefore('/')
                    path.startsWith("/live/") -> path.removePrefix("/live/").substringBefore('/')
                    else -> null
                }
            }
            else -> null
        }
        return candidate?.takeIf(videoIdPattern::matches)
    }

    fun normalizeYoutubeUrl(rawUrl: String): String? =
        youtubeVideoId(rawUrl)?.let { "https://www.youtube.com/watch?v=$it" }

    fun bpmFromTapIntervals(intervalsMillis: List<Long>): Int? {
        val valid = intervalsMillis.takeLast(4).filter { it in 250L..2_000L }
        if (valid.size < 2) return null
        val average = valid.average()
        if (average <= 0.0) return null
        return (60_000.0 / average).roundToInt().coerceIn(30, 240)
    }
}
