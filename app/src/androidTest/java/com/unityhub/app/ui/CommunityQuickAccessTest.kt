package com.unityhub.app.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
class CommunityQuickAccessTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun quickAccessCardsShowCoreDestinationsAndOpenTheirCallbacks() {
        val openedDestinations = mutableListOf<String>()

        composeRule.setContent {
            MaterialTheme {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp)
                ) {
                    CommunityQuickAccessCard(
                        title = "My Church",
                        icon = Icons.Default.Home,
                        modifier = Modifier.weight(1f),
                        onClick = { openedDestinations += "church" }
                    )
                    CommunityQuickAccessCard(
                        title = "My Availability",
                        icon = Icons.Default.CalendarMonth,
                        modifier = Modifier.weight(1f),
                        onClick = { openedDestinations += "availability" }
                    )
                    CommunityQuickAccessCard(
                        title = "Events",
                        icon = Icons.Default.Event,
                        modifier = Modifier.weight(1f),
                        onClick = { openedDestinations += "events" }
                    )
                }
            }
        }

        composeRule.onNodeWithText("My Church").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("My Availability").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Events").assertIsDisplayed().performClick()

        composeRule.runOnIdle {
            assertEquals(
                listOf("church", "availability", "events"),
                openedDestinations
            )
        }
    }
}
