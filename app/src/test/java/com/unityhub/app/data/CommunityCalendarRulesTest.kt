package com.unityhub.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class CommunityCalendarRulesTest {
    private val manila = ZoneId.of("Asia/Manila")

    @Test
    fun instantRangeValidationUsesActualInstantsNotStringOrdering() {
        assertTrue(
            CommunityCalendarRules.isValidInstantRange(
                "2026-12-01T10:00:00+08:00",
                "2026-12-01T03:30:00Z"
            )
        )
        assertFalse(
            CommunityCalendarRules.isValidInstantRange(
                "2026-12-01T10:30:00+08:00",
                "2026-12-01T02:30:00Z"
            )
        )
        assertFalse(
            CommunityCalendarRules.isValidInstantRange(
                "2026-12-01T10:00:00Z",
                "2026-12-01T10:00:00Z"
            )
        )
        assertFalse(CommunityCalendarRules.isValidInstantRange("not-a-date", "also-not-a-date"))
    }

    @Test
    fun multiDayBlockAppearsOnEveryLocalDateItOverlaps() {
        val block = availabilityBlock(
            startsAt = "2026-11-30T16:00:00Z",
            endsAt = "2026-12-03T16:00:00Z"
        )

        val result = CommunityCalendarRules.availabilityBlocksByDate(
            listOf(block),
            YearMonth.of(2026, 12),
            manila
        )

        assertEquals(
            setOf(
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 2),
                LocalDate.of(2026, 12, 3)
            ),
            result.keys
        )
        result.values.forEach { assertEquals(listOf(block), it) }
    }

    @Test
    fun intervalEndingAtLocalMidnightDoesNotBleedIntoNextDay() {
        val block = availabilityBlock(
            startsAt = "2026-12-01T16:00:00Z",
            endsAt = "2026-12-02T16:00:00Z"
        )

        val result = CommunityCalendarRules.availabilityBlocksByDate(
            listOf(block),
            YearMonth.of(2026, 12),
            manila
        )

        assertEquals(setOf(LocalDate.of(2026, 12, 2)), result.keys)
    }

    @Test
    fun blockStartingBeforeMonthIsIncludedWhenItOverlapsFirstVisibleDay() {
        val block = availabilityBlock(
            startsAt = "2026-11-30T15:00:00Z",
            endsAt = "2026-12-01T02:00:00Z"
        )

        val result = CommunityCalendarRules.availabilityBlocksByDate(
            listOf(block),
            YearMonth.of(2026, 12),
            manila
        )

        assertEquals(setOf(LocalDate.of(2026, 12, 1)), result.keys)
    }

    @Test
    fun spanningBlockHasStartContinuationAndEndDaySegments() {
        val block = availabilityBlock(
            startsAt = "2026-11-30T16:00:00Z",
            endsAt = "2026-12-03T16:00:00Z"
        )

        assertEquals(
            AvailabilityBlockDaySegment.START,
            CommunityCalendarRules.availabilityBlockDaySegment(
                block, LocalDate.of(2026, 12, 1), manila
            )
        )
        assertEquals(
            AvailabilityBlockDaySegment.CONTINUATION,
            CommunityCalendarRules.availabilityBlockDaySegment(
                block, LocalDate.of(2026, 12, 2), manila
            )
        )
        assertEquals(
            AvailabilityBlockDaySegment.END,
            CommunityCalendarRules.availabilityBlockDaySegment(
                block, LocalDate.of(2026, 12, 3), manila
            )
        )
        assertNull(
            CommunityCalendarRules.availabilityBlockDaySegment(
                block, LocalDate.of(2026, 12, 4), manila
            )
        )
    }

    @Test
    fun singleDayBlockIsNotShownOnTheDayAfterItsExclusiveEnd() {
        val block = availabilityBlock(
            startsAt = "2026-12-01T16:00:00Z",
            endsAt = "2026-12-02T16:00:00Z"
        )

        assertEquals(
            AvailabilityBlockDaySegment.SINGLE_DAY,
            CommunityCalendarRules.availabilityBlockDaySegment(
                block, LocalDate.of(2026, 12, 2), manila
            )
        )
        assertNull(
            CommunityCalendarRules.availabilityBlockDaySegment(
                block, LocalDate.of(2026, 12, 3), manila
            )
        )
    }

    @Test
    fun leaveRequestShowsInclusiveLocalEndDateForExclusiveTimestamp() {
        val range = CommunityCalendarRules.inclusiveLocalDateRange(
            "2026-11-30T16:00:00Z",
            "2026-12-03T16:00:00Z",
            manila
        )

        assertNotNull(range)
        assertEquals(
            LocalDate.of(2026, 12, 1) to LocalDate.of(2026, 12, 3),
            range
        )
    }

    @Test
    fun malformedOrEmptyDateRangesAreNotPresentedAsValid() {
        assertNull(
            CommunityCalendarRules.inclusiveLocalDateRange(
                "2026-12-02T00:00:00Z",
                "2026-12-01T00:00:00Z",
                manila
            )
        )
        assertNull(
            CommunityCalendarRules.inclusiveLocalDateRange("bad", "date", manila)
        )
    }

    @Test
    fun dateRangeGroupsBlocksAcrossMonthBoundaryWithoutLeakingOutsideWindow() {
        val block = availabilityBlock(
            startsAt = "2026-11-30T16:00:00Z",
            endsAt = "2026-12-04T16:00:00Z"
        )

        val result = CommunityCalendarRules.availabilityBlocksByDateRange(
            blocks = listOf(block),
            windowStart = LocalDate.of(2026, 12, 1),
            windowEndExclusive = LocalDate.of(2026, 12, 4),
            zone = manila
        )

        assertEquals(
            setOf(
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 2),
                LocalDate.of(2026, 12, 3)
            ),
            result.keys
        )
        result.values.forEach { assertEquals(listOf(block), it) }
    }

    @Test
    fun dateRangeDoesNotIncludeBlockEndingAtWindowStartOrStartingAtWindowEnd() {
        val before = availabilityBlock(
            startsAt = "2026-11-30T15:00:00Z",
            endsAt = "2026-12-01T00:00:00Z"
        )
        val after = availabilityBlock(
            startsAt = "2026-12-04T00:00:00Z",
            endsAt = "2026-12-04T12:00:00Z"
        )

        val result = CommunityCalendarRules.availabilityBlocksByDateRange(
            blocks = listOf(before, after),
            windowStart = LocalDate.of(2026, 12, 1),
            windowEndExclusive = LocalDate.of(2026, 12, 4),
            zone = manila
        )

        assertTrue(result.isEmpty())
    }

    private fun availabilityBlock(
        startsAt: String,
        endsAt: String
    ) = MemberAvailabilityBlockDto(
        id = "block-1",
        organizationId = "org-1",
        userId = "member-1",
        title = "Unavailable",
        status = "unavailable",
        startsAt = startsAt,
        endsAt = endsAt,
        isAllDay = false,
        timeZone = "Asia/Manila",
        visibility = "leaders"
    )
}
