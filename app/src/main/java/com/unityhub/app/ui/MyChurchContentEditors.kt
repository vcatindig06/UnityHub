package com.unityhub.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.unityhub.app.ui.components.CommunityFullScreenEditor
import java.time.LocalTime
import java.time.ZoneId

internal data class ChurchContactEditorForm(
    val fullName: String = "",
    val roleLabel: String = "",
    val contactType: String = "email",
    val contactValue: String = "",
    val visibility: String = "members"
) {
    fun canSave(): Boolean =
        fullName.trim().length in 2..120 &&
            roleLabel.length <= 100 &&
            contactValue.trim().length in 1..320 &&
            contactType in CONTACT_TYPES &&
            visibility in CONTACT_VISIBILITIES

    private companion object {
        val CONTACT_TYPES = setOf("email", "phone", "website")
        val CONTACT_VISIBILITIES = setOf("members", "leaders")
    }
}

internal data class ChurchServiceScheduleEditorForm(
    val title: String = "Sunday Worship",
    val serviceType: String = "Sunday service",
    val dayOfWeek: Int = 7,
    val startTime: String = "10:00",
    val endTime: String = "12:00",
    val timeZone: String = ZoneId.systemDefault().id,
    val venue: String = ""
) {
    fun canSave(): Boolean {
        if (title.trim().length !in 2..120) return false
        if (serviceType.length > 60 || dayOfWeek !in 1..7 || venue.length > 160) return false
        val start = parseTime(startTime) ?: return false
        val end = endTime.takeIf(String::isNotBlank)?.let(::parseTime)
        if (endTime.isNotBlank() && end == null) return false
        if (end != null && !end.isAfter(start)) return false
        return runCatching { ZoneId.of(timeZone.trim()) }.isSuccess
    }

    private fun parseTime(value: String): LocalTime? =
        if (!value.matches(Regex("\\d{2}:\\d{2}"))) null
        else runCatching { LocalTime.parse(value) }.getOrNull()
}

@Composable
internal fun ChurchContactEditor(
    form: ChurchContactEditorForm,
    editing: Boolean,
    saving: Boolean,
    errorMessage: String,
    onFormChange: (ChurchContactEditorForm) -> Unit,
    onDismiss: () -> Unit,
    onSave: (ChurchContactEditorForm) -> Unit
) {
    CommunityFullScreenEditor(
        title = if (editing) "Edit church contact" else "Add church contact",
        subtitle = "Choose which church members can see this contact.",
        confirmLabel = if (saving) "Saving…" else "Save contact",
        confirmEnabled = form.canSave() && !saving,
        dismissEnabled = !saving,
        onDismiss = onDismiss,
        onConfirm = { onSave(form) }
    ) {
        EditorSectionTitle("Contact person")
        EditorTextField(
            label = "Full name",
            value = form.fullName,
            maxLength = 120,
            onValueChange = { onFormChange(form.copy(fullName = it)) }
        )
        EditorTextField(
            label = "Role or ministry",
            value = form.roleLabel,
            maxLength = 100,
            onValueChange = { onFormChange(form.copy(roleLabel = it)) }
        )

        EditorSectionTitle("Contact method")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = form.contactType == "email",
                onClick = { onFormChange(form.copy(contactType = "email")) },
                label = { Text("Email") }
            )
            FilterChip(
                selected = form.contactType == "phone",
                onClick = { onFormChange(form.copy(contactType = "phone")) },
                label = { Text("Phone") }
            )
            FilterChip(
                selected = form.contactType == "website",
                onClick = { onFormChange(form.copy(contactType = "website")) },
                label = { Text("Website") }
            )
        }
        EditorTextField(
            label = when (form.contactType) {
                "phone" -> "Phone number"
                "website" -> "Website URL"
                else -> "Email address"
            },
            value = form.contactValue,
            maxLength = 320,
            onValueChange = { onFormChange(form.copy(contactValue = it)) }
        )

        EditorSectionTitle("Visibility")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = form.visibility == "members",
                onClick = { onFormChange(form.copy(visibility = "members")) },
                label = { Text("All members") }
            )
            FilterChip(
                selected = form.visibility == "leaders",
                onClick = { onFormChange(form.copy(visibility = "leaders")) },
                label = { Text("Leaders only") }
            )
        }
        Text(
            if (form.visibility == "leaders") {
                "Only administrators and worship leaders can view this contact."
            } else {
                "This contact is visible to members of this church."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        EditorErrorMessage(errorMessage)
    }
}

@Composable
internal fun ChurchServiceScheduleEditor(
    form: ChurchServiceScheduleEditorForm,
    editing: Boolean,
    saving: Boolean,
    errorMessage: String,
    onFormChange: (ChurchServiceScheduleEditorForm) -> Unit,
    onDismiss: () -> Unit,
    onSave: (ChurchServiceScheduleEditorForm) -> Unit
) {
    CommunityFullScreenEditor(
        title = if (editing) "Edit service schedule" else "Add service schedule",
        subtitle = "Set the church's regular gathering time and local timezone.",
        confirmLabel = if (saving) "Saving…" else "Save schedule",
        confirmEnabled = form.canSave() && !saving,
        dismissEnabled = !saving,
        onDismiss = onDismiss,
        onConfirm = { onSave(form) }
    ) {
        EditorSectionTitle("Service details")
        EditorTextField(
            label = "Service name",
            value = form.title,
            maxLength = 120,
            onValueChange = { onFormChange(form.copy(title = it)) }
        )
        EditorTextField(
            label = "Service type",
            value = form.serviceType,
            maxLength = 60,
            onValueChange = { onFormChange(form.copy(serviceType = it)) }
        )

        EditorSectionTitle("Day and time")
        Text("Service day", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEachIndexed { index, label ->
                val day = index + 1
                FilterChip(
                    selected = form.dayOfWeek == day,
                    onClick = { onFormChange(form.copy(dayOfWeek = day)) },
                    label = { Text(label) }
                )
            }
        }
        EditorTextField(
            label = "Start time · HH:mm",
            value = form.startTime,
            maxLength = 5,
            onValueChange = { onFormChange(form.copy(startTime = it)) }
        )
        EditorTextField(
            label = "End time · HH:mm (optional)",
            value = form.endTime,
            maxLength = 5,
            onValueChange = { onFormChange(form.copy(endTime = it)) }
        )
        Text(
            "The end time must be later than the start time. Leave it blank for a gathering without a defined end.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        EditorSectionTitle("Location and timezone")
        EditorTextField(
            label = "Time zone · IANA identifier",
            value = form.timeZone,
            maxLength = 80,
            onValueChange = { onFormChange(form.copy(timeZone = it)) }
        )
        Text(
            "Use the church's local timezone, such as Asia/Manila. Members see service times in this timezone.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        EditorTextField(
            label = "Venue",
            value = form.venue,
            maxLength = 160,
            onValueChange = { onFormChange(form.copy(venue = it)) }
        )
        EditorErrorMessage(errorMessage)
    }
}

@Composable
private fun EditorSectionTitle(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun EditorTextField(
    label: String,
    value: String,
    maxLength: Int,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.take(maxLength)) },
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        supportingText = { Text("${value.length}/$maxLength") }
    )
}

@Composable
private fun EditorErrorMessage(message: String) {
    if (message.isNotBlank()) {
        Text(
            text = message,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
