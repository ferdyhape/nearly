package com.ferdyhape.nearly.ui.map

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ferdyhape.nearly.BuildConfig
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.location.PartnerSpot
import com.ferdyhape.nearly.data.location.STALE_AFTER_MINUTES
import com.ferdyhape.nearly.data.location.distanceMeters
import com.ferdyhape.nearly.ui.theme.Dimens
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant

private const val METERS_PER_KM = 1000
private const val MINUTES_PER_HOUR = 60

/**
 * The main screen once linked (PRD 02 US1): the map fills the screen and one
 * panel at the bottom says how far apart you are and how old the position is.
 * Account and permission details live one tap away on the Connection page.
 * It reloads when the screen returns to the front or on refresh, never on a
 * timer (spec Decisions #6, #30).
 */
private const val MAP_POLL_INTERVAL_MS = 45_000L
private const val LARGE_FONT_SCALE = 1.3f

@Composable
fun PartnerMapScreen(
    onOpenConnection: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenPlaces: () -> Unit,
    onOpenHistory: () -> Unit,
    viewModel: PartnerMapViewModel = hiltViewModel(),
    controlsViewModel: MapControlsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val mine by controlsViewModel.mine.collectAsState()
    val note by controlsViewModel.message.collectAsState()
    var pausing by remember { mutableStateOf(false) }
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
                    onRefresh = {
                        viewModel.refresh()
                        now = Instant.now()
                    },
                    banner = {
                        SharingBanner(mine?.paused == true, note, onResume = controlsViewModel::resume)
                    },
                )
        }
        SharingButtons(
            paused = mine?.paused == true,
            onPause = { pausing = true },
            controls = controlsViewModel,
            onPlaces = onOpenPlaces,
            onHistory = onOpenHistory,
            modifier = Modifier.align(Alignment.TopStart).padding(Dimens.GapField),
        )
        Row(
            modifier = Modifier.align(Alignment.TopEnd).padding(Dimens.GapField),
            horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight),
        ) {
            RoundButton(Icons.Default.Person, R.string.map_profile, onOpenProfile)
            RoundButton(Icons.Default.Favorite, R.string.map_connection, onOpenConnection)
        }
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
private fun ShownMap(
    state: PartnerMapState.Shown,
    now: Instant,
    onRefresh: () -> Unit,
    banner: @Composable () -> Unit,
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
        FocusButtons(
            onFocus = ::focusOn,
            modifier = Modifier.align(Alignment.CenterEnd).padding(Dimens.GapField),
        )
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).padding(Dimens.GapField),
            verticalArrangement = Arrangement.spacedBy(Dimens.GapTight),
        ) {
            banner()
            picked?.let { PickedCard(it, state, now) }
            InfoPanel(state = state, now = now, onRefresh = onRefresh, modifier = Modifier)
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
private fun InfoPanel(
    state: PartnerMapState.Shown,
    now: Instant,
    onRefresh: () -> Unit,
    modifier: Modifier,
) {
    val spot = state.spot
    val minutes = spot?.let { Duration.between(it.recordedAt, now).toMinutes().coerceAtLeast(0) }
    val distance =
        state.own?.let { own ->
            spot?.let { distanceMeters(own.latitude, own.longitude, it.latitude, it.longitude) }
        }
    val context = LocalContext.current
    val label = stringResource(R.string.map_partner_label)
    Surface(
        shape = RoundedCornerShape(Dimens.RadiusLarge),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = Dimens.GapTight,
        modifier = modifier.fillMaxWidth(),
    ) {
        val largeText = LocalDensity.current.fontScale > LARGE_FONT_SCALE
        val actions: @Composable () -> Unit = {
            if (spot != null) {
                FilledTonalIconButton(
                    onClick = { openInMaps(context, spot.latitude, spot.longitude, label) },
                    modifier = Modifier.size(Dimens.MinTouch),
                ) {
                    Icon(Icons.Default.Place, contentDescription = stringResource(R.string.map_open_in_maps))
                }
            }
            FilledTonalIconButton(onClick = onRefresh, modifier = Modifier.size(Dimens.MinTouch)) {
                Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.map_refresh))
            }
        }
        // With a large system font the text gets the full width and the buttons drop below it.
        if (largeText) {
            Column(
                modifier = Modifier.padding(Dimens.CardPadding),
                verticalArrangement = Arrangement.spacedBy(Dimens.GapTight),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PanelText(distance, minutes, spot, state.partnerPaused, Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight)) { actions() }
            }
        } else {
            Row(
                modifier = Modifier.padding(Dimens.CardPadding),
                horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PanelText(distance, minutes, spot, state.partnerPaused, Modifier.weight(1f))
                actions()
            }
        }
    }
}

@Composable
private fun PanelText(
    distance: Double?,
    minutes: Long?,
    spot: PartnerSpot?,
    partnerPaused: Boolean,
    modifier: Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.GapTight),
    ) {
        if (spot == null || minutes == null) {
            Text(
                stringResource(if (partnerPaused) R.string.map_partner_paused else R.string.map_empty),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        } else {
            Text(
                text = distance?.let { formatDistance(it) } ?: stringResource(R.string.map_distance_unknown),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val stale = minutes >= STALE_AFTER_MINUTES
            Text(
                text = ageText(minutes),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.basicMarquee(),
                color = if (stale) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            spotDetail(spot, Instant.now())?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ageText(minutes: Long): String =
    when {
        minutes < 1 -> stringResource(R.string.map_updated_just_now)
        minutes < MINUTES_PER_HOUR -> stringResource(R.string.map_updated_minutes, minutes.toInt())
        else -> stringResource(R.string.map_updated_hours, (minutes / MINUTES_PER_HOUR).toInt())
    } +
        if (minutes >= STALE_AFTER_MINUTES) " · " + stringResource(R.string.map_old_position) else ""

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
