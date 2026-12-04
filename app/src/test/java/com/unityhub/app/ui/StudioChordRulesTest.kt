package com.unityhub.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioChordRulesTest {
    @Test
    fun pianoInversionsMoveLowerChordTonesUpAnOctave() {
        val majorTriad = listOf(0, 4, 7)
        val rootPosition = pianoInversionMidiNotes(0, majorTriad, 0)
        val firstInversion = pianoInversionMidiNotes(0, majorTriad, 1)
        val secondInversion = pianoInversionMidiNotes(0, majorTriad, 2)

        assertEquals(listOf(36, 40, 43), rootPosition)
        assertEquals(listOf(40, 43, 48), firstInversion)
        assertEquals(listOf(43, 48, 52), secondInversion)
        assertEquals(3, listOf(rootPosition, firstInversion, secondInversion).distinct().size)
    }

    @Test
    fun pianoSeventhChordOffersFourDistinctInversions() {
        val seventh = listOf(0, 4, 7, 10)
        val inversions = (0..3).map { pianoInversionMidiNotes(2, seventh, it) }
        assertEquals(4, inversions.distinct().size)
        assertTrue(inversions.all { it.size == 4 })
    }

    @Test
    fun rootSelectorCoversAllTwelveChromaticNotes() {
        assertEquals(12, studioRoots.size)
        assertEquals(
            listOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B"),
            studioRoots
        )
        assertEquals(
            listOf("C", "D♭", "D", "E♭", "E", "F", "G♭", "G", "A♭", "A", "B♭", "B"),
            studioFlatRoots
        )
        assertEquals("E♭", studioRootLabel(3, preferFlats = true))
        assertEquals("D♯", studioRootLabel(3, preferFlats = false))
    }

    @Test
    fun chordQualityCatalogIncludesCommonExtendedAndAlteredChords() {
        val suffixes = studioQualities.map { it.suffix }.toSet()
        listOf(
            "m", "5", "sus2", "sus4", "dim", "aug", "6", "7", "maj7",
            "m7", "m7♭5", "add9", "9", "maj9", "m9", "9sus4",
            "7♭5", "7♯5", "7♭9", "7♯9", "7♯11", "7♭13",
            "11", "maj11", "m11", "13", "maj13", "m13",
            "add2", "add4", "m(add9)", "m(add11)", "m(add13)",
            "7sus2", "7sus4", "maj7♯5", "maj7♯11",
            "mMaj9", "mMaj11", "mMaj13", "9♭5", "9♯5",
            "9♯11", "9♭13", "13♭9", "13♯11", "13♭13"
        ).forEach { suffix ->
            assertTrue("Missing chord quality suffix: $suffix", suffix in suffixes)
        }
    }

    @Test
    fun guitarVoicingsStayWithinSixVariationsAndUseOnlyChordTones() {
        val openMidi = listOf(40, 45, 50, 55, 59, 64)
        val qualitiesToExercise = listOf(
            studioQualities.first { it.suffix.isBlank() },
            studioQualities.first { it.suffix == "m" },
            studioQualities.first { it.suffix == "7" },
            studioQualities.first { it.suffix == "maj9" },
            studioQualities.first { it.suffix == "13" }
        )
        for (root in 0..11) {
            val quality = qualitiesToExercise.first()
            val targetPitchClasses = quality.intervals.map { (root + it) % 12 }.toSet()
            val requiredPitchClasses = requiredGuitarPitchClasses(root, quality.intervals)
            val voicings = generateGuitarVoicings(root, quality.intervals)
            assertTrue("At least one major voicing should exist for root $root", voicings.isNotEmpty())
            assertTrue("More than six voicings for root $root", voicings.size <= 6)
            voicings.forEach { voicing ->
                assertEquals(6, voicing.frets.size)
                assertTrue(voicing.frets.all { it in -1..12 })
                val playedNotes = voicing.frets.mapIndexedNotNull { string, fret ->
                    if (fret < 0) null else (openMidi[string] + fret) % 12
                }
                assertTrue(playedNotes.all { it in targetPitchClasses })
                assertTrue(playedNotes.toSet().containsAll(requiredPitchClasses))

                val fretted = voicing.frets.filter { it > 0 }
                if (fretted.isNotEmpty()) {
                    assertTrue(fretted.max() - fretted.min() <= 4)
                }
            }
        }
        qualitiesToExercise.drop(1).forEach { quality ->
            val required = requiredGuitarPitchClasses(root = 7, intervals = quality.intervals)
            val voicings = generateGuitarVoicings(root = 7, intervals = quality.intervals)
            assertTrue("More than six voicings for ${quality.label}", voicings.size <= 6)
            voicings.forEach { voicing ->
                val played = voicing.frets.mapIndexedNotNull { string, fret ->
                    if (fret < 0) null else (openMidi[string] + fret) % 12
                }.toSet()
                assertTrue("Voicing dropped a defining chord tone for ${quality.label}", played.containsAll(required))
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
