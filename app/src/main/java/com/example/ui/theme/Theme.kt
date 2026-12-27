package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = OnTerracotta,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = SageSecondary,
    onSecondary = OnSage,
    secondaryContainer = SageContainer,
    onSecondaryContainer = OnSageContainer,
    tertiary = AmberTertiary,
    onTertiary = OnAmber,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    background = StudioCreamBg,
    onBackground = StudioInk,
    surface = StudioPaperSurface,
    onSurface = StudioInk,
    surfaceVariant = StudioSurfaceHigh,
    onSurfaceVariant = StudioInkMuted,
    surfaceContainerLowest = StudioPaperSurface,
    surfaceContainerLow = StudioCreamBg,
    surfaceContainer = StudioSurfaceHigh,
    surfaceContainerHigh = StudioSurfaceHighest,
    surfaceContainerHighest = StudioOutlineVariant,
    outline = StudioOutline,
    outlineVariant = StudioOutlineVariant,
    error = DangerColor
)

private val DarkColorScheme = darkColorScheme(
    primary = NightTerracotta,
    onPrimary = OnNightTerracotta,
    primaryContainer = NightTerracottaContainer,
    onPrimaryContainer = OnNightTerracottaContainer,
    secondary = NightSage,
    onSecondary = OnNightSage,
    secondaryContainer = NightSageContainer,
    onSecondaryContainer = OnNightSageContainer,
    tertiary = NightAmber,
    onTertiary = OnNightAmber,
    tertiaryContainer = NightAmberContainer,
    onTertiaryContainer = OnNightAmberContainer,
    background = NightStudioBg,
    onBackground = NightInk,
    surface = NightStudioSurface,
    onSurface = NightInk,
    surfaceVariant = NightStudioSurfaceHigh,
    onSurfaceVariant = NightInkMuted,
    surfaceContainerLowest = NightStudioBg,
    surfaceContainerLow = NightStudioSurface,
    surfaceContainer = NightStudioSurfaceHigh,
    surfaceContainerHigh = NightStudioSurfaceHighest,
    surfaceContainerHighest = NightOutline,
    outline = NightOutline,
    outlineVariant = NightOutlineVariant,
    error = NightDangerColor
)

val MySpaceShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MySpaceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = MySpaceShapes
    ) {
        CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground) {
            content()
        }
    }
}
