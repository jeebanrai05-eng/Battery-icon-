package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = BerryPrimary,
    onPrimary = Color.White,
    primaryContainer = BerryContainer,
    onPrimaryContainer = BerryOnContainer,
    secondary = MeadowSecondary,
    onSecondary = Color.White,
    secondaryContainer = MeadowContainer,
    onSecondaryContainer = MeadowOnContainer,
    tertiary = SunTertiary,
    onTertiary = Color.White,
    tertiaryContainer = SunContainer,
    onTertiaryContainer = SunOnContainer,
    background = BlushBackground,
    onBackground = PlumText,
    surface = CardSurfaceLight,
    onSurface = PlumText,
    surfaceVariant = SoftSurfaceVariantLight,
    onSurfaceVariant = MutedPlumText,
    outline = OutlineLight
)

private val DarkColors = darkColorScheme(
    primary = BerryPrimaryDark,
    onPrimary = Color(0xFF47001B),
    primaryContainer = Color(0xFF6B0C33),
    onPrimaryContainer = BerryContainer,
    secondary = MeadowSecondaryDark,
    onSecondary = Color(0xFF003824),
    secondaryContainer = Color(0xFF005236),
    onSecondaryContainer = MeadowContainer,
    tertiary = SunTertiaryDark,
    onTertiary = Color(0xFF452800),
    tertiaryContainer = Color(0xFF653E00),
    onTertiaryContainer = SunContainer,
    background = PlumBackgroundDark,
    onBackground = CreamTextDark,
    surface = CardSurfaceDark,
    onSurface = CreamTextDark,
    surfaceVariant = SoftSurfaceVariantDark,
    onSurfaceVariant = MutedCreamDark,
    outline = OutlineDark
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
