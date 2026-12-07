package com.unityhub.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.unityhub.app.ui.WorkspaceAdaptiveLayoutRules

/**
 * Applies the Scaffold insets first, then centers the readable workspace
 * canvas. The app bar and bottom navigation remain full-width siblings.
 */
@Composable
internal fun WorkspaceAdaptiveContentFrame(
    innerPadding: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val horizontalInset = WorkspaceAdaptiveLayoutRules.horizontalInset(maxWidth.value).dp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = horizontalInset)
        ) {
            content()
        }
    }
}
