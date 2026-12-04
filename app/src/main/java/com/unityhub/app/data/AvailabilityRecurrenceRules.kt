package com.unityhub.app.data

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** Expands supported weekly RRULE blocks into bounded, timezone-aware occurrences. */
internal object AvailabilityRecurrenceRules {
    private const val MAX_SCAN_DAYS = 800

    fun occurrences(
        startsAt: String,
        endsAt: String,
        timeZone: String,
        recurrenceRule: String?,
        windowStart: Instant,
        windowEnd: Instant
    ): List<Pair<Instant, Instant>> {
        val start = runCatching { Instant.parse(startsAt) }.getOrNull() ?: return emptyList()
        val end = runCatching { Instant.parse(endsAt) }.getOrNull() ?: return emptyList()
        if (!end.isAfter(start) || !windowEnd.isAfter(windowStart)) return emptyList()
        val rule = recurrenceRule?.takeIf(String::isNotBlank)
            ?: return listOf(start to end).filter { it.second.isAfter(windowStart) && it.first.isBefore(windowEnd) }
        val fields = rule.split(';').mapNotNull {
            val pair = it.split('=', limit = 2)
            if (pair.size == 2) pair[0].uppercase() to pair[1].uppercase() else null
        }.toMap()
        if (fields["FREQ"] != "WEEKLY") {
            return listOf(start to end).filter { it.second.isAfter(windowStart) && it.first.isBefore(windowEnd) }
        }
        val zone = runCatching { ZoneId.of(timeZone) }.getOrDefault(ZoneId.of("UTC"))
        val original = start.atZone(zone)
        val interval = fields["INTERVAL"]?.toIntOrNull()?.coerceIn(1, 52) ?: 1
        val days = fields["BYDAY"]?.split(',')?.mapNotNull(::parseDay)?.toSet()
            .orEmpty().ifEmpty { setOf(original.dayOfWeek) }
        val until = fields["UNTIL"]?.let(::parseUntil)
        val count = fields["COUNT"]?.toIntOrNull()?.coerceAtLeast(1)
        val originalDate = original.toLocalDate()
        val originalWeek = originalDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

        // Start near the requested window instead of walking from DTSTART. The
        // caller supplies a lookback large enough for an occurrence to overlap
        // the window; countOccurrencesBefore preserves COUNT across skipped dates.
        val first = maxOf(originalDate, windowStart.atZone(zone).toLocalDate().minusDays(1))
        val last = minOf(windowEnd.atZone(zone).toLocalDate().plusDays(1), until ?: LocalDate.MAX)
        val duration = Duration.between(start, end)
        val result = mutableListOf<Pair<Instant, Instant>>()
        var date = first
        var occurrence = if (count == null) {
            0L
        } else {
            countOccurrencesBefore(
                originalDate = originalDate,
                cutoffDate = first,
                originalWeek = originalWeek,
                days = days,
                interval = interval
            )
        }
        var scanned = 0
        while (!date.isAfter(last) && scanned < MAX_SCAN_DAYS) {
            scanned++
            val week = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val weekIndex = ChronoUnit.WEEKS.between(originalWeek, week)
            if (!date.isBefore(originalDate) && weekIndex >= 0 &&
                weekIndex % interval == 0L && date.dayOfWeek in days
            ) {
                val occurrenceStart = date.atTime(original.toLocalTime()).atZone(zone).toInstant()
                if (!occurrenceStart.isBefore(start)) {
                    occurrence++
                    if (count != null && occurrence > count.toLong()) break
                    val occurrenceEnd = occurrenceStart.plus(duration)
                    if (occurrenceEnd.isAfter(windowStart) && occurrenceStart.isBefore(windowEnd)) {
                        result += occurrenceStart to occurrenceEnd
                    }
                }
            }
            date = date.plusDays(1)
        }
        return result
    }

    /**
     * Counts RRULE instances strictly before [cutoffDate] without iterating
     * through the entire history of the series. This keeps COUNT accurate when
     * a calendar loads a window years after DTSTART.
     */
    private fun countOccurrencesBefore(
        originalDate: LocalDate,
        cutoffDate: LocalDate,
        originalWeek: LocalDate,
        days: Set<DayOfWeek>,
        interval: Int
    ): Long {
        if (!cutoffDate.isAfter(originalDate)) return 0L

        val cutoffWeek = cutoffDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weekIndex = ChronoUnit.WEEKS.between(originalWeek, cutoffWeek)
        if (weekIndex < 0L) return 0L

        // Count all active weeks before the cutoff week, then remove BYDAY
        // values earlier than DTSTART in the first (possibly partial) week.
        val activePriorWeeks = (weekIndex + interval - 1L) / interval
        var total = activePriorWeeks * days.size.toLong()
        if (activePriorWeeks > 0L) {
            val beforeStart = days.count { day ->
                originalWeek.plusDays((day.value - DayOfWeek.MONDAY.value).toLong())
                    .isBefore(originalDate)
            }
            total -= beforeStart.toLong()
        }

        // Count qualifying instances earlier than the cutoff date in its week.
        if (weekIndex % interval.toLong() == 0L) {
            total += days.count { day ->
                val candidate = cutoffWeek.plusDays((day.value - DayOfWeek.MONDAY.value).toLong())
                !candidate.isBefore(originalDate) && candidate.isBefore(cutoffDate)
            }.toLong()
        }
        return total.coerceAtLeast(0L)
    }

    private fun parseDay(value: String): DayOfWeek? = when (value) {
        "MO" -> DayOfWeek.MONDAY
        "TU" -> DayOfWeek.TUESDAY
        "WE" -> DayOfWeek.WEDNESDAY
        "TH" -> DayOfWeek.THURSDAY
        "FR" -> DayOfWeek.FRIDAY
        "SA" -> DayOfWeek.SATURDAY
        "SU" -> DayOfWeek.SUNDAY
        else -> null
    }

    private fun parseUntil(value: String): LocalDate? = runCatching {
        if (value.length == 8) LocalDate.parse(value, java.time.format.DateTimeFormatter.BASIC_ISO_DATE)
        else Instant.parse(value).atZone(ZoneId.of("UTC")).toLocalDate()
    }.getOrNull()
}
