package com.example.sortit.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8CD6AE),
    onPrimary = Color(0xFF003820),
    primaryContainer = Color(0xFF005232),
    onPrimaryContainer = Color(0xFFA7F3C9),
    secondary = Color(0xFFA5D1BC),
    onSecondary = Color(0xFF0E3729),
    secondaryContainer = Color(0xFF274E3E),
    onSecondaryContainer = Color(0xFFC1EED8),
    tertiary = Color(0xFFD8C58D),
    onTertiary = Color(0xFF3B2F06),
    tertiaryContainer = Color(0xFF52451A),
    onTertiaryContainer = Color(0xFFF5E1A7),
    background = EcoBackgroundDark,
    surface = EcoSurfaceDark,
    surfaceVariant = EcoSurfaceVariantDark,
    outline = EcoOutlineDark
)

private val LightColorScheme = lightColorScheme(
    primary = EcoGreenPrimary,
    onPrimary = EcoGreenOnPrimary,
    primaryContainer = EcoGreenPrimaryContainer,
    onPrimaryContainer = EcoGreenOnPrimaryContainer,
    secondary = EcoTealSecondary,
    onSecondary = EcoTealOnSecondary,
    secondaryContainer = EcoTealSecondaryContainer,
    onSecondaryContainer = EcoTealOnSecondaryContainer,
    tertiary = EcoAmberTertiary,
    onTertiary = EcoAmberOnTertiary,
    tertiaryContainer = EcoAmberTertiaryContainer,
    onTertiaryContainer = EcoAmberOnTertiaryContainer,
    background = EcoBackgroundLight,
    surface = EcoSurfaceLight,
    surfaceVariant = EcoSurfaceVariantLight,
    outline = EcoOutlineLight
)

@Composable
fun SortitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
