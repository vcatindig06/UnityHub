package com.unityhub.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Converts an inclusive local calendar expiry date into the exclusive instant
 * at the start of the following day. This keeps announcements visible through
 * the selected date and lets the existing RLS policy hide them afterward.
 */
internal object ChurchAnnouncementExpiryRules {
    fun expiresAtForDate(date: LocalDate, timeZone: ZoneId): Instant =
        date.plusDays(1).atStartOfDay(timeZone).toInstant()

    fun dateForExpiry(expiresAt: String?, timeZone: ZoneId): LocalDate? =
        expiresAt?.let { raw ->
            runCatching {
                Instant.parse(raw).minusNanos(1).atZone(timeZone).toLocalDate()
            }.getOrNull()
        }

    fun isExpired(expiresAt: String?, now: Instant): Boolean =
        expiresAt?.let { raw ->
            runCatching { !Instant.parse(raw).isAfter(now) }.getOrDefault(false)
        } ?: false
}
