package com.unityhub.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.unityhub.app.ui.components.CommunityFullScreenEditor

@RunWith(AndroidJUnit4::class)
class CommunityFullScreenEditorTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun editorKeepsActionsAvailableWhileFormScrolls() {
        var confirmed = 0
        var dismissed = 0

        composeRule.setContent {
            MaterialTheme {
                CommunityFullScreenEditor(
                    title = "Create event",
                    subtitle = "New events are saved as drafts.",
                    confirmLabel = "Save draft",
                    confirmEnabled = true,
                    dismissEnabled = true,
                    onDismiss = { dismissed += 1 },
                    onConfirm = { confirmed += 1 }
                ) {
                    repeat(24) { index ->
                        Text("Event field $index")
                    }
                    Text("Final event field")
                }
            }
        }

        composeRule.onNodeWithText("Create event").assertIsDisplayed()
        composeRule.onNodeWithText("Final event field")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Save draft").assertIsDisplayed().performClick()

        composeRule.runOnIdle {
            assertEquals("The sticky primary action must invoke its callback.", 1, confirmed)
        }
    }

    @Test
    fun editorCloseActionInvokesDismissCallback() {
        var dismissed = 0

        composeRule.setContent {
            MaterialTheme {
                CommunityFullScreenEditor(
                    title = "Edit event",
                    subtitle = "Update event details.",
                    confirmLabel = "Save changes",
                    confirmEnabled = false,
                    dismissEnabled = true,
                    onDismiss = { dismissed += 1 },
                    onConfirm = {}
                ) {
                    Text("Event title")
                }
            }
        }

        composeRule.onNodeWithText("Close").assertIsDisplayed().performClick()
        composeRule.runOnIdle {
            assertEquals(1, dismissed)
        }
    }
}
