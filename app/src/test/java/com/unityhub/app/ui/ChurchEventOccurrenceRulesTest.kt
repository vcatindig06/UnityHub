package com.unityhub.app.ui

import com.unityhub.app.data.ChurchEventDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class ChurchEventOccurrenceRulesTest {
    private val manila = ZoneId.of("Asia/Manila")

    @Test
    fun weeklyEventCreatesOccurrenceOnMatchingWeekday() {
        val event = event(
            startsAt = "2026-12-03T10:00:00+08:00",
            endsAt = "2026-12-03T12:00:00+08:00",
            recurrenceRule = "FREQ=WEEKLY;UNTIL=20261231"
        )

        val result = expandChurchEventOccurrences(
            events = listOf(event),
            windowStart = LocalDate.of(2026, 12, 10),
            windowEnd = LocalDate.of(2026, 12, 10),
            displayZone = manila
        )

        assertEquals(1, result.size)
        assertEquals(Instant.parse("2026-12-10T02:00:00Z"), Instant.parse(result.single().startsAt))
        assertEquals(Instant.parse("2026-12-10T04:00:00Z"), Instant.parse(result.single().endsAt))
    }

    @Test
    fun weeklyEventDoesNotCreateOccurrenceOnAnotherWeekdayOrAfterUntil() {
        val event = event(
            startsAt = "2026-12-03T10:00:00+08:00",
            endsAt = "2026-12-03T11:00:00+08:00",
            recurrenceRule = "FREQ=WEEKLY;UNTIL=20261210"
        )

        val wrongDay = expandChurchEventOccurrences(
            listOf(event),
            LocalDate.of(2026, 12, 4),
            LocalDate.of(2026, 12, 4),
            manila
        )
        val afterUntil = expandChurchEventOccurrences(
            listOf(event),
            LocalDate.of(2026, 12, 17),
            LocalDate.of(2026, 12, 17),
            manila
        )

        assertTrue(wrongDay.isEmpty())
        assertTrue(afterUntil.isEmpty())
    }

    @Test
    fun nonRecurringEventAppearsOnItsDisplayZoneDate() {
        val event = event(
            startsAt = "2026-12-03T10:00:00+08:00",
            endsAt = "2026-12-03T11:00:00+08:00"
        )

        val onDate = expandChurchEventOccurrences(
            listOf(event),
            LocalDate.of(2026, 12, 3),
            LocalDate.of(2026, 12, 3),
            manila
        )
        val otherDate = expandChurchEventOccurrences(
            listOf(event),
            LocalDate.of(2026, 12, 4),
            LocalDate.of(2026, 12, 4),
            manila
        )

        assertEquals(1, onDate.size)
        assertTrue(otherDate.isEmpty())
    }

    @Test
    fun nonRecurringMultiDayEventIsIncludedWhenItStartsBeforeWindow() {
        val event = event(
            startsAt = "2026-12-02T22:00:00+08:00",
            endsAt = "2026-12-04T08:00:00+08:00"
        )

        val result = expandChurchEventOccurrences(
            listOf(event),
            LocalDate.of(2026, 12, 3),
            LocalDate.of(2026, 12, 3),
            manila
        )

        assertEquals(1, result.size)
        assertTrue(churchEventOverlapsLocalDate(result.single(), LocalDate.of(2026, 12, 3), manila))
        assertTrue(churchEventOverlapsLocalDate(result.single(), LocalDate.of(2026, 12, 4), manila))
    }

    @Test
    fun weeklyMultiDayOccurrenceIsIncludedWhenItStartsBeforeWindow() {
        val event = event(
            startsAt = "2026-12-03T22:00:00+08:00",
            endsAt = "2026-12-05T08:00:00+08:00",
            recurrenceRule = "FREQ=WEEKLY;UNTIL=20261231"
        )

        val result = expandChurchEventOccurrences(
            listOf(event),
            LocalDate.of(2026, 12, 4),
            LocalDate.of(2026, 12, 4),
            manila
        )

        assertEquals(1, result.size)
        assertEquals(
            Instant.parse("2026-12-03T14:00:00Z"),
            Instant.parse(result.single().startsAt)
        )
        assertTrue(churchEventOverlapsLocalDate(result.single(), LocalDate.of(2026, 12, 4), manila))
    }

    @Test
    fun weeklyRecurrencePreservesLocalTimeAcrossDaylightSavingTransition() {
        val newYork = ZoneId.of("America/New_York")
        val event = event(
            startsAt = "2026-03-01T09:00:00-05:00",
            endsAt = "2026-03-01T10:30:00-05:00",
            timeZone = "America/New_York",
            recurrenceRule = "FREQ=WEEKLY;UNTIL=20260308"
        )

        val result = expandChurchEventOccurrences(
            listOf(event),
            LocalDate.of(2026, 3, 8),
            LocalDate.of(2026, 3, 8),
            newYork
        )

        assertEquals(1, result.size)
        assertEquals(Instant.parse("2026-03-08T13:00:00Z"), Instant.parse(result.single().startsAt))
        assertEquals(Instant.parse("2026-03-08T14:30:00Z"), Instant.parse(result.single().endsAt))
    }

    @Test
    fun exclusiveMidnightEndDoesNotOverlapFollowingDate() {
        val event = event(
            startsAt = "2026-12-02T22:00:00+08:00",
            endsAt = "2026-12-03T00:00:00+08:00"
        )

        assertTrue(churchEventOverlapsLocalDate(event, LocalDate.of(2026, 12, 2), manila))
        assertFalse(churchEventOverlapsLocalDate(event, LocalDate.of(2026, 12, 3), manila))
        assertTrue(
            expandChurchEventOccurrences(
                listOf(event),
                LocalDate.of(2026, 12, 3),
                LocalDate.of(2026, 12, 3),
                manila
            ).isEmpty()
        )
    }

    @Test
    fun ongoingMultiDayEventRemainsInUpcomingAndNotPast() {
        val event = event(
            startsAt = "2026-12-02T22:00:00+08:00",
            endsAt = "2026-12-05T08:00:00+08:00"
        )
        val today = LocalDate.of(2026, 12, 4)

        assertTrue(churchEventHasUpcomingOccurrence(event, today, manila))
        assertFalse(churchEventIsPast(event, today, manila))
    }

    @Test
    fun weeklySeriesWithEarlierOriginalStartRemainsUpcomingForNextOccurrence() {
        val event = event(
            startsAt = "2026-12-03T10:00:00+08:00",
            endsAt = "2026-12-03T11:00:00+08:00",
            recurrenceRule = "FREQ=WEEKLY;UNTIL=20261231"
        )
        val today = LocalDate.of(2026, 12, 4)

        assertTrue(churchEventHasUpcomingOccurrence(event, today, manila))
        assertFalse(churchEventIsPast(event, today, manila))
    }

    @Test
    fun completedOneOffEventIsPastAfterItsExclusiveEnd() {
        val event = event(
            startsAt = "2026-12-03T09:00:00+08:00",
            endsAt = "2026-12-03T10:00:00+08:00"
        )
        val today = LocalDate.of(2026, 12, 4)

        assertFalse(churchEventHasUpcomingOccurrence(event, today, manila))
        assertTrue(churchEventIsPast(event, today, manila))
    }

    @Test
    fun dateRangeIncludesOneOffEventsThatOverlapEitherBoundaryDay() {
        val event = event(
            startsAt = "2026-12-02T22:00:00+08:00",
            endsAt = "2026-12-04T08:00:00+08:00"
        )

        assertTrue(
            churchEventHasOccurrenceInDateRange(
                event,
                LocalDate.of(2026, 12, 3),
                LocalDate.of(2026, 12, 3),
                manila
            )
        )
        assertFalse(
            churchEventHasOccurrenceInDateRange(
                event,
                LocalDate.of(2026, 12, 5),
                LocalDate.of(2026, 12, 7),
                manila
            )
        )
    }

    @Test
    fun dateRangeFindsWeeklyOccurrenceWhenOriginalSeriesBeganEarlier() {
        val event = event(
            startsAt = "2026-12-03T10:00:00+08:00",
            endsAt = "2026-12-03T11:00:00+08:00",
            recurrenceRule = "FREQ=WEEKLY;UNTIL=20261231"
        )

        assertTrue(
            churchEventHasOccurrenceInDateRange(
                event,
                LocalDate.of(2026, 12, 10),
                LocalDate.of(2026, 12, 11),
                manila
            )
        )
        assertFalse(
            churchEventHasOccurrenceInDateRange(
                event,
                LocalDate.of(2026, 12, 18),
                LocalDate.of(2026, 12, 19),
                manila
            )
        )
    }

    @Test
    fun upcomingDateRangeFindsRecurringOccurrencesBeyondDefaultSevenDayPreview() {
        val event = event(
            startsAt = "2026-12-03T10:00:00+08:00",
            endsAt = "2026-12-03T11:00:00+08:00",
            recurrenceRule = "FREQ=WEEKLY;UNTIL=20270107"
        )

        assertTrue(
            churchEventHasUpcomingOccurrenceInDateRange(
                event,
                LocalDate.of(2026, 12, 24),
                LocalDate.of(2026, 12, 25),
                LocalDate.of(2026, 12, 8),
                manila
            )
        )
        assertFalse(
            churchEventHasUpcomingOccurrenceInDateRange(
                event,
                LocalDate.of(2026, 12, 3),
                LocalDate.of(2026, 12, 4),
                LocalDate.of(2026, 12, 8),
                manila
            )
        )
    }

    @Test
    fun dateRangeRejectsReversedWindowsAndOccurrencesAfterRecurrenceUntil() {
        val event = event(
            startsAt = "2026-12-03T10:00:00+08:00",
            endsAt = "2026-12-03T11:00:00+08:00",
            recurrenceRule = "FREQ=WEEKLY;UNTIL=20261210"
        )

        assertFalse(
            churchEventHasOccurrenceInDateRange(
                event,
                LocalDate.of(2026, 12, 12),
                LocalDate.of(2026, 12, 20),
                manila
            )
        )
        assertFalse(
            churchEventHasOccurrenceInDateRange(
                event,
                LocalDate.of(2026, 12, 20),
                LocalDate.of(2026, 12, 12),
                manila
            )
        )
    }

    @Test
    fun invalidIntervalsAndReversedWindowsAreIgnored() {
        val zeroLength = event(
            startsAt = "2026-12-03T10:00:00+08:00",
            endsAt = "2026-12-03T10:00:00+08:00"
        )
        val reversed = event(
            startsAt = "2026-12-04T10:00:00+08:00",
            endsAt = "2026-12-03T10:00:00+08:00"
        )

        val result = expandChurchEventOccurrences(
            listOf(zeroLength, reversed),
            LocalDate.of(2026, 12, 3),
            LocalDate.of(2026, 12, 4),
            manila
        )
        val reversedWindow = expandChurchEventOccurrences(
            listOf(event("2026-12-03T10:00:00+08:00", "2026-12-03T11:00:00+08:00")),
            LocalDate.of(2026, 12, 4),
            LocalDate.of(2026, 12, 3),
            manila
        )

        assertTrue(result.isEmpty())
        assertTrue(reversedWindow.isEmpty())
    }

    private fun event(
        startsAt: String,
        endsAt: String,
        timeZone: String = "Asia/Manila",
        recurrenceRule: String? = null
    ) = ChurchEventDto(
        id = "event-1",
        organizationId = "org-1",
        title = "Worship gathering",
        summary = "",
        description = "",
        category = "Church",
        startsAt = startsAt,
        endsAt = endsAt,
        timeZone = timeZone,
        venue = "",
        address = "",
        meetingUrl = "",
        audience = "organization",
        status = "published",
        organizerId = "user-1",
        recurrenceRule = recurrenceRule
    )
}
