package com.unityhub.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MyChurchContentEditorRulesTest {
    @Test
    fun contactFormRequiresANameAndContactMethodWithinSchemaBounds() {
        assertFalse(ChurchContactEditorForm().canSave())
        assertFalse(
            ChurchContactEditorForm(
                fullName = "A",
                contactValue = "a@example.org"
            ).canSave()
        )
        assertFalse(
            ChurchContactEditorForm(
                fullName = "Jordan Lee",
                contactValue = "   "
            ).canSave()
        )
        assertTrue(
            ChurchContactEditorForm(
                fullName = "Jordan Lee",
                roleLabel = "Pastoral care",
                contactValue = "care@example.org"
            ).canSave()
        )
        assertTrue(
            ChurchContactEditorForm(
                fullName = "Jordan Lee",
                contactType = "phone",
                contactValue = "+63 900 000 0000",
                visibility = "leaders"
            ).canSave()
        )
    }

    @Test
    fun scheduleFormRequiresValidDayClockRangeAndIanaTimezone() {
        assertTrue(ChurchServiceScheduleEditorForm().canSave())
        assertFalse(ChurchServiceScheduleEditorForm(dayOfWeek = 0).canSave())
        assertFalse(ChurchServiceScheduleEditorForm(dayOfWeek = 8).canSave())
        assertFalse(
            ChurchServiceScheduleEditorForm(
                startTime = "10:00",
                endTime = "09:00"
            ).canSave()
        )
        assertFalse(
            ChurchServiceScheduleEditorForm(
                startTime = "9:00"
            ).canSave()
        )
        assertFalse(
            ChurchServiceScheduleEditorForm(timeZone = "Legacy/Unknown").canSave()
        )
    }

    @Test
    fun scheduleFormAllowsAnOptionalEndTimeAndOverwritesTheSelectedDay() {
        assertTrue(
            ChurchServiceScheduleEditorForm(
                dayOfWeek = 1,
                endTime = ""
            ).canSave()
        )
        assertTrue(
            ChurchServiceScheduleEditorForm(
                dayOfWeek = 4,
                startTime = "18:30",
                endTime = "20:00",
                timeZone = "Asia/Manila"
            ).canSave()
        )
    }
}
