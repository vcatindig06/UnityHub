package com.unityhub.app.data

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

internal data class AvailabilityCommitmentWindow(
    val id: String,
    val type: String,
    val title: String,
    val startInclusive: Instant,
    val endExclusive: Instant? = null
)

internal data class AvailabilityConflict(
    val commitmentId: String,
    val title: String,
    val conflictSources: List<String>
)

/**
 * Cross-checks the signed-in member's own busy/unavailable blocks and active
 * leave against commitments. Leave reasons and private notes never enter labels.
 */
internal object CommunityAvailabilityInsights {
    private data class BlockingWindow(
        val startInclusive: Instant,
        val endExclusive: Instant,
        val label: String
    )

    fun findConflicts(
        commitments: Collection<AvailabilityCommitmentWindow>,
        availabilityBlocks: Collection<MemberAvailabilityBlockDto>,
        leaveRequests: Collection<MemberLeaveRequestDto>,
        userId: String
    ): List<AvailabilityConflict> {
        if (userId.isBlank() || commitments.isEmpty()) return emptyList()
        val validCommitments = commitments.filter {
            it.endExclusive == null || it.endExclusive.isAfter(it.startInclusive)
        }
        if (validCommitments.isEmpty()) return emptyList()

        val horizonStart = validCommitments.minOf { it.startInclusive }
        val horizonEnd = validCommitments.maxOf {
            it.endExclusive ?: it.startInclusive.plusSeconds(1)
        }

        val busyWindows = availabilityBlocks.asSequence()
            .filter { it.userId == userId && (it.status == "busy" || it.status == "unavailable") }
            .flatMap { block ->
                AvailabilityRecurrenceRules.occurrences(
                    startsAt = block.startsAt,
                    endsAt = block.endsAt,
                    timeZone = block.timeZone,
                    recurrenceRule = block.recurrenceRule,
                    windowStart = horizonStart,
                    windowEnd = horizonEnd
                ).asSequence().map { (start, end) ->
                    val label = block.title.trim().takeIf(String::isNotEmpty)
                        ?: block.status.replaceFirstChar(Char::uppercase)
                    BlockingWindow(start, end, label)
                }
            }
            .toList()

        val activeLeaveWindows = leaveRequests.asSequence()
            .filter { it.userId == userId && (it.status == "pending" || it.status == "approved") }
            .mapNotNull(::leaveWindow)
            .toList()

        val blockingWindows = busyWindows + activeLeaveWindows
        return validCommitments.mapNotNull { commitment ->
            val end = commitment.endExclusive
            val sources = blockingWindows.asSequence()
                .filter { block ->
                    if (end == null) {
                        !commitment.startInclusive.isBefore(block.startInclusive) &&
                            commitment.startInclusive.isBefore(block.endExclusive)
                    } else {
                        commitment.startInclusive.isBefore(block.endExclusive) &&
                            end.isAfter(block.startInclusive)
                    }
                }
                .map { it.label }
                .distinct()
                .toList()

            if (sources.isEmpty()) null else AvailabilityConflict(
                commitmentId = commitment.id,
                title = commitment.title,
                conflictSources = sources
            )
        }
    }

    private fun leaveWindow(request: MemberLeaveRequestDto): BlockingWindow? {
        val start = runCatching { Instant.parse(request.startsAt) }.getOrNull() ?: return null
        val end = runCatching { Instant.parse(request.endsAt) }.getOrNull() ?: return null
        if (!end.isAfter(start)) return null

        val adjusted = if (!request.isAllDay &&
            request.partialStartTime != null && request.partialEndTime != null
        ) {
            runCatching {
                val zone = ZoneId.of(request.timeZone)
                val firstDay = start.atZone(zone).toLocalDate()
                val lastDay = end.minusNanos(1).atZone(zone).toLocalDate()
                val adjustedStart = firstDay.atTime(LocalTime.parse(request.partialStartTime))
                    .atZone(zone).toInstant()
                val adjustedEnd = lastDay.atTime(LocalTime.parse(request.partialEndTime))
                    .atZone(zone).toInstant()
                if (adjustedEnd.isAfter(adjustedStart)) adjustedStart to adjustedEnd else start to end
            }.getOrDefault(start to end)
        } else {
            start to end
        }

        return BlockingWindow(
            adjusted.first,
            adjusted.second,
            request.status.replaceFirstChar(Char::uppercase) + " leave"
        )
    }
}
