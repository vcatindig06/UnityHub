package com.unityhub.app.ui

import com.unityhub.app.data.ChurchEventDto
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Projects one-off and weekly events into a visible local-date window.
 *
 * Both the requested window and event intervals are treated as half-open
 * intervals: [start, end). Weekly instances use the event's wall-clock
 * timezone so a recurring 09:00 event remains at 09:00 across DST changes.
 */
internal fun expandChurchEventOccurrences(
    events: List<ChurchEventDto>,
    windowStart: LocalDate,
    windowEnd: LocalDate,
    displayZone: ZoneId
): List<ChurchEventDto> {
    if (windowEnd.isBefore(windowStart)) return emptyList()

    val windowStartInstant = windowStart.atStartOfDay(displayZone).toInstant()
    val windowEndExclusive = windowEnd.plusDays(1).atStartOfDay(displayZone).toInstant()

    return events.flatMap { event ->
        val start = runCatching { Instant.parse(event.startsAt) }.getOrNull()
            ?: return@flatMap emptyList()
        val end = runCatching { Instant.parse(event.endsAt) }.getOrNull()
            ?: return@flatMap emptyList()
        if (!end.isAfter(start)) return@flatMap emptyList()

        val rule = event.recurrenceRule.orEmpty()
        val isWeekly = rule.split(';').any { it.trim().equals("FREQ=WEEKLY", ignoreCase = true) }
        if (!isWeekly) {
            return@flatMap if (end.isAfter(windowStartInstant) && start.isBefore(windowEndExclusive)) {
                listOf(event)
            } else {
                emptyList()
            }
        }

        val eventZone = runCatching { ZoneId.of(event.timeZone) }.getOrDefault(displayZone)
        val localStart = start.atZone(eventZone)
        val localEnd = end.atZone(eventZone)
        val endDayOffset = ChronoUnit.DAYS.between(
            localStart.toLocalDate(),
            localEnd.toLocalDate()
        ).coerceAtLeast(0)

        val windowStartInEventZone = windowStartInstant.atZone(eventZone).toLocalDate()
        val windowEndInEventZone = windowEndExclusive.atZone(eventZone).toLocalDate()
        val firstCandidateDate = maxOf(
            localStart.toLocalDate(),
            windowStartInEventZone.minusDays(endDayOffset)
        )
        val until = rule.split(';')
            .firstOrNull { it.trim().startsWith("UNTIL=", ignoreCase = true) }
            ?.substringAfter('=')
            ?.let { value ->
                runCatching { LocalDate.parse(value, java.time.format.DateTimeFormatter.BASIC_ISO_DATE) }
                    .getOrNull()
            }
        val lastCandidateDate = minOf(windowEndInEventZone, until ?: windowEndInEventZone)
        if (lastCandidateDate.isBefore(firstCandidateDate)) return@flatMap emptyList()

        val daysUntilMatchingWeekday =
            (localStart.dayOfWeek.value - firstCandidateDate.dayOfWeek.value + 7) % 7
        var occurrenceDate = firstCandidateDate.plusDays(daysUntilMatchingWeekday.toLong())

        buildList {
            while (!occurrenceDate.isAfter(lastCandidateDate)) {
                val occurrenceStart = occurrenceDate
                    .atTime(localStart.toLocalTime())
                    .atZone(eventZone)
                val occurrenceEnd = occurrenceDate
                    .plusDays(endDayOffset)
                    .atTime(localEnd.toLocalTime())
                    .atZone(eventZone)
                val occurrenceStartInstant = occurrenceStart.toInstant()
                val occurrenceEndInstant = occurrenceEnd.toInstant()

                if (occurrenceEndInstant.isAfter(windowStartInstant) &&
                    occurrenceStartInstant.isBefore(windowEndExclusive)
                ) {
                    add(
                        event.copy(
                            startsAt = occurrenceStartInstant.toString(),
                            endsAt = occurrenceEndInstant.toString()
                        )
                    )
                }
                occurrenceDate = occurrenceDate.plusWeeks(1)
            }
        }
    }.sortedBy { runCatching { Instant.parse(it.startsAt) }.getOrNull() }
}

/**
 * Finds future occurrences inside a chosen date range. This deliberately
 * extends beyond the default seven-day Upcoming preview when a member has
 * supplied a wider range.
 */
internal fun churchEventHasUpcomingOccurrenceInDateRange(
    event: ChurchEventDto,
    rangeStart: LocalDate,
    rangeEnd: LocalDate,
    today: LocalDate,
    displayZone: ZoneId
): Boolean {
    val futureStart = maxOf(rangeStart, today)
    if (rangeEnd.isBefore(futureStart)) return false
    return churchEventHasOccurrenceInDateRange(event, futureStart, rangeEnd, displayZone)
}

/**
 * Returns true when a one-off event or any weekly occurrence overlaps the
 * inclusive local-date range. Recurring wall-clock times are evaluated in the
 * event timezone; invalid intervals and reversed ranges are excluded.
 */
internal fun churchEventHasOccurrenceInDateRange(
    event: ChurchEventDto,
    startDate: LocalDate,
    endDate: LocalDate,
    displayZone: ZoneId
): Boolean {
    if (endDate.isBefore(startDate)) return false
    return expandChurchEventOccurrences(
        events = listOf(event),
        windowStart = startDate,
        windowEnd = endDate,
        displayZone = displayZone
    ).isNotEmpty()
}

internal fun churchEventOverlapsLocalDate(
    event: ChurchEventDto,
    date: LocalDate,
    displayZone: ZoneId
): Boolean {
    val start = runCatching { Instant.parse(event.startsAt) }.getOrNull() ?: return false
    val end = runCatching { Instant.parse(event.endsAt) }.getOrNull() ?: return false
    if (!end.isAfter(start)) return false

    val dayStart = date.atStartOfDay(displayZone).toInstant()
    val dayEndExclusive = date.plusDays(1).atStartOfDay(displayZone).toInstant()
    return end.isAfter(dayStart) && start.isBefore(dayEndExclusive)
}

/**
 * Date-based Upcoming/Past filters keep an event visible while it is active.
 * Weekly series are evaluated over the next seven local dates so the next
 * weekly occurrence is included even when the original series began earlier.
 */
internal fun churchEventHasUpcomingOccurrence(
    event: ChurchEventDto,
    today: LocalDate,
    displayZone: ZoneId
): Boolean {
    val start = runCatching { Instant.parse(event.startsAt) }.getOrNull() ?: return true
    if (!start.atZone(displayZone).toLocalDate().isBefore(today)) return true
    return expandChurchEventOccurrences(
        events = listOf(event),
        windowStart = today,
        windowEnd = today.plusDays(6),
        displayZone = displayZone
    ).isNotEmpty()
}

internal fun churchEventIsPast(
    event: ChurchEventDto,
    today: LocalDate,
    displayZone: ZoneId
): Boolean {
    val start = runCatching { Instant.parse(event.startsAt) }.getOrNull() ?: return false
    if (!start.atZone(displayZone).toLocalDate().isBefore(today)) return false
    return expandChurchEventOccurrences(
        events = listOf(event),
        windowStart = today,
        windowEnd = today.plusDays(6),
        displayZone = displayZone
    ).isEmpty()
}
