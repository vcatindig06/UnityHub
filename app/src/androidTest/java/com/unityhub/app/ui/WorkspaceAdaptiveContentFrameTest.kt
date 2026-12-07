package com.unityhub.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.unityhub.app.ui.components.WorkspaceAdaptiveContentFrame
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class WorkspaceAdaptiveContentFrameTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun compactPhoneRemainsFullWidth() {
        assertContentFrame(widthDp = 360, expectedContentWidthDp = 360, expectedLeftInsetDp = 0)
    }

    @Test
    fun wideTabletCentersReadableCanvasAndLeavesOuterChromeUnchanged() {
        assertContentFrame(widthDp = 1_200, expectedContentWidthDp = 960, expectedLeftInsetDp = 120)
    }

    private fun assertContentFrame(
        widthDp: Int,
        expectedContentWidthDp: Int,
        expectedLeftInsetDp: Int
    ) {
        composeRule.setContent {
            MaterialTheme {
                Box(
                    modifier = Modifier
                        .width(widthDp.dp)
                        .height(300.dp)
                        .testTag("workspace-root")
                ) {
                    WorkspaceAdaptiveContentFrame(innerPadding = PaddingValues(0.dp)) {
                        Box(Modifier.fillMaxSize().testTag("workspace-adaptive-content"))
                    }
                }
            }
        }

        val root = composeRule.onNodeWithTag("workspace-root").fetchSemanticsNode().boundsInRoot
        val content = composeRule.onNodeWithTag("workspace-adaptive-content")
            .fetchSemanticsNode().boundsInRoot
        val expectedWidth = with(composeRule.density) { expectedContentWidthDp.dp.toPx() }
        val expectedInset = with(composeRule.density) { expectedLeftInsetDp.dp.toPx() }

        assertEquals(expectedWidth, content.width, 1f)
        assertEquals(root.left + expectedInset, content.left, 1f)
    }
}
