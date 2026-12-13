package com.ferdyhape.nearly.ui.theme

import androidx.compose.ui.unit.dp

/** Spacing and size tokens; screens use these instead of raw dp values. */
object Dimens {
    val ScreenPadding = 24.dp
    val GapSection = 24.dp
    val PageTop = 48.dp
    val FabClearance = 96.dp
    val GapField = 16.dp
    val GapTight = 8.dp
    val MinTouch = 48.dp
    val CardPadding = 16.dp
    val SkeletonLine = 16.dp
    val SkeletonTitle = 28.dp
    val SkeletonButton = 48.dp
    val SpinnerSize = 18.dp
    val SpinnerStroke = 2.dp
    val ButtonHeight = 56.dp
    val GapHeader = 8.dp
    val Hairline = 1.dp
    val TrailHeight = 200.dp
    val TrailStroke = 3.dp
    val TrailDot = 6.dp

    val HeroIconSize = 112.dp
    val RadiusSmall = 12.dp
    val RadiusMedium = 20.dp
    val RadiusLarge = 28.dp

    // Space scale (4-pt grid). The semantic gaps above point into it: GapTight 8, GapField 16, GapSection 24.
    val Space4 = 4.dp
    val Space12 = 12.dp

    // Icons, avatars and heroes: one short scale each.
    val Icon16 = 16.dp
    val Icon20 = 20.dp
    val Icon24 = 24.dp
    val Icon32 = 32.dp
    val Avatar24 = 24.dp
    val Avatar32 = 32.dp
    val Avatar40 = 40.dp
    val Avatar48 = 48.dp
    val Avatar96 = 96.dp
    val Hero64 = 64.dp

    /** The mockup's `--o-dim`: how faded a stale, paused or dimmed element is. */
    const val OpacityDim = 0.6f

    // Component sizes. Chips draw 40 dp but keep a 48 dp touch target (MinTouch).
    val RowHeight = 56.dp
    val RowHeightLarge = 72.dp
    val ChipHeight = 40.dp
    val BadgeHeight = 24.dp
    val Stroke = 2.dp
    val GrabWidth = 32.dp
    val ThreadWidth = 160.dp
    val GrabHeight = 4.dp
    val GrabArea = 24.dp
    val DragThreshold = 16.dp
    val ElevationNone = 0.dp
    val ElevationCard = 1.dp
    val ElevationFloating = 8.dp
}
