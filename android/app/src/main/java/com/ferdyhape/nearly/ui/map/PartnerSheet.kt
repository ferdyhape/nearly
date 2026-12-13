package com.ferdyhape.nearly.ui.map

import android.graphics.Bitmap
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.location.PartnerSpot
import com.ferdyhape.nearly.data.location.STALE_AFTER_MINUTES
import com.ferdyhape.nearly.data.location.distanceMeters
import com.ferdyhape.nearly.ui.components.ChipKind
import com.ferdyhape.nearly.ui.components.InfoNote
import com.ferdyhape.nearly.ui.components.PersonDot
import com.ferdyhape.nearly.ui.components.StatusChip
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.Motion
import java.time.Duration
import java.time.Instant
import kotlin.math.abs

private const val MINUTES_PER_HOUR = 60
private const val LARGE_FONT_SCALE = 1.3f

/** What the sheet needs to know about my own sharing: paused, a request in flight, and the live clock. */
internal data class SharingUi(
    val paused: Boolean,
    val busy: Boolean,
    val unreachable: Boolean = false,
    val refreshing: Boolean = false,
    val refreshFailed: Boolean = false,
    val liveClock: String? = null,
)

/** What the sheet's buttons do. */
internal data class SheetActions(
    val onLive: () -> Unit,
    val onStopLive: () -> Unit,
    val onResume: () -> Unit,
    val onRefresh: () -> Unit,
)

internal data class ChipSpec(
    val text: String,
    val kind: ChipKind,
)

/**
 * The bottom sheet: who, how fresh, how far (the one big number), three facts, one main action.
 * Swipe down (or tap the handle) to fold it to just the header; swipe up to open it again.
 */
@Composable
internal fun PartnerSheet(
    state: PartnerMapState.Shown,
    now: Instant,
    sharing: SharingUi,
    actions: SheetActions,
    folded: Boolean,
    onFoldedChange: (Boolean) -> Unit,
) {
    val spot = state.spot
    val minutes = spot?.let { Duration.between(it.recordedAt, now).toMinutes().coerceAtLeast(0) }
    val distance =
        state.own?.let { own ->
            spot?.let { distanceMeters(own.latitude, own.longitude, it.latitude, it.longitude) }
        }
    val name = state.partnerName.ifBlank { stringResource(R.string.map_partner_label) }
    // 0 = open, 1 = folded; follows the finger while dragging, then settles.
    var fold by remember { mutableFloatStateOf(if (folded) 1f else 0f) }
    var bodyHeight by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    val settle = rememberUpdatedState(onFoldedChange)
    val scope = rememberCoroutineScope()
    var anim by remember { mutableStateOf<Job?>(null) }
    fun animateTo(target: Boolean) {
        anim?.cancel()
        anim =
            scope.launch {
                animate(fold, if (target) 1f else 0f, animationSpec = tween(Motion.BASE, easing = Motion.EaseOut)) { v, _ ->
                    fold = v
                }
            }
    }
    LaunchedEffect(folded) { if (!dragging) animateTo(folded) }
    val dragThreshold = with(LocalDensity.current) { Dimens.DragThreshold.toPx() }
    Surface(
        shape = RoundedCornerShape(topStart = Dimens.RadiusLarge, topEnd = Dimens.RadiusLarge),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = Dimens.ElevationFloating,
        modifier =
            Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    var total = 0f
                    detectVerticalDragGestures(
                        onDragStart = {
                            total = 0f
                            dragging = true
                            anim?.cancel()
                        },
                        onDragEnd = {
                            dragging = false
                            val target = if (abs(total) > dragThreshold) total > 0 else fold > 0.5f
                            animateTo(target)
                            settle.value(target)
                        },
                        onDragCancel = {
                            dragging = false
                            val target = fold > 0.5f
                            animateTo(target)
                            settle.value(target)
                        },
                        onVerticalDrag = { _, delta ->
                            total += delta
                            if (bodyHeight > 0) fold = (fold + delta / bodyHeight).coerceIn(0f, 1f)
                        },
                    )
                },
    ) {
        Column(
            modifier =
                Modifier.padding(
                    start = Dimens.ScreenPadding,
                    end = Dimens.ScreenPadding,
                    bottom = Dimens.ScreenPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(Dimens.GapField),
        ) {
            GrabHandle(
                Modifier.align(Alignment.CenterHorizontally),
                folded = folded,
                onToggle = { onFoldedChange(!folded) },
            )
            if (spot != null || state.partnerPaused) {
                SheetHeader(
                    HeaderInfo(spot, minutes, state.partnerPaused, sharing.paused, now, name, state.partnerPhoto),
                    refresh = if (folded) RefreshSpec(sharing.refreshing, actions.onRefresh) else null,
                )
            }
            Box(
                Modifier
                    .clipToBounds()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints.copy(maxHeight = Constraints.Infinity))
                        bodyHeight = placeable.height
                        val shown = (placeable.height * (1f - fold)).toInt()
                        layout(placeable.width, shown) { placeable.placeRelative(0, shown - placeable.height) }
                    }.alpha(1f - fold),
            ) {
                SheetBody(state, spot, minutes, distance, sharing, actions, name)
            }
        }
    }
}

@Composable
private fun SheetBody(
    state: PartnerMapState.Shown,
    spot: PartnerSpot?,
    minutes: Long?,
    distance: Double?,
    sharing: SharingUi,
    actions: SheetActions,
    name: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.GapField)) {
        if (spot != null && minutes != null) {
            val stale = minutes >= STALE_AFTER_MINUTES
            DistanceReadout(distance, dim = sharing.paused || stale, stale = stale)
            FactsRow(spot, stale)
            LastUsedLine(spot)
            if (sharing.refreshFailed) InfoNote(text = stringResource(R.string.map_load_failed), warn = true)
            if (sharing.unreachable && !state.partnerPaused) {
                val age = ageWord(minutes)
                IconNote(stringResource(R.string.map_unreachable, name, age), Icons.Default.WifiOff, warn = true)
            }
        } else if (state.partnerPaused) {
            IconNote(stringResource(R.string.map_partner_paused_note), Icons.Default.Pause, warn = true)
        } else {
            NoPositionPanel(name)
        }
        SheetActionsRow(spot, sharing, actions, name)
        if (sharing.paused) {
            Text(
                text = stringResource(R.string.map_resume_first),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ageWord(minutes: Long): String =
    when {
        minutes < 1 -> stringResource(R.string.map_age_just_now)
        minutes < MINUTES_PER_HOUR -> stringResource(R.string.map_age_minutes, minutes.toInt())
        else -> stringResource(R.string.map_age_hours, (minutes / MINUTES_PER_HOUR).toInt())
    }

@Composable
private fun GrabHandle(
    modifier: Modifier,
    folded: Boolean,
    onToggle: () -> Unit,
) {
    val label = stringResource(if (folded) R.string.map_sheet_open else R.string.map_sheet_fold)
    // A slim tap strip around the thin bar; swiping anywhere on the sheet does the same.
    Box(
        modifier
            .height(Dimens.GrabArea)
            .width(Dimens.GrabWidth * 2)
            .clickable(onClickLabel = label, role = Role.Button, onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(width = Dimens.GrabWidth, height = Dimens.GrabHeight)
                .background(MaterialTheme.colorScheme.outlineVariant, CircleShape),
        )
    }
}

private data class HeaderInfo(
    val spot: PartnerSpot?,
    val minutes: Long?,
    val partnerPaused: Boolean,
    val iPaused: Boolean,
    val now: Instant,
    val label: String,
    val photo: Bitmap?,
)

private data class RefreshSpec(
    val busy: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun SheetHeader(
    info: HeaderInfo,
    refresh: RefreshSpec?,
) {
    val (spot, minutes, partnerPaused, iPaused, now, label, photo) = info
    val chip = partnerChip(spot, minutes, partnerPaused, now)
    val stale = minutes != null && minutes >= STALE_AFTER_MINUTES
    val dim = partnerPaused || stale || iPaused
    val caption =
        when {
            partnerPaused -> stringResource(R.string.map_sharing_paused)
            stale && minutes != null ->
                stringResource(R.string.map_old_position) + " \u00B7 " + updatedText(minutes)
            minutes != null -> updatedText(minutes)
            else -> null
        }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.GapField)) {
        val dotModifier = Modifier.alpha(if (dim) Dimens.OpacityDim else 1f)
        if (photo != null) {
            Image(
                bitmap = photo.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = dotModifier.size(Dimens.Avatar48).clip(CircleShape),
            )
        } else {
            PersonDot(
                initial = label.take(1).uppercase(),
                size = Dimens.Avatar48,
                partner = true,
                modifier = dotModifier,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                label.take(MAX_NAME_CHARS),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                modifier = Modifier.basicMarquee(),
            )
            if (caption != null) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(),
                )
            }
        }
        chip?.let { StatusChip(it.text, it.kind) }
        refresh?.let {
            IconButton(onClick = it.onClick, enabled = !it.busy, modifier = Modifier.size(Dimens.MinTouch)) {
                if (it.busy) {
                    CircularProgressIndicator(Modifier.size(Dimens.Icon20), strokeWidth = Dimens.SpinnerStroke)
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.map_refresh))
                }
            }
        }
    }
}

@Composable
private fun partnerChip(
    spot: PartnerSpot?,
    minutes: Long?,
    partnerPaused: Boolean,
    now: Instant,
): ChipSpec? =
    when {
        partnerPaused -> ChipSpec(stringResource(R.string.paused_label), ChipKind.Warn)
        spot == null || minutes == null -> null
        minutes >= STALE_AFTER_MINUTES -> ChipSpec(stringResource(R.string.map_stale), ChipKind.Error)
        else -> movementLabel(spot, now)?.let { ChipSpec(it, if (spot.moving) ChipKind.Ok else ChipKind.Neutral) }
    }

@Composable
private fun SheetActionsRow(
    spot: PartnerSpot?,
    sharing: SharingUi,
    actions: SheetActions,
    label: String,
) {
    val context = LocalContext.current
    val largeText = LocalDensity.current.fontScale > LARGE_FONT_SCALE
    val icons: @Composable () -> Unit = {
        if (spot != null) {
            FilledTonalIconButton(
                onClick = { openInMaps(context, spot.latitude, spot.longitude, label) },
                modifier = Modifier.size(Dimens.MinTouch),
            ) {
                Icon(Icons.Default.Navigation, contentDescription = stringResource(R.string.map_open_in_maps))
            }
        }
        FilledTonalIconButton(
            onClick = actions.onRefresh,
            enabled = !sharing.refreshing,
            modifier = Modifier.size(Dimens.MinTouch),
        ) {
            if (sharing.refreshing) {
                CircularProgressIndicator(Modifier.size(Dimens.Icon20), strokeWidth = Dimens.SpinnerStroke)
            } else {
                Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.map_refresh))
            }
        }
    }
    // With a large system font the main button gets the full width and the icon buttons drop below it.
    if (largeText) {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.GapTight)) {
            PrimaryAction(sharing, actions, Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight)) { icons() }
        }
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight),
        ) {
            PrimaryAction(sharing, actions, Modifier.weight(1f))
            icons()
        }
    }
}

/** The one filled button: ask for live position, or resume while I am paused (PRD 04, PRD 08). */
@Composable
private fun PrimaryAction(
    sharing: SharingUi,
    actions: SheetActions,
    modifier: Modifier,
) {
    val label =
        when {
            sharing.paused -> stringResource(R.string.pause_resume)
            sharing.liveClock != null -> stringResource(R.string.map_live_running, sharing.liveClock)
            else -> stringResource(R.string.live_action)
        }
    val icon = if (sharing.paused) Icons.Default.PlayArrow else Icons.Default.Sensors
    val content: @Composable RowScope.() -> Unit = {
        Icon(icon, contentDescription = null, modifier = Modifier.size(Dimens.Icon20))
        Spacer(Modifier.width(Dimens.GapTight))
        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    val buttonModifier = modifier.heightIn(min = Dimens.MinTouch)
    val padding = PaddingValues(horizontal = Dimens.Space12)
    if (!sharing.paused && sharing.liveClock != null) {
        FilledTonalButton(
            onClick = actions.onStopLive,
            enabled = !sharing.busy,
            contentPadding = padding,
            modifier = buttonModifier,
            content = content,
        )
    } else {
        Button(
            onClick = if (sharing.paused) actions.onResume else actions.onLive,
            enabled = !sharing.busy,
            contentPadding = padding,
            modifier = buttonModifier,
            content = content,
        )
    }
}

@Composable
internal fun updatedText(minutes: Long): String =
    when {
        minutes < 1 -> stringResource(R.string.map_updated_just_now)
        minutes < MINUTES_PER_HOUR -> stringResource(R.string.map_updated_minutes, minutes.toInt())
        else -> stringResource(R.string.map_updated_hours, (minutes / MINUTES_PER_HOUR).toInt())
    }

private const val MAX_NAME_CHARS = 40
