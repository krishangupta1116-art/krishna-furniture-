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

private val LightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color.White,
    primaryContainer = ForestGreenLight,
    onPrimaryContainer = ForestGreen,
    secondary = AntiqueGold,
    onSecondary = Color.White,
    secondaryContainer = SoftGoldWash,
    onSecondaryContainer = CharcoalInk,
    tertiary = ForestGreenMid,
    onTertiary = Color.White,
    background = WarmCream,
    onBackground = CharcoalInk,
    surface = IvoryCard,
    onSurface = CharcoalInk,
    surfaceVariant = WarmSand,
    onSurfaceVariant = MutedOlive,
    outline = WarmOutline,
    error = StockOutRed,
    onError = Color.White,
    errorContainer = StockOutBg,
    onErrorContainer = StockOutRed
)

private val DarkColorScheme = darkColorScheme(
    primary = AntiqueGoldBright,
    onPrimary = DarkBg,
    primaryContainer = ForestGreenMid,
    onPrimaryContainer = WarmCream,
    secondary = ForestGreenLight,
    onSecondary = ForestGreen,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkOnSurface,
    background = DarkBg,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB3C0B8),
    outline = DarkOutline,
    error = Color(0xFFF28B82),
    onError = DarkBg
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KrishnaFurnitureTheme(
    isHindi: Boolean = true,
    darkTheme: Boolean = false, // Light showroom aesthetic by default
    content: @Composable () -> Unit
) {
    val scheme = if (darkTheme && isSystemInDarkTheme()) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = scheme,
        typography = buildAppTypography(isHindi = isHindi),
        shapes = AppShapes,
        content = content
    )
}
