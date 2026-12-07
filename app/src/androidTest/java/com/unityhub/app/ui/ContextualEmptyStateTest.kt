package com.unityhub.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.unityhub.app.ui.components.UnityHubEmptyState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ContextualEmptyStateTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyStateShowsAndInvokesItsSinglePrimaryAction() {
        var actionCount = 0

        composeRule.setContent {
            MaterialTheme {
                UnityHubEmptyState(
                    title = "No services planned",
                    description = "Create your first service to begin planning.",
                    actionLabel = "Create service",
                    centered = false,
                    onAction = { actionCount += 1 }
                )
            }
        }

        composeRule.onNodeWithText("No services planned").assertIsDisplayed()
        composeRule.onNodeWithText("Create service").assertIsDisplayed().performClick()

        composeRule.runOnIdle {
            assertEquals(1, actionCount)
        }
    }
}
