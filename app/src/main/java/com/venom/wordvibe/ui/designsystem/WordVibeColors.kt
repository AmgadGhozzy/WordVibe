package com.venom.wordvibe.ui.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * WordVibe semantic palette. Learning states are the product's core vocabulary on
 * screen, so each KnownState owns a dedicated hue that must stay readable in both
 * themes (contrast-checked pairs below).
 */
@Immutable
data class WordStateColors(
    val isNew: Color,
    val isNewContainer: Color,
    val isLearning: Color,
    val isLearningContainer: Color,
    val isKnown: Color,
    val isKnownContainer: Color,
    val isMastered: Color,
    val isMasteredContainer: Color,
    val isDue: Color,
    val isDueContainer: Color,
)

private val LightWordStates = WordStateColors(
    isNew = Color(0xFF0369A1),
    isNewContainer = Color(0xFFE0F2FE),
    isLearning = Color(0xFF92400E),
    isLearningContainer = Color(0xFFFEF3C7),
    isKnown = Color(0xFF047857),
    isKnownContainer = Color(0xFFD1FAE5),
    isMastered = Color(0xFF6D28D9),
    isMasteredContainer = Color(0xFFEDE9FE),
    isDue = Color(0xFF9A3412),
    isDueContainer = Color(0xFFFFEDD5),
)

private val DarkWordStates = WordStateColors(
    isNew = Color(0xFF7DD3FC),
    isNewContainer = Color(0xFF0C4A6E),
    isLearning = Color(0xFFFCD34D),
    isLearningContainer = Color(0xFF451A03),
    isKnown = Color(0xFF6EE7B7),
    isKnownContainer = Color(0xFF064E3B),
    isMastered = Color(0xFFC4B5FD),
    isMasteredContainer = Color(0xFF2E1065),
    isDue = Color(0xFFFDBA74),
    isDueContainer = Color(0xFF431407),
)

fun wordStateColors(dark: Boolean): WordStateColors =
    if (dark) DarkWordStates else LightWordStates

private val Seed = Color(0xFF4C5FD5)

/**
 * Identity roles follow DS v2 D1a (locked spec §3.1). Word-state hues above are
 * contractual and remain untouched by identity-role changes.
 */
val WordVibeLightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF4C5FD5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDEE0FF),
    onPrimaryContainer = Color(0xFF001159),
    secondary = Color(0xFF206C4C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFB7F1CF),
    onSecondaryContainer = Color(0xFF002114),
    tertiary = Color(0xFF8E4957),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFD9DE),
    onTertiaryContainer = Color(0xFF3A0716),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFBF8FF),
    onBackground = Color(0xFF1B1B21),
    surface = Color(0xFFFBF8FF),
    onSurface = Color(0xFF1B1B21),
    surfaceVariant = Color(0xFFE3E1EC),
    onSurfaceVariant = Color(0xFF46464F),
    outline = Color(0xFF767680),
    outlineVariant = Color(0xFFC7C5D0),
    surfaceContainerLow = Color(0xFFF5F2FA),
    surfaceContainer = Color(0xFFEFECF4),
    surfaceContainerHigh = Color(0xFFE9E7EF),
    surfaceContainerHighest = Color(0xFFE4E1E9),
)

val WordVibeDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFBAC3FF),
    onPrimary = Color(0xFF091936),
    primaryContainer = Color(0xFF314190),
    onPrimaryContainer = Color(0xFFDEE0FF),
    secondary = Color(0xFF8CD5AE),
    onSecondary = Color(0xFF003824),
    secondaryContainer = Color(0xFF085333),
    onSecondaryContainer = Color(0xFFB7F1CF),
    tertiary = Color(0xFFFFB1BE),
    onTertiary = Color(0xFF551D2A),
    tertiaryContainer = Color(0xFF6C3341),
    onTertiaryContainer = Color(0xFFFFD9DE),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF131318),
    onBackground = Color(0xFFE4E1E9),
    surface = Color(0xFF131318),
    onSurface = Color(0xFFE4E1E9),
    surfaceVariant = Color(0xFF46464F),
    onSurfaceVariant = Color(0xFFC7C5D0),
    outline = Color(0xFF90909A),
    outlineVariant = Color(0xFF46464F),
    surfaceContainerLow = Color(0xFF1B1B21),
    surfaceContainer = Color(0xFF1F1F25),
    surfaceContainerHigh = Color(0xFF29292F),
    surfaceContainerHighest = Color(0xFF34343A),
)
