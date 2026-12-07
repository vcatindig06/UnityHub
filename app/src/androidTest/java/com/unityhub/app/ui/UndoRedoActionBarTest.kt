package com.unityhub.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.unityhub.app.ui.components.UnityHubUndoRedoBar

@RunWith(AndroidJUnit4::class)
class UndoRedoActionBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun recentChangeBarExposesUndoAndRedoAndRunsTheSelectedAction() {
        var value = "new"
        val history = UndoRedoController()
        history.record(
            UndoRedoMutation(
                label = "Setlist order",
                undo = { value = "old" },
                redo = { value = "new" }
            )
        )

        composeRule.setContent {
            MaterialTheme {
                UnityHubUndoRedoBar(controller = history)
            }
        }

        composeRule.onNodeWithText("Recently changed: Setlist order").assertIsDisplayed()
        composeRule.onNodeWithText("Undo").assertIsDisplayed().assertIsEnabled().performClick()
        composeRule.waitUntil(2_000) { value == "old" }
        assertTrue(history.canRedo)

        composeRule.onNodeWithText("Redo").assertIsDisplayed().assertIsEnabled().performClick()
        composeRule.waitUntil(2_000) { value == "new" }
        assertTrue(history.canUndo)
    }
}
