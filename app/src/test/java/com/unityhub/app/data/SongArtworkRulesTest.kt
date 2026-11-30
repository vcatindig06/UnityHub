package com.unityhub.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SongArtworkRulesTest {
    @Test
    fun acceptsOnlySupportedImageMimeTypes() {
        assertEquals("image/jpeg", SongArtworkRules.normalizedMimeType("IMAGE/JPEG"))
        assertEquals("image/png", SongArtworkRules.normalizedMimeType("image/png; charset=binary"))
        assertEquals("image/webp", SongArtworkRules.normalizedMimeType("image/webp"))
        assertNull(SongArtworkRules.normalizedMimeType("image/gif"))
        assertNull(SongArtworkRules.normalizedMimeType("application/pdf"))
    }

    @Test
    fun mapsSupportedMimeTypesToSafeExtensions() {
        assertEquals("jpg", SongArtworkRules.extensionForMimeType("image/jpeg"))
        assertEquals("png", SongArtworkRules.extensionForMimeType("image/png"))
        assertEquals("webp", SongArtworkRules.extensionForMimeType("image/webp"))
    }

    @Test
    fun rejectsEmptyAndOversizedArtwork() {
        val emptyError = runCatching {
            SongArtworkRules.validate("cover.png", "image/png", byteArrayOf())
        }.exceptionOrNull()
        assertTrue(emptyError is IllegalArgumentException)

        val invalidType = runCatching {
            SongArtworkRules.validate("cover.gif", "image/gif", byteArrayOf(1))
        }.exceptionOrNull()
        assertTrue(invalidType is IllegalArgumentException)

        val oversizedError = runCatching {
            SongArtworkRules.validate(
                "cover.png",
                "image/png",
                ByteArray(SongArtworkRules.MAX_FILE_SIZE_BYTES + 1)
            )
        }.exceptionOrNull()
        assertTrue(oversizedError is IllegalArgumentException)
    }
}
