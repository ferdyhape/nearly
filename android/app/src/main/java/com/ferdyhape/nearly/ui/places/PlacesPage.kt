package com.ferdyhape.nearly.ui.places

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.controls.Place
import com.ferdyhape.nearly.ui.pairing.BusyButton
import com.ferdyhape.nearly.ui.pairing.HeroKind
import com.ferdyhape.nearly.ui.pairing.ScreenHeader
import com.ferdyhape.nearly.ui.theme.Dimens

/** The shared places page (PRD 03 US1): a short list, one primary action. */
@Composable
fun PlacesPage(viewModel: PlacesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val error by viewModel.error.collectAsState()
    var editing by remember { mutableStateOf<Place?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }

    ScreenHeader(HeroKind.Pin, stringResource(R.string.places_title), stringResource(R.string.places_subtitle))
    when (val current = state) {
        PlacesState.Loading ->
            Text(stringResource(R.string.pairing_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
        PlacesState.Failed -> {
            Text(stringResource(R.string.places_load_failed), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = viewModel::load, modifier = Modifier.heightIn(min = Dimens.MinTouch)) {
                Text(stringResource(R.string.pairing_retry))
            }
        }
        is PlacesState.Loaded -> PlaceList(current.places) { editing = it }
    }
    val full = (state as? PlacesState.Loaded)?.places?.size?.let { it >= MAX_PLACES } == true
    BusyButton(
        text = stringResource(if (full) R.string.places_full else R.string.places_add),
        onClick = {
            viewModel.dismissError()
            adding = true
        },
        busy = false,
        enabled = state is PlacesState.Loaded && !full,
        modifier = Modifier.fillMaxWidth(),
    )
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
private fun PlaceList(
    places: List<Place>,
    onOpen: (Place) -> Unit,
) {
    if (places.isEmpty()) {
        Text(
            stringResource(R.string.places_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        return
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        places.forEachIndexed { index, place ->
            if (index > 0) HorizontalDivider()
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouch)
                        .clickable { onOpen(place) }
                        .padding(vertical = Dimens.GapField),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.GapField),
            ) {
                Text(
                    place.name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    modifier = Modifier.weight(1f).basicMarquee(),
                )
                Text(
                    stringResource(R.string.places_radius, place.radiusM),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
        }
    }
}
