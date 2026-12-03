package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ConsoleDarkColorScheme = darkColorScheme(
    primary = ConsoleTextPrimary,
    onPrimary = ConsoleObsidian,
    primaryContainer = ConsoleElectricBlue,
    onPrimaryContainer = ConsoleTextPrimary,
    secondary = ConsoleIceCyan,
    onSecondary = ConsoleObsidian,
    secondaryContainer = ConsoleDeepNavy,
    onSecondaryContainer = ConsoleTextPrimary,
    tertiary = ConsoleSoftGold,
    onTertiary = ConsoleObsidian,
    background = ConsoleObsidian,
    onBackground = ConsoleTextPrimary,
    surface = ConsoleMidnight,
    onSurface = ConsoleTextPrimary,
    surfaceVariant = ConsoleSurfaceElevated,
    onSurfaceVariant = ConsoleTextSecondary,
    outline = ConsoleCardBorder,
    error = ConsoleError,
    onError = ConsoleTextPrimary
)

val ConsoleShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun HorizonHomeTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ConsoleDarkColorScheme,
        typography = ConsoleTypography,
        shapes = ConsoleShapes,
        content = content
    )
}
