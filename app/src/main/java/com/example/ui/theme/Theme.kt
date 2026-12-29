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
    primary = PopPink,
    onPrimary = ComicWhite,
    primaryContainer = PopYellowLight,
    onPrimaryContainer = ComicInk,
    secondary = PopLime,
    onSecondary = ComicInk,
    secondaryContainer = PopLimeLight,
    onSecondaryContainer = ComicInk,
    tertiary = PopYellow,
    onTertiary = ComicInk,
    tertiaryContainer = PopYellowLight,
    onTertiaryContainer = ComicInk,
    background = ArcadeSky,
    onBackground = ComicInk,
    surface = ComicWhite,
    onSurface = ComicInk,
    surfaceVariant = ComicPaper,
    onSurfaceVariant = PopMuted,
    outline = ComicInk,
    error = PopRed,
    onError = ComicWhite
)

private val DarkColorScheme = darkColorScheme(
    primary = PopPink,
    onPrimary = ComicWhite,
    primaryContainer = PopYellowLight,
    onPrimaryContainer = ComicInk,
    secondary = PopLime,
    onSecondary = ComicInk,
    secondaryContainer = PopLimeLight,
    onSecondaryContainer = ComicInk,
    tertiary = PopYellow,
    onTertiary = ComicInk,
    tertiaryContainer = PopYellowLight,
    onTertiaryContainer = ComicInk,
    background = NightArcadeBg,
    onBackground = ComicWhite,
    surface = NightCard,
    onSurface = NightText,
    surfaceVariant = NightCardAlt,
    onSurfaceVariant = NightMuted,
    outline = ComicInk,
    error = PopRed,
    onError = ComicWhite
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun UnoMasTheme(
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
