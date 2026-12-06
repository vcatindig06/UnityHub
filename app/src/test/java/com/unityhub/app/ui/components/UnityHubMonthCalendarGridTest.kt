package com.unityhub.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class UnityHubMonthCalendarGridTest {
    @Test
    fun monthGridAlwaysContainsSixMondayFirstWeeks() {
        val dates = unityHubMonthGridDates(YearMonth.of(2026, 1))

        assertEquals(42, dates.size)
        assertEquals(LocalDate.of(2025, 12, 29), dates.first())
        assertEquals(LocalDate.of(2026, 2, 8), dates.last())
        assertTrue(
            dates.chunked(7).all { week ->
                week.first().dayOfWeek == DayOfWeek.MONDAY &&
                    week.last().dayOfWeek == DayOfWeek.SUNDAY
            }
        )
        assertEquals(6, dates.chunked(7).size)
    }

    @Test
    fun leapFebruaryGridIncludesFebruaryTwentyNinth() {
        val dates = unityHubMonthGridDates(YearMonth.of(2024, 2))

        assertEquals(42, dates.size)
        assertTrue(LocalDate.of(2024, 2, 29) in dates)
        assertEquals(DayOfWeek.MONDAY, dates.first().dayOfWeek)
        assertEquals(DayOfWeek.SUNDAY, dates.last().dayOfWeek)
    }

    @Test
    fun monthGridHasNoDuplicateDates() {
        val dates = unityHubMonthGridDates(YearMonth.of(2026, 10))

        assertEquals(42, dates.distinct().size)
    }
}
