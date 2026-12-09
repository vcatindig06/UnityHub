package com.unityhub.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ChurchEventDisplayRulesTest {
    @Test
    fun sameDayRangeUsesEventTimezoneAndCompactTimeInterval() {
        val label = formatChurchEventDateRange(
            startsAt = "2026-12-09T10:30:00Z",
            endsAt = "2026-12-09T12:00:00Z",
            timeZone = "Asia/Manila"
        )

        assertEquals("Dec 9, 2026 · 6:30 PM – 8:00 PM · Asia/Manila", label)
    }

    @Test
    fun overnightRangeShowsBothLocalDatesInEventTimezone() {
        val label = formatChurchEventDateRange(
            startsAt = "2026-12-09T07:30:00Z",
            endsAt = "2026-12-09T10:00:00Z",
            timeZone = "America/Los_Angeles"
        )

        assertEquals(
            "Dec 8, 2026 · 11:30 PM – Dec 9, 2026 · 2:00 AM · America/Los_Angeles",
            label
        )
    }

    @Test
    fun malformedOrReversedScheduleUsesNeutralFallback() {
        assertEquals(
            "Schedule unavailable",
            formatChurchEventDateRange("not-a-timestamp", "2026-12-09T12:00:00Z", "Asia/Manila")
        )
        assertEquals(
            "Schedule unavailable",
            formatChurchEventDateRange("2026-12-09T12:00:00Z", "2026-12-09T10:00:00Z", "Asia/Manila")
        )
    }

    @Test
    fun unknownLegacyTimezoneFallsBackToUtcWithoutLyingAboutZone() {
        val label = formatChurchEventDateRange(
            startsAt = "2026-12-09T10:30:00Z",
            endsAt = "2026-12-09T12:00:00Z",
            timeZone = "Legacy/Unknown"
        )

        assertEquals("Dec 9, 2026 · 10:30 AM – 12:00 PM · UTC", label)
    }
}
