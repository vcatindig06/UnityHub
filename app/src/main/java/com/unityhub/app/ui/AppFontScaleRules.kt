package com.unityhub.app.ui

/**
 * Keeps UnityHub's in-app font preference within its supported range while
 * never reducing or multiplying Android's own accessibility font setting.
 */
internal object AppFontScaleRules {
    const val DEFAULT = 1.0f
    const val MIN = 1.0f
    const val MAX = 2.0f

    val supportedScales: List<Float> = listOf(1.0f, 1.15f, 1.3f, 1.6f, 2.0f)

    /**
     * Normalizes stored values (including values from the older 0.9x–1.2x
     * selector) to a supported preset. Rounding upward avoids shrinking text
     * for members who previously selected a larger setting.
     */
    fun normalize(value: Float): Float {
        val finiteValue = value.takeIf(Float::isFinite) ?: DEFAULT
        val boundedValue = finiteValue.coerceIn(MIN, MAX)
        return supportedScales.firstOrNull { it >= boundedValue } ?: MAX
    }

    /**
     * Android's system font scale remains the floor. The app setting is an
     * absolute scale, not a multiplier, so combining them never doubles the
     * system accessibility setting.
     */
    fun effectiveScale(systemScale: Float, appScale: Float): Float {
        val safeSystemScale = systemScale.takeIf { it.isFinite() && it > 0f } ?: DEFAULT
        return maxOf(safeSystemScale, normalize(appScale))
    }
}
