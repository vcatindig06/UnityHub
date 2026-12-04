package com.unityhub.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class WorkspaceBottomNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun bottomNavigationStaysCompactAndLeavesWorkspaceContentVisible() {
        composeRule.setContent {
            MaterialTheme {
                var selectedTab = remember { mutableIntStateOf(0) }
                Scaffold(
                    modifier = Modifier.fillMaxSize().testTag("workspace-scaffold"),
                    topBar = {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("workspace-top-bar")
                        ) {
                            Text("Workspace")
                        }
                    },
                    bottomBar = {
                        WorkspaceBottomNavigationBar(
                            selectedTab = selectedTab.intValue,
                            onTabSelected = { selectedTab.intValue = it },
                            onPrimaryAction = {},
                            modifier = Modifier.testTag("workspace-bottom-navigation")
                        )
                    }
                ) { innerPadding ->
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .testTag("workspace-content")
                    ) {
                        Text("Dashboard content")
                    }
                }
            }
        }

        composeRule.onNodeWithText("Workspace").assertIsDisplayed()
        composeRule.onNodeWithText("Dashboard content").assertIsDisplayed()
        composeRule.onNodeWithText("Home").assertIsDisplayed()
        composeRule.onNodeWithText("Worship").assertIsDisplayed()
        composeRule.onNodeWithText("Studio").assertIsDisplayed()
        composeRule.onNodeWithText("Community").assertIsDisplayed()
        composeRule.onNodeWithText("Song").assertIsDisplayed()

        val rootBounds = composeRule.onNodeWithTag("workspace-scaffold")
            .fetchSemanticsNode().boundsInRoot
        val bottomBounds = composeRule.onNodeWithTag("workspace-bottom-navigation")
            .fetchSemanticsNode().boundsInRoot
        val tolerancePx = with(composeRule.density) { 2.dp.toPx() }
        // Material3 includes the Android navigation-bar inset in its measured
        // container. The visible NavigationBar is 80dp; allow up to 24dp for
        // the system gesture/navigation area while still guarding against a
        // Scaffold measurement regression that expands the bottom bar.
        val maxNavigationHeightPx = with(composeRule.density) { 112.dp.toPx() }

        assertTrue(
            "The workspace bottom navigation must stay compact, including system insets.",
            bottomBounds.height <= maxNavigationHeightPx
        )
        assertTrue(
            "The navigation bar must remain anchored to the bottom of the workspace.",
            bottomBounds.bottom >= rootBounds.bottom - tolerancePx
        )
    }

    @Test
    fun centerActionChangesFromSongToSetlistOnWorshipAndRemainsClickable() {
        var primaryActionCount = 0

        composeRule.setContent {
            MaterialTheme {
                val selectedTab = remember { mutableIntStateOf(0) }
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        WorkspaceBottomNavigationBar(
                            selectedTab = selectedTab.intValue,
                            onTabSelected = { selectedTab.intValue = it },
                            onPrimaryAction = { primaryActionCount += 1 }
                        )
                    }
                ) { innerPadding ->
                    Box(Modifier.fillMaxSize().padding(innerPadding))
                }
            }
        }

        composeRule.onNodeWithText("Song").assertIsDisplayed()
        composeRule.onNodeWithText("Worship").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Setlist").assertIsDisplayed()
        composeRule.onNodeWithText("Setlist").performClick()
        composeRule.runOnIdle {
            assertEquals("The central action should invoke its callback once.", 1, primaryActionCount)
        }
    }
}
