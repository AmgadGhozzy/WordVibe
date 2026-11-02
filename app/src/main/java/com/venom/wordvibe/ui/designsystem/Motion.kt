package com.venom.wordvibe.ui.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring

/**
 * Motion tokens (DS v2): one shared vocabulary for durations, entry easing, and
 * the single interactive spring — no screen invents its own curve.
 */
object Motion {
    const val FAST_MS = 150
    const val BASE_MS = 250
    const val SLOW_MS = 400

    /** Entry emphasis: fast start, long settle — used for content appearing. */
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)

    /** Touch-response spring only (tabs, toggles, card flips) — never for entry. */
    fun <T> interactiveSpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )
}
