package com.InfiniteStack.campusrunner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = NeoYellow,
    onPrimary = NeoDarkNavy,
    primaryContainer = TerracottaContainerDark,
    onPrimaryContainer = TerracottaOnContainerDark,
    secondary = NeoBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF28243A),
    onSecondaryContainer = Color.White,
    tertiary = NeoGreen,
    onTertiary = NeoDarkNavy,
    error = ErrorDark,
    onError = Color.White,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnBackgroundDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = Color(0xFF4A4460)
)

private val LightColorScheme = lightColorScheme(
    primary = NeoBlue,
    onPrimary = Color.White,
    primaryContainer = NeoGreen,
    onPrimaryContainer = NeoDarkNavy,
    secondary = NeoDarkNavy,
    onSecondary = Color.White,
    secondaryContainer = NeoPurple,
    onSecondaryContainer = NeoDarkNavy,
    tertiary = NeoGreen,
    onTertiary = NeoDarkNavy,
    error = ErrorLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    background = NeoBackground,
    onBackground = NeoDarkNavy,
    surface = NeoWhite,
    onSurface = NeoDarkNavy,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = NeoBorder,
    outlineVariant = Color(0xFFD9D2C2)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CampusRunnerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
