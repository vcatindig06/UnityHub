package com.unityhub.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import java.net.URI
import java.net.URLEncoder

internal data class ChurchExternalAction(
    val intentAction: String,
    val uri: String,
    val label: String
)

/**
 * Produces conservative, permission-free actions for public church contact details.
 * Invalid or unsupported values remain visible as text and are never launched.
 */
internal object ChurchContactActionRules {
    private const val ACTION_DIAL = "android.intent.action.DIAL"
    private const val ACTION_SEND_TO = "android.intent.action.SENDTO"
    private const val ACTION_VIEW = "android.intent.action.VIEW"

    private val emailPattern = Regex(
        """^[A-Z0-9.!#$%&'*+/=?^`{|}~-]+@[A-Z0-9](?:[A-Z0-9-]{0,61}[A-Z0-9])?(?:\.[A-Z0-9](?:[A-Z0-9-]{0,61}[A-Z0-9])?)+$""",
        RegexOption.IGNORE_CASE
    )
    private val phonePattern = Regex("""^[+0-9().\-\s]+$""")
    private val explicitSchemePattern = Regex("""^[A-Za-z][A-Za-z0-9+.-]*:""")

    fun phoneTarget(value: String): ChurchExternalAction? {
        val trimmed = value.trim()
        if (trimmed.isBlank() || !phonePattern.matches(trimmed)) return null
        if (trimmed.count { it == '+' } > 1 || ('+' in trimmed && !trimmed.startsWith('+'))) return null
        val digits = trimmed.filter(Char::isDigit)
        if (digits.length !in 7..15) return null
        val normalized = (if (trimmed.startsWith('+')) "+" else "") + digits
        return ChurchExternalAction(ACTION_DIAL, "tel:$normalized", "Call")
    }

    fun emailTarget(value: String): ChurchExternalAction? {
        val trimmed = value.trim()
        if (trimmed.length > 254 || !emailPattern.matches(trimmed)) return null
        val uri = runCatching { URI("mailto", trimmed, null).toASCIIString() }.getOrNull() ?: return null
        return ChurchExternalAction(ACTION_SEND_TO, uri, "Email")
    }

    fun websiteTarget(value: String): ChurchExternalAction? {
        val trimmed = value.trim()
        if (
            trimmed.isBlank() ||
            trimmed.length > 2_048 ||
            trimmed.any { it.isWhitespace() || Character.isISOControl(it) } ||
            trimmed.startsWith("//")
        ) return null

        val candidate = if (explicitSchemePattern.containsMatchIn(trimmed)) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val parsed = runCatching { URI(candidate) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null
        if (parsed.host.isNullOrBlank() || parsed.rawUserInfo != null) return null
        if (parsed.port !in -1..65_535) return null

        return ChurchExternalAction(ACTION_VIEW, parsed.normalize().toASCIIString(), "Open link")
    }

    fun mapTarget(address: String): ChurchExternalAction? {
        val trimmed = address.trim()
        if (trimmed.isBlank() || trimmed.length > 512 || trimmed.any { Character.isISOControl(it) }) return null
        val encoded = runCatching { URLEncoder.encode(trimmed, "UTF-8").replace("+", "%20") }
            .getOrNull() ?: return null
        return ChurchExternalAction(ACTION_VIEW, "geo:0,0?q=$encoded", "Directions")
    }

    fun contactTarget(type: String, value: String): ChurchExternalAction? = when (type.trim().lowercase()) {
        "phone" -> phoneTarget(value)
        "email" -> emailTarget(value)
        "website" -> websiteTarget(value)
        else -> null
    }
}

@Composable
internal fun ChurchExternalActionRow(
    value: String,
    actionLabel: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    val interactionModifier = if (onClick == null) {
        Modifier
    } else {
        Modifier.clickable(
            role = Role.Button,
            onClickLabel = actionLabel
        ) { onClick() }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(interactionModifier)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall
        )
        if (onClick != null && !actionLabel.isNullOrBlank()) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
