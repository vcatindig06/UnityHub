package com.unityhub.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioChordRulesTest {
    @Test
    fun rootSelectorCoversAllTwelveChromaticNotes() {
        assertEquals(12, studioRoots.size)
        assertEquals(
            listOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B"),
            studioRoots
        )
    }

    @Test
    fun chordQualityCatalogIncludesCommonExtendedAndAlteredChords() {
        val suffixes = studioQualities.map { it.suffix }.toSet()
        listOf(
            "m", "5", "sus2", "sus4", "dim", "aug", "6", "7", "maj7",
            "m7", "m7♭5", "add9", "9", "maj9", "m9", "9sus4",
            "7♭5", "7♯5", "7♭9", "7♯9", "7♯11", "7♭13",
            "11", "maj11", "m11", "13", "maj13", "m13"
        ).forEach { suffix ->
            assertTrue("Missing chord quality suffix: $suffix", suffix in suffixes)
        }
    }

    @Test
    fun guitarVoicingsStayWithinSixVariationsAndUseOnlyChordTones() {
        val openMidi = listOf(40, 45, 50, 55, 59, 64)
        for (root in 0..11) {
            for (quality in studioQualities) {
                val targetPitchClasses = quality.intervals.map { (root + it) % 12 }.toSet()
                val voicings = generateGuitarVoicings(root, quality.intervals)

                assertTrue("More than six voicings for $root${quality.suffix}", voicings.size <= 6)
                voicings.forEach { voicing ->
                    assertEquals(6, voicing.frets.size)
                    assertTrue(voicing.frets.all { it in -1..12 })
                    val playedNotes = voicing.frets.mapIndexedNotNull { string, fret ->
                        if (fret < 0) null else (openMidi[string] + fret) % 12
                    }
                    assertTrue(playedNotes.all { it in targetPitchClasses })

                    val fretted = voicing.frets.filter { it > 0 }
                    if (fretted.isNotEmpty()) {
                        assertTrue(fretted.max() - fretted.min() <= 4)
                    }
                }
            }
        }
    }

    @Test
    fun guitarVoicingSearchNeverReturnsMoreThanSixVariations() {
        val major = studioQualities.first { it.suffix.isBlank() }
        val minor = studioQualities.first { it.suffix == "m" }
        for (root in 0..11) {
            assertTrue(generateGuitarVoicings(root, major.intervals).size <= 6)
            assertTrue(generateGuitarVoicings(root, minor.intervals).size <= 6)
        }
        assertFalse(studioQualities.isEmpty())
    }
}
