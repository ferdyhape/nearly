package com.ferdyhape.nearly.ui.places

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.controls.Place
import com.ferdyhape.nearly.ui.components.Choice
import com.ferdyhape.nearly.ui.components.ChoiceChips
import com.ferdyhape.nearly.ui.components.DangerTextButton
import com.ferdyhape.nearly.ui.components.DialogButtons
import com.ferdyhape.nearly.ui.components.DialogTitle
import com.ferdyhape.nearly.ui.components.LabeledField
import com.ferdyhape.nearly.ui.components.NearlyDialog
import com.ferdyhape.nearly.ui.components.nearlyFieldColors
import com.ferdyhape.nearly.ui.theme.Dimens

private val RADIUS_CHOICES = listOf(50, 75, 100, DEFAULT_RADIUS_M, 200, 300)
private const val MIN_RADIUS_M = 50
private const val MAX_RADIUS_M = 2000
private const val MAX_RADIUS_DIGITS = 4

/** Name and area of one place in a centred modal; [place] is null when adding the spot I am standing at. */
@Composable
fun PlaceSheet(
    place: Place?,
    busy: Boolean,
    error: Int?,
    onSave: (name: String, radiusM: Int, icon: String?) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(place?.name.orEmpty()) }
    var radiusText by rememberSaveable { mutableStateOf((place?.radiusM ?: DEFAULT_RADIUS_M).toString()) }
    val radius = radiusText.toIntOrNull()
    val radiusValid = radius != null && radius in MIN_RADIUS_M..MAX_RADIUS_M
    var icon by rememberSaveable { mutableStateOf(place?.icon) }
    var confirmDelete by remember { mutableStateOf(false) }
    val valid = name.trim().isNotEmpty() && radiusValid
    val save = { onSave(name, radius ?: DEFAULT_RADIUS_M, icon) }
    NearlyDialog(onDismiss = onDismiss) {
        DialogTitle(stringResource(if (place == null) R.string.places_add_title else R.string.places_edit_title))
        LabeledField(
            label = stringResource(R.string.places_name),
            value = name,
            onValueChange = { name = it },
            max = MAX_NAME,
            onDone = { if (valid && !busy) save() },
        )
        SectionLabel(R.string.places_type_label)
        IconPicker(selected = icon, onPick = { icon = if (icon == it) null else it })
        SectionLabel(R.string.places_area)
        ChoiceChips(
            choices = RADIUS_CHOICES.map { Choice(it, "$it m") },
            selected = radius ?: 0,
            onPick = { radiusText = it.toString() },
        )
        OutlinedTextField(
            value = radiusText,
            onValueChange = { radiusText = it.filter(Char::isDigit).take(MAX_RADIUS_DIGITS) },
            singleLine = true,
            suffix = { Text("m") },
            isError = !radiusValid,
            shape = MaterialTheme.shapes.small,
            colors = nearlyFieldColors(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (valid && !busy) save() }),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.places_area_hint, MIN_RADIUS_M, MAX_RADIUS_M),
            style = MaterialTheme.typography.bodySmall,
            color = if (radiusValid) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
        )
        error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
        DialogButtons {
            if (place != null) DangerTextButton(stringResource(R.string.places_delete), { confirmDelete = true })
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.places_cancel)) }
            Button(onClick = save, enabled = valid && !busy) {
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

/** Icon-only choices: the common ones first, the rest behind "Show all". Tapping the chosen icon clears it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IconPicker(
    selected: String?,
    onPick: (String) -> Unit,
) {
    var showAll by rememberSaveable { mutableStateOf(false) }
    val keys = if (showAll) PlaceIcons.keys else PlaceIcons.defaultKeys
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight),
        verticalArrangement = Arrangement.spacedBy(Dimens.GapTight),
    ) {
        keys.forEach { key ->
            val on = key == selected
            val scheme = MaterialTheme.colorScheme
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(Dimens.ChipHeight)
                        .clip(CircleShape)
                        .background(if (on) scheme.primaryContainer else scheme.surfaceVariant)
                        .then(if (on) Modifier.border(BorderStroke(Dimens.Stroke, scheme.primary), CircleShape) else Modifier)
                        .semantics {
                            role = Role.RadioButton
                            this.selected = on
                        }.clickable { onPick(key) },
            ) {
                Icon(
                    PlaceIcons.vector(key),
                    contentDescription = null,
                    tint = if (on) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                    modifier = Modifier.size(Dimens.Icon20),
                )
            }
        }
    }
    TextButton(onClick = { showAll = !showAll }) {
        Text(stringResource(if (showAll) R.string.places_icons_less else R.string.places_icons_more))
    }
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
