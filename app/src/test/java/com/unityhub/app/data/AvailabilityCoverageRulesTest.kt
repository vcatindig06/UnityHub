package com.unityhub.app.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AvailabilityCoverageRulesTest {
    @Test
    fun coverageCountsEachVisibleMemberOncePerDayAcrossMultipleBlocks() {
        val date = LocalDate.parse("2026-12-07")
        val summary = AvailabilityCoverageRules.summarize(
            blocksByDate = mapOf(
                date to listOf(
                    block("a1", "member-a", "available"),
                    block("a2", "member-a", "available"),
                    block("a3", "member-a", "busy"),
                    block("b1", "member-b", "unavailable")
                )
            ),
            memberUserIds = listOf("member-a", "member-b", "member-c"),
            startDate = date,
            endDateExclusive = date.plusDays(1)
        )

        val day = summary.days.single()
        assertEquals(3, day.totalMembers)
        assertEquals(2, day.respondedMembers)
        assertEquals(1, day.noVisibleResponseMembers)
        assertEquals(1, day.availableMembers)
        assertEquals(1, day.busyMembers)
        assertEquals(1, day.unavailableMembers)
        assertEquals(0, day.tentativeMembers)
        assertEquals(66, day.responsePercent)
        assertEquals(2, summary.visibleResponseMemberDays)
        assertEquals(3, summary.totalMemberDays)
    }

    @Test
    fun privateOrOtherwiseInvisibleBlocksAreNotInferredAsResponses() {
        val date = LocalDate.parse("2026-12-08")
        val summary = AvailabilityCoverageRules.summarize(
            blocksByDate = emptyMap(),
            memberUserIds = listOf("member-a", "member-b"),
            startDate = date,
            endDateExclusive = date.plusDays(1)
        )

        val day = summary.days.single()
        assertEquals(0, day.respondedMembers)
        assertEquals(2, day.noVisibleResponseMembers)
        assertEquals(0, day.responsePercent)
    }

    @Test
    fun memberAndMinistryScopeExcludesOtherMembersFromCoverageDenominator() {
        val date = LocalDate.parse("2026-12-09")
        val summary = AvailabilityCoverageRules.summarize(
            blocksByDate = mapOf(
                date to listOf(
                    block("a", "member-a", "available"),
                    block("b", "member-b", "busy")
                )
            ),
            memberUserIds = listOf("member-a"),
            startDate = date,
            endDateExclusive = date.plusDays(1)
        )

        assertEquals(1, summary.totalMemberDays)
        assertEquals(1, summary.visibleResponseMemberDays)
        assertEquals(100, summary.responsePercent)
        assertEquals(0, summary.days.single().busyMembers)
    }

    @Test
    fun rangeSummaryIncludesEveryVisibleDateIncludingDaysWithoutResponses() {
        val start = LocalDate.parse("2026-12-10")
        val summary = AvailabilityCoverageRules.summarize(
            blocksByDate = mapOf(
                start to listOf(block("a", "member-a", "tentative")),
                start.plusDays(2) to listOf(block("b", "member-b", "available"))
            ),
            memberUserIds = listOf("member-a", "member-b"),
            startDate = start,
            endDateExclusive = start.plusDays(3)
        )

        assertEquals(3, summary.days.size)
        assertEquals(6, summary.totalMemberDays)
        assertEquals(2, summary.visibleResponseMemberDays)
        assertEquals(4, summary.noVisibleResponseMemberDays)
        assertEquals(33, summary.responsePercent)
        assertEquals(start.plusDays(1), summary.days[1].date)
        assertEquals(0, summary.days[1].respondedMembers)
    }

    @Test
    fun selectedDayCoverageCountsMembersNotBlocksAndSeparatesNoVisibleResponse() {
        val date = LocalDate.parse("2026-12-12")
        val summary = AvailabilityCoverageRules.summarize(
            blocksByDate = mapOf(
                date to listOf(
                    block("a1", "member-a", "available"),
                    block("a2", "member-a", "busy"),
                    block("b1", "member-b", "busy"),
                    block("c1", "member-c", "tentative")
                )
            ),
            memberUserIds = listOf("member-a", "member-a", "member-b", "member-c", "member-d"),
            startDate = date,
            endDateExclusive = date.plusDays(1)
        ).days.single()

        assertEquals(4, summary.totalMembers)
        assertEquals(3, summary.respondedMembers)
        assertEquals(1, summary.noVisibleResponseMembers)
        assertEquals(1, summary.availableMembers)
        assertEquals(2, summary.busyMembers)
        assertEquals(0, summary.unavailableMembers)
        assertEquals(1, summary.tentativeMembers)
    }

    @Test
    fun hiddenOrUnsharedAvailabilityIsNeverCountedAsUnavailable() {
        val date = LocalDate.parse("2026-12-13")
        val summary = AvailabilityCoverageRules.summarize(
            blocksByDate = mapOf(
                date to listOf(
                    block("a", "member-a", "available"),
                    block("b", "member-b", "unavailable")
                )
            ),
            memberUserIds = listOf("member-a", "member-b", "member-c", "member-d"),
            startDate = date,
            endDateExclusive = date.plusDays(1)
        ).days.single()

        assertEquals(2, summary.respondedMembers)
        assertEquals(2, summary.noVisibleResponseMembers)
        assertEquals(1, summary.unavailableMembers)
    }

    @Test
    fun invalidWindowsAreRejectedBeforeBuildingCoverage() {
        val date = LocalDate.parse("2026-12-11")
        val failure = runCatching {
            AvailabilityCoverageRules.summarize(
                blocksByDate = emptyMap(),
                memberUserIds = listOf("member-a"),
                startDate = date,
                endDateExclusive = date.plusDays(63)
            )
        }.exceptionOrNull()

        assertTrue(failure is IllegalArgumentException)
    }

    private fun block(
        id: String,
        userId: String,
        status: String
    ) = MemberAvailabilityBlockDto(
        id = id,
        organizationId = "org-1",
        userId = userId,
        title = "Availability",
        status = status,
        startsAt = "2026-12-07T09:00:00Z",
        endsAt = "2026-12-07T10:00:00Z",
        isAllDay = false,
        timeZone = "Asia/Manila",
        visibility = "leaders"
    )
}
