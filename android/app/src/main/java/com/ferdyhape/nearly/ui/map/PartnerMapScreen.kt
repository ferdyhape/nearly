package com.ferdyhape.nearly.ui.map

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import com.ferdyhape.nearly.data.location.STALE_AFTER_MINUTES
import com.ferdyhape.nearly.data.location.distanceMeters
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.Motion
import com.ferdyhape.nearly.ui.theme.nearly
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
    onOpenConnection: () -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: PartnerMapViewModel = hiltViewModel(),
    controlsViewModel: MapControlsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val mine by controlsViewModel.mine.collectAsState()
    val note by controlsViewModel.message.collectAsState()
    val busy by controlsViewModel.busy.collectAsState()
    var pausing by remember { mutableStateOf(false) }
    val paused = mine?.paused == true
    NotificationPermissionRequest()
    var now by remember { mutableStateOf(Instant.now()) }
    RefreshEffects(onRefresh = {
        viewModel.refresh()
        controlsViewModel.refresh()
        now = Instant.now()
    })

    Box(modifier = Modifier.fillMaxSize()) {
        when (val current = state) {
            PartnerMapState.Loading -> CenterMessage(stringResource(R.string.pairing_loading))
            PartnerMapState.Empty -> CenterMessage(stringResource(R.string.map_empty))
            PartnerMapState.Failed ->
                CenterMessage(stringResource(R.string.map_load_failed), onRetry = viewModel::refresh)
            is PartnerMapState.Shown ->
                ShownMap(
                    state = current,
                    now = now,
                    sharing = SharingUi(paused, note, busy),
                    actions =
                        SheetActions(
                            onLive = controlsViewModel::requestLive,
                            onResume = controlsViewModel::resume,
                            onRefresh = {
                                viewModel.refresh()
                                now = Instant.now()
                            },
                        ),
                )
        }
        TopBar(
            paused = paused,
            onPill = { if (paused) controlsViewModel.resume() else pausing = true },
            onProfile = onOpenProfile,
            onConnection = onOpenConnection,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        if (pausing) {
            PauseSheet(
                onPick = {
                    pausing = false
                    controlsViewModel.pause(it)
                },
                onDismiss = { pausing = false },
            )
        }
    }
}

@Composable
private fun TopBar(
    paused: Boolean,
    onPill: () -> Unit,
    onProfile: () -> Unit,
    onConnection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(Dimens.GapField),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SharingPill(paused = paused, onClick = onPill)
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight)) {
            RoundButton(Icons.Default.Person, R.string.map_profile, onProfile)
            RoundButton(Icons.Default.Favorite, R.string.map_connection, onConnection)
        }
    }
}

@Composable
private fun ShownMap(
    state: PartnerMapState.Shown,
    now: Instant,
    sharing: SharingUi,
    actions: SheetActions,
) {
    var focus by remember { mutableStateOf<MapFocus?>(null) }
    var picked by remember { mutableStateOf<FocusTarget?>(null) }
    val spot = state.spot
    val distance =
        state.own?.let { own ->
            spot?.let { distanceMeters(own.latitude, own.longitude, it.latitude, it.longitude) }
        }
    val distanceLabel = distance?.let { formatDistance(it) }

    fun focusOn(target: FocusTarget) {
        focus = MapFocus(target, (focus?.nonce ?: 0) + 1)
    }
    Box(modifier = Modifier.fillMaxSize()) {
        if (BuildConfig.MAP_KEY.isBlank()) {
            CenterMessage(stringResource(R.string.map_key_missing))
        } else {
            PartnerMapView(
                state = state,
                distanceLabel = distanceLabel,
                focus = focus,
                onPick = { hit ->
                    picked = hit
                    hit?.let(::focusOn)
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .animateContentSize(tween(Motion.BASE, easing = Motion.EaseOut)),
            verticalArrangement = Arrangement.spacedBy(Dimens.GapTight),
        ) {
            Box(Modifier.fillMaxWidth().padding(horizontal = Dimens.GapField), contentAlignment = Alignment.CenterEnd) {
                FocusButtons(onFocus = ::focusOn)
            }
            Column(
                modifier = Modifier.padding(horizontal = Dimens.GapField),
                verticalArrangement = Arrangement.spacedBy(Dimens.GapTight),
            ) {
                SharingBanner(sharing.paused, sharing.note)
                picked?.let { PickedCard(it, state, now) }
            }
            PartnerSheet(state = state, now = now, sharing = sharing, actions = actions)
        }
    }
}

@Composable
private fun PickedCard(
    target: FocusTarget,
    state: PartnerMapState.Shown,
    now: Instant,
) {
    val spot = state.spot
    val own = state.own
    if (target == FocusTarget.Partner && spot != null) {
        val minutes = Duration.between(spot.recordedAt, now).toMinutes().coerceAtLeast(0)
        DetailCard(
            title = stringResource(R.string.map_partner_label),
            lines =
                listOf(
                    stringResource(R.string.map_card_accuracy, spot.accuracyM.toInt()),
                    ageText(minutes),
                ),
        )
    } else if (target == FocusTarget.Me && own != null) {
        DetailCard(
            title = stringResource(R.string.map_card_you),
            lines = listOf(stringResource(R.string.map_card_accuracy, own.accuracyM.toInt())),
        )
    }
}

@Composable
private fun ageText(minutes: Long): String =
    updatedText(minutes) +
        if (minutes >= STALE_AFTER_MINUTES) " · " + stringResource(R.string.map_old_position) else ""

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
private fun CenterMessage(
    text: String,
    onRetry: (() -> Unit)? = null,
) {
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
        onRetry?.let {
            OutlinedButton(onClick = it, modifier = Modifier.heightIn(min = Dimens.MinTouch)) {
                Text(stringResource(R.string.pairing_retry))
            }
        }
    }
}

/** Reload when the screen returns to the front, and on the visible-only light poll (Decision #49). */
@Composable
private fun RefreshEffects(onRefresh: () -> Unit) {
    val latest by rememberUpdatedState(onRefresh)
    LifecycleResumeEffect(Unit) {
        latest()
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
