package com.unityhub.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * Date/time rules shared by Community availability and leave-request screens.
 *
 * Community intervals use an inclusive start and exclusive end. This matches
 * PostgreSQL range-query semantics and avoids counting an interval on the day
 * immediately after it ends at midnight.
 */
internal enum class AvailabilityBlockDaySegment {
    SINGLE_DAY,
    START,
    CONTINUATION,
    END
}

internal object CommunityCalendarRules {

    fun isValidInstantRange(startInclusive: String, endExclusive: String): Boolean =
        runCatching {
            Instant.parse(startInclusive).isBefore(Instant.parse(endExclusive))
        }.getOrDefault(false)

    /**
     * Groups each availability block under every local calendar day it overlaps
     * in [visibleMonth]. Blocks that began before the month are still included
     * when they continue into the visible range.
     */
    fun availabilityBlocksByDate(
        blocks: Collection<MemberAvailabilityBlockDto>,
        visibleMonth: YearMonth,
        zone: ZoneId
    ): Map<LocalDate, List<MemberAvailabilityBlockDto>> = availabilityBlocksByDateRange(
        blocks = blocks,
        windowStart = visibleMonth.atDay(1),
        windowEndExclusive = visibleMonth.plusMonths(1).atDay(1),
        zone = zone
    )

    /**
     * Groups blocks under each local day covered by an arbitrary half-open
     * date window. This is shared by the month, week, and agenda views.
     */
    fun availabilityBlocksByDateRange(
        blocks: Collection<MemberAvailabilityBlockDto>,
        windowStart: LocalDate,
        windowEndExclusive: LocalDate,
        zone: ZoneId
    ): Map<LocalDate, List<MemberAvailabilityBlockDto>> {
        if (!windowEndExclusive.isAfter(windowStart)) return emptyMap()
        val lastVisibleDay = windowEndExclusive.minusDays(1)
        val grouped = linkedMapOf<LocalDate, MutableList<MemberAvailabilityBlockDto>>()

        blocks.forEach { block ->
            val interval = runCatching {
                Instant.parse(block.startsAt) to Instant.parse(block.endsAt)
            }.getOrNull() ?: return@forEach

            val start = interval.first
            val endExclusive = interval.second
            if (!endExclusive.isAfter(start)) return@forEach

            var day = maxOf(start.atZone(zone).toLocalDate(), windowStart)
            val lastCoveredDay = minOf(
                endExclusive.minusNanos(1).atZone(zone).toLocalDate(),
                lastVisibleDay
            )

            while (!day.isAfter(lastCoveredDay)) {
                grouped.getOrPut(day) { mutableListOf() }.add(block)
                day = day.plusDays(1)
            }
        }

        return grouped.mapValues { (_, dayBlocks) -> dayBlocks.toList() }
    }

    /**
     * Identifies how a block relates to one visible local day so the UI does
     * not repeat the original start time on continuation days.
     */
    fun availabilityBlockDaySegment(
        block: MemberAvailabilityBlockDto,
        day: LocalDate,
        zone: ZoneId
    ): AvailabilityBlockDaySegment? {
        val interval = runCatching {
            Instant.parse(block.startsAt) to Instant.parse(block.endsAt)
        }.getOrNull() ?: return null

        val start = interval.first
        val endExclusive = interval.second
        if (!endExclusive.isAfter(start)) return null

        val firstDay = start.atZone(zone).toLocalDate()
        val lastDay = endExclusive.minusNanos(1).atZone(zone).toLocalDate()
        if (day.isBefore(firstDay) || day.isAfter(lastDay)) return null

        return when {
            firstDay == lastDay -> AvailabilityBlockDaySegment.SINGLE_DAY
            day == firstDay -> AvailabilityBlockDaySegment.START
            day == lastDay -> AvailabilityBlockDaySegment.END
            else -> AvailabilityBlockDaySegment.CONTINUATION
        }
    }

    /**
     * Converts an exclusive-end timestamp interval into the inclusive local
     * dates a person expects to read in a leave-request summary.
     */
    fun inclusiveLocalDateRange(
        startInclusive: String,
        endExclusive: String,
        zone: ZoneId
    ): Pair<LocalDate, LocalDate>? = runCatching {
        val start = Instant.parse(startInclusive)
        val end = Instant.parse(endExclusive)
        if (!end.isAfter(start)) {
            null
        } else {
            start.atZone(zone).toLocalDate() to
                end.minusNanos(1).atZone(zone).toLocalDate()
        }
    }.getOrNull()
}
