package com.unityhub.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.unityhub.app.ui.components.UnityHubSegmentedControl

@RunWith(AndroidJUnit4::class)
class UnityHubSegmentedControlTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun selectingSegmentUpdatesSelectionAndExposesRadioSemantics() {
        var selectedOption by mutableStateOf("Songs & setlists")

        composeRule.setContent {
            MaterialTheme {
                UnityHubSegmentedControl(
                    options = listOf("Songs & setlists", "Services"),
                    selectedOption = selectedOption,
                    onOptionSelected = { selectedOption = it }
                )
            }
        }

        composeRule.onNodeWithText("Songs & setlists")
            .assertIsDisplayed()
            .assertIsSelected()

        composeRule.onNodeWithText("Services")
            .assertIsDisplayed()
            .performClick()
            .assertIsSelected()

        composeRule.onNodeWithText("Songs & setlists")
            .assertIsNotSelected()

        composeRule.runOnIdle {
            assertEquals("Services", selectedOption)
        }
    }
}
