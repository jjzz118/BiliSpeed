package com.bilispeed.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.bilispeed.app.data.SpeedPrefs

val BiliPink = Color(0xFFFB7299)
val BiliCyan = Color(0xFF23ADE5)
val ActiveGreen = Color(0xFF22C55E)

@Immutable
data class BiliColorTokens(
    val isDark: Boolean,
    val bgDeep: Color,
    val bgSurface: Color,
    val bgCard: Color,
    val bgElevated: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val pinkSoft: Color,
    val cyanSoft: Color,
    val greenSoft: Color
)

val DarkTokens = BiliColorTokens(
    isDark = true,
    bgDeep = Color(0xFF0B0D12),
    bgSurface = Color(0xFF11141C),
    bgCard = Color(0xFF191D28),
    bgElevated = Color(0xFF232837),
    borderSubtle = Color(0x1FFFFFFF),
    textPrimary = Color(0xFFF4F6FB),
    textSecondary = Color(0xFF969DB2),
    pinkSoft = Color(0x33FB7299),
    cyanSoft = Color(0x2823ADE5),
    greenSoft = Color(0x2422C55E)
)

val LightTokens = BiliColorTokens(
    isDark = false,
    bgDeep = Color(0xFFF3F5F9),
    bgSurface = Color(0xFFFFFFFF),
    bgCard = Color(0xFFF6F7FB),
    bgElevated = Color(0xFFEBEEF5),
    borderSubtle = Color(0x180F172A),
    textPrimary = Color(0xFF141824),
    textSecondary = Color(0xFF646D82),
    pinkSoft = Color(0x1FFB7299),
    cyanSoft = Color(0x1C23ADE5),
    greenSoft = Color(0x1E22C55E)
)

val LocalBiliColors = staticCompositionLocalOf { DarkTokens }

private val BiliDarkScheme = darkColorScheme(
    primary = BiliPink,
    onPrimary = Color.White,
    secondary = BiliCyan,
    onSecondary = Color.White,
    background = DarkTokens.bgDeep,
    onBackground = DarkTokens.textPrimary,
    surface = DarkTokens.bgSurface,
    onSurface = DarkTokens.textPrimary,
    surfaceVariant = DarkTokens.bgCard,
    onSurfaceVariant = DarkTokens.textSecondary,
    outline = DarkTokens.borderSubtle
)

private val BiliLightScheme = lightColorScheme(
    primary = BiliPink,
    onPrimary = Color.White,
    secondary = BiliCyan,
    onSecondary = Color.White,
    background = LightTokens.bgDeep,
    onBackground = LightTokens.textPrimary,
    surface = LightTokens.bgSurface,
    onSurface = LightTokens.textPrimary,
    surfaceVariant = LightTokens.bgCard,
    onSurfaceVariant = LightTokens.textSecondary,
    outline = LightTokens.borderSubtle
)

@Composable
fun BiliSpeedTheme(
    themeMode: Int = SpeedPrefs.THEME_SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        SpeedPrefs.THEME_LIGHT -> false
        SpeedPrefs.THEME_DARK -> true
        else -> isSystemInDarkTheme()
    }
    val tokens = if (useDark) DarkTokens else LightTokens
    val scheme = if (useDark) BiliDarkScheme else BiliLightScheme

    CompositionLocalProvider(LocalBiliColors provides tokens) {
        MaterialTheme(
            colorScheme = scheme,
            content = content
        )
    }
}
