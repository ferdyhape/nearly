@file:Suppress("MagicNumber") // Drawing geometry: fractions of the icon box.

package com.ferdyhape.nearly.ui.pairing

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.ferdyhape.nearly.ui.theme.Dimens

/** Decorative icon in a tinted circle; the title next to it carries the meaning. */
@Composable
fun HeroIcon(kind: HeroKind) {
    val colors = MaterialTheme.colorScheme
    val first = colors.primary
    val second = colors.tertiary
    val warn = colors.error
    Box(
        Modifier.size(Dimens.HeroSize).background(colors.primaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(Dimens.HeroIconSize)) {
            when (kind) {
                HeroKind.Partners -> drawPartners(first, second, spread = 0.2f)
                HeroKind.Linked -> drawPartners(first, second, spread = 0.1f)
                HeroKind.Alert -> drawAlert(warn)
                HeroKind.Key -> drawLock(first)
            }
        }
    }
}

private fun DrawScope.drawPartners(
    first: Color,
    second: Color,
    spread: Float,
) {
    val radius = size.width * 0.3f
    val y = size.height / 2
    drawCircle(first, radius, Offset(size.width * (0.5f - spread), y))
    drawCircle(second.copy(alpha = 0.85f), radius, Offset(size.width * (0.5f + spread), y))
}

private fun DrawScope.drawAlert(color: Color) {
    val stroke = size.width * 0.12f
    val x = size.width / 2
    drawLine(color, Offset(x, size.height * 0.12f), Offset(x, size.height * 0.6f), stroke, StrokeCap.Round)
    drawCircle(color, size.width * 0.075f, Offset(x, size.height * 0.84f))
}

private fun DrawScope.drawLock(color: Color) {
    val w = size.width
    val h = size.height
    drawArc(
        color = color,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(w * 0.28f, h * 0.08f),
        size = Size(w * 0.44f, h * 0.5f),
        style = Stroke(width = w * 0.1f, cap = StrokeCap.Round),
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.16f, h * 0.42f),
        size = Size(w * 0.68f, h * 0.5f),
        cornerRadius = CornerRadius(w * 0.1f),
    )
}
