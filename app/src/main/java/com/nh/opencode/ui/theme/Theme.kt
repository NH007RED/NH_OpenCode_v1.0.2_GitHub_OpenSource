package com.nh.opencode.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

@Immutable
data class ClaudePalette(
    val isDark: Boolean,
    val bgPrimary: Color,
    val bgElevated: Color,
    val bgSurface: Color,
    val bgCodeBlock: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentTerracotta: Color,
    val accentSoft: Color,
    val verifyGreen: Color,
    val statusGreen: Color,
    val diffAddedBg: Color,
    val diffAddedText: Color,
    val diffRemovedBg: Color,
    val diffRemovedText: Color,
    val syntaxKeyword: Color,
    val syntaxString: Color,
    val syntaxType: Color,
    val syntaxComment: Color,
)

val ClaudeLightPalette = ClaudePalette(
    isDark = false,
    bgPrimary = Color(0xFFFAFAFA),
    bgElevated = Color(0xFFFFFFFF),
    bgSurface = Color(0xFFEBEBEB),
    bgCodeBlock = Color(0xFFF3F3F3),
    borderSubtle = Color(0xFFE4E4E4),
    textPrimary = Color(0xFF111111),
    textSecondary = Color(0xFF6B6B6B),
    accentTerracotta = Color(0xFF111111),
    accentSoft = Color(0x14111111),
    verifyGreen = Color(0xFF22C55E),
    statusGreen = Color(0xFF15803D),
    diffAddedBg = Color(0xFFE6F4EA),
    diffAddedText = Color(0xFF137333),
    diffRemovedBg = Color(0xFFFCE8E6),
    diffRemovedText = Color(0xFFC5221F),
    syntaxKeyword = Color(0xFF111111),
    syntaxString = Color(0xFF3F3F46),
    syntaxType = Color(0xFF27272A),
    syntaxComment = Color(0xFF71717A),
)

val ClaudeDarkPalette = ClaudePalette(
    isDark = true,
    bgPrimary = Color(0xFF0A0A0A),
    bgElevated = Color(0xFF141414),
    bgSurface = Color(0xFF1F1F1F),
    bgCodeBlock = Color(0xFF121212),
    borderSubtle = Color(0xFF2B2B2B),
    textPrimary = Color(0xFFFAFAFA),
    textSecondary = Color(0xFF9E9E9E),
    accentTerracotta = Color(0xFF2C2C2C),
    accentSoft = Color(0x28FFFFFF),
    verifyGreen = Color(0xFF22C55E),
    statusGreen = Color(0xFF4ADE80),
    diffAddedBg = Color(0xFF1F3B27),
    diffAddedText = Color(0xFF81C784),
    diffRemovedBg = Color(0xFF422121),
    diffRemovedText = Color(0xFFEF9A9A),
    syntaxKeyword = Color(0xFFFFFFFF),
    syntaxString = Color(0xFFD4D4D8),
    syntaxType = Color(0xFFE4E4E7),
    syntaxComment = Color(0xFF8A8A8E),
)

val LocalClaudePalette = staticCompositionLocalOf { ClaudeLightPalette }

private val ClaudeTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Normal, fontSize = 32.sp, lineHeight = 38.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
)

@Composable
fun NHOpenCodeTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) ClaudeDarkPalette else ClaudeLightPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.accentTerracotta,
            onPrimary = Color.White,
            background = palette.bgPrimary,
            onBackground = palette.textPrimary,
            surface = palette.bgElevated,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.bgSurface,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderSubtle,
        )
    } else {
        lightColorScheme(
            primary = palette.accentTerracotta,
            onPrimary = Color.White,
            background = palette.bgPrimary,
            onBackground = palette.textPrimary,
            surface = palette.bgElevated,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.bgSurface,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderSubtle,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = palette.bgPrimary.toArgb()
                window.navigationBarColor = palette.bgPrimary.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalClaudePalette provides palette) {
        MaterialTheme(colorScheme = colorScheme, typography = ClaudeTypography, content = content)
    }
}
