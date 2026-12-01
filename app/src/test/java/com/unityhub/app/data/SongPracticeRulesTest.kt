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
    fun metronomeTickIntervalTracksBpmAndRejectsOutOfRangeValues() {
        assertEquals(500_000_000L, MetronomeTimingRules.intervalNanos(120))
        assertEquals(2_000_000_000L, MetronomeTimingRules.intervalNanos(30))
        assertEquals(200_000_000L, MetronomeTimingRules.intervalNanos(300))
        assertNull(MetronomeTimingRules.intervalNanos(0))
        assertNull(MetronomeTimingRules.intervalNanos(301))
    }

}
