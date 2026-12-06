package com.unityhub.app.data

import java.time.LocalDate

internal data class LeaveRequestImpactCandidate(
    val id: String,
    val type: String,
    val title: String,
    val startsOn: LocalDate,
    val endsOnInclusive: LocalDate = startsOn,
    val responseLabel: String
)

internal data class LeaveRequestImpactItem(
    val id: String,
    val type: String,
    val title: String,
    val startsOn: LocalDate,
    val endsOnInclusive: LocalDate,
    val responseLabel: String
)

/**
 * Projects the signed-in member's already-visible commitments into a leave
 * request's inclusive local-date range. It deliberately performs no network
 * access and never infers another member's private availability or leave data.
 */
internal object LeaveRequestImpactRules {
    fun forRange(
        leaveStartsOn: LocalDate,
        leaveEndsOn: LocalDate,
        candidates: List<LeaveRequestImpactCandidate>
    ): List<LeaveRequestImpactItem> {
        if (leaveEndsOn.isBefore(leaveStartsOn)) return emptyList()

        return candidates.asSequence()
            .filter { candidate ->
                candidate.id.isNotBlank() &&
                    candidate.type.isNotBlank() &&
                    candidate.title.isNotBlank() &&
                    !candidate.endsOnInclusive.isBefore(candidate.startsOn) &&
                    !candidate.endsOnInclusive.isBefore(leaveStartsOn) &&
                    !candidate.startsOn.isAfter(leaveEndsOn)
            }
            .map { candidate ->
                LeaveRequestImpactItem(
                    id = candidate.id,
                    type = candidate.type,
                    title = candidate.title,
                    startsOn = maxOf(candidate.startsOn, leaveStartsOn),
                    endsOnInclusive = minOf(candidate.endsOnInclusive, leaveEndsOn),
                    responseLabel = candidate.responseLabel
                )
            }
            // One recurring event can have multiple occurrences in the same
            // leave range. Keep those distinct by occurrence start date.
            .distinctBy { it.id to it.startsOn }
            .sortedWith(
                compareBy<LeaveRequestImpactItem> { it.startsOn }
                    .thenBy { it.type }
                    .thenBy { it.title }
            )
            .toList()
    }

    fun savedIdsForEditing(savedIds: List<String>): Set<String> =
        savedIds.filter(String::isNotBlank).toSet()
}
