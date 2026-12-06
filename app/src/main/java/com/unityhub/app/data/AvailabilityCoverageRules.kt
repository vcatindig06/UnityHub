package com.unityhub.app.data

import java.time.LocalDate

/** One day's role-visible response coverage for a fixed member scope. */
internal data class AvailabilityCoverageDay(
    val date: LocalDate,
    val totalMembers: Int,
    val respondedMembers: Int,
    val noVisibleResponseMembers: Int,
    val availableMembers: Int,
    val busyMembers: Int,
    val unavailableMembers: Int,
    val tentativeMembers: Int
) {
    val responsePercent: Int
        get() = if (totalMembers == 0) 0 else (respondedMembers * 100f / totalMembers).toInt()
}

/** Aggregate member-days across the currently visible calendar window. */
internal data class AvailabilityCoverageRange(
    val days: List<AvailabilityCoverageDay>,
    val totalMemberDays: Int,
    val visibleResponseMemberDays: Int
) {
    val responsePercent: Int
        get() = if (totalMemberDays == 0) 0
        else (visibleResponseMemberDays * 100f / totalMemberDays).toInt()

    val noVisibleResponseMemberDays: Int
        get() = (totalMemberDays - visibleResponseMemberDays).coerceAtLeast(0)
}

/**
 * Produces privacy-aware coverage metrics from blocks already returned by the
 * caller's RLS-filtered query. Each member contributes at most one response per
 * date, regardless of the number of blocks. Unshared/private blocks are never
 * inferred; they remain counted only as "no visible response".
 */
internal object AvailabilityCoverageRules {
    fun summarize(
        blocksByDate: Map<LocalDate, List<MemberAvailabilityBlockDto>>,
        memberUserIds: Collection<String>,
        startDate: LocalDate,
        endDateExclusive: LocalDate
    ): AvailabilityCoverageRange {
        val members = memberUserIds.filter(String::isNotBlank).toSet()
        val spanDays = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDateExclusive)
        require(spanDays in 0L..62L) { "Availability coverage windows must be between 0 and 62 days." }

        val days = buildList {
            var date = startDate
            while (date.isBefore(endDateExclusive)) {
                val visibleBlocks = blocksByDate[date].orEmpty()
                    .filter { it.userId in members }

                fun membersWith(status: String) = visibleBlocks.asSequence()
                    .filter { it.status == status }
                    .map { it.userId }
                    .toSet()
                    .size

                val responded = visibleBlocks.asSequence()
                    .map { it.userId }
                    .toSet()
                    .size

                add(
                    AvailabilityCoverageDay(
                        date = date,
                        totalMembers = members.size,
                        respondedMembers = responded,
                        noVisibleResponseMembers = (members.size - responded).coerceAtLeast(0),
                        availableMembers = membersWith("available"),
                        busyMembers = membersWith("busy"),
                        unavailableMembers = membersWith("unavailable"),
                        tentativeMembers = membersWith("tentative")
                    )
                )
                date = date.plusDays(1)
            }
        }

        return AvailabilityCoverageRange(
            days = days,
            totalMemberDays = days.sumOf { it.totalMembers },
            visibleResponseMemberDays = days.sumOf { it.respondedMembers }
        )
    }
}
