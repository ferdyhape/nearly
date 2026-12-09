@file:Suppress("MagicNumber") // Drawing geometry: fractions of the mark box.

package com.ferdyhape.nearly.ui.pairing

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.ferdyhape.nearly.ui.theme.Dimens

/** The Nearly mark: a soft disc with a dashed orbit and two partners. Decorative; the title carries the meaning. */
@Composable
fun HeroIcon(kind: HeroKind) {
    val colors = MaterialTheme.colorScheme
    Canvas(Modifier.size(Dimens.HeroIconSize)) {
        drawCircle(colors.primaryContainer)
        when (kind) {
            HeroKind.Partners -> drawPartners(colors.primary, colors.tertiary, colors.outline, spread = 0.2f)
            HeroKind.Linked -> drawPartners(colors.primary, colors.tertiary, colors.outline, spread = 0.07f)
            HeroKind.Alert -> drawAlert(colors.error)
            HeroKind.Key -> drawLock(colors.primary)
            HeroKind.Pin -> drawPin(colors.primary, colors.outline)
        }
    }
}

private fun DrawScope.drawPin(
    color: Color,
    orbit: Color,
) {
    val dash = size.width * 0.03f
    val dashed = PathEffect.dashPathEffect(floatArrayOf(dash, dash * 1.5f))
    drawCircle(orbit, size.width * 0.42f, style = Stroke(width = size.width * 0.012f, pathEffect = dashed))
    val center = Offset(size.width / 2, size.height / 2)
    drawCircle(color, size.width * 0.16f, center, style = Stroke(width = size.width * 0.05f))
    drawCircle(color, size.width * 0.06f, center)
}

private fun DrawScope.drawPartners(
    first: Color,
    second: Color,
    orbit: Color,
    spread: Float,
) {
    val dash = size.width * 0.03f
    val dashed = PathEffect.dashPathEffect(floatArrayOf(dash, dash * 1.5f))
    drawCircle(orbit, size.width * 0.42f, style = Stroke(width = size.width * 0.012f, pathEffect = dashed))
    val radius = size.height * 0.15f
    val y = size.height / 2
    drawCircle(first, radius, Offset(size.width * (0.5f - spread), y))
    drawCircle(second, radius, Offset(size.width * (0.5f + spread), y))
}

private fun DrawScope.drawAlert(color: Color) {
    val stroke = size.width * 0.07f
    val x = size.width / 2
    drawLine(color, Offset(x, size.height * 0.3f), Offset(x, size.height * 0.56f), stroke, StrokeCap.Round)
    drawCircle(color, size.width * 0.04f, Offset(x, size.height * 0.7f))
}

private fun DrawScope.drawLock(color: Color) {
    val w = size.width
    val h = size.height
    drawArc(
        color = color,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(w * 0.39f, h * 0.26f),
        size = Size(w * 0.22f, h * 0.24f),
        style = Stroke(width = w * 0.05f, cap = StrokeCap.Round),
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.33f, h * 0.38f),
        size = Size(w * 0.34f, h * 0.28f),
        cornerRadius = CornerRadius(w * 0.05f),
    )
}
