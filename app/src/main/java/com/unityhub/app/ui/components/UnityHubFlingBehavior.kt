package com.unityhub.app.ui.components

import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.runtime.Composable
import io.iamjosephmj.flinger.accessibility.AccessibilityFlingPresets

/**
 * Shared fling physics for UnityHub's primary browse lists.
 *
 * Flinger checks Android's animation-scale settings and selects its reduced-motion
 * preset when animations are disabled; otherwise it uses its balanced scrolling
 * behavior. Keep lyric/performance auto-scroll, chat, editors, and modal pickers
 * on their existing platform-default behavior until those interactions are
 * validated independently.
 */
@Composable
fun unityHubSmoothFlingBehavior(): FlingBehavior =
    AccessibilityFlingPresets.systemAware()
