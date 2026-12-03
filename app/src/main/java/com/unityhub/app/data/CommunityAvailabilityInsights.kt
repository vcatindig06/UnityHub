package com.unityhub.app.data

import java.time.Instant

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
 * Cross-checks only the signed-in member's own busy/unavailable blocks and
 * active leave requests against commitments that member has accepted or owns.
 *
 * Leave reasons, member notes, handoff notes, and reviewer notes are never
 * included in conflict labels.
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
        if (userId.isBlank()) return emptyList()

        val busyWindows = availabilityBlocks.asSequence()
            .filter { it.userId == userId }
            .filter { it.status == "busy" || it.status == "unavailable" }
            .mapNotNull { block ->
                val start = runCatching { Instant.parse(block.startsAt) }.getOrNull()
                    ?: return@mapNotNull null
                val end = runCatching { Instant.parse(block.endsAt) }.getOrNull()
                    ?: return@mapNotNull null
                if (!end.isAfter(start)) return@mapNotNull null
                val label = block.title.trim().takeIf(String::isNotEmpty)
                    ?: block.status.replaceFirstChar(Char::uppercase)
                BlockingWindow(start, end, label)
            }
            .toList()

        val activeLeaveWindows = leaveRequests.asSequence()
            .filter { it.userId == userId }
            .filter { it.status == "pending" || it.status == "approved" }
            .mapNotNull { request ->
                val start = runCatching { Instant.parse(request.startsAt) }.getOrNull()
                    ?: return@mapNotNull null
                val end = runCatching { Instant.parse(request.endsAt) }.getOrNull()
                    ?: return@mapNotNull null
                if (!end.isAfter(start)) return@mapNotNull null
                BlockingWindow(
                    startInclusive = start,
                    endExclusive = end,
                    label = request.status.replaceFirstChar(Char::uppercase) + " leave"
                )
            }
            .toList()

        val blockingWindows = busyWindows + activeLeaveWindows
        return commitments.mapNotNull { commitment ->
            val end = commitment.endExclusive
            if (end != null && !end.isAfter(commitment.startInclusive)) {
                return@mapNotNull null
            }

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
}
