package com.unityhub.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SongSetlistRulesTest {
    @Test
    fun setlistRequiresAtLeastTwoSongs() {
        assertFalse(SongSetlistRules.canCreate(0))
        assertFalse(SongSetlistRules.canCreate(1))
        assertTrue(SongSetlistRules.canCreate(2))
        assertTrue(SongSetlistRules.canCreate(12))
    }

    @Test
    fun setlistCannotBeReducedBelowTwoSongs() {
        assertFalse(SongSetlistRules.canRemoveSong(2))
        assertTrue(SongSetlistRules.canRemoveSong(3))
    }

    @Test
    fun setlistNameIsTrimmedAndWhitespaceIsNormalized() {
        assertEquals("Sunday Worship", SongSetlistRules.normalizeName("  Sunday   Worship  "))
    }

    @Test(expected = IllegalArgumentException::class)
    fun setlistNameMustHaveAtLeastTwoCharacters() {
        SongSetlistRules.normalizeName("A")
    }

    @Test
    fun setlistInstructionsAreTrimmedAndBounded() {
        assertEquals("Start softly, build into the chorus.", SongSetlistRules.normalizeInstructions("  Start softly, build into the chorus.  "))
    }

    @Test(expected = IllegalArgumentException::class)
    fun setlistInstructionsCannotExceedLimit() {
        SongSetlistRules.normalizeInstructions("x".repeat(SongSetlistRules.MAX_INSTRUCTIONS_LENGTH + 1))
    }

    @Test(expected = IllegalArgumentException::class)
    fun setlistDescriptionIsBounded() {
        SongSetlistRules.normalizeDescription("x".repeat(SongSetlistRules.MAX_DESCRIPTION_LENGTH + 1))
    }
    @Test
    fun setlistFiltersAndSortsAreAppliedDeterministically() {
        val recent = setlist("recent", "Sunday", "2026-11-30T09:00:00Z", null)
        val cover = setlist("cover", "Youth", "2026-11-29T09:00:00Z", "org/cover.jpg")
        val large = setlist("large", "Conference", "2026-11-28T09:00:00Z", null)
        val all = listOf(recent, cover, large)
        val counts = mapOf("recent" to 3, "cover" to 2, "large" to 8)

        assertEquals(
            listOf("cover"),
            SongSetlistRules.filterAndSort(
                all, counts, SongSetlistFilter.WITH_COVER, SongSetlistSort.NAME
            ).map { it.id }
        )
        assertEquals(
            listOf("recent", "large"),
            SongSetlistRules.filterAndSort(
                all, counts, SongSetlistFilter.WITHOUT_COVER, SongSetlistSort.RECENTLY_UPDATED
            ).map { it.id }
        )
        assertEquals(
            listOf("large"),
            SongSetlistRules.filterAndSort(
                all, counts, SongSetlistFilter.FIVE_OR_MORE_SONGS, SongSetlistSort.MOST_SONGS
            ).map { it.id }
        )
        assertEquals(
            listOf("large", "recent", "cover"),
            SongSetlistRules.filterAndSort(
                all, counts, SongSetlistFilter.ALL, SongSetlistSort.MOST_SONGS
            ).map { it.id }
        )
        assertEquals(
            listOf("recent", "cover"),
            SongSetlistRules.filterAndSort(
                all, counts, SongSetlistFilter.BOOKMARKED, SongSetlistSort.NAME,
                bookmarkedSetlistIds = setOf("recent", "cover")
            ).map { it.id }
        )
        assertTrue(
            SongSetlistRules.filterAndSort(
                all, counts, SongSetlistFilter.BOOKMARKED, SongSetlistSort.NAME
            ).isEmpty()
        )
    }

    private fun setlist(
        id: String,
        name: String,
        updatedAt: String,
        artworkPath: String?
    ) = SongSetlistDto(
        id = id,
        organizationId = "org",
        name = name,
        description = "",
        createdBy = "user",
        createdAt = updatedAt,
        updatedAt = updatedAt,
        artworkPath = artworkPath
    )

}
