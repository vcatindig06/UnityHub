package com.unityhub.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class WorkspaceAdaptiveLayoutRulesTest {
    @Test
    fun compactAndMediumWidthsRemainEdgeToEdge() {
        listOf(320f, 360f, 411f, 600f, 959f, 960f).forEach { width ->
            assertEquals("Unexpected inset at ${width}dp", 0f, WorkspaceAdaptiveLayoutRules.horizontalInset(width), 0.001f)
        }
    }

    @Test
    fun wideScreensReceiveSymmetricInsetsAroundReadableCanvas() {
        assertEquals(20f, WorkspaceAdaptiveLayoutRules.horizontalInset(1_000f), 0.001f)
        assertEquals(120f, WorkspaceAdaptiveLayoutRules.horizontalInset(1_200f), 0.001f)
        assertEquals(320f, WorkspaceAdaptiveLayoutRules.horizontalInset(1_600f), 0.001f)
    }

    @Test
    fun invalidWidthsFailSafelyWithoutProducingInsets() {
        assertEquals(0f, WorkspaceAdaptiveLayoutRules.horizontalInset(Float.NaN), 0.001f)
        assertEquals(0f, WorkspaceAdaptiveLayoutRules.horizontalInset(Float.POSITIVE_INFINITY), 0.001f)
        assertEquals(0f, WorkspaceAdaptiveLayoutRules.horizontalInset(-1f), 0.001f)
    }
}
