package com.unityhub.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class ChurchExternalActionRowTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun actionRowExposesValueAndAccessibleActionAndHandlesTap() {
        var taps = 0

        composeRule.setContent {
            MaterialTheme {
                ChurchExternalActionRow(
                    value = "Main Street, Makati",
                    actionLabel = "Directions",
                    onClick = { taps += 1 }
                )
            }
        }

        composeRule.onNodeWithText("Main Street, Makati").assertIsDisplayed()
        composeRule.onNodeWithText("Directions").assertIsDisplayed().performClick()

        composeRule.runOnIdle {
            assertEquals(1, taps)
        }
    }

    @Test
    fun invalidActionCanRemainVisibleWithoutBecomingClickable() {
        composeRule.setContent {
            MaterialTheme {
                ChurchExternalActionRow(
                    value = "not-a-valid-link",
                    actionLabel = null,
                    onClick = null
                )
            }
        }

        composeRule.onNodeWithText("not-a-valid-link").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Open link").fetchSemanticsNodes().isEmpty())
    }
}
