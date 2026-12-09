package com.unityhub.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChurchEventDateRangeFilterTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun dateControlsExposeStartEndAndClearActions() {
        var startClicks = 0
        var endClicks = 0
        var clearClicks = 0

        composeRule.setContent {
            MaterialTheme {
                ChurchEventDateRangeFilterControls(
                    startLabel = "From · Dec 8, 2026",
                    endLabel = "Through · Dec 12, 2026",
                    hasRange = true,
                    onPickStart = { startClicks++ },
                    onPickEnd = { endClicks++ },
                    onClear = { clearClicks++ }
                )
            }
        }

        composeRule.onNodeWithText("Date range").assertIsDisplayed()
        composeRule.onNodeWithText("From · Dec 8, 2026").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Through · Dec 12, 2026").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Clear dates").assertIsDisplayed().performClick()

        assertEquals(1, startClicks)
        assertEquals(1, endClicks)
        assertEquals(1, clearClicks)
    }

    @Test
    fun clearActionIsHiddenWhenNoDateRangeIsSelected() {
        composeRule.setContent {
            MaterialTheme {
                ChurchEventDateRangeFilterControls(
                    startLabel = "From · Select date",
                    endLabel = "Through · Select date",
                    hasRange = false,
                    onPickStart = {},
                    onPickEnd = {},
                    onClear = {}
                )
            }
        }

        composeRule.onNodeWithText("From · Select date").assertIsDisplayed()
        composeRule.onNodeWithText("Through · Select date").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("Clear dates").fetchSemanticsNodes().size)
    }
}
