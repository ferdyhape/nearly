package com.ferdyhape.nearly.ui.places

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.controls.Place
import com.ferdyhape.nearly.ui.components.PageHeader
import com.ferdyhape.nearly.ui.components.StatePanel
import com.ferdyhape.nearly.ui.components.riseIn
import com.ferdyhape.nearly.ui.theme.Dimens

/** The shared places page (PRD 03 US1): a short list of places, one primary action. */
@Composable
fun PlacesPage(
    modifier: Modifier = Modifier,
    viewModel: PlacesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val error by viewModel.error.collectAsState()
    var editing by remember { mutableStateOf<Place?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }
    val startAdding = {
        viewModel.dismissError()
        adding = true
    }

    PlacesBody(
        state = state,
        modifier = modifier,
        onRetry = viewModel::load,
        onEdit = { editing = it },
        onAdd = startAdding,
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

/** The scrolling list with the Add button floating above it once there is something to scroll. */
@Composable
private fun PlacesBody(
    state: PlacesState,
    modifier: Modifier,
    onRetry: () -> Unit,
    onEdit: (Place) -> Unit,
    onAdd: () -> Unit,
) {
    val loaded = (state as? PlacesState.Loaded)?.places.orEmpty()
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = Dimens.ScreenPadding,
                        end = Dimens.ScreenPadding,
                        top = Dimens.PageTop,
                        bottom = if (loaded.isEmpty()) Dimens.ScreenPadding else Dimens.FabClearance,
                    ),
            verticalArrangement =
                if (loaded.isEmpty() && state is PlacesState.Loaded) {
                    Arrangement.spacedBy(Dimens.GapField, Alignment.CenterVertically)
                } else {
                    Arrangement.spacedBy(Dimens.GapField)
                },
        ) {
            PlacesHeader()
            when (state) {
                PlacesState.Loading ->
                    Text(stringResource(R.string.pairing_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
                PlacesState.Failed -> PlacesFailed(onRetry)
                is PlacesState.Loaded ->
                    if (state.places.isEmpty()) EmptyPlaces(onAdd = onAdd) else PlaceList(state.places, onEdit)
            }
        }
        if (loaded.isNotEmpty()) {
            AddButton(
                full = loaded.size >= MAX_PLACES,
                onClick = onAdd,
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.GapField),
            )
        }
    }
}

@Composable
private fun PlacesFailed(onRetry: () -> Unit) {
    StatePanel(
        icon = Icons.Default.WifiOff,
        title = stringResource(R.string.places_load_failed),
        body = stringResource(R.string.pairing_load_failed_body),
        isError = true,
    ) {
        Button(onClick = onRetry, modifier = Modifier.heightIn(min = Dimens.MinTouch)) {
            Text(stringResource(R.string.pairing_retry))
        }
    }
}

@Composable
private fun PlacesHeader() {
    PageHeader(
        icon = Icons.Default.Place,
        title = stringResource(R.string.places_title),
        subtitle = stringResource(R.string.places_subtitle),
    )
}

@Composable
private fun EmptyPlaces(onAdd: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(Dimens.RadiusMedium),
        color = scheme.surface,
        shadowElevation = Dimens.ElevationCard,
        border = BorderStroke(Dimens.Hairline, scheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        StatePanel(
            title = stringResource(R.string.places_empty_title),
            body = stringResource(R.string.places_empty_body),
            modifier = Modifier.padding(horizontal = Dimens.GapSection),
        ) {
            Button(onClick = onAdd, modifier = Modifier.heightIn(min = Dimens.MinTouch)) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(Dimens.Icon20))
                Text(stringResource(R.string.places_add), modifier = Modifier.padding(start = Dimens.GapTight))
            }
        }
    }
}

@Composable
private fun AddButton(
    full: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = !full,
        shape = CircleShape,
        elevation = ButtonDefaults.buttonElevation(defaultElevation = Dimens.ElevationFloating),
        modifier = modifier.fillMaxWidth().heightIn(min = Dimens.ButtonHeight),
    ) {
        if (!full) Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(Dimens.Icon20))
        Text(
            stringResource(if (full) R.string.places_full else R.string.places_add),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = if (full) 0.dp else Dimens.GapTight),
        )
    }
}

@Composable
private fun PlaceList(
    places: List<Place>,
    onOpen: (Place) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Dimens.GapTight)) {
        places.forEachIndexed { index, place ->
            PlaceRow(place, Modifier.riseIn(minOf(index, MAX_STAGGER))) { onOpen(place) }
        }
    }
}

private const val MAX_STAGGER = 8

/** One place as a card: an icon tile, the name, and the size of its area. */
@Composable
private fun PlaceRow(
    place: Place,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Dimens.RadiusMedium),
        color = scheme.surface,
        shadowElevation = Dimens.ElevationCard,
        border = BorderStroke(Dimens.Hairline, scheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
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
        }
    }
}
