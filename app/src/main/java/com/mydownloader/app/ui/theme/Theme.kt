package com.mydownloader.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BrandRed = Color(0xFFE53935)
val BrandRedBright = Color(0xFFFF5252)
val BrandAccentGreen = Color(0xFF00C853)
val DarkBg = Color(0xFF0D0F14)
val DarkSurface = Color(0xFF161922)
val DarkCard = Color(0xFF1E222E)
val DarkCardElevated = Color(0xFF252A38)
val TextPrimary = Color(0xFFF4F6FA)
val TextSecondary = Color(0xFF9BA3B4)

private val AppDarkColorScheme = darkColorScheme(
    primary = BrandRed,
    onPrimary = Color.White,
    secondary = BrandAccentGreen,
    onSecondary = Color.Black,
    background = DarkBg,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = DarkCard,
    onSurfaceVariant = TextSecondary,
    error = Color(0xFFFF6E6E)
)

@Composable
fun MyDownloaderTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppDarkColorScheme,
        content = content
    )
}
