package com.ferdyhape.nearly.ui.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.ferdyhape.nearly.BuildConfig
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.location.STALE_AFTER_MINUTES
import com.ferdyhape.nearly.data.location.distanceMeters
import com.ferdyhape.nearly.ui.theme.Dimens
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
@Composable
fun PartnerMapScreen(
    onOpenConnection: () -> Unit,
    viewModel: PartnerMapViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose {}
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val current = state) {
            PartnerMapState.Loading -> CenterMessage(stringResource(R.string.pairing_loading))
            PartnerMapState.Empty -> CenterMessage(stringResource(R.string.map_empty))
            PartnerMapState.Failed ->
                CenterMessage(stringResource(R.string.map_load_failed), onRetry = viewModel::refresh)
            is PartnerMapState.Shown -> ShownMap(current, onRefresh = viewModel::refresh)
        }
        ConnectionPill(onOpenConnection, Modifier.align(Alignment.TopEnd).padding(Dimens.GapField))
    }
}

@Composable
private fun ConnectionPill(
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(Dimens.Hairline, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = Dimens.GapTight,
        modifier = modifier.heightIn(min = Dimens.MinTouch),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = Dimens.GapField)) {
            Text(stringResource(R.string.map_connection), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun ShownMap(
    state: PartnerMapState.Shown,
    onRefresh: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (BuildConfig.MAP_KEY.isBlank()) {
            CenterMessage(stringResource(R.string.map_key_missing))
        } else {
            PartnerMapView(state = state, modifier = Modifier.fillMaxSize())
        }
        InfoPanel(
            state = state,
            onRefresh = onRefresh,
            modifier = Modifier.align(Alignment.BottomCenter).padding(Dimens.GapField),
        )
    }
}

@Composable
private fun InfoPanel(
    state: PartnerMapState.Shown,
    onRefresh: () -> Unit,
    modifier: Modifier,
) {
    val spot = state.spot
    val minutes = Duration.between(spot.recordedAt, Instant.now()).toMinutes().coerceAtLeast(0)
    val distance = state.own?.let { distanceMeters(it.latitude, it.longitude, spot.latitude, spot.longitude) }
    val context = LocalContext.current
    val label = stringResource(R.string.map_partner_label)
    Surface(
        shape = RoundedCornerShape(Dimens.RadiusLarge),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = Dimens.GapTight,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Dimens.CardPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.GapTight),
        ) {
            Text(
                text = distance?.let { formatDistance(it) } ?: stringResource(R.string.map_distance_unknown),
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = ageText(minutes),
                style = MaterialTheme.typography.bodyMedium,
                color =
                    if (minutes >= STALE_AFTER_MINUTES) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight)) {
                Button(
                    onClick = { openInMaps(context, spot.latitude, spot.longitude, label) },
                    modifier = Modifier.weight(1f).heightIn(min = Dimens.MinTouch),
                ) { Text(stringResource(R.string.map_open_in_maps)) }
                OutlinedButton(onClick = onRefresh, modifier = Modifier.heightIn(min = Dimens.MinTouch)) {
                    Text(stringResource(R.string.map_refresh))
                }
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
