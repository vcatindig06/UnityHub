package com.unityhub.app.ui

import com.unityhub.app.data.ChurchServiceScheduleDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class HomeChurchSummaryRulesTest {
    private val now = Instant.parse("2026-12-08T08:00:00Z")

    @Test
    fun selectsTheClosestUpcomingWeeklyServiceInsteadOfTheFirstWeekdaySortedRow() {
        val schedules = listOf(
            schedule("monday", day = 1, start = "09:00:00"),
            schedule("tuesday-past", day = 2, start = "09:00:00"),
            schedule("thursday", day = 4, start = "18:00:00"),
            schedule("wednesday", day = 3, start = "17:00:00")
        )

        assertEquals(
            "wednesday",
            HomeDashboardRules.nextChurchService(schedules, now)?.id
        )
    }

    @Test
    fun selectsLaterTodayBeforeAnEarlierTimeOnTheFollowingDay() {
        val schedules = listOf(
            schedule("tomorrow-morning", day = 3, start = "08:00:00"),
            schedule("today-evening", day = 2, start = "20:00:00")
        )

        assertEquals(
            "today-evening",
            HomeDashboardRules.nextChurchService(schedules, now)?.id
        )
    }

    @Test
    fun comparesSchedulesAsInstantsAcrossTheirOwnTimeZones() {
        val schedules = listOf(
            schedule(
                id = "manila-wednesday",
                day = 3,
                start = "17:00:00",
                zone = "Asia/Manila"
            ),
            schedule(
                id = "new-york-tuesday",
                day = 2,
                start = "09:00:00",
                zone = "America/New_York"
            )
        )

        assertEquals(
            "new-york-tuesday",
            HomeDashboardRules.nextChurchService(schedules, now)?.id
        )
    }

    @Test
    fun aServiceStartingAtTheCurrentInstantMovesToItsNextWeeklyOccurrence() {
        val schedules = listOf(
            schedule("starting-now", day = 2, start = "16:00:00"),
            schedule("wednesday", day = 3, start = "17:00:00")
        )

        assertEquals(
            "wednesday",
            HomeDashboardRules.nextChurchService(schedules, now)?.id
        )
    }

    @Test
    fun ignoresInactiveAndMalformedSchedules() {
        val schedules = listOf(
            schedule("inactive", day = 2, start = "17:00:00", active = false),
            schedule("invalid-zone", day = 2, start = "17:00:00", zone = "Not/AZone"),
            schedule("invalid-time", day = 2, start = "not-a-time"),
            schedule("invalid-day", day = 0, start = "17:00:00")
        )

        assertNull(HomeDashboardRules.nextChurchService(schedules, now))
        assertEquals(
            "valid",
            HomeDashboardRules.nextChurchService(
                schedules + schedule("valid", day = 3, start = "17:00:00"),
                now
            )?.id
        )
    }

    private fun schedule(
        id: String,
        day: Int,
        start: String,
        zone: String = "Asia/Manila",
        active: Boolean = true
    ) = ChurchServiceScheduleDto(
        id = id,
        organizationId = "organization-1",
        title = id,
        serviceType = "Sunday service",
        dayOfWeek = day,
        startTime = start,
        endTime = "18:00:00",
        timeZone = zone,
        venue = "Main hall",
        isActive = active
    )
}
