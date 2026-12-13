package com.ferdyhape.nearly.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Four sizes (12, 16, 24, 48 sp) and two weights (Normal, SemiBold). Every Material slot maps onto one of these.
private val Caption =
    TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
    )
private val CaptionStrong = Caption.copy(fontWeight = FontWeight.SemiBold)
private val Body =
    TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp,
    )
private val BodyStrong = Body.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp)
private val Title = BodyStrong.copy(fontSize = 24.sp, lineHeight = 32.sp)

/** The one number a screen is about, such as the distance on the map. */
private val Display = Title.copy(fontSize = 48.sp, lineHeight = 48.sp, letterSpacing = (-1).sp)

val Typography =
    Typography(
        displayLarge = Display,
        displayMedium = Display,
        displaySmall = Display,
        headlineLarge = Title,
        headlineMedium = Title,
        headlineSmall = Title,
        titleLarge = Title,
        titleMedium = BodyStrong,
        titleSmall = BodyStrong,
        bodyLarge = Body,
        bodyMedium = Body,
        bodySmall = Caption,
        labelLarge = BodyStrong,
        labelMedium = CaptionStrong,
        labelSmall = CaptionStrong,
    )

/** The one display style of a code screen: the link code is its focal point. */
val CodeTextStyle =
    TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 4.sp,
    )

/** The partner-code field: smaller than the display code so it sits in a form. */
val CodeFieldTextStyle =
    CodeTextStyle.copy(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 32.sp,
    )
