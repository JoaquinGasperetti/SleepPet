package com.sleeppet.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val NightBackground = Color(0xFF0B1021)
val NightSurface = Color(0xFF141B34)
val NightSurfaceElevated = Color(0xFF1E2747)
val MoonLavender = Color(0xFFA78BFA)
val StarCyan = Color(0xFF38BDF8)
val DreamMint = Color(0xFF34D399)
val AmberYawn = Color(0xFFFBBF24)
val CoralTired = Color(0xFFFB7185)
val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)

private val SleepPetDarkColorScheme = darkColorScheme(
    primary = MoonLavender,
    secondary = StarCyan,
    tertiary = DreamMint,
    background = NightBackground,
    surface = NightSurface,
    surfaceVariant = NightSurfaceElevated,
    onPrimary = Color(0xFF130D2E),
    onSecondary = Color(0xFF042233),
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary
)

@Composable
fun SleepPetTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SleepPetDarkColorScheme,
        content = content
    )
}
