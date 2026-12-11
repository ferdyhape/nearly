package com.ferdyhape.nearly.ui.history

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.components.PageHeader
import com.ferdyhape.nearly.ui.components.SegmentedControl
import com.ferdyhape.nearly.ui.components.StatePanel
import com.ferdyhape.nearly.ui.theme.Dimens

/** Range, trail, today's stays, then backup, retention and delete tucked into "Manage history" (PRD 06). */
@Composable
fun HistoryPage(viewModel: HistoryViewModel = hiltViewModel()) {
    val range by viewModel.range.collectAsState()
    val trail by viewModel.trail.collectAsState()
    val visits by viewModel.visits.collectAsState()

    PageHeader(
        icon = Icons.Default.History,
        title = stringResource(R.string.history_title),
        subtitle = stringResource(R.string.history_subtitle),
    )
    SegmentedControl(
        options = Range.entries.map { it to stringResource(it.label) },
        selected = range,
        onSelect = viewModel::pickRange,
    )
    TrailSection(trail, onRetry = viewModel::load)
    TodayTimeline(visits)
    ManageSection(viewModel, trail)
}

@Composable
private fun TrailSection(
    trail: TrailState,
    onRetry: () -> Unit,
) {
    when (trail) {
        TrailState.Loading ->
            Text(stringResource(R.string.pairing_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
        TrailState.Failed ->
            StatePanel(
                icon = Icons.Default.WifiOff,
                title = stringResource(R.string.history_load_failed_title),
                body = stringResource(R.string.history_load_failed_body),
                isError = true,
            ) {
                Button(onClick = onRetry, modifier = Modifier.heightIn(min = Dimens.MinTouch)) {
                    Text(stringResource(R.string.pairing_retry))
                }
            }
        is TrailState.Loaded ->
            if (trail.isEmpty) {
                StatePanel(icon = Icons.Default.History, title = stringResource(R.string.history_empty))
            } else {
                TrailCard(trail)
            }
    }
}
