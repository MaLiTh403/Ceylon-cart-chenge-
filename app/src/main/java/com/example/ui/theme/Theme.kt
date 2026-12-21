package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AurexLightColorScheme = lightColorScheme(
    primary = AurexBlack,
    onPrimary = AurexWhite,
    primaryContainer = AurexSurfaceVariant,
    onPrimaryContainer = AurexBlack,
    secondary = AurexGold,
    onSecondary = AurexBlack,
    secondaryContainer = AurexGoldSoft,
    onSecondaryContainer = AurexBlack,
    tertiary = AurexSuccess,
    onTertiary = AurexWhite,
    background = AurexBackground,
    onBackground = AurexCharcoal,
    surface = AurexWhite,
    onSurface = AurexCharcoal,
    surfaceVariant = AurexSurfaceVariant,
    onSurfaceVariant = AurexSecondaryText,
    outline = AurexBorder,
    outlineVariant = AurexBorder,
    error = AurexError,
    onError = AurexWhite
)

private val AurexDarkColorScheme = darkColorScheme(
    primary = AurexGold,
    onPrimary = AurexBlack,
    primaryContainer = AurexDarkSurfaceVariant,
    onPrimaryContainer = AurexDarkText,
    secondary = AurexWhite,
    onSecondary = AurexBlack,
    secondaryContainer = AurexGoldDark,
    onSecondaryContainer = AurexWhite,
    tertiary = AurexSuccess,
    onTertiary = AurexWhite,
    background = AurexDarkBackground,
    onBackground = AurexDarkText,
    surface = AurexDarkSurface,
    onSurface = AurexDarkText,
    surfaceVariant = AurexDarkSurfaceVariant,
    onSurfaceVariant = AurexDarkSecondaryText,
    outline = AurexDarkBorder,
    outlineVariant = AurexDarkBorder,
    error = AurexError,
    onError = AurexWhite
)

val AurexShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AurexMarketTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AurexDarkColorScheme else AurexLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AurexTypography,
        shapes = AurexShapes,
        content = content
    )
}
