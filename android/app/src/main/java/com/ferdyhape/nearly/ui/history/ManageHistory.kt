package com.ferdyhape.nearly.ui.history

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.components.Choice
import com.ferdyhape.nearly.ui.components.ChoiceChips
import com.ferdyhape.nearly.ui.components.DangerTextButton
import com.ferdyhape.nearly.ui.components.DialogButtons
import com.ferdyhape.nearly.ui.components.DialogTitle
import com.ferdyhape.nearly.ui.components.NearlyDialog
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.Motion

private const val CHEVRON_OPEN_DEGREES = 180f

/** The tucked-away part: backup, how long data is kept, delete. Opens and closes with a short slide. */
@Composable
fun ManageSection(
    viewModel: HistoryViewModel,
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
                BackupRow(viewModel, trail)
                RetentionSection(retention, busy, message, viewModel::setRetention)
                DeleteMine(busy, viewModel::deleteMine)
            }
        }
    }
}

@Composable
private fun RetentionSection(
    retention: Int,
    busy: Boolean,
    message: Int?,
    onPick: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.GapTight)) {
        Text(stringResource(R.string.history_retention_title), style = MaterialTheme.typography.titleMedium)
        ChoiceChips(
            choices =
                (RETENTION_CHOICES + retention).distinct().sorted().map {
                    Choice(it, stringResource(R.string.history_days, it))
                },
            selected = retention,
            onPick = { if (!busy) onPick(it) },
        )
        Text(
            stringResource(R.string.history_retention_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        message?.let {
            Text(
                stringResource(it),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/** The mockup's GPX `setrow`: a round download tile, the title, and the backup reminder as its caption. */
@Composable
private fun BackupRow(
    viewModel: HistoryViewModel,
    trail: TrailState,
) {
    val context = LocalContext.current
    val partnerShown = (trail as? TrailState.Loaded)?.partner?.isNotEmpty() == true
    val name = stringResource(if (partnerShown) R.string.history_partner else R.string.history_me)
    val title = stringResource(R.string.history_export)
    val enabled = (trail as? TrailState.Loaded)?.isEmpty == false
    val export = {
        viewModel.export("Nearly - $name") { uri ->
            val send =
                Intent(Intent.ACTION_SEND)
                    .setType("application/gpx+xml")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(Intent.createChooser(send, title))
        }
    }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.RowHeightLarge)
                .clickable(enabled = enabled, role = Role.Button) { export() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.GapField),
    ) {
        Box(
            modifier =
                Modifier
                    .size(Dimens.Avatar40)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.Download,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(Dimens.Icon20),
            )
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (viewModel.backupDue) {
                Text(
                    stringResource(R.string.history_backup_due),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DeleteMine(
    busy: Boolean,
    onDelete: (onDone: () -> Unit) -> Unit,
) {
    var confirm by remember { mutableStateOf(false) }
    TextButton(onClick = { confirm = true }, enabled = !busy, modifier = Modifier.heightIn(min = Dimens.MinTouch)) {
        Text(stringResource(R.string.history_delete), color = MaterialTheme.colorScheme.error)
    }
    if (confirm) {
        NearlyDialog(onDismiss = { confirm = false }) {
            DialogTitle(stringResource(R.string.history_delete_title))
            Text(stringResource(R.string.history_delete_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
            DialogButtons {
                TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.places_cancel)) }
                DangerTextButton(
                    stringResource(R.string.places_delete),
                    {
                        confirm = false
                        onDelete {}
                    },
                )
            }
        }
    }
}
