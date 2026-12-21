package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GoGymLightColorScheme = lightColorScheme(
    primary = NavyDeep,
    onPrimary = Color.White,
    primaryContainer = NavySlate,
    onPrimaryContainer = Color.White,
    secondary = OrangeAccent,
    onSecondary = Color.White,
    secondaryContainer = OrangeSoft,
    onSecondaryContainer = OrangeDeep,
    tertiary = EmeraldActive,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldSoft,
    onTertiaryContainer = Color(0xFF065F46),
    background = CanvasLight,
    onBackground = NavyDeep,
    surface = CardWhite,
    onSurface = NavyDeep,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = SlateTextSecondary,
    outline = SlateBorder,
    outlineVariant = Color(0xFFF1F5F9),
    error = RoseAlert,
    onError = Color.White,
    errorContainer = RoseSoft,
    onErrorContainer = Color(0xFF991B1B)
)

val GoGymShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun GoGymTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GoGymLightColorScheme,
        typography = GoGymTypography,
        shapes = GoGymShapes,
        content = content
    )
}
