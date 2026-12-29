package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val WardLightColorScheme = lightColorScheme(
    primary = MedTealPrimary,
    onPrimary = MedTealOnPrimary,
    primaryContainer = MedTealContainer,
    onPrimaryContainer = Color(0xFF042D3B),
    secondary = MedSlateSecondary,
    onSecondary = MedTealOnPrimary,
    secondaryContainer = MedSlateContainer,
    onSecondaryContainer = LightOnSurface,
    tertiary = MedIndigoTertiary,
    onTertiary = MedTealOnPrimary,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LightClinicalPalette.critical,
    errorContainer = LightClinicalPalette.criticalContainer,
    onErrorContainer = LightClinicalPalette.onCriticalContainer
)

private val WardDarkColorScheme = darkColorScheme(
    primary = MedTealPrimaryDark,
    onPrimary = MedTealOnPrimaryDark,
    primaryContainer = MedTealContainerDark,
    onPrimaryContainer = MedTealContainer,
    secondary = MedSlateSecondaryDark,
    onSecondary = DarkBackground,
    secondaryContainer = MedSlateContainerDark,
    onSecondaryContainer = DarkOnSurface,
    tertiary = MedIndigoTertiaryDark,
    onTertiary = DarkBackground,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkClinicalPalette.critical,
    errorContainer = DarkClinicalPalette.criticalContainer,
    onErrorContainer = DarkClinicalPalette.onCriticalContainer
)

private val WardShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun WardFlowTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) WardDarkColorScheme else WardLightColorScheme
    val clinicalPalette = if (darkTheme) DarkClinicalPalette else LightClinicalPalette

    CompositionLocalProvider(LocalClinicalPalette provides clinicalPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WardTypography,
            shapes = WardShapes,
            content = content
        )
    }
}

object WardTheme {
    val clinical: ClinicalPalette
        @Composable
        get() = LocalClinicalPalette.current
}
