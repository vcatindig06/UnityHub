package com.unityhub.app.ui

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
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
        "$range · ${formatChurchEventTimeZoneLabel(timeZone)}"
    }.getOrDefault("Schedule unavailable")
}


/**
 * Local date/time fields used by the event editor, resolved in the event's
 * persisted timezone rather than the viewing device timezone.
 */
internal data class ChurchEventEditorSchedule(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val startTime: String,
    val endTime: String,
    val timeZoneId: String
)

internal fun churchEventEditorSchedule(
    startsAt: String,
    endsAt: String,
    timeZone: String
): ChurchEventEditorSchedule? {
    val eventZone = runCatching { ZoneId.of(timeZone) }.getOrDefault(ZoneOffset.UTC)
    return runCatching {
        val start = Instant.parse(startsAt).atZone(eventZone)
        val end = Instant.parse(endsAt).atZone(eventZone)
        require(end.isAfter(start)) { "Event end must be after its start." }
        val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
        ChurchEventEditorSchedule(
            startDate = start.toLocalDate(),
            endDate = end.toLocalDate(),
            startTime = start.toLocalTime().format(timeFormatter),
            endTime = end.toLocalTime().format(timeFormatter),
            timeZoneId = eventZone.id
        )
    }.getOrNull()
}

/** Convert the editor's local wall-clock value back to an instant in its event timezone. */
internal fun churchEventEditorInstant(
    date: LocalDate,
    time: String,
    timeZone: String,
    originalInstant: String? = null
): String {
    val eventZone = runCatching { ZoneId.of(timeZone) }.getOrDefault(ZoneOffset.UTC)
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    val original = originalInstant?.let { value ->
        runCatching { Instant.parse(value).atZone(eventZone) }.getOrNull()
    }
    if (original != null &&
        original.toLocalDate() == date &&
        original.toLocalTime().format(timeFormatter) == time
    ) {
        // Keep the original offset during a DST overlap (and retain seconds)
        // when the member has not changed this boundary's wall-clock value.
        return original.toInstant().toString()
    }

    val localDateTime = date.atTime(LocalTime.parse(time))
    val validOffsets = eventZone.rules.getValidOffsets(localDateTime)
    require(validOffsets.isNotEmpty()) {
        "That local time does not exist in ${formatChurchEventTimeZoneLabel(timeZone)} because of a daylight-saving transition. Choose another time."
    }
    // In a repeated autumn hour, retain the event's prior offset when it is
    // still valid. For new schedules use the first (earlier) valid offset.
    val preferredOffset = original?.offset?.takeIf { it in validOffsets }
    val selectedOffset = preferredOffset ?: validOffsets.first()
    return localDateTime.atOffset(selectedOffset).toInstant().toString()
}

/** Uses the same safe timezone label for event display and the event editor. */
internal fun formatChurchEventTimeZoneLabel(timeZone: String): String {
    val eventZone = runCatching { ZoneId.of(timeZone) }.getOrDefault(ZoneOffset.UTC)
    return if (eventZone == ZoneOffset.UTC) "UTC" else eventZone.id
}
