package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SunDarkColorScheme = darkColorScheme(
    primary = SolarAmber,
    onPrimary = ObsidianNight,
    primaryContainer = Color(0xFF451A03),
    onPrimaryContainer = SolarCream,
    secondary = GuardianMint,
    onSecondary = ObsidianNight,
    secondaryContainer = Color(0xFF064E3B),
    onSecondaryContainer = GuardianSoftBg,
    tertiary = AlertCrimson,
    onTertiary = Color.White,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    background = ObsidianNight,
    onBackground = Color(0xFFF8FAFC),
    surface = ObsidianSurface,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF1E293B)
)

private val SunLightColorScheme = lightColorScheme(
    primary = SolarAmberDeep,
    onPrimary = Color.White,
    primaryContainer = SolarCream,
    onPrimaryContainer = Color(0xFF78350F),
    secondary = GuardianTeal,
    onSecondary = Color.White,
    secondaryContainer = GuardianSoftBg,
    onSecondaryContainer = Color(0xFF134E4A),
    tertiary = AlertCrimson,
    onTertiary = Color.White,
    error = AlertCrimson,
    onError = Color.White,
    errorContainer = AlertSoftBg,
    onErrorContainer = AlertCrimsonDeep,
    background = IvoryCanvas,
    onBackground = InkPrimary,
    surface = PureSurface,
    onSurface = InkPrimary,
    surfaceVariant = SoftSlateSurface,
    onSurfaceVariant = InkSecondary,
    outline = SlateBorder,
    outlineVariant = Color(0xFFE2E8F0)
)

val SunShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun SunAiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SunDarkColorScheme else SunLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = SunShapes,
        content = content
    )
}
