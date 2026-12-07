package com.unityhub.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.unityhub.app.ui.components.UnityHubCommunitySkeleton
import com.unityhub.app.ui.components.UnityHubServicePlanningSkeleton
import com.unityhub.app.ui.components.UnityHubSetlistSkeleton
import com.unityhub.app.ui.components.UnityHubSongLibrarySkeleton
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AnimatedSkeletonLoadingTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun everyHeavyScreenSkeletonAnnouncesOneLoadingState() {
        // Skeleton shimmer is intentionally infinite in production. Freeze the
        // Compose test clock so this semantics-only test does not wait on animation frames.
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MaterialTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    UnityHubSongLibrarySkeleton()
                    UnityHubSetlistSkeleton()
                    UnityHubServicePlanningSkeleton()
                    UnityHubCommunitySkeleton()
                }
            }
        }

        listOf(
            "Loading songs",
            "Loading setlists",
            "Loading services",
            "Loading community overview"
        ).forEach { label ->
            composeRule.onNodeWithContentDescription(label).fetchSemanticsNode()
        }
    }
}
