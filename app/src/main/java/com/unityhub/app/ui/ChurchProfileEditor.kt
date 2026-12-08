package com.unityhub.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.unityhub.app.ui.components.CommunityFullScreenEditor

/**
 * Editable values for the public church profile.
 *
 * The form intentionally mirrors the existing church_profiles columns. It does
 * not introduce a second source of truth or change the database contract.
 */
internal data class ChurchProfileForm(
    val shortDescription: String = "",
    val bio: String = "",
    val vision: String = "",
    val mission: String = "",
    val address: String = "",
    val city: String = "",
    val region: String = "",
    val country: String = "",
    val phone: String = "",
    val email: String = "",
    val website: String = "",
    val facebook: String = "",
    val instagram: String = "",
    val youtube: String = ""
)

/**
 * Sectioned, full-screen editor for the long My Church profile form.
 *
 * Save and Close remain pinned by CommunityFullScreenEditor while the form
 * scrolls. Saving, validation, persistence, and authorization stay owned by
 * MyChurchScreen and its existing repository/RLS boundary.
 */
@Composable
internal fun ChurchProfileEditor(
    form: ChurchProfileForm,
    saving: Boolean,
    canSave: Boolean,
    errorMessage: String,
    onFormChange: (ChurchProfileForm) -> Unit,
    onDismiss: () -> Unit,
    onSave: (ChurchProfileForm) -> Unit
) {
    CommunityFullScreenEditor(
        title = "Church profile",
        subtitle = "Public details visible to your church members.",
        confirmLabel = if (saving) "Saving…" else "Save changes",
        confirmEnabled = canSave && !saving,
        dismissEnabled = !saving,
        onDismiss = onDismiss,
        onConfirm = { onSave(form) }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ProfileSectionTitle("Church identity")
            Text(
                "Use a concise description for the church overview and a fuller introduction for members who open My Church.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ProfileField(
                label = "Short description",
                value = form.shortDescription,
                maxLength = 280,
                onValueChange = { onFormChange(form.copy(shortDescription = it)) }
            )
            ProfileField(
                label = "About the church",
                value = form.bio,
                maxLength = 3_000,
                minLines = 3,
                onValueChange = { onFormChange(form.copy(bio = it)) }
            )

            ProfileSectionTitle("Vision and mission")
            ProfileField(
                label = "Vision",
                value = form.vision,
                maxLength = 1_000,
                minLines = 3,
                onValueChange = { onFormChange(form.copy(vision = it)) }
            )
            ProfileField(
                label = "Mission",
                value = form.mission,
                maxLength = 1_000,
                minLines = 3,
                onValueChange = { onFormChange(form.copy(mission = it)) }
            )

            ProfileSectionTitle("Location and contact")
            ProfileField(
                label = "Address",
                value = form.address,
                maxLength = 250,
                onValueChange = { onFormChange(form.copy(address = it)) }
            )
            ProfileField(
                label = "City",
                value = form.city,
                maxLength = 100,
                onValueChange = { onFormChange(form.copy(city = it)) }
            )
            ProfileField(
                label = "Region",
                value = form.region,
                maxLength = 100,
                onValueChange = { onFormChange(form.copy(region = it)) }
            )
            ProfileField(
                label = "Country",
                value = form.country,
                maxLength = 80,
                onValueChange = { onFormChange(form.copy(country = it)) }
            )
            ProfileField(
                label = "Public phone",
                value = form.phone,
                maxLength = 40,
                onValueChange = { onFormChange(form.copy(phone = it)) }
            )
            ProfileField(
                label = "Public email",
                value = form.email,
                maxLength = 160,
                onValueChange = { onFormChange(form.copy(email = it)) }
            )

            ProfileSectionTitle("Online presence")
            ProfileField(
                label = "Website URL",
                value = form.website,
                maxLength = 300,
                onValueChange = { onFormChange(form.copy(website = it)) }
            )
            ProfileField(
                label = "Facebook URL",
                value = form.facebook,
                maxLength = 300,
                onValueChange = { onFormChange(form.copy(facebook = it)) }
            )
            ProfileField(
                label = "Instagram URL",
                value = form.instagram,
                maxLength = 300,
                onValueChange = { onFormChange(form.copy(instagram = it)) }
            )
            ProfileField(
                label = "YouTube URL",
                value = form.youtube,
                maxLength = 300,
                onValueChange = { onFormChange(form.copy(youtube = it)) }
            )

            if (errorMessage.isNotBlank()) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun ProfileSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun ProfileField(
    label: String,
    value: String,
    maxLength: Int,
    minLines: Int = 1,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.take(maxLength)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        minLines = minLines,
        maxLines = if (minLines > 1) 5 else 1,
        singleLine = minLines == 1,
        supportingText = {
            Text("${value.length}/$maxLength")
        }
    )
}
