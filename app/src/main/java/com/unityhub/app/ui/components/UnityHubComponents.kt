package com.unityhub.app.ui.components

import android.animation.ValueAnimator

import coil.compose.AsyncImage
import com.unityhub.app.ui.UndoRedoController
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

/** Shared spacing values for UnityHub screens and reusable components. */
object UnityHubSpacing {
    val extraSmall = 4.dp
    val small = 8.dp
    val medium = 12.dp
    val large = 16.dp
    val extraLarge = 24.dp
    val screenHorizontal = 20.dp
}

/** Keep state meaning consistent and never rely on color alone. */
enum class UnityHubFeedbackTone {
    Neutral,
    Success,
    Warning,
    Error
}

private data class FeedbackColors(
    val container: Color,
    val content: Color
)

@Composable
private fun feedbackColors(tone: UnityHubFeedbackTone): FeedbackColors =
    when (tone) {
        UnityHubFeedbackTone.Neutral -> FeedbackColors(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
        UnityHubFeedbackTone.Success -> FeedbackColors(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        UnityHubFeedbackTone.Warning -> FeedbackColors(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        UnityHubFeedbackTone.Error -> FeedbackColors(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
    }

/** Standard section heading with optional supporting text and an action. */
@Composable
fun UnityHubSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    actionLabel: String? = null,
    actionEnabled: Boolean = true,
    onAction: () -> Unit = {}
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (!supportingText.isNullOrBlank()) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (!actionLabel.isNullOrBlank()) {
            TextButton(
                onClick = onAction,
                enabled = actionEnabled,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(actionLabel)
            }
        }
    }
}

/** Low-elevation surface card with a consistent border, shape and content inset. */
@Composable
fun UnityHubSurfaceCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = containerColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(contentPadding),
            content = content
        )
    }
}

/** Compact status label with readable foreground/background pairing. */
@Composable
fun UnityHubStatusChip(
    label: String,
    modifier: Modifier = Modifier,
    tone: UnityHubFeedbackTone = UnityHubFeedbackTone.Neutral
) {
    val colors = feedbackColors(tone)
    Surface(
        modifier = modifier,
        color = colors.container,
        contentColor = colors.content,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/** Inline feedback for success, warning, offline and error conditions. */
@Composable
fun UnityHubInlineFeedback(
    message: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    tone: UnityHubFeedbackTone = UnityHubFeedbackTone.Neutral,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = feedbackColors(tone)
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.container,
        contentColor = colors.content,
        shape = MaterialTheme.shapes.small
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (!title.isNullOrBlank()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(text = message, style = MaterialTheme.typography.bodySmall)
            }
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                TextButton(
                    onClick = onAction,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

/** Factual empty state with an optional primary next action. */
@Composable
fun UnityHubEmptyState(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    actionLabel: String? = null,
    centered: Boolean = true,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (centered) Arrangement.Center else Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        if (!description.isNullOrBlank()) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Button(
                onClick = onAction,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(actionLabel)
            }
        }
    }
}

/**
 * One animated shimmer source shared by a complete skeleton layout. Skeleton nodes
 * are excluded from accessibility traversal; the container announces one useful
 * loading label instead of exposing decorative placeholder shapes.
 */
@Composable
private fun UnityHubSkeletonContent(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(Brush) -> Unit
) {
    // ValueAnimator follows Android's system animator-duration setting. When the
    // user disables system animations, render a stable placeholder instead of
    // starting an infinite Compose transition.
    val animationsEnabled = ValueAnimator.areAnimatorsEnabled()
    val transition = rememberInfiniteTransition(label = "unityhub-skeleton")
    val shimmerProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (animationsEnabled) 1f else 0f,
        // Keep a single, statically typed animation spec. With animations
        // disabled the target equals the initial value, so no shimmer is drawn.
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "unityhub-skeleton-shimmer"
    )
    val base = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f)
    val highlight = if (animationsEnabled) {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    } else {
        base
    }
    val startX = if (animationsEnabled) shimmerProgress * 1_400f - 500f else 0f
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(startX, 0f),
        end = Offset(startX + 520f, 520f)
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = { content(brush) }
    )
}

@Composable
private fun UnityHubSkeletonBlock(
    brush: Brush,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(8.dp)
) {
    Box(
        modifier = modifier
            .background(brush, shape)
            .clearAndSetSemantics { }
    )
}

@Composable
private fun UnityHubSkeletonLine(
    brush: Brush,
    widthFraction: Float = 1f,
    height: androidx.compose.ui.unit.Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    UnityHubSkeletonBlock(
        brush = brush,
        modifier = modifier
            .fillMaxWidth(widthFraction.coerceIn(0.08f, 1f))
            .height(height),
        shape = RoundedCornerShape(100.dp)
    )
}

/** Content-shaped placeholders for the song rows shown below the live library controls. */
@Composable
fun UnityHubSongLibrarySkeleton(modifier: Modifier = Modifier) {
    UnityHubSkeletonContent("Loading songs", modifier) { brush ->
        repeat(5) {
            UnityHubSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UnityHubSkeletonBlock(
                        brush,
                        modifier = Modifier.size(58.dp),
                        shape = MaterialTheme.shapes.small
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UnityHubSkeletonLine(brush, widthFraction = 0.64f, height = 15.dp)
                        UnityHubSkeletonLine(brush, widthFraction = 0.88f, height = 10.dp)
                        UnityHubSkeletonLine(brush, widthFraction = 0.38f, height = 9.dp)
                    }
                    UnityHubSkeletonBlock(
                        brush,
                        modifier = Modifier.size(34.dp),
                        shape = CircleShape
                    )
                }
            }
        }
    }
}

/** Content-shaped placeholders for setlist covers, names and song-count metadata. */
@Composable
fun UnityHubSetlistSkeleton(modifier: Modifier = Modifier) {
    UnityHubSkeletonContent("Loading setlists", modifier) { brush ->
        repeat(4) {
            UnityHubSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UnityHubSkeletonBlock(
                        brush,
                        modifier = Modifier.size(width = 76.dp, height = 82.dp),
                        shape = MaterialTheme.shapes.small
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UnityHubSkeletonLine(brush, widthFraction = 0.72f, height = 15.dp)
                        UnityHubSkeletonLine(brush, widthFraction = 0.96f, height = 10.dp)
                        UnityHubSkeletonLine(brush, widthFraction = 0.44f, height = 9.dp)
                    }
                }
            }
        }
    }
}

/** Search, view controls and service-card placeholders for the first service load. */
@Composable
fun UnityHubServicePlanningSkeleton(modifier: Modifier = Modifier) {
    UnityHubSkeletonContent("Loading services", modifier) { brush ->
        UnityHubSkeletonBlock(
            brush,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = MaterialTheme.shapes.small
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(4) {
                UnityHubSkeletonBlock(
                    brush,
                    modifier = Modifier.weight(1f).height(34.dp),
                    shape = RoundedCornerShape(18.dp)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) {
                UnityHubSkeletonBlock(
                    brush,
                    modifier = Modifier.weight(1f).height(32.dp),
                    shape = RoundedCornerShape(18.dp)
                )
            }
        }
        repeat(4) {
            UnityHubSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(15.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UnityHubSkeletonLine(brush, widthFraction = 0.62f, height = 15.dp)
                        UnityHubSkeletonBlock(
                            brush,
                            modifier = Modifier.size(width = 70.dp, height = 24.dp),
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                    UnityHubSkeletonLine(brush, widthFraction = 0.48f, height = 10.dp)
                    UnityHubSkeletonLine(brush, widthFraction = 0.82f, height = 9.dp)
                }
            }
        }
    }
}

/**
 * Community overview placeholders below the always-available quick-access actions.
 * Section labels remain readable while values and cards are being fetched.
 */
@Composable
fun UnityHubCommunitySkeleton(modifier: Modifier = Modifier) {
    UnityHubSkeletonContent("Loading community overview", modifier) { brush ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) {
                UnityHubSurfaceCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    UnityHubSkeletonLine(brush, widthFraction = 0.72f, height = 20.dp)
                    Spacer(Modifier.height(5.dp))
                    UnityHubSkeletonLine(brush, widthFraction = 0.9f, height = 9.dp)
                }
            }
        }
        UnityHubSurfaceCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(15.dp)) {
            Text("Ministry coverage", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            UnityHubSkeletonLine(brush, widthFraction = 0.7f, height = 11.dp)
            UnityHubSkeletonBlock(
                brush,
                modifier = Modifier.fillMaxWidth().height(8.dp),
                shape = RoundedCornerShape(8.dp)
            )
            repeat(3) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UnityHubSkeletonLine(brush, widthFraction = 0.48f, height = 10.dp, modifier = Modifier.weight(1f))
                    UnityHubSkeletonBlock(
                        brush,
                        modifier = Modifier.size(width = 76.dp, height = 22.dp),
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }
        }
        UnityHubSurfaceCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(15.dp)) {
            Text("Participation", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            UnityHubSkeletonLine(brush, widthFraction = 0.82f, height = 10.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) {
                    UnityHubSkeletonBlock(
                        brush,
                        modifier = Modifier.weight(1f).height(62.dp),
                        shape = MaterialTheme.shapes.small
                    )
                }
            }
            UnityHubSkeletonLine(brush, widthFraction = 0.58f, height = 9.dp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Upcoming services", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            repeat(2) {
                UnityHubSurfaceCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    UnityHubSkeletonLine(brush, widthFraction = 0.66f, height = 14.dp)
                    Spacer(Modifier.height(4.dp))
                    UnityHubSkeletonLine(brush, widthFraction = 0.46f, height = 9.dp)
                    UnityHubSkeletonLine(brush, widthFraction = 0.72f, height = 9.dp)
                }
            }
        }
    }
}

/** Compact loading feedback that can be centered in a screen or aligned in a list. */
@Composable
fun UnityHubLoadingState(
    label: String,
    modifier: Modifier = Modifier,
    centered: Boolean = false
) {
    Box(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        contentAlignment = if (centered) Alignment.Center else Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Shared search field with a labeled clear action and a 48 dp+ touch target. */
@Composable
fun UnityHubSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        leadingIcon = {
            Icon(Icons.Default.Search, contentDescription = null)
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                }
            }
        },
        enabled = enabled,
        singleLine = true,
        shape = MaterialTheme.shapes.small
    )
}

/** Primary filled action with a consistent minimum touch target and loading state. */
@Composable
fun UnityHubPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled && !loading
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null)
        }
        Text(label)
    }
}

/** Icon-only action with a consistent minimum touch target and required semantics. */
@Composable
fun UnityHubIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
        enabled = enabled
    ) {
        Icon(icon, contentDescription = contentDescription)
    }
}


/** Compact metric card shared by dashboards, summaries and member activity screens. */
@Composable
fun UnityHubMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    supportingText: String? = null
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!supportingText.isNullOrBlank()) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Settings row with a title, concise description and accessible native switch. */
@Composable
fun UnityHubSettingsToggle(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            if (description.isNotBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

/** Aligned label/value row for settings, details and read-only summaries. */
@Composable
fun UnityHubInfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 36.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = androidx.compose.ui.text.style.TextAlign.End
        )
    }
}

/**
 * Compact single-choice navigation for sibling sections such as Worship's
 * Songs / Services and Studio's Chord charts / Files.
 *
 * Unlike filter chips, the segmented control represents one mutually-exclusive
 * destination. Each segment exposes radio-button selected semantics and keeps
 * a 48 dp minimum touch target.
 */
@Composable
fun UnityHubSegmentedControl(
    options: List<String>,
    selectedOption: String,
    onOptionSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    require(options.isNotEmpty()) { "UnityHubSegmentedControl requires at least one option." }

    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .selectableGroup()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { option ->
                val selected = option == selectedOption
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .selectable(
                            selected = selected,
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = { onOptionSelected(option) }
                        ),
                    color = if (selected) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        Color.Transparent
                    },
                    contentColor = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    shape = RoundedCornerShape(12.dp),
                    shadowElevation = if (selected) 1.dp else 0.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

/** Shared filter chip with consistent text and Material 3 interaction semantics. */
@Composable
fun UnityHubFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        label = { Text(label) }
    )
}

/** Theme-aware color family for section navigation chips. */
enum class UnityHubSectionTone {
    Primary,
    Secondary,
    Tertiary
}

/** Colored, accessible chip for jumping between song chart sections. */
@Composable
fun UnityHubSectionChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: UnityHubSectionTone = UnityHubSectionTone.Primary
) {
    val container = when (tone) {
        UnityHubSectionTone.Primary -> MaterialTheme.colorScheme.primaryContainer
        UnityHubSectionTone.Secondary -> MaterialTheme.colorScheme.secondaryContainer
        UnityHubSectionTone.Tertiary -> MaterialTheme.colorScheme.tertiaryContainer
    }
    FilterChip(
        selected = false,
        onClick = onClick,
        modifier = modifier.heightIn(min = 40.dp),
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(containerColor = container)
    )
}

/** Shared labeled field for short forms that need consistent validation feedback. */
@Composable
fun UnityHubLabeledTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    supportingText: String? = null,
    placeholder: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = if (placeholder.isNullOrBlank()) null else { { Text(placeholder) } },
        enabled = enabled,
        isError = isError,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        supportingText = if (supportingText.isNullOrBlank()) null else {
            { Text(supportingText) }
        },
        shape = MaterialTheme.shapes.small
    )
}

/** Quiet divider that uses the active theme's outline color. */
@Composable
fun UnityHubSectionDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    )
}


/** Shared confirmation dialog for destructive and non-destructive actions. */
@Composable
fun UnityHubConfirmDialog(
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String = "Cancel",
    confirmEnabled: Boolean = true,
    loading: Boolean = false,
    destructive: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!loading) onDismissRequest() },
        modifier = modifier,
        title = { Text(title) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(UnityHubSpacing.small),
                content = content
            )
        },
        confirmButton = {
            if (destructive) {
                TextButton(
                    onClick = onConfirm,
                    enabled = confirmEnabled && !loading
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text(confirmLabel, color = MaterialTheme.colorScheme.error)
                    }
                }
            } else {
                Button(
                    onClick = onConfirm,
                    enabled = confirmEnabled && !loading
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(confirmLabel)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissRequest,
                enabled = !loading
            ) {
                Text(dismissLabel)
            }
        }
    )
}


/** Consistent circular identity treatment with photo, initials, and icon fallbacks. */
@Composable
fun UnityHubAvatar(
    imageUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    initials: String = "",
    showPersonFallback: Boolean = true
) {
    Surface(
        modifier = modifier.size(size).clip(CircleShape),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (!imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxWidth().height(size).clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else if (initials.isNotBlank()) {
                Text(
                    text = initials.take(2).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            } else if (showPersonFallback) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(size * 0.48f)
                )
            }
        }
    }
}


/** Standard two-line list row with optional leading and trailing content. */
@Composable
fun UnityHubListItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingContent != null) leadingContent()
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailingContent != null) trailingContent()
    }
}

/** Compact icon-and-label action row for contextual and secondary actions. */
@Composable
fun UnityHubActionRow(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
    supportingText: String? = null
) {
    val contentColor = if (destructive) MaterialTheme.colorScheme.error
        else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) contentColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) contentColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                fontWeight = FontWeight.Medium
            )
            if (!supportingText.isNullOrBlank()) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Theme-aware selectable surface; selection is shown by border and container, not color alone. */
@Composable
fun UnityHubSelectableCard(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
            else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(contentPadding),
            content = content
        )
    }
}

/** Controlled expandable card; the owning screen retains expansion state. */
@Composable
fun UnityHubExpandableCard(
    title: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    UnityHubSurfaceCard(modifier = modifier, contentPadding = PaddingValues(0.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingContent != null) leadingContent()
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                if (!supportingText.isNullOrBlank()) {
                    Text(supportingText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(
                onClick = { onExpandedChange(!expanded) },
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title"
                )
            }
        }
        if (expanded) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                content = content
            )
        }
    }
}


/** Shared progress treatment for onboarding, task lists and multi-step workflows. */
@Composable
fun UnityHubProgressIndicator(
    completedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier,
    progressLabel: String = "complete"
) {
    val safeTotal = totalCount.coerceAtLeast(0)
    val safeCompleted = completedCount.coerceIn(0, safeTotal)
    val progress = if (safeTotal == 0) 0f else safeCompleted.toFloat() / safeTotal.toFloat()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "$safeCompleted of $safeTotal $progressLabel",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinearProgressIndicator(
            progress = progress,
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

/** Accessible checklist row with a status marker and an optional next action. */
@Composable
fun UnityHubChecklistItem(
    title: String,
    description: String,
    completed: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 64.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = if (completed) "Completed" else "Not completed",
            tint = if (completed) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!completed) {
            TextButton(
                onClick = onAction,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(actionLabel)
            }
        }
    }
}


/**
 * Compact, persistent feedback for the most recent edit in the active screen.
 * Undo and redo are shown only after a change exists; failed actions keep their
 * history entry available and surface an inline error.
 */
@Composable
internal fun UnityHubUndoRedoBar(
    controller: UndoRedoController,
    modifier: Modifier = Modifier
) {
    if (!controller.hasHistory && controller.statusMessage.isBlank()) return
    val scope = rememberCoroutineScope()

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                controller.statusMessage.ifBlank { "Recently changed" },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (controller.errorMessage.isNotBlank()) {
                Text(
                    controller.errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { scope.launch { controller.undo() } },
                    enabled = controller.canUndo,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Undo") }
                TextButton(
                    onClick = { scope.launch { controller.redo() } },
                    enabled = controller.canRedo,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Redo") }
            }
        }
    }
}
