package com.unityhub.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.unityhub.app.data.SongDto
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SongChartRegressionTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun livePreviewUpdatesAsTheEditorTextChanges() {
        composeRule.setContent {
            var chartText by remember { mutableStateOf("") }
            MaterialTheme {
                Column {
                    OutlinedTextField(
                        value = chartText,
                        onValueChange = { chartText = it },
                        modifier = Modifier.testTag("chordpro-editor"),
                        label = { androidx.compose.material3.Text("ChordPro") }
                    )
                    Box(Modifier.testTag("live-chart-preview").semantics(mergeDescendants = true) { }) {
                        ChordProPreview(source = chartText, maxLines = 8)
                    }
                }
            }
        }

        composeRule.onNodeWithText(
            "Add sample lyrics or type a chord to see the live chart here."
        ).assertIsDisplayed()

        composeRule.onNodeWithTag("chordpro-editor")
            .performTextInput("[G]Amazing grace")
        composeRule.onNodeWithTag("live-chart-preview")
            .assertTextContains("Amazing grace")
            .assertTextContains("G")

        composeRule.onNodeWithTag("chordpro-editor").performTextClearance()
        composeRule.onNodeWithTag("chordpro-editor").performTextInput("[D]Second lyric")

        composeRule.onNodeWithTag("live-chart-preview")
            .assertTextContains("Second lyric")
            .assertTextContains("D")
        composeRule.onAllNodesWithText("Amazing grace").assertCountEquals(0)
    }

    @Test
    fun savedSongChartOpensRendersAndReturnsToTheLibrary() {
        var returnedToLibrary = false
        val song = song(
            id = "song-chart-open",
            title = "Saved chart regression",
            chordpro = "{start_of_verse}\\n[G]Amazing grace\\n{end_of_verse}"
        )

        composeRule.setContent {
            MaterialTheme {
                SongChartScreen(
                    song = song,
                    onBack = { returnedToLibrary = true },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Amazing grace").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Saved chart regression").assertIsDisplayed()
        composeRule.onNodeWithText("Amazing grace").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back to song library").performClick()

        composeRule.runOnIdle {
            assertTrue("Back should return to the song library.", returnedToLibrary)
        }
    }

    @Test
    fun changingTheOpenedSongDoesNotKeepThePreviousChartsContent() {
        val firstSong = song(
            id = "song-chart-first",
            title = "First saved chart",
            chordpro = "[G]First song lyric"
        )
        val secondSong = song(
            id = "song-chart-second",
            title = "Second saved chart",
            chordpro = "[D]Second song lyric"
        )

        composeRule.setContent {
            var selectedSong by remember { mutableStateOf(firstSong) }
            MaterialTheme {
                Column {
                    androidx.compose.material3.TextButton(
                        onClick = { selectedSong = secondSong }
                    ) {
                        androidx.compose.material3.Text("Open second chart")
                    }
                    SongChartScreen(
                        song = selectedSong,
                        onBack = {},
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("First song lyric").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("First song lyric").assertIsDisplayed()
        composeRule.onNodeWithText("Open second chart").performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Second song lyric").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Second saved chart").assertIsDisplayed()
        composeRule.onNodeWithText("Second song lyric").assertIsDisplayed()
        composeRule.onAllNodesWithText("First song lyric").assertCountEquals(0)
    }

    @Test
    fun oversizedSavedChartShowsReadableFallbackInsteadOfCrashing() {
        val oversizedChart = "x".repeat(1_048_577)

        composeRule.setContent {
            MaterialTheme {
                SongChartScreen(
                    song = song(
                        id = "song-chart-oversized",
                        title = "Oversized saved chart",
                        chordpro = oversizedChart
                    ),
                    onBack = {},
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(
                "UnityHub could not format this saved chart. The original text is shown below."
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Oversized saved chart").assertIsDisplayed()
        composeRule.onNodeWithText(
            "UnityHub could not format this saved chart. The original text is shown below."
        ).assertIsDisplayed()
    }

    private fun song(id: String, title: String, chordpro: String) = SongDto(
        id = id,
        organizationId = "organization-test",
        title = title,
        artist = "UnityHub Test Artist",
        keySignature = "G",
        tempo = 72,
        timeSignature = "4/4",
        chordpro = chordpro,
        notes = "",
        createdBy = "user-test",
        updatedBy = "user-test",
        createdAt = "2026-12-01T00:00:00Z",
        updatedAt = "2026-12-01T00:00:00Z"
    )
}
