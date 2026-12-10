package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkSpaceColorScheme = darkColorScheme(
    primary = CyanButton,
    onPrimary = SpaceBg,
    primaryContainer = SpaceSurfaceAlt,
    onPrimaryContainer = CyanSoft,
    secondary = BlueAccent,
    onSecondary = TextWhite,
    secondaryContainer = SpaceSurface,
    onSecondaryContainer = CyanPrimary,
    tertiary = EmeraldPix,
    onTertiary = SpaceBg,
    error = RedBoss,
    onError = TextWhite,
    background = SpaceBg,
    onBackground = TextWhite,
    surface = SpaceSurface,
    onSurface = TextWhite,
    surfaceVariant = SpaceSurfaceAlt,
    onSurfaceVariant = SlateLight,
    outline = HoloPanelBorder,
)

@Composable
fun LoritosFutureTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkSpaceColorScheme,
        typography = AppTypography,
        content = content,
    )
}
