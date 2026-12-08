package com.unityhub.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class MyChurchProfileEditorTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun profileEditorGroupsFieldsAndKeepsSaveVisibleWhileScrolling() {
        var form by mutableStateOf(ChurchProfileForm())
        var saved: ChurchProfileForm? = null

        composeRule.setContent {
            MaterialTheme {
                ChurchProfileEditor(
                    form = form,
                    saving = false,
                    canSave = true,
                    errorMessage = "",
                    onFormChange = { form = it },
                    onDismiss = {},
                    onSave = { saved = it }
                )
            }
        }

        composeRule.onNodeWithText("Church profile").assertIsDisplayed()
        composeRule.onNodeWithText("Vision and mission")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Location and contact")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithText("Short description")
            .performScrollTo()
            .performClick()
            .performTextInput("A welcoming local church")

        composeRule.onNodeWithText("YouTube URL")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithText("Save changes")
            .assertIsDisplayed()
            .performClick()

        composeRule.runOnIdle {
            assertEquals("A welcoming local church", form.shortDescription)
            assertEquals(form, saved)
        }
    }

    @Test
    fun profileEditorShowsSaveFailureWithoutClosingTheForm() {
        var dismissed = 0

        composeRule.setContent {
            MaterialTheme {
                ChurchProfileEditor(
                    form = ChurchProfileForm(),
                    saving = false,
                    canSave = true,
                    errorMessage = "The church profile was not saved.",
                    onFormChange = {},
                    onDismiss = { dismissed += 1 },
                    onSave = {}
                )
            }
        }

        composeRule.onNodeWithText("The church profile was not saved.")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Close").assertIsDisplayed().performClick()

        composeRule.runOnIdle {
            assertEquals(1, dismissed)
        }
    }
}
