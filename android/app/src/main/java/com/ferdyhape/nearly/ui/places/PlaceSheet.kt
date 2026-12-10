package com.ferdyhape.nearly.ui.places

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.controls.Place
import com.ferdyhape.nearly.ui.components.Choice
import com.ferdyhape.nearly.ui.components.ChoiceChips
import com.ferdyhape.nearly.ui.components.DangerTextButton
import com.ferdyhape.nearly.ui.components.DialogButtons
import com.ferdyhape.nearly.ui.components.DialogTitle
import com.ferdyhape.nearly.ui.components.LabeledField
import com.ferdyhape.nearly.ui.components.NearlyDialog
import com.ferdyhape.nearly.ui.theme.Dimens

private val RADIUS_CHOICES = listOf(100, DEFAULT_RADIUS_M, 200, 300)

/** The mockup's type chips. The kind is only a shortcut that fills in the name; places store no type. */
private enum class PlaceKind { Home, Work, Cafe, Other }

/** Name and area of one place in a centred modal; [place] is null when adding the spot I am standing at. */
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
    var kind by rememberSaveable { mutableStateOf(PlaceKind.Other) }
    var confirmDelete by remember { mutableStateOf(false) }
    val valid = name.trim().isNotEmpty()
    val labels = PlaceKind.entries.associateWith { stringResource(kindLabel(it)) }
    NearlyDialog(onDismiss = onDismiss) {
        DialogTitle(stringResource(if (place == null) R.string.places_add_title else R.string.places_edit_title))
        SectionLabel(R.string.places_type_label)
        ChoiceChips(
            choices = PlaceKind.entries.map { Choice(it, labels.getValue(it), kindIcon(it)) },
            selected = kind,
            onPick = {
                if (name.isBlank() || name == labels[kind]) name = labels.getValue(it)
                kind = it
            },
        )
        LabeledField(
            label = stringResource(R.string.places_name),
            value = name,
            onValueChange = { name = it },
            max = MAX_NAME,
            onDone = { if (valid && !busy) onSave(name, radius) },
        )
        SectionLabel(R.string.places_area)
        ChoiceChips(
            choices = (RADIUS_CHOICES + radius).distinct().sorted().map { Choice(it, "$it m") },
            selected = radius,
            onPick = { radius = it },
        )
        error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
        DialogButtons {
            if (place != null) DangerTextButton(stringResource(R.string.places_delete), { confirmDelete = true })
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.places_cancel)) }
            Button(onClick = { onSave(name, radius) }, enabled = valid && !busy) {
                if (busy) {
                    CircularProgressIndicator(Modifier.size(Dimens.SpinnerSize), strokeWidth = Dimens.SpinnerStroke)
                } else {
                    Text(stringResource(R.string.places_save))
                }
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
private fun SectionLabel(text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun kindLabel(kind: PlaceKind): Int =
    when (kind) {
        PlaceKind.Home -> R.string.places_type_home
        PlaceKind.Work -> R.string.places_type_work
        PlaceKind.Cafe -> R.string.places_type_cafe
        PlaceKind.Other -> R.string.places_type_other
    }

private fun kindIcon(kind: PlaceKind) =
    when (kind) {
        PlaceKind.Home -> Icons.Filled.Home
        PlaceKind.Work -> Icons.Filled.Work
        PlaceKind.Cafe -> Icons.Filled.LocalCafe
        PlaceKind.Other -> Icons.Filled.Place
    }

@Composable
private fun DeleteDialog(
    name: String,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    NearlyDialog(onDismiss = onDismiss) {
        DialogTitle(stringResource(R.string.places_delete_title, name))
        Text(
            stringResource(R.string.places_delete_body),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DialogButtons {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.places_cancel)) }
            DangerTextButton(stringResource(R.string.places_delete), onDelete)
        }
    }
}
