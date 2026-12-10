package com.ferdyhape.nearly.ui.history

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.controls.TrailPoint
import com.ferdyhape.nearly.ui.components.InfoNote
import com.ferdyhape.nearly.ui.components.PageHeader
import com.ferdyhape.nearly.ui.components.SegmentedControl
import com.ferdyhape.nearly.ui.components.StatePanel
import com.ferdyhape.nearly.ui.pairing.BusyButton
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.Motion
import com.ferdyhape.nearly.ui.theme.nearly
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.cos
import kotlin.math.max

private const val CHEVRON_OPEN_DEGREES = 180f

/** Trail first; backup, retention and delete tucked into one "Manage history" section (PRD 06). */
@Composable
fun HistoryPage(viewModel: HistoryViewModel = hiltViewModel()) {
    val mine by viewModel.mine.collectAsState()
    val range by viewModel.range.collectAsState()
    val trail by viewModel.trail.collectAsState()

    PageHeader(
        icon = Icons.Default.History,
        title = stringResource(R.string.history_title),
        subtitle = stringResource(R.string.history_subtitle),
    )
    SegmentedControl(
        options =
            listOf(
                false to stringResource(R.string.history_partner),
                true to stringResource(R.string.history_me),
            ),
        selected = mine,
        onSelect = viewModel::pickWho,
    )
    SegmentedControl(
        options = Range.entries.map { it to stringResource(it.label) },
        selected = range,
        onSelect = viewModel::pickRange,
    )
    TrailSection(trail, mine, onRetry = viewModel::load)
    if (viewModel.backupDue) InfoNote(stringResource(R.string.history_backup_due), warn = true)
    ManageSection(viewModel, mine, trail)
}

/** The tucked-away part: backup, how long data is kept, delete. Opens and closes with a short slide. */
@Composable
private fun ManageSection(
    viewModel: HistoryViewModel,
    mine: Boolean,
    trail: TrailState,
) {
    val retention by viewModel.retention.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val message by viewModel.message.collectAsState()
    var open by rememberSaveable { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) CHEVRON_OPEN_DEGREES else 0f, tween(Motion.BASE), label = "chevron")
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.RowHeight)
                    .clickable(role = Role.Button) { open = !open },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(stringResource(R.string.history_manage), style = MaterialTheme.typography.titleMedium)
            Icon(Icons.Default.ExpandMore, contentDescription = null, modifier = Modifier.rotate(turn))
        }
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(tween(Motion.BASE, easing = Motion.EaseOut)) + fadeIn(tween(Motion.BASE)),
            exit = shrinkVertically(tween(Motion.FAST)) + fadeOut(tween(Motion.FAST)),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.GapField)) {
                ExportButton(viewModel, mine, trail)
                RetentionSection(retention, busy, message, viewModel::setRetention)
                DeleteMine(busy) { onDone -> viewModel.deleteMine(onDone) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RetentionSection(
    retention: Int,
    busy: Boolean,
    message: Int?,
    onPick: (Int) -> Unit,
) {
    Text(
        stringResource(R.string.history_retention_title),
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight, Alignment.CenterHorizontally),
    ) {
        (RETENTION_CHOICES + retention).distinct().sorted().forEach {
            FilterChip(
                selected = it == retention,
                onClick = { onPick(it) },
                enabled = !busy,
                label = { Text(stringResource(R.string.history_days, it)) },
            )
        }
    }
    Text(
        stringResource(R.string.history_retention_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    message?.let {
        Text(
            stringResource(it),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun TrailSection(
    trail: TrailState,
    mine: Boolean,
    onRetry: () -> Unit,
) {
    when (trail) {
        TrailState.Loading ->
            Text(stringResource(R.string.pairing_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
        TrailState.Failed ->
            StatePanel(
                icon = Icons.Default.WifiOff,
                title = stringResource(R.string.history_load_failed),
                isError = true,
            ) {
                Button(onClick = onRetry, modifier = Modifier.heightIn(min = Dimens.MinTouch)) {
                    Text(stringResource(R.string.pairing_retry))
                }
            }
        is TrailState.Loaded ->
            if (trail.points.isEmpty()) {
                StatePanel(icon = Icons.Default.History, title = stringResource(R.string.history_empty))
            } else {
                TrailSketch(trail.points, mine)
                Text(
                    summary(trail.points),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
    }
}

@Composable
private fun summary(points: List<TrailPoint>): String {
    val formatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withZone(ZoneId.systemDefault())
    return pluralStringResource(
        R.plurals.history_summary,
        points.size,
        points.size,
        formatter.format(points.first().time),
        formatter.format(points.last().time),
    )
}

/** A tile-free sketch of the route: the real shape, scaled to fit, with a start ring and an end dot. */
@Composable
private fun TrailSketch(
    points: List<TrailPoint>,
    mine: Boolean,
) {
    val line = if (mine) MaterialTheme.nearly.self else MaterialTheme.colorScheme.primary
    val ring = MaterialTheme.colorScheme.outline
    val description = pluralStringResource(R.plurals.history_trail_description, points.size, points.size)
    Surface(
        shape = RoundedCornerShape(Dimens.RadiusMedium),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = description },
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.TrailHeight).padding(Dimens.CardPadding)) {
            val coords = project(points, size.width, size.height)
            val path = Path()
            coords.forEachIndexed { i, o -> if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }
            drawPath(path, line, style = Stroke(Dimens.TrailStroke.toPx(), cap = StrokeCap.Round))
            drawCircle(ring, Dimens.TrailDot.toPx(), coords.first(), style = Stroke(Dimens.TrailStroke.toPx()))
            drawCircle(line, Dimens.TrailDot.toPx(), coords.last())
        }
    }
}

/** Fits the points into [w] x [h] keeping the real aspect (longitude shrinks with latitude). */
internal fun project(
    points: List<TrailPoint>,
    w: Float,
    h: Float,
): List<Offset> {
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

@Composable
private fun ExportButton(
    viewModel: HistoryViewModel,
    mine: Boolean,
    trail: TrailState,
) {
    val context = LocalContext.current
    val name = stringResource(if (mine) R.string.history_me else R.string.history_partner)
    val title = stringResource(R.string.history_export)
    val hasPoints = (trail as? TrailState.Loaded)?.points?.isNotEmpty() == true
    BusyButton(
        text = title,
        onClick = {
            viewModel.export("Nearly - $name") { uri ->
                val send =
                    Intent(Intent.ACTION_SEND)
                        .setType("application/gpx+xml")
                        .putExtra(Intent.EXTRA_STREAM, uri)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(Intent.createChooser(send, title))
            }
        },
        busy = false,
        enabled = hasPoints,
        outlined = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun DeleteMine(
    busy: Boolean,
    onDelete: (onDone: () -> Unit) -> Unit,
) {
    var confirm by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        TextButton(onClick = { confirm = true }, enabled = !busy, modifier = Modifier.heightIn(min = Dimens.MinTouch)) {
            Text(stringResource(R.string.history_delete), color = MaterialTheme.colorScheme.error)
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text(stringResource(R.string.history_delete_title)) },
            text = { Text(stringResource(R.string.history_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    onDelete {}
                }) { Text(stringResource(R.string.places_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.places_cancel)) }
            },
        )
    }
}
