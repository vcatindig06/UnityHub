package com.unityhub.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun ChurchAnnouncementFilters(
    canManage: Boolean,
    readStateAvailable: Boolean,
    publicationFilter: String,
    onPublicationFilterChange: (String) -> Unit,
    readFilter: String,
    onReadFilterChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (canManage) {
            Text(
                text = "Publication",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = publicationFilter == "all",
                    onClick = { onPublicationFilterChange("all") },
                    label = { Text("All") }
                )
                FilterChip(
                    selected = publicationFilter == "published",
                    onClick = { onPublicationFilterChange("published") },
                    label = { Text("Published") }
                )
                FilterChip(
                    selected = publicationFilter == "draft",
                    onClick = { onPublicationFilterChange("draft") },
                    label = { Text("Drafts") }
                )
                FilterChip(
                    selected = publicationFilter == "archived",
                    onClick = { onPublicationFilterChange("archived") },
                    label = { Text("Archived") }
                )
            }
        }
        if (readStateAvailable) {
            Text(
                text = "Read state",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = readFilter == "all",
                    onClick = { onReadFilterChange("all") },
                    label = { Text("All posts") }
                )
                FilterChip(
                    selected = readFilter == "unread",
                    onClick = { onReadFilterChange("unread") },
                    label = { Text("Unread") }
                )
                FilterChip(
                    selected = readFilter == "read",
                    onClick = { onReadFilterChange("read") },
                    label = { Text("Read") }
                )
            }
        }
    }
}
