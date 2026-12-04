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
        val originalWeek = original.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val first = maxOf(original.toLocalDate(), windowStart.atZone(zone).toLocalDate().minusDays(1))
        val last = minOf(windowEnd.atZone(zone).toLocalDate().plusDays(1), until ?: LocalDate.MAX)
        val duration = Duration.between(start, end)
        val result = mutableListOf<Pair<Instant, Instant>>()
        var date = first
        var occurrence = 0
        var scanned = 0
        while (!date.isAfter(last) && scanned < 740) {
            scanned++
            val week = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val weekIndex = ChronoUnit.WEEKS.between(originalWeek, week)
            if (!date.isBefore(original.toLocalDate()) && weekIndex >= 0 &&
                weekIndex % interval == 0L && date.dayOfWeek in days) {
                val occurrenceStart = date.atTime(original.toLocalTime()).atZone(zone).toInstant()
                if (!occurrenceStart.isBefore(start)) {
                    occurrence++
                    if (count != null && occurrence > count) break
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
