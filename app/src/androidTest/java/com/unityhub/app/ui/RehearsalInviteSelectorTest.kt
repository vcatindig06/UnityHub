package com.unityhub.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.unityhub.app.data.ServiceMemberOption
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RehearsalInviteSelectorTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun searchesByRoleAndBulkSelectionOnlyChangesVisibleMembers() {
        val members = listOf(
            ServiceMemberOption("member-alex", "user-alex", "Alex Rivera", "instrumentalist"),
            ServiceMemberOption("member-bea", "user-bea", "Bea Cruz", "singer"),
            ServiceMemberOption("member-casey", "user-casey", "Casey Lee", "instrumentalist")
        )
        var selectedIds by mutableStateOf(setOf("member-bea"))

        composeRule.setContent {
            var query by remember { mutableStateOf("") }
            MaterialTheme {
                RehearsalMemberInviteSelector(
                    members = members,
                    selectedMemberIds = selectedIds,
                    query = query,
                    enabled = true,
                    onQueryChange = { query = it },
                    onSelectedMemberIdsChange = { selectedIds = it }
                )
            }
        }

        composeRule.onNodeWithText("3 of 3 members").assertIsDisplayed()
        composeRule.onNodeWithText("Select shown").performClick()
        composeRule.runOnIdle {
            assertEquals(setOf("member-alex", "member-bea", "member-casey"), selectedIds)
        }

        composeRule.onNodeWithTag("rehearsal-member-search").performTextInput("singer")
        composeRule.onNodeWithText("1 of 3 members").assertIsDisplayed()
        composeRule.onNodeWithText("Bea Cruz").assertIsDisplayed()
        composeRule.onNodeWithText("Clear shown").performClick()
        composeRule.onNodeWithText("Select shown").assertIsDisplayed()

        composeRule.runOnIdle {
            assertEquals(
                "Clearing the visible singer must not affect selected members hidden by the search.",
                setOf("member-alex", "member-casey"),
                selectedIds
            )
        }
    }

    @Test
    fun unmatchedSearchShowsEmptyStateWithoutClearingExistingSelection() {
        val members = listOf(
            ServiceMemberOption("member-alex", "user-alex", "Alex Rivera", "instrumentalist")
        )
        var selectedIds by mutableStateOf(setOf("member-alex"))

        composeRule.setContent {
            var query by remember { mutableStateOf("not-a-member") }
            MaterialTheme {
                RehearsalMemberInviteSelector(
                    members = members,
                    selectedMemberIds = selectedIds,
                    query = query,
                    enabled = true,
                    onQueryChange = { query = it },
                    onSelectedMemberIdsChange = { selectedIds = it }
                )
            }
        }

        composeRule.onNodeWithText("No members match this search.").assertIsDisplayed()
        composeRule.onNodeWithText("0 of 1 members").assertIsDisplayed()
        composeRule.runOnIdle {
            assertEquals(setOf("member-alex"), selectedIds)
        }
    }
}
