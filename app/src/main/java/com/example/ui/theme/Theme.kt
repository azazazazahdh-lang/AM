package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CorexDarkColorScheme = darkColorScheme(
    primary = CyanGlow,
    onPrimary = ObsidianVoid,
    primaryContainer = ObsidianElevated,
    onPrimaryContainer = CyanBright,
    secondary = IndigoAura,
    onSecondary = TextPrimary,
    secondaryContainer = ColorTokens.IndigoContainer,
    onSecondaryContainer = IndigoSoft,
    tertiary = EmeraldLive,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianDeep,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurface,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorder,
    outlineVariant = GlassFillStrong,
    error = CoralAlert,
    onError = ObsidianVoid,
)

private object ColorTokens {
    val IndigoContainer = androidx.compose.ui.graphics.Color(0xFF1E2246)
}

val CorexShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun CorexFloatTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CorexDarkColorScheme,
        typography = Typography,
        shapes = CorexShapes,
        content = content,
    )
}
