package com.unityhub.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChurchAnnouncementExpiryRulesTest {
    @Test
    fun selectedDateExpiresAtStartOfFollowingLocalDay() {
        val date = LocalDate.of(2026, 12, 6)

        assertEquals(
            Instant.parse("2026-12-07T00:00:00Z"),
            ChurchAnnouncementExpiryRules.expiresAtForDate(date, ZoneId.of("UTC"))
        )
        assertEquals(
            Instant.parse("2026-12-06T16:00:00Z"),
            ChurchAnnouncementExpiryRules.expiresAtForDate(date, ZoneId.of("Asia/Manila"))
        )
    }

    @Test
    fun expiryUsesTheFollowingDayOffsetAcrossDaylightSavingChanges() {
        val expiry = ChurchAnnouncementExpiryRules.expiresAtForDate(
            LocalDate.of(2026, 3, 8),
            ZoneId.of("America/Los_Angeles")
        )

        assertEquals(Instant.parse("2026-03-09T07:00:00Z"), expiry)
    }

    @Test
    fun existingExclusiveExpiryInstantMapsBackToItsInclusiveLocalDate() {
        val date = ChurchAnnouncementExpiryRules.dateForExpiry(
            "2026-12-06T16:00:00Z",
            ZoneId.of("Asia/Manila")
        )

        assertEquals(LocalDate.of(2026, 12, 6), date)
        assertNull(ChurchAnnouncementExpiryRules.dateForExpiry("not-an-instant", ZoneId.of("UTC")))
        assertNull(ChurchAnnouncementExpiryRules.dateForExpiry(null, ZoneId.of("UTC")))
    }

    @Test
    fun expiryChangesVisibilityAtTheExclusiveInstant() {
        val expiresAt = "2026-12-07T00:00:00Z"

        assertFalse(
            ChurchAnnouncementExpiryRules.isExpired(
                expiresAt, Instant.parse("2026-12-06T23:59:59Z")
            )
        )
        assertTrue(
            ChurchAnnouncementExpiryRules.isExpired(
                expiresAt, Instant.parse("2026-12-07T00:00:00Z")
            )
        )
        assertFalse(ChurchAnnouncementExpiryRules.isExpired(null, Instant.parse("2026-12-07T00:00:00Z")))
        assertFalse(ChurchAnnouncementExpiryRules.isExpired("invalid", Instant.parse("2026-12-07T00:00:00Z")))
    }
}
