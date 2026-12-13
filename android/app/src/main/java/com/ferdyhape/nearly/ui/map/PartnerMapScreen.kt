package com.ferdyhape.nearly.ui.map

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ferdyhape.nearly.BuildConfig
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.controls.MyControls
import com.ferdyhape.nearly.data.controls.Place
import com.ferdyhape.nearly.ui.places.PlaceEditSheet
import com.ferdyhape.nearly.ui.places.PlacesState
import com.ferdyhape.nearly.ui.places.PlacesViewModel
import org.maplibre.android.geometry.LatLng
import com.ferdyhape.nearly.data.location.STALE_AFTER_MINUTES
import com.ferdyhape.nearly.data.location.distanceMeters
import com.ferdyhape.nearly.ui.pairing.NotificationPermissionRequest
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.Motion
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant

private const val METERS_PER_KM = 1000
private const val MAP_POLL_INTERVAL_MS = 45_000L

/**
 * The main screen once linked (PRD 02 US1, spec Decision #54): the map fills the screen, a "Sharing on"
 * pill and two round buttons sit on top, and one sheet at the bottom says how far apart you are and how old
 * the position is. Account and permission details live one tap away on the Connection page.
 * It reloads when the screen returns to the front or on refresh, never on a timer (spec Decisions #6, #30),
 * apart from the visible-only light poll (Decision #49).
 */
@Composable
fun PartnerMapScreen(
    showPlace: Place?,
    onPlaceShown: () -> Unit,
    viewModel: PartnerMapViewModel = hiltViewModel(),
    controlsViewModel: MapControlsViewModel = hiltViewModel(),
    placesViewModel: PlacesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val mine by controlsViewModel.mine.collectAsState()
    val placesState by placesViewModel.state.collectAsState()
    val places = (placesState as? PlacesState.Loaded)?.places.orEmpty()
    var areas by rememberSaveable { mutableStateOf(false) }
    var pickedPlaceId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    val pickedPlace = places.firstOrNull { it.id == pickedPlaceId }
    val sharingClock = sharingBannerClock(mine)
    var pausing by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<FocusTarget?>(null) }
    val focusState = remember { FocusHolder() }
    LaunchedEffect(showPlace) {
        showPlace?.let {
            picked = null
            pickedPlaceId = it.id
            focusState.focusOnPlace(it)
            onPlaceShown()
        }
    }
    val paused = mine?.paused == true
    NotificationPermissionRequest()
    var now by remember { mutableStateOf(Instant.now()) }
    val refreshMap = {
        viewModel.refresh()
        now = Instant.now()
    }
    RefreshEffects(onRefresh = {
        refreshMap()
        controlsViewModel.refresh()
    }, onResume = placesViewModel::load)
    LiveRefreshEffect(controlsViewModel.liveUntil.collectAsState().value != null, viewModel::followLive)
    val actions =
        SheetActions(controlsViewModel::requestLive, controlsViewModel::stopLive, controlsViewModel::resume, refreshMap)

    Box(modifier = Modifier.fillMaxSize()) {
        when (val current = state) {
            is PartnerMapState.Shown ->
                ShownMap(
                    state = current,
                    now = now,
                    sharing = sharingUi(current, viewModel, controlsViewModel),
                    onPick = {
                        picked = it
                        if (it != null) pickedPlaceId = null
                    },
                    actions = actions,
                    focusState = focusState,
                    places = PlaceLayerState(places, areas),
                    onPickPlace = {
                        picked = null
                        pickedPlaceId = it.id
                        focusState.focusOnPlace(it)
                    },
                )
            else -> UnshownState(current, onRetry = viewModel::refresh)
        }
        Column(Modifier.align(Alignment.TopCenter)) {
            TopBar(
                paused = paused,
                pausedUntil = mine?.pausedUntil,
                onPill = { if (paused) controlsViewModel.resume() else pausing = true },
                areas = areas,
                onAreas = { areas = !areas },
            )
            BannerStack(paused, sharingClock) {
                val shown = state as? PartnerMapState.Shown
                val target = picked
                if (shown != null && target != null) PickedCard(target, shown, now, onClose = { picked = null })
                if (pickedPlace != null) {
                    PlaceCard(pickedPlace, onEdit = { editingId = pickedPlace.id }, onClose = { pickedPlaceId = null })
                }
            }
        }
        places.firstOrNull { it.id == editingId }?.let { place ->
            PlaceEditSheet(place, onClose = {
                editingId = null
                pickedPlaceId = null
            })
        }
        PauseHost(
            show = pausing,
            onPick = {
                pausing = false
                controlsViewModel.pause(it)
            },
            onDismiss = { pausing = false },
        )
    }
}

/** Countdown of the window in which my own exact position is shared; null when none or expired. */
@Composable
private fun sharingBannerClock(mine: MyControls?): String? = rememberLiveClock(mine?.liveUntil)?.takeIf { it != "0:00" }

@Composable
private fun PauseHost(
    show: Boolean,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    if (show) PauseSheet(onPick = onPick, onDismiss = onDismiss)
}

@Composable
private fun sharingUi(
    current: PartnerMapState.Shown,
    viewModel: PartnerMapViewModel,
    controlsViewModel: MapControlsViewModel,
): SharingUi {
    val mine by controlsViewModel.mine.collectAsState()
    val busy by controlsViewModel.busy.collectAsState()
    val liveEndedFrom by controlsViewModel.liveEndedFrom.collectAsState()
    val refreshing by viewModel.refreshing.collectAsState()
    val refreshFailed by viewModel.refreshFailed.collectAsState()
    return SharingUi(
        paused = mine?.paused == true,
        busy = busy,
        unreachable = isUnreachable(current, liveEndedFrom),
        refreshing = refreshing,
        refreshFailed = refreshFailed,
        liveClock = rememberLiveClock(controlsViewModel.liveUntil.collectAsState().value),
    )
}

/** A live session ended and no position newer than its start ever arrived. */
private fun isUnreachable(
    state: PartnerMapState.Shown,
    endedFrom: Instant?,
): Boolean = endedFrom != null && state.spot?.recordedAt?.isBefore(endedFrom) != false

@Composable
private fun TopBar(
    paused: Boolean,
    pausedUntil: Instant?,
    onPill: () -> Unit,
    areas: Boolean,
    onAreas: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.GapField, vertical = Dimens.GapTight),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SharingPill(paused = paused, pausedUntil = pausedUntil, onClick = onPill)
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight)) {
            RoundButton(
                Icons.Outlined.RadioButtonChecked,
                if (areas) R.string.map_areas_hide else R.string.map_areas_show,
                active = areas,
                onClick = onAreas,
            )
        }
    }
}

/** Banners and the tapped-pin card under the top bar, in the mockup's order; they ease in and out. */
@Composable
private fun BannerStack(
    paused: Boolean,
    liveClock: String?,
    card: @Composable () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .padding(horizontal = Dimens.GapField)
                .animateContentSize(tween(Motion.BASE, easing = Motion.EaseOut)),
        verticalArrangement = Arrangement.spacedBy(Dimens.GapTight),
    ) {
        SharingBanner(paused)
        liveClock?.let { TrackBanner(it) }
        card()
    }
}

@Composable
private fun ShownMap(
    state: PartnerMapState.Shown,
    now: Instant,
    sharing: SharingUi,
    onPick: (FocusTarget?) -> Unit,
    actions: SheetActions,
    focusState: FocusHolder,
    places: PlaceLayerState,
    onPickPlace: (Place) -> Unit,
) {
    var folded by remember { mutableStateOf(MapSheetMemory.folded) }
    LaunchedEffect(folded) { MapSheetMemory.folded = folded }
    val spot = state.spot
    val distance =
        state.own?.let { own ->
            spot?.let { distanceMeters(own.latitude, own.longitude, it.latitude, it.longitude) }
        }
    val distanceLabel = distance?.let { formatDistance(it) }
    val stale =
        spot != null && Duration.between(spot.recordedAt, now).toMinutes() >= STALE_AFTER_MINUTES
    Box(modifier = Modifier.fillMaxSize()) {
        if (BuildConfig.MAP_KEY.isBlank()) {
            CenterMessage(stringResource(R.string.map_key_missing))
        } else {
            PartnerMapView(
                state = state,
                distanceLabel = distanceLabel,
                live = sharing.liveClock != null,
                dim = state.partnerPaused || stale || sharing.paused,
                focus = focusState.focus,
                places = places,
                onPickPlace = onPickPlace,
                onPick = { hit ->
                    onPick(hit)
                    hit?.let(focusState::focusOn)
                    // Tapping the empty map tucks the sheet away; tapping the partner's pin brings it back.
                    if (hit == null) folded = true else if (hit == FocusTarget.Partner) folded = false
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(
            modifier = Modifier.align(Alignment.BottomCenter),
            verticalArrangement = Arrangement.spacedBy(Dimens.GapTight),
        ) {
            Box(Modifier.fillMaxWidth().padding(horizontal = Dimens.GapField), contentAlignment = Alignment.CenterEnd) {
                FocusButton(
                    next = focusState.next,
                    onFocus = {
                        onPick(null)
                        focusState.focusOn(it)
                    },
                )
            }
            PartnerSheet(
                state = state,
                now = now,
                sharing = sharing,
                actions = actions,
                folded = folded,
                onFoldedChange = { folded = it },
            )
        }
    }
}

/** Whether the bottom sheet was tucked away; kept while the app process lives, reset on a fresh start. */
internal object MapSheetMemory {
    var folded: Boolean = false
}

/** The camera target the map should move to; [nonce] makes asking for the same target again count. */
internal class FocusHolder {
    var focus by mutableStateOf<MapFocus?>(null)

    /** The target the next tap of the single button moves to: both → partner → me → both. */
    val next: FocusTarget
        get() =
            when (focus?.target ?: FocusTarget.Both) {
                FocusTarget.Both, FocusTarget.Place -> FocusTarget.Partner
                FocusTarget.Partner -> FocusTarget.Me
                FocusTarget.Me -> FocusTarget.Both
            }

    fun focusOn(target: FocusTarget) {
        focus = MapFocus(target, (focus?.nonce ?: 0) + 1)
    }

    fun focusOnPlace(place: Place) {
        focus = MapFocus(FocusTarget.Place, (focus?.nonce ?: 0) + 1, LatLng(place.latitude, place.longitude))
    }
}

/** "2.4 km apart": the label on the dashed line between the two points. */
@Composable
private fun formatDistance(meters: Double): String =
    if (meters < METERS_PER_KM) {
        stringResource(R.string.map_distance_m, meters.toInt())
    } else {
        val locale = LocalConfiguration.current.locales[0]
        stringResource(R.string.map_distance_km, String.format(locale, "%.1f", meters / METERS_PER_KM))
    }

@Composable
private fun CenterMessage(text: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.GapField, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Live follow (stream, else one-second poll), only while the map is visible and a live session runs (Decision #49). */
@Composable
private fun LiveRefreshEffect(
    live: Boolean,
    follow: suspend () -> Unit,
) {
    val latest by rememberUpdatedState(follow)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, live) {
        if (!live) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            latest()
        }
    }
}

/** Reload when the screen returns to the front, and on the visible-only light poll (Decision #49). */
@Composable
private fun RefreshEffects(
    onRefresh: () -> Unit,
    onResume: () -> Unit,
) {
    val latest by rememberUpdatedState(onRefresh)
    val resumed by rememberUpdatedState(onResume)
    LifecycleResumeEffect(Unit) {
        latest()
        resumed()
        onPauseOrDispose {}
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(MAP_POLL_INTERVAL_MS)
                latest()
            }
        }
    }
}
