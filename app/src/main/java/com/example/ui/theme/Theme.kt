package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class NovaTokens(
    val isDark: Boolean,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassBorder: Color,
    val glassBorderAccent: Color,
    val navBarSurface: Color,
    val ambientTop: Color,
    val ambientGlow: Color,
    val accentBlue: Color,
    val accentViolet: Color,
    val accentCyan: Color,
    val success: Color,
    val warning: Color,
    val danger: Color
)

private val DarkNovaTokens = NovaTokens(
    isDark = true,
    glassSurface = Color(0xCC121936),
    glassSurfaceElevated = Color(0xE01A244A),
    glassBorder = NovaGlassBorderDark,
    glassBorderAccent = NovaGlassBorderHighlightDark,
    navBarSurface = Color(0xE60E152E),
    ambientTop = Color(0xFF0A1230),
    ambientGlow = Color(0xFF1F164A),
    accentBlue = NovaSapphireGlow,
    accentViolet = NovaVioletSoft,
    accentCyan = NovaCyan,
    success = NovaEmerald,
    warning = NovaAmber,
    danger = NovaRose
)

private val LightNovaTokens = NovaTokens(
    isDark = false,
    glassSurface = Color(0xEBFDFEFF),
    glassSurfaceElevated = Color(0xF7FFFFFF),
    glassBorder = NovaGlassBorderLight,
    glassBorderAccent = NovaGlassBorderHighlightLight,
    navBarSurface = Color(0xF0FFFFFF),
    ambientTop = Color(0xFFE7EEFF),
    ambientGlow = Color(0xFFEDE8FF),
    accentBlue = NovaSapphireLight,
    accentViolet = NovaVioletLight,
    accentCyan = Color(0xFF0284C7),
    success = Color(0xFF059669),
    warning = Color(0xFFD97706),
    danger = Color(0xFFE11D48)
)

val LocalNovaTokens = staticCompositionLocalOf { DarkNovaTokens }

object NovaTheme {
    val tokens: NovaTokens
        @Composable get() = LocalNovaTokens.current
}

private val DarkColorScheme = darkColorScheme(
    primary = NovaSapphireGlow,
    onPrimary = Color(0xFF04102B),
    primaryContainer = Color(0xFF1E3266),
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondary = NovaVioletSoft,
    onSecondary = Color(0xFF1C0942),
    secondaryContainer = Color(0xFF2E1E5C),
    onSecondaryContainer = Color(0xFFE9DEFF),
    tertiary = NovaCyan,
    onTertiary = Color(0xFF002033),
    background = NovaObsidian,
    onBackground = NovaTextPrimaryDark,
    surface = NovaMidnight,
    onSurface = NovaTextPrimaryDark,
    surfaceVariant = NovaSlateSurface,
    onSurfaceVariant = NovaTextSecondaryDark,
    surfaceContainerLowest = NovaObsidian,
    surfaceContainerLow = NovaMidnight,
    surfaceContainer = NovaDeepNavy,
    surfaceContainerHigh = NovaSlateSurface,
    surfaceContainerHighest = NovaElevatedSurface,
    outline = Color(0xFF2C3966),
    outlineVariant = Color(0xFF1E294D),
    error = NovaRose,
    onError = Color(0xFF2A040E)
)

private val LightColorScheme = lightColorScheme(
    primary = NovaSapphireLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF0E2A6E),
    secondary = NovaVioletLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF2E1065),
    tertiary = Color(0xFF0284C7),
    onTertiary = Color.White,
    background = NovaPearlBackground,
    onBackground = NovaTextPrimaryLight,
    surface = NovaPearlSurface,
    onSurface = NovaTextPrimaryLight,
    surfaceVariant = NovaPearlSurfaceAlt,
    onSurfaceVariant = NovaTextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFF),
    surfaceContainer = NovaPearlSurface,
    surfaceContainerHigh = NovaPearlSurfaceAlt,
    surfaceContainerHighest = NovaPearlSurfaceHigh,
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFE11D48),
    onError = Color.White
)

private val NovaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun PDFNovaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isArabic: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val tokens = if (darkTheme) DarkNovaTokens else LightNovaTokens
    val typography = buildNovaTypography(isArabic = isArabic)

    CompositionLocalProvider(LocalNovaTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = NovaShapes,
            content = content
        )
    }
}
