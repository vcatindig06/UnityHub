package com.unityhub.app.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LeaveRequestImpactRulesTest {
    private val leaveStart = LocalDate.of(2026, 12, 10)
    private val leaveEnd = LocalDate.of(2026, 12, 12)

    @Test
    fun includesCommitmentsOnBothInclusiveBoundaryDates() {
        val result = LeaveRequestImpactRules.forRange(
            leaveStart,
            leaveEnd,
            listOf(
                candidate("before", starts = "2026-12-09"),
                candidate("start", starts = "2026-12-10"),
                candidate("end", starts = "2026-12-12"),
                candidate("after", starts = "2026-12-13")
            )
        )

        assertEquals(listOf("start", "end"), result.map { it.id })
    }

    @Test
    fun includesMultiDayCommitmentsThatOverlapEitherEdgeAndClampsDisplayDates() {
        val result = LeaveRequestImpactRules.forRange(
            leaveStart,
            leaveEnd,
            listOf(
                candidate("overlap-start", starts = "2026-12-08", ends = "2026-12-10"),
                candidate("inside", starts = "2026-12-11", ends = "2026-12-11"),
                candidate("overlap-end", starts = "2026-12-12", ends = "2026-12-14")
            )
        )

        assertEquals(3, result.size)
        assertEquals(leaveStart, result[0].startsOn)
        assertEquals(leaveStart, result[0].endsOnInclusive)
        assertEquals(leaveEnd, result[2].startsOn)
        assertEquals(leaveEnd, result[2].endsOnInclusive)
    }

    @Test
    fun keepsSeparateOccurrencesOfOneRecurringEventButRemovesDuplicateRows() {
        val result = LeaveRequestImpactRules.forRange(
            leaveStart,
            leaveEnd,
            listOf(
                candidate("event-1", type = "Event", title = "Weekly gathering", starts = "2026-12-10"),
                candidate("event-1", type = "Event", title = "Weekly gathering", starts = "2026-12-10"),
                candidate("event-1", type = "Event", title = "Weekly gathering", starts = "2026-12-12")
            )
        )

        assertEquals(2, result.size)
        assertEquals(listOf(leaveStart, leaveEnd), result.map { it.startsOn })
    }

    @Test
    fun ordersByDateAndThenTypeAndTitle() {
        val result = LeaveRequestImpactRules.forRange(
            leaveStart,
            leaveEnd,
            listOf(
                candidate("b", type = "Rehearsal", title = "Evening practice", starts = "2026-12-11"),
                candidate("c", type = "Event", title = "Community day", starts = "2026-12-10"),
                candidate("a", type = "Service", title = "Morning worship", starts = "2026-12-10")
            )
        )

        assertEquals(listOf("a", "c", "b"), result.map { it.id })
    }

    @Test
    fun ignoresInvalidCandidatesAndReversedLeaveRange() {
        val invalid = candidate(
            id = "invalid",
            starts = "2026-12-12",
            ends = "2026-12-10"
        )
        val result = LeaveRequestImpactRules.forRange(leaveStart, leaveEnd, listOf(invalid))
        val reversed = LeaveRequestImpactRules.forRange(leaveEnd, leaveStart, listOf(candidate("valid")))

        assertTrue(result.isEmpty())
        assertTrue(reversed.isEmpty())
    }

    @Test
    fun savedCommitmentIdsRestoreWithoutBlanksOrDuplicates() {
        assertEquals(
            setOf("service-1", "event-1"),
            LeaveRequestImpactRules.savedIdsForEditing(
                listOf("service-1", "", "event-1", "service-1", " ")
            )
        )
    }

    private fun candidate(
        id: String,
        type: String = "Service",
        title: String = "Sunday worship",
        starts: String = "2026-12-10",
        ends: String = starts,
        response: String = "Accepted"
    ) = LeaveRequestImpactCandidate(
        id = id,
        type = type,
        title = title,
        startsOn = LocalDate.parse(starts),
        endsOnInclusive = LocalDate.parse(ends),
        responseLabel = response
    )
}
