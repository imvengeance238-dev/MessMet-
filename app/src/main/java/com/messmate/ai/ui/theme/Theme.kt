package com.messmate.ai.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.messmate.ai.domain.model.AppLanguage
import com.messmate.ai.domain.model.ThemeMode

@Immutable
data class GlassPalette(
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val backdropTop: Color,
    val backdropBottom: Color,
    val positive: Color,
    val warning: Color,
    val negative: Color
)

private val LightGlassPalette = GlassPalette(
    glassSurface = Color(0xCCFFFFFF),
    glassSurfaceElevated = Color(0xF2FFFFFF),
    glassBorderTop = Color(0xFFFFFFFF),
    glassBorderBottom = Color(0x2E64748B),
    backdropTop = Color(0xFFF3F5F9),
    backdropBottom = Color(0xFFE7ECF4),
    positive = Color(0xFF0F766E),
    warning = Color(0xFFB45309),
    negative = Color(0xFFBE123C)
)

private val DarkGlassPalette = GlassPalette(
    glassSurface = Color(0xB319202B),
    glassSurfaceElevated = Color(0xD9202938),
    glassBorderTop = Color(0x33FFFFFF),
    glassBorderBottom = Color(0x1494A3B8),
    backdropTop = Color(0xFF0B0E14),
    backdropBottom = Color(0xFF131822),
    positive = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    negative = Color(0xFFFB7185)
)

val LocalGlassPalette = staticCompositionLocalOf { LightGlassPalette }
val LocalReducedMotion = staticCompositionLocalOf { false }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0F172A),
    secondary = Color(0xFF334155),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color(0xFF0F172A),
    background = Color(0xFFF0F3F8),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFF94A3B8),
    error = Color(0xFFBE123C)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF1E293B),
    onPrimaryContainer = Color(0xFFF1F5F9),
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color(0xFFE2E8F0),
    background = Color(0xFF0B0E14),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF161C26),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF475569),
    error = Color(0xFFFB7185)
)

private val MessMateTypography = Typography(
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 19.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun MessMateTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    language: AppLanguage = AppLanguage.ENGLISH,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val glassPalette = if (isDark) DarkGlassPalette else LightGlassPalette
    val strings = stringsFor(language)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MessMateTypography
    ) {
        CompositionLocalProvider(
            LocalGlassPalette provides glassPalette,
            LocalReducedMotion provides reducedMotion,
            LocalStrings provides strings,
            LocalContentColor provides colorScheme.onBackground
        ) {
            content()
        }
    }
}
