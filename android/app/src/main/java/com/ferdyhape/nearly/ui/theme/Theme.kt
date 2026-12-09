package com.ferdyhape.nearly.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme =
    darkColorScheme(
        primary = Indigo80,
        onPrimary = Indigo20,
        primaryContainer = Indigo30,
        onPrimaryContainer = Indigo90,
        secondary = SlateBlue80,
        secondaryContainer = NightVariant,
        onSecondaryContainer = Mist,
        tertiary = Mauve80,
        background = Night,
        onBackground = Mist,
        surface = Night,
        onSurface = Mist,
        surfaceVariant = NightVariant,
        onSurfaceVariant = MistVariant,
        outline = Outline80,
    )

private val LightColorScheme =
    lightColorScheme(
        primary = Indigo40,
        onPrimary = Color.White,
        primaryContainer = Indigo90,
        onPrimaryContainer = Indigo10,
        secondary = SlateBlue40,
        secondaryContainer = SlateBlue90,
        onSecondaryContainer = Ink,
        tertiary = Mauve40,
        tertiaryContainer = Mauve90,
        background = Paper,
        onBackground = Ink,
        surface = Color.White,
        onSurface = Ink,
        surfaceVariant = PaperVariant,
        onSurfaceVariant = InkVariant,
        outline = Outline40,
    )

private val NearlyShapes =
    Shapes(
        small = RoundedCornerShape(Dimens.RadiusSmall),
        medium = RoundedCornerShape(Dimens.RadiusMedium),
        large = RoundedCornerShape(Dimens.RadiusLarge),
        extraLarge = RoundedCornerShape(Dimens.RadiusLarge),
    )

/** Fixed brand colors: no dynamic color, so both phones look identical (owner choice, 2026-12-09). */
@Composable
fun NearlyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        shapes = NearlyShapes,
        content = content,
    )
}
