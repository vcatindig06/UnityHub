package com.unityhub.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SongPracticeRulesTest {
    @Test
    fun extractsYoutubeWatchShortAndEmbedLinks() {
        assertEquals("dQw4w9WgXcQ", SongPracticeRules.youtubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", SongPracticeRules.youtubeVideoId("https://youtu.be/dQw4w9WgXcQ?t=12"))
        assertEquals("dQw4w9WgXcQ", SongPracticeRules.youtubeVideoId("https://youtube.com/embed/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", SongPracticeRules.youtubeVideoId("https://m.youtube.com/shorts/dQw4w9WgXcQ"))
    }

    @Test
    fun rejectsUntrustedHostsMalformedIdsAndNonHttpsLinks() {
        assertNull(SongPracticeRules.youtubeVideoId("https://youtube.com.evil.test/watch?v=dQw4w9WgXcQ"))
        assertNull(SongPracticeRules.youtubeVideoId("https://example.com/watch?v=dQw4w9WgXcQ"))
        assertNull(SongPracticeRules.youtubeVideoId("http://youtu.be/dQw4w9WgXcQ"))
        assertNull(SongPracticeRules.youtubeVideoId("https://youtu.be/not-a-video-id"))
    }

    @Test
    fun normalizesSupportedLinksToTheCanonicalYoutubeWatchUrl() {
        assertEquals(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            SongPracticeRules.normalizeYoutubeUrl("https://youtu.be/dQw4w9WgXcQ")
        )
        assertNull(SongPracticeRules.normalizeYoutubeUrl("not a link"))
    }

    @Test
    fun calculatesTempoFromRecentTapsAndClampsToSupportedRange() {
        assertEquals(120, SongPracticeRules.bpmFromTapIntervals(listOf(500L, 500L, 500L)))
        assertEquals(60, SongPracticeRules.bpmFromTapIntervals(listOf(1_000L, 1_000L, 1_000L)))
        assertNull(SongPracticeRules.bpmFromTapIntervals(listOf(500L)))
        assertNull(SongPracticeRules.bpmFromTapIntervals(listOf(100L, 100L)))
    }
}
