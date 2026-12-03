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
    val backdropStart: Color,
    val backdropMid: Color,
    val backdropEnd: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val positive: Color,
    val warning: Color,
    val negative: Color
)

private val LightGlassPalette = GlassPalette(
    glassSurface = Color(0x99FFFFFF),
    glassSurfaceElevated = Color(0xCCFFFFFF),
    glassBorderTop = Color(0xFFFFFFFF),
    glassBorderBottom = Color(0x5964748B),
    backdropStart = Color(0xFFCDE2FF),
    backdropMid = Color(0xFFC2F0E6),
    backdropEnd = Color(0xFFE0E8F9),
    orbPrimary = Color(0x660D9488),
    orbSecondary = Color(0x593B82F6),
    positive = Color(0xFF0F766E),
    warning = Color(0xFFB45309),
    negative = Color(0xFFBE123C)
)

private val DarkGlassPalette = GlassPalette(
    glassSurface = Color(0x8C1E293B),
    glassSurfaceElevated = Color(0xBF1E293B),
    glassBorderTop = Color(0x52FFFFFF),
    glassBorderBottom = Color(0x1F94A3B8),
    backdropStart = Color(0xFF070D1A),
    backdropMid = Color(0xFF0D1D2E),
    backdropEnd = Color(0xFF0A1424),
    orbPrimary = Color(0x3D14B8A6),
    orbSecondary = Color(0x333B82F6),
    positive = Color(0xFF2DD4BF),
    warning = Color(0xFFFBBF24),
    negative = Color(0xFFFB7185)
)

val LocalGlassPalette = staticCompositionLocalOf { LightGlassPalette }
val LocalReducedMotion = staticCompositionLocalOf { false }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0D9488),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF134E4A),
    secondary = Color(0xFF1E3A5F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF1E293B),
    background = Color(0xFFDCE8FA),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFF8FAFC),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF334155),
    outline = Color(0xFF64748B),
    error = Color(0xFFBE123C)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF1E3A5F),
    onSecondaryContainer = Color(0xFFDBEAFE),
    background = Color(0xFF070D1A),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF0F172A),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF64748B),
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
