package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = FlowAccent,
    secondary = FlowAccentDark,
    tertiary = FlowBlue,
    background = FlowDarkBg,
    surface = FlowDarkBg2,
    surfaceVariant = FlowDarkBg3,
    onPrimary = FlowText,
    onSecondary = FlowText,
    onBackground = FlowText,
    onSurface = FlowText,
    onSurfaceVariant = FlowTextSecondary,
    outline = FlowBorder
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force modern FlowTax dark luxury mode by default
    dynamicColor: Boolean = false, // Keep the custom branding premium feel
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
