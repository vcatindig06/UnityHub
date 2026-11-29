package com.unityhub.app.ui

import com.unityhub.app.domain.chordpro.ChordPosition
import com.unityhub.app.domain.chordpro.ChordProLine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordProPreviewRulesTest {
    @Test
    fun previewKeepsShortChartsComplete() {
        val source = "{title: Great Are You Lord}\n[G]Amazing grace"
        assertEquals(source, ChordProPreviewRules.previewSource(source))
        assertFalse(ChordProPreviewRules.isTruncated(source))
    }

    @Test
    fun renderedChordRowsHaveAResourceLimit() {
        val crowded = ChordProLine(
            lyrics = "many chords",
            chords = (0..2_000).map { ChordPosition(it, "Cmaj7") }
        )
        val row = buildChordRow(crowded, transpose = 0)

        assertTrue(row.length <= MAX_RENDERED_CHORD_ROW_CHARACTERS)
    }

    @Test
    fun chordPositionsBeyondOneHundredTwentyCharactersStayAligned() {
        val line = ChordProLine(
            lyrics = "x".repeat(240),
            chords = listOf(
                ChordPosition(0, "G"),
                ChordPosition(200, "D")
            )
        )

        val row = buildChordRow(line, transpose = 0)

        assertEquals(200, row.indexOf("D"))
        assertTrue(row.length <= MAX_RENDERED_CHORD_ROW_CHARACTERS)
    }

    @Test
    fun overlappingChordPositionsNeverMoveBackwards() {
        val line = ChordProLine(
            lyrics = "Amazing grace",
            chords = listOf(
                ChordPosition(0, "Gmaj7"),
                ChordPosition(1, "D/F#"),
                ChordPosition(5, "Em")
            )
        )

        val row = buildChordRow(line, transpose = 0)

        assertTrue(row.indexOf("D/F#") >= row.indexOf("Gmaj7") + "Gmaj7".length + 1)
        assertTrue(row.indexOf("Em") >= row.indexOf("D/F#") + "D/F#".length + 1)
    }

    @Test
    fun adjacentIntroChordLabelsAlwaysHaveAVisibleGap() {
        val line = ChordProLine(
            lyrics = "",
            chords = listOf(
                ChordPosition(0, "D"),
                ChordPosition(1, "D/F#"),
                ChordPosition(2, "G"),
                ChordPosition(3, "Bm"),
                ChordPosition(4, "A"),
                ChordPosition(5, "G")
            )
        )

        assertEquals("D D/F# G Bm A G", buildChordRow(line, transpose = 0))
    }

    @Test
    fun sectionNavigationCreatesChipsForEachSectionOccurrence() {
        val document = ChordProParser.parse(
            """
            {start_of_intro}
            [D]Intro
            {end_of_intro}
            {start_of_verse}
            [G]Verse one
            {end_of_verse}
            {start_of_chorus}
            [A]Chorus
            {end_of_chorus}
            {start_of_verse_2}
            [Bm]Verse two
            {end_of_verse_2}
            """.trimIndent()
        )

        val jumps = chartSectionJumps(document.lines)

        assertEquals(listOf("Intro", "Verse", "Chorus", "Verse 2"), jumps.map { it.label })
        assertTrue(jumps.zipWithNext().all { (first, second) -> first.lineIndex < second.lineIndex })
    }

    @Test
    fun previewParsingUsesTheLatestEditorTextImmediately() {
        val first = ChordProPreviewRules.parse("[G]First lyric")
        val second = ChordProPreviewRules.parse("[D]Second lyric")

        assertEquals("First lyric", first.document?.lines?.single()?.lyrics)
        assertEquals("Second lyric", second.document?.lines?.single()?.lyrics)
        assertEquals("D", second.document?.lines?.single()?.chords?.single()?.chord)
        assertFalse(second.failed)
    }

    @Test
    fun previewAcceptsTheExactVerseSampleFromTheEditor() {
        val result = ChordProPreviewRules.parse(
            "{start_of_verse}\n[D]Amazing\n{end_of_verse}"
        )

        assertFalse(result.failed)
        assertEquals("Verse", result.document?.lines?.first()?.section)
        val lyric = result.document?.lines?.first { it.lyrics == "Amazing" }
        assertEquals("Verse", lyric?.section)
        assertEquals("D", lyric?.chords?.singleOrNull()?.chord)
    }

    @Test
    fun emptyPreviewDoesNotReportAParseFailure() {
        val result = ChordProPreviewRules.parse("  ")

        assertEquals(null, result.document)
        assertFalse(result.failed)
    }

    @Test
    fun rawChartFallbackRemovesControlCharactersAndBoundsOutput() {
        val source = "Line\u0000 one\n" + "x".repeat(MAX_RAW_CHART_FALLBACK_CHARACTERS + 100)
        val fallback = safeRawChartText(source)

        assertFalse(fallback.contains('\u0000'))
        assertTrue(fallback.length <= MAX_RAW_CHART_FALLBACK_CHARACTERS + 40)
        assertTrue(fallback.contains("shortened for safe display"))
    }

    @Test
    fun previewBoundsLargeChartsWithoutChangingTheOriginalText() {
        val source = "Line\n".repeat(10_000)
        val preview = ChordProPreviewRules.previewSource(source)

        assertEquals(ChordProPreviewRules.MAX_PREVIEW_SOURCE_CHARACTERS, preview.length)
        assertTrue(ChordProPreviewRules.isTruncated(source))
        assertTrue(source.length > preview.length)
    }
}
