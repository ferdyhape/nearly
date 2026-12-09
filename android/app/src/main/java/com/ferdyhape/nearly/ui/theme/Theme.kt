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
        primary = Orchid80,
        onPrimary = Plum10,
        primaryContainer = Plum30,
        onPrimaryContainer = Blush90,
        secondary = Orchid80,
        secondaryContainer = AubergineVariant,
        onSecondaryContainer = Lilac,
        tertiary = Orchid60,
        background = Aubergine,
        onBackground = Lilac,
        surface = AubergineSurface,
        onSurface = Lilac,
        surfaceVariant = AubergineVariant,
        onSurfaceVariant = LilacVariant,
        outline = AubergineOutline,
    )

private val LightColorScheme =
    lightColorScheme(
        primary = Plum40,
        onPrimary = Color.White,
        primaryContainer = Blush90,
        onPrimaryContainer = Plum10,
        secondary = Orchid40,
        secondaryContainer = Blush95,
        onSecondaryContainer = Plum40,
        tertiary = Orchid60,
        background = Petal,
        onBackground = PlumInk,
        surface = Color.White,
        onSurface = PlumInk,
        surfaceVariant = PetalVariant,
        onSurfaceVariant = PlumInkVariant,
        outline = PlumOutline,
        outlineVariant = PlumOutlineVariant,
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
