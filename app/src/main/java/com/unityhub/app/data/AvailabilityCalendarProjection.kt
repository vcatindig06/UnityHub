package com.unityhub.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * Projects recurring availability into any visible local-date window.
 *
 * The window is half-open: [windowStart, windowEndExclusive). One-off and
 * recurring intervals are included whenever their final interval overlaps
 * that window, including occurrences which start before the first visible day.
 */
internal object AvailabilityCalendarProjection {
    fun forMonth(
        blocks: Collection<MemberAvailabilityBlockDto>,
        exceptions: Collection<MemberAvailabilityExceptionDto>,
        month: YearMonth,
        fallbackZone: ZoneId
    ): List<MemberAvailabilityBlockDto> = forRange(
        blocks = blocks,
        exceptions = exceptions,
        windowStart = month.atDay(1),
        windowEndExclusive = month.plusMonths(1).atDay(1),
        fallbackZone = fallbackZone
    )

    fun forRange(
        blocks: Collection<MemberAvailabilityBlockDto>,
        exceptions: Collection<MemberAvailabilityExceptionDto>,
        windowStart: LocalDate,
        windowEndExclusive: LocalDate,
        fallbackZone: ZoneId
    ): List<MemberAvailabilityBlockDto> {
        if (!windowEndExclusive.isAfter(windowStart)) return emptyList()

        return buildList {
            blocks.forEach { block ->
                val blockZone = runCatching { ZoneId.of(block.timeZone) }.getOrDefault(fallbackZone)
                // Visible dates are device-local; recurrence weekdays/times remain block-local.
                val visibleStart = windowStart.atStartOfDay(fallbackZone).toInstant()
                val visibleEnd = windowEndExclusive.atStartOfDay(fallbackZone).toInstant()
                val baseStart = runCatching { Instant.parse(block.startsAt) }.getOrNull()
                    ?: return@forEach
                val baseEnd = runCatching { Instant.parse(block.endsAt) }.getOrNull()
                    ?: return@forEach
                if (!baseEnd.isAfter(baseStart)) return@forEach

                val rule = block.recurrenceRule?.takeIf(String::isNotBlank)
                val occurrences = if (rule == null) {
                    listOf(baseStart to baseEnd)
                } else {
                    // Keep the recurrence scan anchored to the original series
                    // start so COUNT and interval semantics are not reset per view.
                    AvailabilityRecurrenceRules.occurrences(
                        startsAt = block.startsAt,
                        endsAt = block.endsAt,
                        timeZone = blockZone.id,
                        recurrenceRule = rule,
                        windowStart = baseStart,
                        windowEnd = visibleEnd
                    )
                }
                val exceptionsByDate = exceptions.asSequence()
                    .filter {
                        it.availabilityBlockId == block.id &&
                            it.userId == block.userId &&
                            it.organizationId == block.organizationId
                    }
                    .associateBy { it.exceptionDate }

                occurrences.forEach occurrenceLoop@{ (start, end) ->
                    val occurrenceDate = start.atZone(blockZone).toLocalDate()
                    val exception = exceptionsByDate[occurrenceDate.toString()]
                    if (exception?.exceptionType == "skip") return@occurrenceLoop

                    val replacementStart = exception?.replacementStartsAt
                        ?.let { runCatching { Instant.parse(it) }.getOrNull() }
                    val replacementEnd = exception?.replacementEndsAt
                        ?.let { runCatching { Instant.parse(it) }.getOrNull() }
                    val hasValidReplacement = exception?.exceptionType == "replace" &&
                        replacementStart != null &&
                        replacementEnd?.isAfter(replacementStart) == true
                    val finalStart = if (hasValidReplacement) replacementStart!! else start
                    val finalEnd = if (hasValidReplacement) replacementEnd!! else end

                    if (finalEnd.isAfter(finalStart) &&
                        finalEnd.isAfter(visibleStart) &&
                        finalStart.isBefore(visibleEnd)
                    ) {
                        add(block.copy(
                            startsAt = finalStart.toString(),
                            endsAt = finalEnd.toString()
                        ))
                    }
                }
            }
        }.sortedBy { runCatching { Instant.parse(it.startsAt) }.getOrNull() }
    }
}
