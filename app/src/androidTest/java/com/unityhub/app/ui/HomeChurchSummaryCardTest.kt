package com.unityhub.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class HomeChurchSummaryCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun organizationNameRemainsVisibleWhenOptionalProfileFieldsAreBlank() {
        var openedDetails = 0

        composeRule.setContent {
            MaterialTheme {
                HomeChurchSummaryCard(
                    organizationName = "Grace Community Church",
                    shortDescription = "   ",
                    upcomingServiceLabel = null,
                    onOpenChurch = { openedDetails += 1 }
                )
            }
        }

        composeRule.onNodeWithText("My Church").assertIsDisplayed()
        composeRule.onNodeWithText("Grace Community Church").assertIsDisplayed()
        composeRule.onNodeWithText("Details").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("Next regular service").fetchSemanticsNodes().size)

        composeRule.onNodeWithText("Details").performClick()
        composeRule.runOnIdle {
            assertEquals(1, openedDetails)
        }
    }

    @Test
    fun configuredDescriptionAndNextServiceAreShownWithoutDuplicatingActions() {
        composeRule.setContent {
            MaterialTheme {
                HomeChurchSummaryCard(
                    organizationName = "Grace Community Church",
                    shortDescription = "A welcoming local church.",
                    upcomingServiceLabel = "Next regular service · Wednesday · 06:00 PM · Asia/Manila",
                    onOpenChurch = {}
                )
            }
        }

        composeRule.onNodeWithText("Grace Community Church").assertIsDisplayed()
        composeRule.onNodeWithText("A welcoming local church.").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Next regular service · Wednesday · 06:00 PM · Asia/Manila"
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Details").assertIsDisplayed()
    }
}
