package com.unityhub.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * Projects recurring availability into the dates shown by the month calendar.
 * The recurrence engine is shared with conflict analysis so the calendar and
 * commitment warnings interpret the same RRULE boundaries.
 */
internal object AvailabilityCalendarProjection {
    fun forMonth(
        blocks: Collection<MemberAvailabilityBlockDto>,
        exceptions: Collection<MemberAvailabilityExceptionDto>,
        month: YearMonth,
        fallbackZone: ZoneId
    ): List<MemberAvailabilityBlockDto> = buildList {
        blocks.forEach { block ->
            val blockZone = runCatching { ZoneId.of(block.timeZone) }.getOrDefault(fallbackZone)
            val monthStart = month.atDay(1).atStartOfDay(blockZone).toInstant()
            val monthEnd = month.plusMonths(1).atDay(1).atStartOfDay(blockZone).toInstant()
            val baseStart = runCatching { Instant.parse(block.startsAt) }.getOrNull()
                ?: return@forEach
            val baseEnd = runCatching { Instant.parse(block.endsAt) }.getOrNull()
                ?: return@forEach
            if (!baseEnd.isAfter(baseStart)) return@forEach

            val rule = block.recurrenceRule?.takeIf(String::isNotBlank)
            val occurrences = if (rule == null) {
                listOf(baseStart to baseEnd)
            } else {
                AvailabilityRecurrenceRules.occurrences(
                    startsAt = block.startsAt,
                    endsAt = block.endsAt,
                    timeZone = blockZone.id,
                    recurrenceRule = rule,
                    windowStart = baseStart,
                    windowEnd = month.plusMonths(1).atDay(1).atStartOfDay(blockZone).toInstant()
                )
            }
            val exceptionsByDate = exceptions.asSequence()
                .filter {
                    it.availabilityBlockId == block.id && it.userId == block.userId &&
                        it.organizationId == block.organizationId
                }
                .associateBy { it.exceptionDate }

            occurrences.forEach { (start, end) ->
                val occurrenceDate = start.atZone(blockZone).toLocalDate()
                val exception = exceptionsByDate[occurrenceDate.toString()]
                if (exception?.exceptionType == "skip") return@forEach

                val replacementStart = exception?.replacementStartsAt
                    ?.let { runCatching { Instant.parse(it) }.getOrNull() }
                val replacementEnd = exception?.replacementEndsAt
                    ?.let { runCatching { Instant.parse(it) }.getOrNull() }
                val finalStart = if (exception?.exceptionType == "replace" &&
                    replacementStart != null && replacementEnd?.isAfter(replacementStart) == true
                ) replacementStart else start
                val finalEnd = if (exception?.exceptionType == "replace" &&
                    replacementStart != null && replacementEnd?.isAfter(replacementStart) == true
                ) replacementEnd else end

                val overlapsVisibleMonth = finalEnd.isAfter(monthStart) && finalStart.isBefore(monthEnd)
                if (finalEnd.isAfter(finalStart) && overlapsVisibleMonth) {
                    add(block.copy(startsAt = finalStart.toString(), endsAt = finalEnd.toString()))
                }
            }
        }
    }
}
