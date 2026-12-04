package com.unityhub.app.data

import java.time.ZoneId
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AvailabilityCalendarProjectionTest {
    @Test
    fun expandsByDayAndIntervalUsingTheBlocksTimeZone() {
        val weekly = block(
            startsAt = "2026-12-07T09:00:00Z",
            endsAt = "2026-12-07T10:00:00Z",
            rule = "FREQ=WEEKLY;BYDAY=MO,WE;INTERVAL=2"
        )

        val result = AvailabilityCalendarProjection.forMonth(
            blocks = listOf(weekly),
            exceptions = emptyList(),
            month = YearMonth.of(2026, 12),
            fallbackZone = ZoneId.of("UTC")
        )

        assertEquals(
            listOf(
                "2026-12-07T09:00:00Z",
                "2026-12-09T09:00:00Z",
                "2026-12-21T09:00:00Z",
                "2026-12-23T09:00:00Z"
            ),
            result.map { it.startsAt }
        )
    }

    @Test
    fun appliesSkipAndReplacementExceptionsToTheirLocalOccurrenceDate() {
        val weekly = block(
            startsAt = "2026-12-07T09:00:00Z",
            endsAt = "2026-12-07T10:00:00Z",
            rule = "FREQ=WEEKLY;BYDAY=MO"
        )
        val exceptions = listOf(
            exception("2026-12-14", "skip"),
            exception(
                "2026-12-21", "replace",
                "2026-12-21T12:00:00Z", "2026-12-21T13:30:00Z"
            )
        )

        val result = AvailabilityCalendarProjection.forMonth(
            blocks = listOf(weekly),
            exceptions = exceptions,
            month = YearMonth.of(2026, 12),
            fallbackZone = ZoneId.of("UTC")
        )

        assertEquals(
            listOf("2026-12-07T09:00:00Z", "2026-12-21T12:00:00Z", "2026-12-28T09:00:00Z"),
            result.map { it.startsAt }
        )
        assertEquals("2026-12-21T13:30:00Z", result[1].endsAt)
    }

    @Test
    fun nonRecurringBlocksAreIncludedOnlyWhenTheyOverlapTheDisplayedMonth() {
        val inMonth = block(
            startsAt = "2026-12-31T23:30:00Z",
            endsAt = "2027-01-01T00:30:00Z",
            rule = null,
            timeZone = "UTC"
        )
        val outside = block(
            startsAt = "2027-01-01T00:30:00Z",
            endsAt = "2027-01-01T01:30:00Z",
            rule = null,
            timeZone = "UTC"
        )

        val result = AvailabilityCalendarProjection.forMonth(
            blocks = listOf(inMonth, outside),
            exceptions = emptyList(),
            month = YearMonth.of(2026, 12),
            fallbackZone = ZoneId.of("UTC")
        )

        assertEquals(listOf(inMonth.id), result.map { it.id })
    }

    @Test
    fun includesNonRecurringBlockThatStartsBeforeMonthAndContinuesIntoIt() {
        val crossing = block(
            startsAt = "2026-11-30T23:00:00Z",
            endsAt = "2026-12-02T01:00:00Z",
            rule = null,
            timeZone = "UTC"
        )

        val result = AvailabilityCalendarProjection.forMonth(
            blocks = listOf(crossing),
            exceptions = emptyList(),
            month = YearMonth.of(2026, 12),
            fallbackZone = ZoneId.of("UTC")
        )

        assertEquals(listOf(crossing.id), result.map { it.id })
    }

    @Test
    fun includesRecurringOccurrenceThatStartsInPreviousMonthAndOverlapsVisibleMonth() {
        val weekly = block(
            startsAt = "2026-11-30T09:00:00Z",
            endsAt = "2026-12-02T09:00:00Z",
            rule = "FREQ=WEEKLY;BYDAY=MO",
            timeZone = "UTC"
        )

        val result = AvailabilityCalendarProjection.forMonth(
            blocks = listOf(weekly),
            exceptions = emptyList(),
            month = YearMonth.of(2026, 12),
            fallbackZone = ZoneId.of("UTC")
        )

        assertTrue(result.any { it.startsAt == "2026-11-30T09:00:00Z" })
        assertTrue(result.any { it.startsAt == "2026-12-07T09:00:00Z" })
    }

    @Test
    fun forRangeIncludesPreviousMonthRecurringOccurrencesThatOverlapWeekWindow() {
        val weeklyMultiDay = block(
            startsAt = "2026-11-30T09:00:00Z",
            endsAt = "2026-12-02T09:00:00Z",
            rule = "FREQ=WEEKLY;BYDAY=MO",
            timeZone = "UTC"
        )

        val result = AvailabilityCalendarProjection.forRange(
            blocks = listOf(weeklyMultiDay),
            exceptions = emptyList(),
            windowStart = java.time.LocalDate.of(2026, 12, 1),
            windowEndExclusive = java.time.LocalDate.of(2026, 12, 8),
            fallbackZone = ZoneId.of("UTC")
        )

        assertEquals(
            listOf("2026-11-30T09:00:00Z", "2026-12-07T09:00:00Z"),
            result.map { it.startsAt }
        )
    }

    @Test
    fun forRangeAppliesExceptionsForOccurrencesBeginningBeforeVisibleWeek() {
        val weeklyMultiDay = block(
            startsAt = "2026-11-30T09:00:00Z",
            endsAt = "2026-12-02T09:00:00Z",
            rule = "FREQ=WEEKLY;BYDAY=MO",
            timeZone = "UTC"
        )
        val skipPreviousMonthOccurrence = exception("2026-11-30", "skip")

        val result = AvailabilityCalendarProjection.forRange(
            blocks = listOf(weeklyMultiDay),
            exceptions = listOf(skipPreviousMonthOccurrence),
            windowStart = java.time.LocalDate.of(2026, 12, 1),
            windowEndExclusive = java.time.LocalDate.of(2026, 12, 8),
            fallbackZone = ZoneId.of("UTC")
        )

        assertEquals(listOf("2026-12-07T09:00:00Z"), result.map { it.startsAt })
    }

    @Test
    fun forRangeUsesDisplayTimezoneForVisibleDayBoundaries() {
        val earlyLocalMorning = block(
            startsAt = "2026-11-30T22:00:00Z",
            endsAt = "2026-12-01T00:00:00Z",
            rule = null,
            timeZone = "UTC"
        )

        val result = AvailabilityCalendarProjection.forRange(
            blocks = listOf(earlyLocalMorning),
            exceptions = emptyList(),
            windowStart = java.time.LocalDate.of(2026, 12, 1),
            windowEndExclusive = java.time.LocalDate.of(2026, 12, 2),
            fallbackZone = ZoneId.of("Asia/Manila")
        )

        assertEquals(listOf(earlyLocalMorning.id), result.map { it.id })
    }

    @Test
    fun forRangeProjectsOldWeeklySeriesIntoTheCurrentVisibleWindow() {
        val oldWeeklySeries = block(
            startsAt = "2020-01-06T09:00:00Z",
            endsAt = "2020-01-06T10:00:00Z",
            rule = "FREQ=WEEKLY;BYDAY=MO",
            timeZone = "UTC"
        )

        val result = AvailabilityCalendarProjection.forRange(
            blocks = listOf(oldWeeklySeries),
            exceptions = emptyList(),
            windowStart = java.time.LocalDate.of(2026, 12, 1),
            windowEndExclusive = java.time.LocalDate.of(2026, 12, 15),
            fallbackZone = ZoneId.of("UTC")
        )

        assertEquals(
            listOf("2026-12-07T09:00:00Z", "2026-12-14T09:00:00Z"),
            result.map { it.startsAt }
        )
    }

    @Test
    fun forRangePreservesCountForOldWeeklySeries() {
        val stillActive = block(
            startsAt = "2020-01-06T09:00:00Z",
            endsAt = "2020-01-06T10:00:00Z",
            rule = "FREQ=WEEKLY;BYDAY=MO;COUNT=400",
            timeZone = "UTC"
        )
        val expired = stillActive.copy(recurrenceRule = "FREQ=WEEKLY;BYDAY=MO;COUNT=3")

        val activeResult = AvailabilityCalendarProjection.forRange(
            blocks = listOf(stillActive),
            exceptions = emptyList(),
            windowStart = java.time.LocalDate.of(2026, 12, 1),
            windowEndExclusive = java.time.LocalDate.of(2026, 12, 15),
            fallbackZone = ZoneId.of("UTC")
        )
        val expiredResult = AvailabilityCalendarProjection.forRange(
            blocks = listOf(expired),
            exceptions = emptyList(),
            windowStart = java.time.LocalDate.of(2026, 12, 1),
            windowEndExclusive = java.time.LocalDate.of(2026, 12, 15),
            fallbackZone = ZoneId.of("UTC")
        )

        assertEquals(
            listOf("2026-12-07T09:00:00Z", "2026-12-14T09:00:00Z"),
            activeResult.map { it.startsAt }
        )
        assertTrue(expiredResult.isEmpty())
    }

    @Test
    fun replacementExceptionCanMoveAnOccurrenceIntoTheVisibleWindow() {
        val weekly = block(
            startsAt = "2026-11-30T09:00:00Z",
            endsAt = "2026-11-30T10:00:00Z",
            rule = "FREQ=WEEKLY;BYDAY=MO",
            timeZone = "UTC"
        )
        val movedOccurrence = exception(
            date = "2026-11-30",
            type = "replace",
            replacementStart = "2026-12-01T09:00:00Z",
            replacementEnd = "2026-12-01T10:00:00Z"
        )

        val result = AvailabilityCalendarProjection.forRange(
            blocks = listOf(weekly),
            exceptions = listOf(movedOccurrence),
            windowStart = java.time.LocalDate.of(2026, 12, 1),
            windowEndExclusive = java.time.LocalDate.of(2026, 12, 8),
            fallbackZone = ZoneId.of("UTC")
        )

        assertEquals(
            listOf("2026-12-01T09:00:00Z", "2026-12-07T09:00:00Z"),
            result.map { it.startsAt }
        )
        assertEquals("2026-12-01T10:00:00Z", result.first().endsAt)
    }

    @Test
    fun forRangeUsesExclusiveEndAndRejectsReversedWindows() {
        val endsAtWindowStart = block(
            startsAt = "2026-11-30T23:00:00Z",
            endsAt = "2026-12-01T00:00:00Z",
            rule = null,
            timeZone = "UTC"
        )
        val result = AvailabilityCalendarProjection.forRange(
            blocks = listOf(endsAtWindowStart),
            exceptions = emptyList(),
            windowStart = java.time.LocalDate.of(2026, 12, 1),
            windowEndExclusive = java.time.LocalDate.of(2026, 12, 8),
            fallbackZone = ZoneId.of("UTC")
        )
        val reversed = AvailabilityCalendarProjection.forRange(
            blocks = listOf(endsAtWindowStart),
            exceptions = emptyList(),
            windowStart = java.time.LocalDate.of(2026, 12, 8),
            windowEndExclusive = java.time.LocalDate.of(2026, 12, 1),
            fallbackZone = ZoneId.of("UTC")
        )

        assertTrue(result.isEmpty())
        assertTrue(reversed.isEmpty())
    }

    private fun block(
        startsAt: String,
        endsAt: String,
        rule: String?,
        timeZone: String = "Asia/Manila"
    ) = MemberAvailabilityBlockDto(
        id = "block-1",
        organizationId = "org-1",
        userId = "user-1",
        title = "Busy",
        status = "busy",
        startsAt = startsAt,
        endsAt = endsAt,
        isAllDay = false,
        timeZone = timeZone,
        visibility = "private",
        recurrenceRule = rule
    )

    private fun exception(
        date: String,
        type: String,
        replacementStart: String? = null,
        replacementEnd: String? = null
    ) = MemberAvailabilityExceptionDto(
        id = "exception-$date",
        organizationId = "org-1",
        availabilityBlockId = "block-1",
        userId = "user-1",
        exceptionDate = date,
        exceptionType = type,
        replacementStartsAt = replacementStart,
        replacementEndsAt = replacementEnd
    )
}
