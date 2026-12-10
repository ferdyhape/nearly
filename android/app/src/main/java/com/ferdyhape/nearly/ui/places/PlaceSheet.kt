package com.ferdyhape.nearly.ui.places

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.controls.Place
import com.ferdyhape.nearly.ui.components.nearlyFieldColors
import com.ferdyhape.nearly.ui.pairing.BusyButton
import com.ferdyhape.nearly.ui.theme.Dimens

private val RADIUS_CHOICES = listOf(50, 100, DEFAULT_RADIUS_M, 300, 500, 1000, 2000)

/** Name and area of one place in a centred dialog; [place] is null when adding the spot I am standing at. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlaceSheet(
    place: Place?,
    busy: Boolean,
    error: Int?,
    onSave: (name: String, radiusM: Int) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(place?.name.orEmpty()) }
    var radius by rememberSaveable { mutableStateOf(place?.radiusM ?: DEFAULT_RADIUS_M) }
    var confirmDelete by remember { mutableStateOf(false) }
    val valid = name.trim().isNotEmpty()
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(Dimens.RadiusLarge),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = Dimens.ElevationFloating,
            modifier = Modifier.padding(horizontal = Dimens.ScreenPadding).imePadding(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(Dimens.ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(Dimens.GapField),
            ) {
                Text(
                    stringResource(if (place == null) R.string.places_add_title else R.string.places_edit_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(MAX_NAME) },
                    label = { Text(stringResource(R.string.places_name)) },
                    supportingText = { Text("${name.length}/$MAX_NAME") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    colors = nearlyFieldColors(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (valid && !busy) onSave(name, radius) }),
                    modifier = Modifier.fillMaxWidth(),
                )
                RadiusChips(radius) { radius = it }
                error?.let { InlineError(it) }
                BusyButton(
                    text = stringResource(R.string.places_save),
                    onClick = { onSave(name, radius) },
                    busy = busy,
                    enabled = valid,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (place != null) DeleteButton { confirmDelete = true }
            }
        }
    }
    if (confirmDelete && place != null) {
        DeleteDialog(
            name = place.name,
            onDelete = {
                confirmDelete = false
                onDelete()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun InlineError(message: Int) {
    Text(
        stringResource(message),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RadiusChips(
    radius: Int,
    onPick: (Int) -> Unit,
) {
    Text(
        stringResource(R.string.places_area),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight),
        verticalArrangement = Arrangement.spacedBy(Dimens.GapTight),
    ) {
        (RADIUS_CHOICES + radius).distinct().sorted().forEach {
            FilterChip(
                selected = it == radius,
                onClick = { onPick(it) },
                label = { Text(stringResource(R.string.places_radius, it)) },
            )
        }
    }
}

@Composable
private fun DeleteDialog(
    name: String,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.places_delete_title, name)) },
        text = { Text(stringResource(R.string.places_delete_body)) },
        confirmButton = {
            TextButton(onClick = onDelete) {
                Text(stringResource(R.string.places_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.places_cancel)) }
        },
    )
}

@Composable
private fun DeleteButton(onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.places_delete), color = MaterialTheme.colorScheme.error)
    }
}
