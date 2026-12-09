package com.unityhub.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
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
    
    @Test
    fun editorReadsAndWritesWallClockTimeInTheSavedEventTimezone() {
        val editor = churchEventEditorSchedule(
            startsAt = "2026-12-09T10:30:00Z",
            endsAt = "2026-12-09T12:00:00Z",
            timeZone = "Asia/Manila"
        )

        requireNotNull(editor)
        assertEquals(java.time.LocalDate.parse("2026-12-09"), editor.startDate)
        assertEquals(java.time.LocalDate.parse("2026-12-09"), editor.endDate)
        assertEquals("18:30", editor.startTime)
        assertEquals("20:00", editor.endTime)
        assertEquals("Asia/Manila", editor.timeZoneId)
        assertEquals("Asia/Manila", formatChurchEventTimeZoneLabel(editor.timeZoneId))
        assertEquals(
            "2026-12-09T10:30:00Z",
            churchEventEditorInstant(editor.startDate, editor.startTime, editor.timeZoneId)
        )
        assertEquals(
            "2026-12-09T12:00:00Z",
            churchEventEditorInstant(editor.endDate, editor.endTime, editor.timeZoneId)
        )
    }

    @Test
    fun editorPreservesOvernightLocalDatesInTheSavedTimezone() {
        val editor = churchEventEditorSchedule(
            startsAt = "2026-12-09T07:30:00Z",
            endsAt = "2026-12-09T10:00:00Z",
            timeZone = "America/Los_Angeles"
        )

        requireNotNull(editor)
        assertEquals(java.time.LocalDate.parse("2026-12-08"), editor.startDate)
        assertEquals(java.time.LocalDate.parse("2026-12-09"), editor.endDate)
        assertEquals("23:30", editor.startTime)
        assertEquals("02:00", editor.endTime)
        assertEquals("America/Los_Angeles", editor.timeZoneId)
        assertEquals(
            "2026-12-09T07:30:00Z",
            churchEventEditorInstant(editor.startDate, editor.startTime, editor.timeZoneId)
        )
    }

    @Test
    fun editorUsesUtcForUnknownLegacyTimezoneConsistentWithEventDisplay() {
        val editor = churchEventEditorSchedule(
            startsAt = "2026-12-09T10:30:00Z",
            endsAt = "2026-12-09T12:00:00Z",
            timeZone = "Legacy/Unknown"
        )

        requireNotNull(editor)
        assertEquals("10:30", editor.startTime)
        assertEquals("12:00", editor.endTime)
        assertEquals("Z", editor.timeZoneId)
        assertEquals("UTC", formatChurchEventTimeZoneLabel(editor.timeZoneId))
        assertEquals(
            "2026-12-09T10:30:00Z",
            churchEventEditorInstant(editor.startDate, editor.startTime, editor.timeZoneId)
        )
    }

    @Test
    fun editorRejectsMalformedOrReversedSchedulesInsteadOfChangingThem() {
        assertEquals(
            null,
            churchEventEditorSchedule(
                startsAt = "not-a-timestamp",
                endsAt = "2026-12-09T12:00:00Z",
                timeZone = "Asia/Manila"
            )
        )
        assertEquals(
            null,
            churchEventEditorSchedule(
                startsAt = "2026-12-09T12:00:00Z",
                endsAt = "2026-12-09T10:00:00Z",
                timeZone = "Asia/Manila"
            )
        )
    }
    @Test
    fun editorPreservesTheOriginalOffsetWhenAClockTimeOccursTwiceAtDstEnd() {
        val originalStart = "2026-11-01T06:30:00Z"
        val editor = churchEventEditorSchedule(
            startsAt = originalStart,
            endsAt = "2026-11-01T07:30:00Z",
            timeZone = "America/New_York"
        )

        requireNotNull(editor)
        assertEquals("2026-11-01", editor.startDate.toString())
        assertEquals("01:30", editor.startTime)
        assertEquals(
            originalStart,
            churchEventEditorInstant(
                editor.startDate,
                editor.startTime,
                editor.timeZoneId,
                originalInstant = originalStart
            )
        )
        assertEquals(
            "2026-11-01T05:30:00Z",
            churchEventEditorInstant(editor.startDate, editor.startTime, editor.timeZoneId)
        )
    }

    @Test
    fun editedWallClockTimeKeepsTheOriginalOffsetDuringDstOverlap() {
        val edited = churchEventEditorInstant(
            date = java.time.LocalDate.parse("2026-11-01"),
            time = "01:15",
            timeZone = "America/New_York",
            originalInstant = "2026-11-01T06:30:00Z"
        )

        assertEquals("2026-11-01T06:15:00Z", edited)
    }

    @Test
    fun editorRejectsNonexistentLocalTimeDuringDstSpringGap() {
        val error = assertThrows(IllegalArgumentException::class.java) {
            churchEventEditorInstant(
                date = java.time.LocalDate.parse("2026-03-08"),
                time = "02:30",
                timeZone = "America/New_York"
            )
        }

        assertEquals(
            "That local time does not exist in America/New_York because of a daylight-saving transition. Choose another time.",
            error.message
        )
    }

}
