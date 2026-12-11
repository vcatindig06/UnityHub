package com.unityhub.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MyChurchContentEditorsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun contactEditorKeepsCloseAndSaveVisibleAcrossLongFormAndReturnsEditedForm() {
        var form by mutableStateOf(
            ChurchContactEditorForm(
                fullName = "Jordan Lee",
                roleLabel = "Pastoral care",
                contactType = "email",
                contactValue = "care@example.org"
            )
        )
        var saved: ChurchContactEditorForm? = null
        var dismissed = 0

        composeRule.setContent {
            MaterialTheme {
                ChurchContactEditor(
                    form = form,
                    editing = true,
                    saving = false,
                    errorMessage = "",
                    onFormChange = { form = it },
                    onDismiss = { dismissed++ },
                    onSave = { saved = it }
                )
            }
        }

        composeRule.onNodeWithText("Edit church contact").assertIsDisplayed()
        composeRule.onNodeWithText("Contact person").assertIsDisplayed()
        composeRule.onNodeWithText("Leaders only").performClick()
        composeRule.onNodeWithText("Phone").performClick()
        composeRule.onNodeWithText("Phone number").assertIsDisplayed()
        composeRule.onNodeWithText("Visibility").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Close").assertIsDisplayed()
        composeRule.onNodeWithText("Save contact").assertIsDisplayed().performClick()

        composeRule.runOnIdle {
            assertEquals("phone", saved?.contactType)
            assertEquals("leaders", saved?.visibility)
            assertEquals(0, dismissed)
        }

        composeRule.onNodeWithText("Close").performClick()
        composeRule.runOnIdle {
            assertEquals(1, dismissed)
        }
    }

    @Test
    fun contactEditorDisablesActionsWhileSavingAndShowsWriteFailure() {
        composeRule.setContent {
            MaterialTheme {
                ChurchContactEditor(
                    form = ChurchContactEditorForm(
                        fullName = "Jordan Lee",
                        contactValue = "care@example.org"
                    ),
                    editing = false,
                    saving = true,
                    errorMessage = "The church contact was not saved.",
                    onFormChange = {},
                    onDismiss = {},
                    onSave = {}
                )
            }
        }

        composeRule.onNodeWithText("The church contact was not saved.")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Close").assertIsNotEnabled()
        composeRule.onNodeWithText("Saving…").assertIsNotEnabled()
    }

    @Test
    fun scheduleEditorUsesWeekdaySelectionAndKeepsSaveAvailableWhileScrolling() {
        var form by mutableStateOf(ChurchServiceScheduleEditorForm())
        var saved: ChurchServiceScheduleEditorForm? = null

        composeRule.setContent {
            MaterialTheme {
                ChurchServiceScheduleEditor(
                    form = form,
                    editing = false,
                    saving = false,
                    errorMessage = "",
                    onFormChange = { form = it },
                    onDismiss = {},
                    onSave = { saved = it }
                )
            }
        }

        composeRule.onNodeWithText("Add service schedule").assertIsDisplayed()
        composeRule.onNodeWithText("Thu").performClick()
        composeRule.onNodeWithText("Venue").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Save schedule").assertIsDisplayed().performClick()

        composeRule.runOnIdle {
            assertEquals(4, form.dayOfWeek)
            assertEquals(form, saved)
        }
    }

    @Test
    fun scheduleEditorRejectsReversedTimesAndInvalidTimezone() {
        composeRule.setContent {
            MaterialTheme {
                ChurchServiceScheduleEditor(
                    form = ChurchServiceScheduleEditorForm(
                        startTime = "10:00",
                        endTime = "09:00",
                        timeZone = "Asia/Manila"
                    ),
                    editing = true,
                    saving = false,
                    errorMessage = "Choose a valid service schedule.",
                    onFormChange = {},
                    onDismiss = {},
                    onSave = {}
                )
            }
        }

        composeRule.onNodeWithText("Choose a valid service schedule.")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Save schedule").assertIsNotEnabled()
        composeRule.onNodeWithText("Close").assertIsDisplayed()
    }
}
