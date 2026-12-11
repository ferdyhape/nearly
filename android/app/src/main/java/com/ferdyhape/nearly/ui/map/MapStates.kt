package com.ferdyhape.nearly.ui.map

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.components.StatePanel
import com.ferdyhape.nearly.ui.components.rememberReducedMotion
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.Motion
import com.ferdyhape.nearly.ui.theme.nearly

private const val SHIMMER_SPAN = 2f
private const val LINE_WIDTH = 0.5f
private const val SUB_LINE_WIDTH = 0.3f
private const val DISTANCE_WIDTH = 0.55f

/** The bottom sheet's surface (the mockup's `.sheet`): rounded top, floating shadow, screen padding. */
@Composable
internal fun SheetFrame(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(topStart = Dimens.RadiusLarge, topEnd = Dimens.RadiusLarge),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = Dimens.ElevationFloating,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
                Modifier.padding(
                    start = Dimens.ScreenPadding,
                    end = Dimens.ScreenPadding,
                    bottom = Dimens.ScreenPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(Dimens.GapField),
            content = content,
        )
    }
}

@Composable
internal fun GrabBar() {
    Box(
        Modifier
            .size(width = Dimens.GrabWidth, height = Dimens.GrabHeight)
            .background(MaterialTheme.colorScheme.outlineVariant, CircleShape),
    )
}

/** Offline or nothing shared yet: the message sits mid-screen; the first load keeps a skeleton sheet. */
@Composable
internal fun UnshownState(
    state: PartnerMapState,
    onRetry: () -> Unit,
) {
    when (state) {
        PartnerMapState.Empty, PartnerMapState.Failed -> CenteredState(state, onRetry)
        else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { StateSheet() }
    }
}

/** The first load: skeleton shapes in the sheet's own layout. */
@Composable
internal fun StateSheet() {
    SheetFrame {
        Box(Modifier.align(Alignment.CenterHorizontally).height(Dimens.GrabArea), contentAlignment = Alignment.Center) {
            GrabBar()
        }
        SheetSkeleton()
    }
}

/** Offline or nothing shared yet: there is no map to show, so the message sits in the middle of the screen. */
@Composable
internal fun CenteredState(
    state: PartnerMapState,
    onRetry: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize().padding(horizontal = Dimens.ScreenPadding),
        contentAlignment = Alignment.Center,
    ) {
        if (state == PartnerMapState.Failed) {
            StatePanel(
                title = stringResource(R.string.map_load_failed),
                icon = Icons.Default.WifiOff,
                body = stringResource(R.string.map_load_failed_body),
                isError = true,
                action = { Button(onClick = onRetry) { Text(stringResource(R.string.pairing_retry)) } },
            )
        } else {
            NoPositionPanel("")
        }
    }
}

/** Partner has shared nothing yet (the mockup's "none" state). */
@Composable
internal fun NoPositionPanel(partnerName: String) {
    val who = partnerName.ifBlank { stringResource(R.string.map_partner_label) }
    StatePanel(
        title = stringResource(R.string.map_empty),
        icon = Icons.Default.Place,
        body = stringResource(R.string.map_empty_body, who),
    )
}

/** Placeholder shapes in the sheet's own layout, shimmering while the first load runs. */
@Composable
private fun SheetSkeleton() {
    val label = stringResource(R.string.pairing_loading)
    val small = RoundedCornerShape(Dimens.RadiusSmall)
    Column(
        verticalArrangement = Arrangement.spacedBy(Dimens.GapField),
        modifier = Modifier.semantics { contentDescription = label },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimens.GapField),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(Dimens.Avatar48).shimmer(CircleShape))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.GapTight)) {
                SkeletonBar(Dimens.SkeletonLine, LINE_WIDTH, small)
                SkeletonBar(Dimens.Space12, SUB_LINE_WIDTH, small)
            }
        }
        SkeletonBar(Dimens.Avatar48, DISTANCE_WIDTH, small)
        SkeletonBar(Dimens.Hero64, 1f, RoundedCornerShape(Dimens.RadiusMedium))
        SkeletonBar(Dimens.Avatar48, 1f, CircleShape)
    }
}

@Composable
private fun SkeletonBar(
    height: androidx.compose.ui.unit.Dp,
    widthFraction: Float,
    shape: Shape,
) {
    Box(Modifier.fillMaxWidth(widthFraction).height(height).shimmer(shape))
}

/** The mockup's `.skel`: a surface-variant to outline-variant band sliding across once per LOOP. */
@Composable
internal fun Modifier.shimmer(shape: Shape): Modifier {
    val scheme = MaterialTheme.colorScheme
    val reduced = rememberReducedMotion()
    val phase by rememberInfiniteTransition(label = "shimmer").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(Motion.LOOP, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmerPhase",
    )
    val colors = listOf(scheme.surfaceVariant, scheme.outlineVariant, scheme.surfaceVariant)
    return clip(shape).drawBehind {
        val span = size.width * SHIMMER_SPAN
        val start = if (reduced) 0f else span * phase
        drawRect(Brush.horizontalGradient(colors, startX = start, endX = start + span, tileMode = TileMode.Repeated))
    }
}

/** A note with a leading icon (the mockup's `.note`); [warn] uses the amber pair. */
@Composable
internal fun IconNote(
    text: String,
    icon: ImageVector,
    warn: Boolean,
) {
    val status = MaterialTheme.nearly
    Surface(
        shape = RoundedCornerShape(Dimens.RadiusSmall),
        color = if (warn) status.warnContainer else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (warn) status.warn else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.GapField, vertical = Dimens.Space12),
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(Dimens.Icon20))
            Text(text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        }
    }
}
