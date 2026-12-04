package com.unityhub.app.data

import java.time.Duration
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
    private val MAX_RECURRENCE_LOOKBACK = Duration.ofDays(740)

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

        val visibleStart = windowStart.atStartOfDay(fallbackZone).toInstant()
        val visibleEnd = windowEndExclusive.atStartOfDay(fallbackZone).toInstant()

        return buildList {
            blocks.forEach { block ->
                val blockZone = runCatching { ZoneId.of(block.timeZone) }.getOrDefault(fallbackZone)
                val baseStart = runCatching { Instant.parse(block.startsAt) }.getOrNull()
                    ?: return@forEach
                val baseEnd = runCatching { Instant.parse(block.endsAt) }.getOrNull()
                    ?: return@forEach
                if (!baseEnd.isAfter(baseStart)) return@forEach

                val blockExceptions = exceptions.filter {
                    it.availabilityBlockId == block.id &&
                        it.userId == block.userId &&
                        it.organizationId == block.organizationId
                }
                val rule = block.recurrenceRule?.takeIf(String::isNotBlank)
                val occurrences = if (rule == null) {
                    listOf(baseStart to baseEnd)
                } else {
                    // Include any earlier occurrence whose original duration
                    // overlaps the first visible instant. Replacement exceptions
                    // can move a just-outside occurrence into this window, so
                    // include their original dates before projecting the final
                    // replacement interval. The bounded lookback is longer than
                    // the maximum supported weekly interval; COUNT remains
                    // accurate without replaying years of dates.
                    val recurrenceLookback = Duration.between(baseStart, baseEnd)
                        .coerceAtMost(MAX_RECURRENCE_LOOKBACK)
                    val overlapWindowStart = runCatching {
                        visibleStart.minus(recurrenceLookback)
                    }.getOrDefault(baseStart)
                    val replacementWindowStart = blockExceptions.asSequence()
                        .filter { it.exceptionType == "replace" }
                        .mapNotNull { exception ->
                            runCatching {
                                LocalDate.parse(exception.exceptionDate)
                                    .atStartOfDay(blockZone).toInstant()
                            }.getOrNull()
                        }
                        .minOrNull()
                    val recurrenceWindowStart = replacementWindowStart
                        ?.let { minOf(overlapWindowStart, it) }
                        ?: overlapWindowStart
                    AvailabilityRecurrenceRules.occurrences(
                        startsAt = block.startsAt,
                        endsAt = block.endsAt,
                        timeZone = blockZone.id,
                        recurrenceRule = rule,
                        windowStart = recurrenceWindowStart,
                        windowEnd = visibleEnd
                    )
                }
                val exceptionsByDate = blockExceptions.associateBy { it.exceptionDate }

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
