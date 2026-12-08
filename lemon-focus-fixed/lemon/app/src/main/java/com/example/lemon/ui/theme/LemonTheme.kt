package com.example.lemon.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// ── Lemon brand palette ───────────────────────────────────────────────────────
private val LemonYellow = Color(0xFFFFD600)
private val LemonYellowDark = Color(0xFFF9A825)
private val ZestGreen = Color(0xFF43A047)
private val ZestGreenDark = Color(0xFF2E7D32)
private val PulpOrange = Color(0xFFFF6D00)

private val LightColors = lightColorScheme(
    primary = ZestGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC8E6C9),
    onPrimaryContainer = Color(0xFF1B5E20),
    secondary = LemonYellow,
    onSecondary = Color(0xFF212121),
    secondaryContainer = Color(0xFFFFF9C4),
    onSecondaryContainer = Color(0xFF4E4B00),
    tertiary = PulpOrange,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE0B2),
    onTertiaryContainer = Color(0xFF4E2600),
    error = Color(0xFFB00020),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFAFAF0),
    onBackground = Color(0xFF1A1C18),
    surface = Color(0xFFFAFAF0),
    onSurface = Color(0xFF1A1C18),
    surfaceVariant = Color(0xFFEEF0E6),
    onSurfaceVariant = Color(0xFF42493E)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF66BB6A),
    onPrimary = Color(0xFF003909),
    primaryContainer = ZestGreenDark,
    onPrimaryContainer = Color(0xFFC8E6C9),
    secondary = LemonYellowDark,
    onSecondary = Color(0xFF212121),
    secondaryContainer = Color(0xFF4E4B00),
    onSecondaryContainer = Color(0xFFFFF9C4),
    tertiary = PulpOrange,
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF4E2600),
    onTertiaryContainer = Color(0xFFFFE0B2),
    error = Color(0xFFCF6679),
    errorContainer = Color(0xFF8C0019),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF1A1C18),
    onBackground = Color(0xFFE2E3DA),
    surface = Color(0xFF1A1C18),
    onSurface = Color(0xFFE2E3DA),
    surfaceVariant = Color(0xFF42493E),
    onSurfaceVariant = Color(0xFFC2C9BC)
)

@Composable
fun LemonTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
