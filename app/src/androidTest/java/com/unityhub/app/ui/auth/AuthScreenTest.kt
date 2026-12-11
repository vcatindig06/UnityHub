package com.unityhub.app.ui.auth

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.fetchSemanticsNodes
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.assertTrue
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class AuthScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun signInOffersGoogleAndFacebookInsteadOfGithub() {
        composeRule.setContent {
            MaterialTheme {
                AuthScreen(onAuthenticated = {})
            }
        }

        composeRule.onNodeWithText("Continue with Google").assertIsDisplayed()
        composeRule.onNodeWithText("Continue with Facebook").assertIsDisplayed()
        composeRule.onNodeWithText("Create an account").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText("GitHub").fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun signupUsesShortTeamRoleLabelAndRemovesTheExtraRoleGuide() {
        composeRule.setContent {
            MaterialTheme {
                AuthScreen(onAuthenticated = {})
            }
        }

        composeRule.onNodeWithText("Create an account").performClick()
        composeRule.onNodeWithText("Team Role").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText("Your intended team role")
                .fetchSemanticsNodes()
                .isEmpty()
        )
        assertTrue(
            composeRule.onAllNodesWithText(
                "This is your requested role, not an automatic permission grant. A church administrator confirms your access. The person who creates a new workspace becomes its Administrator."
            ).fetchSemanticsNodes().isEmpty()
        )
    }
}
