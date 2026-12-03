package com.unityhub.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class AppFontScaleRulesTest {
    @Test
    fun normalizesLegacySettingsWithoutShrinkingPreviouslyLargerText() {
        assertEquals(1.0f, AppFontScaleRules.normalize(0.9f), 0.001f)
        assertEquals(1.15f, AppFontScaleRules.normalize(1.1f), 0.001f)
        assertEquals(1.3f, AppFontScaleRules.normalize(1.2f), 0.001f)
    }

    @Test
    fun clampsValuesToSupportedMinimumAndMaximum() {
        assertEquals(1.0f, AppFontScaleRules.normalize(0.2f), 0.001f)
        assertEquals(2.0f, AppFontScaleRules.normalize(8.0f), 0.001f)
    }

    @Test
    fun invalidValuesFallBackToDefault() {
        assertEquals(1.0f, AppFontScaleRules.normalize(Float.NaN), 0.001f)
        assertEquals(1.0f, AppFontScaleRules.normalize(Float.POSITIVE_INFINITY), 0.001f)
    }

    @Test
    fun systemAccessibilityScaleIsPreservedWithoutMultiplication() {
        assertEquals(1.5f, AppFontScaleRules.effectiveScale(1.5f, 1.3f), 0.001f)
    }

    @Test
    fun largerInAppSettingCanExceedTheSystemDefault() {
        assertEquals(2.0f, AppFontScaleRules.effectiveScale(1.0f, 2.0f), 0.001f)
    }

    @Test
    fun invalidSystemScaleFallsBackSafely() {
        assertEquals(1.3f, AppFontScaleRules.effectiveScale(Float.NaN, 1.3f), 0.001f)
    }
}
