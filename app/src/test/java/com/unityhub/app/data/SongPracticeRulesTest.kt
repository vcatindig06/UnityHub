package com.unityhub.app.data

import com.unityhub.app.domain.chordpro.ChordProParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SongPracticeRulesTest {
    @Test
    fun extractsUniqueSectionOccurrencesInChartOrder() {
        val document = ChordProParser.parse(
            """
            {start_of_verse}
            Verse one
            {end_of_verse}
            {start_of_chorus}
            Chorus
            {end_of_chorus}
            {start_of_verse}
            Verse two
            {end_of_verse}
            """.trimIndent()
        )

        val sections = SongPracticeRules.sections(document.lines)

        assertEquals(listOf("Verse", "Chorus", "Verse 2"), sections.map { it.label })
        assertEquals(listOf(0, 2, 4), sections.map { it.firstLineIndex })
    }

    @Test
    fun recognizesRepeatedSectionMarkersAfterBlankLines() {
        val document = ChordProParser.parse(
            """
            {start_of_verse}
            First verse
            {end_of_verse}

            {start_of_verse}
            Second verse
            {end_of_verse}
            """.trimIndent()
        )

        val sections = SongPracticeRules.sections(document.lines)

        assertEquals(listOf("Verse", "Verse 2"), sections.map { it.label })
    }

    @Test
    fun calculatesTempoFromMedianTapInterval() {
        assertEquals(120, TapTempoRules.calculateBpm(listOf(0L, 500L, 1_000L, 1_500L)))
        assertEquals(100, TapTempoRules.calculateBpm(listOf(0L, 600L, 1_200L, 1_800L, 2_400L)))
    }

    @Test
    fun ignoresLongPausesAndNeedsTwoValidTaps() {
        assertNull(TapTempoRules.calculateBpm(listOf(0L, 5_000L)))
        assertEquals(120, TapTempoRules.calculateBpm(listOf(0L, 5_000L, 5_500L)))
    }

    @Test
    fun acceptsSupportedYoutubeUrlsOnly() {
        assertEquals("abcdefghijk", SongPracticeRules.youtubeVideoId("https://youtu.be/abcdefghijk"))
        assertEquals("abcdefghijk", SongPracticeRules.youtubeVideoId("https://www.youtube.com/watch?v=abcdefghijk"))
        assertNull(SongPracticeRules.youtubeVideoId("https://example.com/watch?v=abcdefghijk"))
        assertNull(SongPracticeRules.youtubeVideoId("https://youtube.com/watch?v=short"))
    }
    @Test
    fun supportsYoutubeMobileMusicEmbedAndShortsLinks() {
        assertEquals("abcdefghijk", SongPracticeRules.youtubeVideoId("https://m.youtube.com/watch?v=abcdefghijk&t=30"))
        assertEquals("abcdefghijk", SongPracticeRules.youtubeVideoId("https://music.youtube.com/watch?v=abcdefghijk"))
        assertEquals("abcdefghijk", SongPracticeRules.youtubeVideoId("https://youtube.com/embed/abcdefghijk?rel=0"))
        assertEquals("abcdefghijk", SongPracticeRules.youtubeVideoId("https://youtube.com/shorts/abcdefghijk"))
    }

    @Test
    fun rejectsLookalikeYoutubeHostsAndMalformedVideoIds() {
        assertNull(SongPracticeRules.youtubeVideoId("https://youtube.com.evil.example/watch?v=abcdefghijk"))
        assertNull(SongPracticeRules.youtubeVideoId("https://notyoutube.com/watch?v=abcdefghijk"))
        assertNull(SongPracticeRules.youtubeVideoId("https://youtu.be/abcdefghij"))
        assertNull(SongPracticeRules.youtubeVideoId("https://youtu.be/abcdefghijk!"))
    }

    @Test
    fun tapTempoHonorsMinimumAndMaximumIntervals() {
        assertEquals(20, TapTempoRules.calculateBpm(listOf(0L, 3_000L)))
        assertEquals(300, TapTempoRules.calculateBpm(listOf(0L, 200L)))
        assertEquals(120, TapTempoRules.calculateBpm(listOf(0L, 500L, 1_000L, 4_500L, 5_000L)))
    }

    @Test
    fun clampBpmKeepsTempoInsideSupportedRange() {
        assertEquals(20, TapTempoRules.clampBpm(-10))
        assertEquals(20, TapTempoRules.clampBpm(20))
        assertEquals(300, TapTempoRules.clampBpm(999))
    }

    @Test
    fun metronomeTickIntervalTracksBpmAndRejectsOutOfRangeValues() {
        assertEquals(500_000_000L, MetronomeTimingRules.intervalNanos(120))
        assertEquals(2_000_000_000L, MetronomeTimingRules.intervalNanos(30))
        assertEquals(200_000_000L, MetronomeTimingRules.intervalNanos(300))
        assertNull(MetronomeTimingRules.intervalNanos(0))
        assertNull(MetronomeTimingRules.intervalNanos(301))
    }

}
