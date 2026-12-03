package com.unityhub.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class WorkspaceScreenStateRetentionTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun switchingAccountWorkspaceOrRoleClearsThePreviousScopeDraft() {
        composeRule.setContent {
            MaterialTheme {
                var userScope by remember {
                    mutableStateOf(WorkspaceScreenStateRules.scopeKey("user-a", "church-a", "admin"))
                }
                val stateHolder = rememberSaveableStateHolder()
                ClearStaleWorkspaceScreenStateOnScopeChange(stateHolder, userScope)

                Column(Modifier.fillMaxSize()) {
                    Button(
                        onClick = {
                            userScope = if (userScope.contains("user-a")) {
                                WorkspaceScreenStateRules.scopeKey("user-b", "church-a", "admin")
                            } else {
                                WorkspaceScreenStateRules.scopeKey("user-a", "church-a", "admin")
                            }
                        }
                    ) { Text("Switch identity") }

                    Button(
                        onClick = { removeWorkspaceScreenStatesForScope(stateHolder, userScope) }
                    ) { Text("Sign out and clear") }

                    WorkspaceScreenStateProvider(
                        stateHolder,
                        WorkspaceScreenStateRules.stateKey(userScope, WorkspaceScreenStateRules.HOME)
                    ) {
                        var draft by rememberSaveable { mutableStateOf("") }
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            modifier = Modifier.testTag("identity-draft"),
                            label = { Text("Private draft") }
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("identity-draft").performTextInput("private leave note")
        composeRule.onNodeWithText("Switch identity").performClick()
        composeRule.onNodeWithTag("identity-draft").assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("")))
        composeRule.onNodeWithTag("identity-draft").performTextInput("new member draft")
        composeRule.onNodeWithText("Switch identity").performClick()
        composeRule.onNodeWithTag("identity-draft").assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("")))

        composeRule.onNodeWithTag("identity-draft").performTextInput("sign-out draft")
        composeRule.onNodeWithText("Sign out and clear").performClick()
        composeRule.onNodeWithText("Switch identity").performClick()
        composeRule.onNodeWithText("Switch identity").performClick()
        composeRule.onNodeWithTag("identity-draft").assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("")))
    }

    @Test
    fun searchDraftAndLazyListPositionSurviveWhenTabLeavesComposition() {
        composeRule.setContent {
            MaterialTheme {
                var destination by remember { mutableStateOf("songs") }
                val stateHolder = rememberSaveableStateHolder()

                Column(Modifier.fillMaxSize()) {
                    Button(
                        onClick = {
                            destination = if (destination == "songs") "services" else "songs"
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (destination == "songs") "Open services" else "Back to Songs")
                    }

                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        if (destination == "songs") {
                            WorkspaceScreenStateProvider(stateHolder, "instrumented-workspace:songs") {
                                var search by rememberSaveable { mutableStateOf("") }
                                val listState = rememberLazyListState()
                                Column(Modifier.fillMaxSize()) {
                                    OutlinedTextField(
                                        value = search,
                                        onValueChange = { search = it },
                                        modifier = Modifier.fillMaxWidth().testTag("retention-search"),
                                        label = { Text("Search songs") }
                                    )
                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier.weight(1f).testTag("retention-list")
                                    ) {
                                        items(40) { index ->
                                            Text(
                                                text = "Song $index",
                                                modifier = Modifier.fillMaxWidth().padding(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            WorkspaceScreenStateProvider(stateHolder, "instrumented-workspace:services") {
                                Text("Services page")
                            }
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithTag("retention-search").performTextInput("Worship set")
        composeRule.onNodeWithTag("retention-list").performScrollToIndex(25)
        composeRule.onNodeWithText("Open services").performClick()
        composeRule.onNodeWithText("Services page").assertIsDisplayed()

        composeRule.onNodeWithText("Back to Songs").performClick()
        composeRule.onNodeWithTag("retention-search").assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("Worship set")))
        composeRule.onNodeWithText("Song 25").assertIsDisplayed()
    }
}
