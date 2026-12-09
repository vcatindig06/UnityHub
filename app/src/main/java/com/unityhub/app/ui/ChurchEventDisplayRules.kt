package com.unityhub.app.ui

import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Formats both event boundaries in the event's own IANA timezone.
 *
 * The event timezone is the source of truth; device timezone must not be used
 * for the wall-clock display because members can be in different locales.
 * Unknown legacy timezone identifiers fall back to UTC; malformed or reversed
 * timestamps are shown as unavailable rather than displaying misleading data.
 */
internal fun formatChurchEventDateRange(
    startsAt: String,
    endsAt: String,
    timeZone: String
): String {
    val eventZone = runCatching { ZoneId.of(timeZone) }.getOrDefault(ZoneOffset.UTC)
    return runCatching {
        val start = Instant.parse(startsAt).atZone(eventZone)
        val end = Instant.parse(endsAt).atZone(eventZone)
        require(end.isAfter(start)) { "Event end must be after its start." }

        val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
        val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
        val startDate = start.format(dateFormatter)
        val endDate = end.format(dateFormatter)
        val startTime = start.format(timeFormatter)
        val endTime = end.format(timeFormatter)

        val range = if (start.toLocalDate() == end.toLocalDate()) {
            "$startDate · $startTime – $endTime"
        } else {
            "$startDate · $startTime – $endDate · $endTime"
        }
        val zoneLabel = if (eventZone == ZoneOffset.UTC) "UTC" else eventZone.id
        "$range · $zoneLabel"
    }.getOrDefault("Schedule unavailable")
}
