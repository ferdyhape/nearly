package com.ferdyhape.nearly.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Colour roles Material has no slot for: status (ok, warn), "self" (the person using the phone, as
 * opposed to the partner, who uses the primary colour) and the stronger border of form controls.
 * Error uses the Material error roles. Read it with `MaterialTheme.nearly`.
 */
data class NearlyColors(
    val ok: Color,
    val okContainer: Color,
    val warn: Color,
    val warnContainer: Color,
    val self: Color,
    val onSelf: Color,
    val controlBorder: Color,
    val scrim: Color,
)

private const val SCRIM_ALPHA = 0.5f

val LightNearlyColors =
    NearlyColors(
        ok = Moss40,
        okContainer = Moss90,
        warn = Amber40,
        warnContainer = Amber95,
        self = Sky40,
        onSelf = Color.White,
        controlBorder = PlumOutlineStrong,
        scrim = Aubergine.copy(alpha = SCRIM_ALPHA),
    )

val DarkNearlyColors =
    NearlyColors(
        ok = Moss80,
        okContainer = Moss20,
        warn = Amber80,
        warnContainer = Amber20,
        self = Sky80,
        onSelf = Sky10,
        controlBorder = AubergineOutline,
        scrim = Aubergine.copy(alpha = SCRIM_ALPHA),
    )

val LocalNearlyColors = staticCompositionLocalOf { LightNearlyColors }

val MaterialTheme.nearly: NearlyColors
    @Composable
    @ReadOnlyComposable
    get() = LocalNearlyColors.current
