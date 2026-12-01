package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = DeepPurple,
    onPrimary = PureWhite,
    primaryContainer = RoyalPurple,
    onPrimaryContainer = PureWhite,
    secondary = CoutureGold,
    onSecondary = DeepPurple,
    secondaryContainer = CoutureGoldSoft,
    onSecondaryContainer = DeepPurple,
    tertiary = RoyalPurple,
    onTertiary = PureWhite,
    background = AtelierBackground,
    onBackground = InkText,
    surface = PureWhite,
    onSurface = InkText,
    surfaceVariant = AtelierSurfaceVariant,
    onSurfaceVariant = MutedInk,
    outline = AtelierOutline,
    error = StatusCrimson,
    onError = PureWhite,
    errorContainer = StatusCrimsonBg,
    onErrorContainer = StatusCrimson
)

private val ColorErrorDark = androidx.compose.ui.graphics.Color(0xFFFFB4AB)

private val DarkColorScheme = darkColorScheme(
    primary = CoutureGold,
    onPrimary = DeepPurple,
    primaryContainer = RoyalPurple,
    onPrimaryContainer = PureWhite,
    secondary = CoutureGold,
    onSecondary = DeepPurple,
    secondaryContainer = DeepPurple,
    onSecondaryContainer = CoutureGoldSoft,
    tertiary = RoyalPurple,
    onTertiary = PureWhite,
    background = DarkAtelierBg,
    onBackground = DarkAtelierText,
    surface = DarkAtelierSurface,
    onSurface = DarkAtelierText,
    surfaceVariant = DarkAtelierSurfaceVariant,
    onSurfaceVariant = DarkAtelierMuted,
    outline = RoyalPurple,
    error = ColorErrorDark,
    onError = DeepPurple,
    errorContainer = StatusCrimson,
    onErrorContainer = PureWhite
)

val DashmeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DashmeCoutureTheme(
    themeMode: String = "SYSTEM",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DashmeTypography,
        shapes = DashmeShapes,
        content = content
    )
}
