package com.unityhub.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun ChurchEventDateRangeFilterControls(
    startLabel: String,
    endLabel: String,
    hasRange: Boolean,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit,
    onClear: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Date range", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onPickStart,
                modifier = Modifier.weight(1f)
            ) {
                Text(startLabel, maxLines = 1)
            }
            OutlinedButton(
                onClick = onPickEnd,
                modifier = Modifier.weight(1f)
            ) {
                Text(endLabel, maxLines = 1)
            }
        }
        if (hasRange) {
            TextButton(onClick = onClear) {
                Text("Clear dates")
            }
        }
    }
}
