package com.ferdyhape.nearly.ui.update

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.update.UpdateState
import com.ferdyhape.nearly.ui.components.DialogButtons
import com.ferdyhape.nearly.ui.components.DialogTitle
import com.ferdyhape.nearly.ui.components.NearlyDialog
import com.ferdyhape.nearly.ui.pairing.BusyButton

/** Checks once when the app opens and shows the dismissible update dialog (spec Decision #61). */
@Composable
fun UpdateDialogHost(viewModel: UpdateViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    val visible by viewModel.dialog.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(Unit) { viewModel.checkOnOpen() }
    LaunchedEffect(state) {
        (state as? UpdateState.Ready)?.let { context.startActivity(viewModel.installIntent(it.apk)) }
    }
    if (!visible) return
    val release = (state as? UpdateState.Available)?.release
    val downloading = state is UpdateState.Downloading
    val body =
        when {
            release != null ->
                stringResource(R.string.update_body, release.version) +
                    if (release.notes.isNotBlank()) "\n\n${release.notes}" else ""
            downloading -> stringResource(R.string.update_downloading)
            state is UpdateState.Failed -> stringResource(R.string.update_failed)
            state is UpdateState.Ready -> stringResource(R.string.update_ready)
            else -> stringResource(R.string.update_up_to_date)
        }
    NearlyDialog(onDismiss = viewModel::dismiss) {
        DialogTitle(stringResource(R.string.update_title))
        Text(
            body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DialogButtons {
            if (release != null) {
                TextButton(onClick = viewModel::dismiss) { Text(stringResource(R.string.update_later)) }
                BusyButton(stringResource(R.string.update_action), { viewModel.download(release) }, busy = false, compact = true)
            } else if (downloading) {
                BusyButton(stringResource(R.string.update_action), {}, busy = true, compact = true)
            } else {
                TextButton(onClick = viewModel::dismiss) { Text(stringResource(R.string.update_close)) }
            }
        }
    }
}
