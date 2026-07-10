package com.smithware.nextup.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SignalRed = Color(0xFFE04D3A)
private val FreshGreen = Color(0xFF1F8A70)
private val Paper = Color(0xFFF7F5EF)
private val Ink = Color(0xFF191A1A)
private val Slate = Color(0xFF38404A)

private val LightColors = lightColorScheme(
    primary = FreshGreen,
    onPrimary = Color.White,
    secondary = SignalRed,
    onSecondary = Color.White,
    tertiary = Slate,
    background = Paper,
    onBackground = Ink,
    surface = Color(0xFFFFFCF7),
    onSurface = Ink,
    surfaceVariant = Color(0xFFE2E5DE),
    onSurfaceVariant = Slate,
    outline = Color(0xFF747B75)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF69D2B6),
    onPrimary = Color(0xFF05372E),
    secondary = Color(0xFFFFA194),
    onSecondary = Color(0xFF4D100A),
    tertiary = Color(0xFFC4CED9),
    background = Color(0xFF101313),
    onBackground = Color(0xFFE7E9E3),
    surface = Color(0xFF1A1E1E),
    onSurface = Color(0xFFE7E9E3),
    surfaceVariant = Color(0xFF303636),
    onSurfaceVariant = Color(0xFFC5CCC7),
    outline = Color(0xFF8B9490)
)

@Composable
fun NextUpTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = androidx.compose.material3.Typography(),
        content = content
    )
}
