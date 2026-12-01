package com.unityhub.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Reusable availability states shared by Community calendars and assignment summaries. */
enum class UnityHubAvailabilityState {
    Available,
    Busy,
    Unavailable,
    Tentative,
    NotSet
}

/** A status marker used by month/week calendars and their legends. */
data class UnityHubCalendarStatusMarker(
    val label: String,
    val tone: UnityHubFeedbackTone
)

@Composable
fun UnityHubAvailabilityChip(
    state: UnityHubAvailabilityState,
    modifier: Modifier = Modifier
) {
    val (label, tone) = when (state) {
        UnityHubAvailabilityState.Available -> "Available" to UnityHubFeedbackTone.Success
        UnityHubAvailabilityState.Busy -> "Busy" to UnityHubFeedbackTone.Warning
        UnityHubAvailabilityState.Unavailable -> "Unavailable" to UnityHubFeedbackTone.Error
        UnityHubAvailabilityState.Tentative -> "Tentative" to UnityHubFeedbackTone.Warning
        UnityHubAvailabilityState.NotSet -> "Not set" to UnityHubFeedbackTone.Neutral
    }
    UnityHubStatusChip(label = label, modifier = modifier, tone = tone)
}

@Composable
fun UnityHubCalendarStatusMarkers(
    items: List<UnityHubCalendarStatusMarker>,
    modifier: Modifier = Modifier,
    maxMarkers: Int = 4
) {
    val visible = items.distinctBy { it.label }.take(maxMarkers.coerceAtLeast(1))
    if (visible.isEmpty()) return

    Row(
        modifier = modifier.semantics {
            contentDescription = visible.joinToString(", ") { it.label }
        },
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        visible.forEach { item ->
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(calendarToneColor(item.tone), CircleShape)
            )
        }
        if (items.distinctBy { it.label }.size > visible.size) {
            Text(
                "+",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun UnityHubCalendarStatusLegend(
    items: List<UnityHubCalendarStatusMarker>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.distinctBy { it.label }.forEach { item ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(calendarToneColor(item.tone), CircleShape)
                )
                Text(
                    item.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Reusable library action for personal song and setlist bookmarks. */
@Composable
fun UnityHubBookmarkIconButton(
    bookmarked: Boolean,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(48.dp)
    ) {
        Icon(
            imageVector = if (bookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
            contentDescription = contentDescription,
            tint = if (bookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun calendarToneColor(tone: UnityHubFeedbackTone): Color = when (tone) {
    UnityHubFeedbackTone.Neutral -> MaterialTheme.colorScheme.onSurfaceVariant
    UnityHubFeedbackTone.Success -> MaterialTheme.colorScheme.primary
    UnityHubFeedbackTone.Warning -> MaterialTheme.colorScheme.secondary
    UnityHubFeedbackTone.Error -> MaterialTheme.colorScheme.error
}
