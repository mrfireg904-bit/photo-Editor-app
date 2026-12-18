package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val LuminaCutColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = StudioObsidian,
    secondary = SoftIndigo,
    onSecondary = StudioOffWhite,
    tertiary = StudioCoral,
    onTertiary = StudioOffWhite,
    background = StudioObsidian,
    onBackground = StudioOffWhite,
    surface = StudioSlate,
    onSurface = StudioOffWhite,
    surfaceVariant = StudioCard,
    onSurfaceVariant = StudioMuted,
    outline = StudioDivider
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LuminaCutColorScheme,
        typography = AppTypography,
        content = content
    )
}
