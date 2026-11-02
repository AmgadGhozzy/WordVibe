package com.venom.stackcard.ui.components.flashcard

import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.venom.wordvibe.ui.designsystem.wordStateColors
import kotlin.math.abs

@Stable
object CardColors {
    val NeutralBorder = Color(0x33808080)
    val NeutralBorderDark = Color(0x33FFFFFF)

    const val PROGRESS_THRESHOLD = 0.3f

    /**
     * Swipe border hue follows the word-state contract: right (remember) shades
     * into KNOWN green, left (forgot) into DUE deep orange. Alpha ratios are the
     * original 0.3→0.7 ramp — only the hue source changed (DS v2 §4.3).
     */
    fun getBorderColor(progress: Float, isDarkTheme: Boolean = false): Color {
        val states = wordStateColors(isDarkTheme)
        val rememberMin = states.isKnown.copy(alpha = 0.3f)
        val rememberMax = states.isKnown.copy(alpha = 0.7f)
        val forgotMin = states.isDue.copy(alpha = 0.3f)
        val forgotMax = states.isDue.copy(alpha = 0.7f)
        val absProgress = abs(progress)

        return when {
            absProgress < PROGRESS_THRESHOLD -> {
                if (isDarkTheme) NeutralBorderDark else NeutralBorder
            }

            progress > 0 -> {
                val t = ((absProgress - PROGRESS_THRESHOLD) / (1f - PROGRESS_THRESHOLD))
                    .coerceIn(0f, 1f)
                lerp(rememberMin, rememberMax, t)
            }

            else -> {
                val t = ((absProgress - PROGRESS_THRESHOLD) / (1f - PROGRESS_THRESHOLD))
                    .coerceIn(0f, 1f)
                lerp(forgotMin, forgotMax, t)
            }
        }
    }
}
