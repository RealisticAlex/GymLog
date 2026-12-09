package com.gymlog.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val GymBg = Color(0xFF0D0F14)
val GymSurface = Color(0xFF171A21)
val GymSurfaceVariant = Color(0xFF232732)
val GymBorder = Color(0xFF2A303E)
val GymLime = Color(0xFFC6F432)
val GymSuccess = Color(0xFF22C55E)
val GymOrange = Color(0xFFFF8A3D)
val GymBlue = Color(0xFF38BDF8)
val GymDanger = Color(0xFFEF4444)
val GymTextPrimary = Color(0xFFF3F5F7)
val GymTextMuted = Color(0xFF8B93A5)

private val GymDarkColorScheme = darkColorScheme(
    primary = GymLime,
    onPrimary = GymBg,
    background = GymBg,
    onBackground = GymTextPrimary,
    surface = GymSurface,
    onSurface = GymTextPrimary,
    surfaceVariant = GymSurfaceVariant,
    onSurfaceVariant = GymTextMuted,
    secondary = GymOrange,
    tertiary = GymSuccess,
    outline = GymBorder
)

@Composable
fun GymLogTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GymDarkColorScheme,
        content = content
    )
}
