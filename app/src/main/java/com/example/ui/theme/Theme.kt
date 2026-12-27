package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CoopForgeColorScheme = darkColorScheme(
    primary = StudioCyan,
    onPrimary = Color(0xFF031A29),
    primaryContainer = StudioCyanContainer,
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = StudioAmber,
    onSecondary = Color(0xFF281400),
    secondaryContainer = StudioAmberContainer,
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = StudioEmerald,
    onTertiary = Color(0xFF022419),
    tertiaryContainer = StudioEmeraldContainer,
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = StudioObsidian,
    onBackground = StudioTextPrimary,
    surface = StudioObsidian,
    onSurface = StudioTextPrimary,
    surfaceVariant = StudioCard,
    onSurfaceVariant = StudioTextSecondary,
    surfaceContainerLowest = StudioObsidian,
    surfaceContainerLow = StudioSlate,
    surfaceContainer = StudioCard,
    surfaceContainerHigh = StudioElevated,
    surfaceContainerHighest = Color(0xFF2B334B),
    outline = StudioBorder,
    outlineVariant = StudioGrid,
    error = StudioRuby,
    onError = Color(0xFFFFFFFF),
    errorContainer = StudioRubyContainer,
    onErrorContainer = Color(0xFFFECDD3)
)

val CoopForgeShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun CoopForgeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CoopForgeColorScheme,
        typography = Typography,
        shapes = CoopForgeShapes,
        content = content
    )
}
