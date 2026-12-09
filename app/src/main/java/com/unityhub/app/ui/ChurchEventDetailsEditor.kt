package com.unityhub.app.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import com.unityhub.app.ui.components.CommunityFullScreenEditor

/**
 * Full-screen presentation for an event's long detail and participation content.
 *
 * The shared shell keeps the event title and close action fixed while the
 * event information, RSVP controls, attendee list, waitlist and reminders
 * remain in one scrollable content area.
 */
@Composable
internal fun ChurchEventDetailsEditor(
    title: String,
    subtitle: String,
    canEdit: Boolean,
    saving: Boolean,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    CommunityFullScreenEditor(
        title = title,
        subtitle = subtitle,
        confirmLabel = "Edit event",
        confirmEnabled = canEdit && !saving,
        dismissEnabled = !saving,
        onDismiss = onClose,
        onConfirm = onEdit,
        confirmVisible = canEdit,
        content = content
    )
}
