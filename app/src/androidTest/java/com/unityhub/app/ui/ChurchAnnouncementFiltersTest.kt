package com.unityhub.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChurchAnnouncementFiltersTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun leadersCanSelectPublicationAndReadStateFilters() {
        var publicationFilter = "all"
        var readFilter = "all"

        composeRule.setContent {
            MaterialTheme {
                ChurchAnnouncementFilters(
                    canManage = true,
                    readStateAvailable = true,
                    publicationFilter = publicationFilter,
                    onPublicationFilterChange = { publicationFilter = it },
                    readFilter = readFilter,
                    onReadFilterChange = { readFilter = it }
                )
            }
        }

        composeRule.onNodeWithText("Drafts").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Unread").assertIsDisplayed().performClick()

        composeRule.runOnIdle {
            assertEquals("draft", publicationFilter)
            assertEquals("unread", readFilter)
        }
    }

    @Test
    fun regularMembersOnlySeePersonalReadFilters() {
        composeRule.setContent {
            MaterialTheme {
                ChurchAnnouncementFilters(
                    canManage = false,
                    readStateAvailable = true,
                    publicationFilter = "all",
                    onPublicationFilterChange = {},
                    readFilter = "all",
                    onReadFilterChange = {}
                )
            }
        }

        composeRule.onNodeWithText("Unread").assertIsDisplayed()
        composeRule.onNodeWithText("Read").assertIsDisplayed()
        composeRule.runOnIdle {
            assertEquals(
                0,
                composeRule.onAllNodesWithText("Drafts").fetchSemanticsNodes().size
            )
            assertEquals(
                0,
                composeRule.onAllNodesWithText("Archived").fetchSemanticsNodes().size
            )
        }
    }

    @Test
    fun readFiltersAreHiddenWhenPersonalReadStateCannotBeLoaded() {
        composeRule.setContent {
            MaterialTheme {
                ChurchAnnouncementFilters(
                    canManage = true,
                    readStateAvailable = false,
                    publicationFilter = "all",
                    onPublicationFilterChange = {},
                    readFilter = "all",
                    onReadFilterChange = {}
                )
            }
        }

        composeRule.onNodeWithText("Drafts").assertIsDisplayed()
        composeRule.runOnIdle {
            assertEquals(
                0,
                composeRule.onAllNodesWithText("Unread").fetchSemanticsNodes().size
            )
        }
    }
}
