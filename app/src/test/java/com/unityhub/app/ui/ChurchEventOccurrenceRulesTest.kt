package com.unityhub.app.ui

import com.unityhub.app.data.ChurchEventDto
import org.junit.Assert.assertEquals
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
            LocalDate.of(2026, 12, 11),
            LocalDate.of(2026, 12, 11),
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
    fun nonRecurringEventAppearsOnlyOnItsDisplayZoneDate() {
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

    private fun event(
        startsAt: String,
        endsAt: String,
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
        timeZone = "Asia/Manila",
        venue = "",
        address = "",
        meetingUrl = "",
        audience = "organization",
        status = "published",
        organizerId = "user-1",
        recurrenceRule = recurrenceRule
    )
}
