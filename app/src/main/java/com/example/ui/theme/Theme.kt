package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DreadDarkColorScheme = darkColorScheme(
    primary = BloodCrimsonBright,
    onPrimary = BoneWhite,
    primaryContainer = BloodCrimsonContainer,
    onPrimaryContainer = BoneWhite,
    secondary = BrassGold,
    onSecondary = DreadVoid,
    secondaryContainer = BrassGoldContainer,
    onSecondaryContainer = BrassGoldBright,
    tertiary = SpectralTeal,
    onTertiary = DreadVoid,
    tertiaryContainer = SpectralTealContainer,
    onTertiaryContainer = SpectralTeal,
    background = DreadVoid,
    onBackground = BoneWhite,
    surface = DreadSurface,
    onSurface = BoneWhite,
    surfaceVariant = DreadSurfaceElevated,
    onSurfaceVariant = FogAsh,
    outline = DreadBorder,
    outlineVariant = DreadSurfaceHigh,
    error = BloodCrimsonBright,
    onError = BoneWhite
)

private val DreadShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun DreadHavenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DreadDarkColorScheme,
        typography = DreadTypography,
        shapes = DreadShapes,
        content = content
    )
}
