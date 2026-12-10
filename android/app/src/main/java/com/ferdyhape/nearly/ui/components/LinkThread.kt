package com.ferdyhape.nearly.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.Motion
import com.ferdyhape.nearly.ui.theme.nearly

/**
 * Two people and the line between them (the mockup's `.thread`): dashed while not linked, solid in the primary
 * colour once linked. The nodes carry the initials; an unlinked partner shows "?". With [celebrate] the solid
 * line fills in from the left (the mockup's `fillln`).
 */
@Composable
fun LinkThread(
    linked: Boolean,
    description: String,
    modifier: Modifier = Modifier,
    selfInitial: String = "",
    partnerInitial: String = "",
    celebrate: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val status = MaterialTheme.nearly
    val line by animateColorAsState(
        targetValue = if (linked) scheme.primary else status.controlBorder,
        animationSpec = tween(Motion.SLOW),
        label = "thread",
    )
    val reduced = rememberReducedMotion()
    val fill = remember { Animatable(if (celebrate && !reduced) 0f else 1f) }
    LaunchedEffect(linked, celebrate) {
        if (linked && celebrate && !reduced) {
            fill.snapTo(0f)
            fill.animateTo(1f, tween(Motion.SLOW, easing = Motion.Standard))
        } else {
            fill.snapTo(1f)
        }
    }
    Row(
        modifier = modifier.width(Dimens.ThreadWidth).semantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight),
    ) {
        ThreadNode(selfInitial, status.self, status.onSelf)
        Canvas(Modifier.weight(1f).height(Dimens.Stroke)) {
            val dash = Dimens.GapTight.toPx()
            drawLine(
                color = line,
                start = Offset(0f, size.height / 2),
                end = Offset(size.width * if (linked) fill.value else 1f, size.height / 2),
                strokeWidth = Dimens.Stroke.toPx(),
                pathEffect = if (linked) null else PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
            )
        }
        if (linked) {
            ThreadNode(partnerInitial, scheme.primary, scheme.onPrimary)
        } else {
            ThreadNode("?", Color.Transparent, scheme.onSurfaceVariant, status.controlBorder)
        }
    }
}

@Composable
private fun ThreadNode(
    initial: String,
    fill: Color,
    content: Color,
    outline: Color? = null,
) {
    val base = Modifier.size(Dimens.Avatar24).background(fill, CircleShape)
    Box(
        modifier = if (outline != null) base.border(Dimens.Stroke, outline, CircleShape) else base,
        contentAlignment = Alignment.Center,
    ) {
        Text(initial, style = MaterialTheme.typography.labelMedium, color = content)
    }
}
