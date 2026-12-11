package com.ferdyhape.nearly.ui.history

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.controls.TrailPoint
import com.ferdyhape.nearly.ui.components.rememberReducedMotion
import com.ferdyhape.nearly.ui.components.riseIn
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.Motion
import com.ferdyhape.nearly.ui.theme.nearly
import kotlin.math.cos
import kotlin.math.max

private const val DRAW_DELAY_MS = 150
private val LegendBarWidth = 12.dp
private val LegendBarHeight = 4.dp

/** The trail card and its legend (mockup `.trail` + `.legend`): both routes draw themselves in, once. */
@Composable
fun TrailCard(trail: TrailState.Loaded) {
    val partnerLine = MaterialTheme.colorScheme.primary
    val mineLine = MaterialTheme.nearly.self
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.GapTight), modifier = Modifier.riseIn(1)) {
        TrailSketch(trail, partnerLine, mineLine)
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.GapField)) {
            LegendItem(partnerLine, R.string.history_partner)
            LegendItem(mineLine, R.string.history_me)
        }
        if (trail.partnerPaused) {
            Text(
                stringResource(R.string.map_partner_paused),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LegendItem(
    color: Color,
    label: Int,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight),
    ) {
        Surface(
            color = color,
            shape = RoundedCornerShape(Dimens.Space4),
            modifier = Modifier.size(LegendBarWidth, LegendBarHeight),
        ) {}
        Text(
            stringResource(label),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TrailSketch(
    trail: TrailState.Loaded,
    partnerLine: Color,
    mineLine: Color,
) {
    val ring = MaterialTheme.colorScheme.outline
    val total = trail.mine.size + trail.partner.size
    val description = pluralStringResource(R.plurals.history_trail_description, total, total)
    val reduced = rememberReducedMotion()
    val draw = remember(trail) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(trail) {
        if (draw.value < 1f) draw.animateTo(1f, tween(Motion.GLIDE, delayMillis = DRAW_DELAY_MS))
    }
    Surface(
        shape = RoundedCornerShape(Dimens.RadiusMedium),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(Dimens.Hairline, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = description },
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.TrailHeight).padding(Dimens.CardPadding)) {
            val (partner, mine) = projectBoth(trail.partner, trail.mine, size.width, size.height)
            drawRoute(partner, partnerLine, ring, draw.value)
            drawRoute(mine, mineLine, ring, draw.value)
        }
    }
}

private fun DrawScope.drawRoute(
    coords: List<Offset>,
    line: Color,
    ring: Color,
    progress: Float,
) {
    if (coords.isEmpty()) return
    val path = Path()
    coords.forEachIndexed { i, o -> if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }
    val measure = PathMeasure().apply { setPath(path, false) }
    val part = Path()
    measure.getSegment(0f, measure.length * progress, part, true)
    drawPath(part, line, style = Stroke(Dimens.TrailStroke.toPx(), cap = StrokeCap.Round))
    drawCircle(ring, Dimens.TrailDot.toPx(), coords.first(), style = Stroke(Dimens.TrailStroke.toPx()))
    if (progress >= 1f) drawCircle(line, Dimens.TrailDot.toPx(), coords.last())
}

/** Fits both trails into one [w] x [h] box so they share a scale and stay comparable. */
internal fun projectBoth(
    a: List<TrailPoint>,
    b: List<TrailPoint>,
    w: Float,
    h: Float,
): Pair<List<Offset>, List<Offset>> {
    val all = project(a + b, w, h)
    return all.take(a.size) to all.drop(a.size)
}

/** Fits the points into [w] x [h] keeping the real aspect (longitude shrinks with latitude). */
internal fun project(
    points: List<TrailPoint>,
    w: Float,
    h: Float,
): List<Offset> {
    if (points.isEmpty()) return emptyList()
    val lat0 = points.map { it.latitude }.average()
    val k = cos(Math.toRadians(lat0))
    val xs = points.map { it.longitude * k }
    val ys = points.map { -it.latitude }
    val minX = xs.min()
    val minY = ys.min()
    val spanX = xs.max() - minX
    val spanY = ys.max() - minY
    val scale = if (max(spanX, spanY) == 0.0) 0.0 else minOf(w / spanX.coerceAtLeast(EPS), h / spanY.coerceAtLeast(EPS))
    val offX = (w - spanX * scale) / 2
    val offY = (h - spanY * scale) / 2
    return points.indices.map { i ->
        Offset((offX + (xs[i] - minX) * scale).toFloat(), (offY + (ys[i] - minY) * scale).toFloat())
    }
}

private const val EPS = 1e-9
