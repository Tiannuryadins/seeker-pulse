package com.seeker_pulse_app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val Scheme = darkColorScheme(
    primary = Green,
    secondary = Purple,
    background = Bg,
    surface = Card,
    onPrimary = DarkOnAccent,
    onBackground = Ink,
    onSurface = Ink,
    onSurfaceVariant = Muted,
    outline = CardBorder,
)

@Composable
fun SeekerPulseAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = Typography, content = content)
}
