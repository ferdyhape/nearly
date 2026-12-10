package com.ferdyhape.nearly.ui.places

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.controls.Place
import com.ferdyhape.nearly.ui.components.PageHeader
import com.ferdyhape.nearly.ui.components.StatePanel
import com.ferdyhape.nearly.ui.pairing.BusyButton
import com.ferdyhape.nearly.ui.theme.Dimens

/** The shared places page (PRD 03 US1): a short list of places, one primary action. */
@Composable
fun PlacesPage(viewModel: PlacesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val error by viewModel.error.collectAsState()
    var editing by remember { mutableStateOf<Place?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }
    val startAdding = {
        viewModel.dismissError()
        adding = true
    }

    PageHeader(
        icon = Icons.Default.Place,
        title = stringResource(R.string.places_title),
        subtitle = stringResource(R.string.places_subtitle),
    )
    when (val current = state) {
        PlacesState.Loading ->
            Text(stringResource(R.string.pairing_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
        PlacesState.Failed ->
            StatePanel(
                icon = Icons.Default.WifiOff,
                title = stringResource(R.string.places_load_failed),
                body = stringResource(R.string.pairing_load_failed_body),
                isError = true,
            ) {
                Button(onClick = viewModel::load, modifier = Modifier.heightIn(min = Dimens.MinTouch)) {
                    Text(stringResource(R.string.pairing_retry))
                }
            }
        is PlacesState.Loaded ->
            if (current.places.isEmpty()) {
                EmptyPlaces(onAdd = startAdding)
            } else {
                PlaceList(current.places) { editing = it }
                AddButton(full = current.places.size >= MAX_PLACES, onClick = startAdding)
            }
    }
    if (adding) {
        PlaceSheet(
            place = null,
            busy = busy,
            error = error,
            onSave = { name, radius -> viewModel.addHere(name, radius) { adding = false } },
            onDelete = {},
            onDismiss = { adding = false },
        )
    }
    editing?.let { place ->
        PlaceSheet(
            place = place,
            busy = busy,
            error = error,
            onSave = { name, radius -> viewModel.update(place, name, radius) { editing = null } },
            onDelete = { viewModel.delete(place) { editing = null } },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun EmptyPlaces(onAdd: () -> Unit) {
    StatePanel(
        icon = Icons.Default.Place,
        title = stringResource(R.string.places_empty_title),
        body = stringResource(R.string.places_empty_body),
    ) {
        Button(onClick = onAdd, modifier = Modifier.heightIn(min = Dimens.ButtonHeight)) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(Dimens.Icon20))
            Text(stringResource(R.string.places_add), modifier = Modifier.padding(start = Dimens.GapTight))
        }
    }
}

@Composable
private fun AddButton(
    full: Boolean,
    onClick: () -> Unit,
) {
    BusyButton(
        text = stringResource(if (full) R.string.places_full else R.string.places_add),
        onClick = onClick,
        busy = false,
        enabled = !full,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PlaceList(
    places: List<Place>,
    onOpen: (Place) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Dimens.GapTight)) {
        places.forEach { place -> PlaceRow(place) { onOpen(place) } }
    }
}

/** One place as a card: an icon tile, the name, and the size of its area. */
@Composable
private fun PlaceRow(
    place: Place,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Dimens.RadiusMedium),
        color = scheme.surface,
        shadowElevation = Dimens.ElevationCard,
        border = BorderStroke(Dimens.Hairline, scheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.heightIn(min = Dimens.RowHeightLarge).padding(Dimens.CardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.GapField),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(Dimens.Avatar48)
                        .background(scheme.primaryContainer, RoundedCornerShape(Dimens.RadiusSmall)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Place, contentDescription = null, tint = scheme.onPrimaryContainer)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    place.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(),
                )
                Text(
                    stringResource(R.string.places_item_area, place.radiusM),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
            )
        }
    }
}
