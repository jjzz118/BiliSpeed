package com.bilispeed.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BiliPink = Color(0xFFFB7299)
val BiliPinkDark = Color(0xFFD84B75)
val BiliCyan = Color(0xFF00AEEC)
val SurfaceDark = Color(0xFF121318)
val SurfaceCard = Color(0xFF1C1E26)
val SurfaceElevated = Color(0xFF262936)
val TextPrimary = Color(0xFFF3F4F8)
val TextSecondary = Color(0xFF9EA3B5)
val ActiveGreen = Color(0xFF2ED573)

private val BiliDarkScheme = darkColorScheme(
    primary = BiliPink,
    onPrimary = Color.White,
    secondary = BiliCyan,
    onSecondary = Color.White,
    background = SurfaceDark,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary
)

@Composable
fun BiliSpeedTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BiliDarkScheme,
        content = content
    )
}
