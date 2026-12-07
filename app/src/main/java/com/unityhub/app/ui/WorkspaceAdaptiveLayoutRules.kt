package com.unityhub.app.ui

/**
 * Keeps primary workspace content readable on tablets and wide landscape
 * displays while leaving compact phone layouts edge-to-edge.
 */
internal object WorkspaceAdaptiveLayoutRules {
    const val MAX_CONTENT_WIDTH_DP = 960f

    fun horizontalInset(availableWidthDp: Float): Float {
        if (!availableWidthDp.isFinite() || availableWidthDp <= 0f) return 0f
        return ((availableWidthDp - MAX_CONTENT_WIDTH_DP) / 2f).coerceAtLeast(0f)
    }
}
