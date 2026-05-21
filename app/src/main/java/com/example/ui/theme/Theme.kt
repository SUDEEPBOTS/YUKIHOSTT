package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CustomDarkColorScheme = darkColorScheme(
    primary = PrimaryNeon,
    onPrimary = BackgroundSpace,
    secondary = SecondarySlate,
    onSecondary = Color.White,
    tertiary = TertiaryAmethyst,
    onTertiary = Color.White,
    background = BackgroundSpace,
    onBackground = StatusTextLight,
    surface = SurfaceConsole,
    onSurface = StatusTextLight,
    surfaceVariant = CardBorderGlow,
    onSurfaceVariant = StatusTextLight,
    error = StatusRed,
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    // Force dark console mode to keep unified premium design
    MaterialTheme(
        colorScheme = CustomDarkColorScheme,
        typography = Typography,
        content = content
    )
}
