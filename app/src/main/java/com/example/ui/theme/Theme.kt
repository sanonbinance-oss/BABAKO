package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorOutlineSubtle = BorderLight

private val BabakoLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = SurfaceWhite,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldDark,
    secondary = AmberAccent,
    onSecondary = SurfaceWhite,
    secondaryContainer = AmberSoft,
    onSecondaryContainer = AmberDark,
    tertiary = VerifiedGreen,
    onTertiary = SurfaceWhite,
    tertiaryContainer = VerifiedGreenSoft,
    onTertiaryContainer = VerifiedGreen,
    background = BgClean,
    onBackground = InkDark,
    surface = SurfaceWhite,
    onSurface = InkDark,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = InkSlate,
    outline = BorderLight,
    outlineVariant = ColorOutlineSubtle,
    error = FasoRed,
    onError = SurfaceWhite,
    errorContainer = FasoRedSoft,
    onErrorContainer = FasoRed
)

val FasoShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun FasoGrosTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BabakoLightColorScheme,
        typography = FasoTypography,
        shapes = FasoShapes,
        content = content
    )
}
