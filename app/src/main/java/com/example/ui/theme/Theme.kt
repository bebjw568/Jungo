package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val JungoDarkColorScheme = darkColorScheme(
    primary = BananaGold,
    onPrimary = ForestInk,
    primaryContainer = SageOliveDark,
    onPrimaryContainer = CreamText,
    secondary = JungoMint,
    onSecondary = ForestInk,
    secondaryContainer = CanopySurfaceVariant,
    onSecondaryContainer = CreamText,
    tertiary = JungoCoral,
    onTertiary = CreamText,
    background = CanopyDeep,
    onBackground = CreamText,
    surface = CanopySurface,
    onSurface = CreamText,
    surfaceVariant = CanopySurfaceVariant,
    onSurfaceVariant = MutedLeafText,
    outline = CanopyBorder
)

val JungoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun JungoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JungoDarkColorScheme,
        typography = Typography,
        shapes = JungoShapes,
        content = content
    )
}
