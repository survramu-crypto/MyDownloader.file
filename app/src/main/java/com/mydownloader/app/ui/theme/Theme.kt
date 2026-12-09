package com.mydownloader.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class AppThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

// QYVRO Signature Neon Colors
val QyvroNeon = Color(0xFF00E676)
val QyvroTeal = Color(0xFF00BFA5)
val QyvroGlow = Color(0xFF69F0AE)

// Legacy aliases kept so existing files compile smoothly during phased upgrade
val BrandRed = QyvroNeon
val BrandRedBright = QyvroGlow
val BrandAccentGreen = QyvroNeon
val DarkBg = Color(0xFF090C10)
val DarkSurface = Color(0xFF11161D)
val DarkCard = Color(0xFF171E27)
val DarkCardElevated = Color(0xFF1E2733)
val TextPrimary = Color(0xFFF3F7FA)
val TextSecondary = Color(0xFF94A3B8)

private val QyvroDarkColorScheme = darkColorScheme(
    primary = QyvroNeon,
    onPrimary = Color(0xFF04140B),
    secondary = QyvroTeal,
    onSecondary = Color(0xFF04140B),
    background = DarkBg,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = DarkCard,
    onSurfaceVariant = TextSecondary,
    outline = Color(0xFF263241),
    error = Color(0xFFFF6E6E)
)

private val QyvroLightColorScheme = lightColorScheme(
    primary = Color(0xFF00A854),
    onPrimary = Color.White,
    secondary = Color(0xFF00897B),
    onSecondary = Color.White,
    background = Color(0xFFF4F7FA),
    onBackground = Color(0xFF0E141B),
    surface = Color.White,
    onSurface = Color(0xFF0E141B),
    surfaceVariant = Color(0xFFE9EFF5),
    onSurfaceVariant = Color(0xFF526071),
    outline = Color(0xFFD0DCE7),
    error = Color(0xFFD32F2F)
)

@Composable
fun QyvroTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (useDark) QyvroDarkColorScheme else QyvroLightColorScheme,
        content = content
    )
}

@Composable
fun MyDownloaderTheme(content: @Composable () -> Unit) {
    QyvroTheme(themeMode = AppThemeMode.DARK, content = content)
}
