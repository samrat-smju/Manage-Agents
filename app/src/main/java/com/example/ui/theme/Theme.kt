package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ThizDarkColorScheme = darkColorScheme(
    primary = ThizEmerald,
    onPrimary = Color(0xFF042117),
    primaryContainer = Color(0xFF0A3B2B),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = ThizCyan,
    onSecondary = Color(0xFF052229),
    secondaryContainer = Color(0xFF0D3642),
    onSecondaryContainer = Color(0xFFA5F3FC),
    tertiary = ThizAmber,
    onTertiary = Color(0xFF2A1800),
    tertiaryContainer = Color(0xFF422804),
    onTertiaryContainer = Color(0xFFFDE68A),
    error = ThizRose,
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFF4C0D1B),
    onErrorContainer = Color(0xFFFECDD3),
    background = ObsidianBg,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = ObsidianTextSecondary,
    surfaceContainerHigh = ObsidianSurfaceElevated,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF1F2A38)
)

private val ThizLightColorScheme = lightColorScheme(
    primary = ThizEmeraldDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF0891B2),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF164E63),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337),
    background = SlateLightBg,
    onBackground = SlateLightTextPrimary,
    surface = SlateLightSurface,
    onSurface = SlateLightTextPrimary,
    surfaceVariant = SlateLightSurfaceVariant,
    onSurfaceVariant = SlateLightTextSecondary,
    outline = SlateLightOutline,
    outlineVariant = Color(0xFFE2E8F0)
)

val ThizShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ThizTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ThizDarkColorScheme else ThizLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ThizTypography,
        shapes = ThizShapes,
        content = content
    )
}
