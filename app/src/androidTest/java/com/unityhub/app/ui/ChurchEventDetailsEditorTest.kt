package com.unityhub.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.test.onAllNodesWithText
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
class ChurchEventDetailsEditorTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun detailsKeepTitleAndFooterActionsAvailableWhileContentScrolls() {
        var closeCount = 0
        var editCount = 0

        composeRule.setContent {
            MaterialTheme {
                ChurchEventDetailsEditor(
                    title = "Community Worship Night",
                    subtitle = "Church event · Published",
                    canEdit = true,
                    saving = false,
                    onClose = { closeCount++ },
                    onEdit = { editCount++ }
                ) {
                    repeat(24) { index ->
                        Text("Attendee $index")
                    }
                    Text("Final reminder section")
                }
            }
        }

        composeRule.onNodeWithText("Community Worship Night").assertIsDisplayed()
        composeRule.onNodeWithText("Final reminder section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Close").assertIsDisplayed()
        composeRule.onNodeWithText("Edit event").assertIsDisplayed().performClick()

        composeRule.runOnIdle {
            assertEquals(1, editCount)
            assertEquals(0, closeCount)
        }

        composeRule.onNodeWithText("Close").performClick()
        composeRule.runOnIdle {
            assertEquals(1, closeCount)
        }
    }

    @Test
    fun membersDoNotSeeEventManagementAction() {
        composeRule.setContent {
            MaterialTheme {
                ChurchEventDetailsEditor(
                    title = "Member event",
                    subtitle = "Event details",
                    canEdit = false,
                    saving = false,
                    onClose = {},
                    onEdit = {}
                ) {
                    Text("Event information")
                }
            }
        }

        composeRule.onNodeWithText("Member event").assertIsDisplayed()
        composeRule.onNodeWithText("Close").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("Edit event").fetchSemanticsNodes().size)
    }

    @Test
    fun detailDismissalIsDisabledWhileAnActionIsSaving() {
        composeRule.setContent {
            MaterialTheme {
                ChurchEventDetailsEditor(
                    title = "Saving event response",
                    subtitle = "Event details",
                    canEdit = true,
                    saving = true,
                    onClose = {},
                    onEdit = {}
                ) {
                    Text("Saving response")
                }
            }
        }

        composeRule.onNodeWithText("Close").assertIsNotEnabled()
        composeRule.onNodeWithText("Edit event").assertIsNotEnabled()
    }
}
