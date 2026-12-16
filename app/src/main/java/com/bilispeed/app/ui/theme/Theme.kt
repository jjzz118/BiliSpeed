package com.bilispeed.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BiliPink = Color(0xFFFB7299)
val BiliPinkSoft = Color(0x33FB7299)
val BiliCyan = Color(0xFF23ADE5)
val BiliCyanSoft = Color(0x2823ADE5)

val SurfaceDeep = Color(0xFF0B0D12)
val SurfaceDark = Color(0xFF11141C)
val SurfaceCard = Color(0xFF191D28)
val SurfaceElevated = Color(0xFF232837)
val BorderSubtle = Color(0x1FFFFFFF)

val TextPrimary = Color(0xFFF4F6FB)
val TextSecondary = Color(0xFF969DB2)
val ActiveGreen = Color(0xFF2ED573)

private val BiliDarkScheme = darkColorScheme(
    primary = BiliPink,
    onPrimary = Color.White,
    secondary = BiliCyan,
    onSecondary = Color.White,
    background = SurfaceDeep,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle
)

@Composable
fun BiliSpeedTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BiliDarkScheme,
        content = content
    )
}
