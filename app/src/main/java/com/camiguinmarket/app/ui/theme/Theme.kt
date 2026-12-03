package com.camiguinmarket.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = OceanBlue,
    onPrimary = WhiteSand,
    primaryContainer = SkyBlue,
    onPrimaryContainer = DeepNavy,
    secondary = SunsetOrange,
    onSecondary = DeepNavy,
    tertiary = LeafGreen,
    onTertiary = WhiteSand,
    background = Mist,
    onBackground = DeepNavy,
    surface = WhiteSand,
    onSurface = DeepNavy,
    surfaceVariant = ColorTokens.SurfaceMuted,
    onSurfaceVariant = Slate,
    error = ColorTokens.Error,
    onError = WhiteSand
)

private val DarkColors = darkColorScheme(
    primary = SkyBlue,
    onPrimary = DeepNavy,
    primaryContainer = NavyBlue,
    onPrimaryContainer = WhiteSand,
    secondary = SunsetOrange,
    onSecondary = DeepNavy,
    tertiary = LeafGreen,
    onTertiary = WhiteSand,
    background = DeepNavy,
    onBackground = WhiteSand,
    surface = NavyBlue,
    onSurface = WhiteSand,
    surfaceVariant = ColorTokens.SurfaceMutedDark,
    onSurfaceVariant = ColorTokens.MutedDark,
    error = ColorTokens.Error,
    onError = WhiteSand
)

private object ColorTokens {
    val SurfaceMuted = androidx.compose.ui.graphics.Color(0xFFE6F3F8)
    val SurfaceMutedDark = androidx.compose.ui.graphics.Color(0xFF0B4A7A)
    val MutedDark = androidx.compose.ui.graphics.Color(0xFFB9D6E8)
    val Error = androidx.compose.ui.graphics.Color(0xFFC0392B)
}

private val CamiguinShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun CamiguinMarketTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = CamiguinTypography,
        shapes = CamiguinShapes,
        content = content
    )
}
