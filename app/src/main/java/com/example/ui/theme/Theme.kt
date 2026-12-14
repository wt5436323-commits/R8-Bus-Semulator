package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val R8DarkColorScheme = darkColorScheme(
    primary = CyanPrimary,
    onPrimary = NavyVoid,
    primaryContainer = CyanContainer,
    onPrimaryContainer = CyanSoft,
    secondary = ElectricBlue,
    onSecondary = TextPrimary,
    secondaryContainer = BlueContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = SignalAmber,
    onTertiary = NavyVoid,
    background = NavyDeep,
    onBackground = TextPrimary,
    surface = NavySurface,
    onSurface = TextPrimary,
    surfaceVariant = NavyCard,
    onSurfaceVariant = TextSecondary,
    outline = NavyBorder,
    outlineVariant = NavyCardElevated,
    error = BrakeCrimson,
    onError = TextPrimary
)

private val R8Shapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun R8BusSimTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = R8DarkColorScheme,
        typography = Typography,
        shapes = R8Shapes,
        content = content
    )
}
