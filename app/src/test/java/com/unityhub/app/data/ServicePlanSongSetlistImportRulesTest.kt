package com.unityhub.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ServicePlanSongSetlistImportRulesTest {
    @Test
    fun importsSongsInSavedSetlistOrderAndPreservesSongSnapshots() {
        val setlist = songSetlist()
        val sourceItems = listOf(
            setlistItem("later", 4, "Later Song", snapshot = "later chords"),
            setlistItem("first", 0, "First Song", songId = "song-1", snapshot = "{title: First Song}\\n[G]Worthy", notes = "Hold the intro")
        )

        val prepared = ServicePlanCopyRules.prepareSongSetlistImport(
            sourceSetlist = setlist,
            sourceItems = sourceItems,
            destinationItems = emptyList(),
            organizationId = "org-1",
            targetPlanId = "service-1"
        )

        assertEquals(listOf("First Song", "Later Song"), prepared.map { it.title })
        assertEquals(listOf(0, 1), prepared.map { it.itemOrder })
        assertEquals("song-1", prepared.first().songId)
        assertEquals("{title: First Song}\\n[G]Worthy", prepared.first().chordproSnapshot)
        assertEquals("Hold the intro", prepared.first().notes)
        assertEquals("service-1", prepared.first().servicePlanId)
        assertTrue(prepared.all { it.itemType == "song" && it.durationMinutes == null && it.notes.isEmpty() })
    }

    @Test
    fun arrangementNotesAreCopiedIntoTheServiceSpecificNotesField() {
        val prepared = ServicePlanCopyRules.prepareSongSetlistImport(
            sourceSetlist = songSetlist(),
            sourceItems = listOf(
                setlistItem("a", 0, "Song A", notes = "Build softly; lift into chorus"),
                setlistItem("b", 1, "Song B")
            ),
            destinationItems = emptyList(),
            organizationId = "org-1",
            targetPlanId = "service-1"
        )

        assertEquals("Build softly; lift into chorus", prepared.first().notes)
        assertEquals("", prepared.last().notes)
    }

    @Test
    fun arrangementNotesAreTrimmedAndLimitedToOneThousandCharacters() {
        assertEquals("Transition cue", SongSetlistRules.normalizeItemNotes("  Transition cue  "))
        assertTrue(runCatching {
            SongSetlistRules.normalizeItemNotes("x".repeat(SongSetlistRules.MAX_ITEM_NOTES_LENGTH + 1))
        }.isFailure)
    }

    @Test
    fun importedSongsAppendAfterTheLastExistingServiceItem() {
        val prepared = ServicePlanCopyRules.prepareSongSetlistImport(
            sourceSetlist = songSetlist(),
            sourceItems = listOf(
                setlistItem("a", 0, "Song A"),
                setlistItem("b", 1, "Song B")
            ),
            destinationItems = listOf(
                serviceItem("existing-a", 0),
                serviceItem("existing-b", 3)
            ),
            organizationId = "org-1",
            targetPlanId = "service-1"
        )

        assertEquals(listOf(4, 5), prepared.map { it.itemOrder })
    }

    @Test
    fun rejectsForeignSetlistsAndItemsAndInsufficientSongs() {
        assertTrue(runCatching {
            ServicePlanCopyRules.prepareSongSetlistImport(
                sourceSetlist = songSetlist(organizationId = "org-2"),
                sourceItems = listOf(setlistItem("a", 0, "A"), setlistItem("b", 1, "B")),
                destinationItems = emptyList(),
                organizationId = "org-1",
                targetPlanId = "service-1"
            )
        }.isFailure)

        assertTrue(runCatching {
            ServicePlanCopyRules.prepareSongSetlistImport(
                sourceSetlist = songSetlist(),
                sourceItems = listOf(setlistItem("a", 0, "A", setlistId = "foreign"), setlistItem("b", 1, "B")),
                destinationItems = emptyList(),
                organizationId = "org-1",
                targetPlanId = "service-1"
            )
        }.isFailure)

        assertTrue(runCatching {
            ServicePlanCopyRules.prepareSongSetlistImport(
                sourceSetlist = songSetlist(),
                sourceItems = listOf(setlistItem("a", 0, "Only one")),
                destinationItems = emptyList(),
                organizationId = "org-1",
                targetPlanId = "service-1"
            )
        }.isFailure)
    }

    private fun songSetlist(organizationId: String = "org-1") = SongSetlistDto(
        id = "setlist-1",
        organizationId = organizationId,
        name = "Sunday Worship",
        createdBy = "user-1",
        createdAt = "2026-11-30T00:00:00Z",
        updatedAt = "2026-11-30T00:00:00Z"
    )

    private fun setlistItem(
        id: String,
        order: Int,
        title: String,
        songId: String? = null,
        snapshot: String = "",
        notes: String = "",
        organizationId: String = "org-1",
        setlistId: String = "setlist-1"
    ) = SongSetlistItemDto(
        id = id,
        organizationId = organizationId,
        setlistId = setlistId,
        songId = songId,
        title = title,
        chordproSnapshot = snapshot,
        itemOrder = order,
        notes = notes,
        createdAt = "2026-11-30T00:00:00Z"
    )

    private fun serviceItem(id: String, order: Int) = ServicePlanItemDto(
        id = id,
        organizationId = "org-1",
        servicePlanId = "service-1",
        title = "Existing item",
        itemType = "song",
        itemOrder = order,
        createdAt = "2026-11-30T00:00:00Z"
    )
}
