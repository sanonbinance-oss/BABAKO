package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorOutlineSubtle = androidx.compose.ui.graphics.Color(0xFFCBD5E1)

private val FasoLightColorScheme = lightColorScheme(
    primary = FasoOrange,
    onPrimary = FasoWhite,
    primaryContainer = FasoOrangeSoft,
    onPrimaryContainer = FasoOrangeDark,
    secondary = FasoNavy,
    onSecondary = FasoWhite,
    secondaryContainer = FasoSurfaceAlt,
    onSecondaryContainer = FasoNavy,
    tertiary = FasoGreen,
    onTertiary = FasoWhite,
    tertiaryContainer = FasoGreenSoft,
    onTertiaryContainer = FasoGreenDark,
    background = FasoOffWhite,
    onBackground = FasoNavy,
    surface = FasoWhite,
    onSurface = FasoNavy,
    surfaceVariant = FasoSurfaceAlt,
    onSurfaceVariant = FasoSlate,
    outline = FasoSlateBorder,
    outlineVariant = ColorOutlineSubtle,
    error = FasoRed,
    onError = FasoWhite,
    errorContainer = FasoRedSoft,
    onErrorContainer = FasoRed
)

val FasoShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun FasoGrosTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FasoLightColorScheme,
        typography = FasoTypography,
        shapes = FasoShapes,
        content = content
    )
}
