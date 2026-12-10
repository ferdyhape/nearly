package com.ferdyhape.nearly.ui.map

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.location.PartnerSpot
import com.ferdyhape.nearly.ui.theme.Dimens

@Composable
internal fun SharingButtons(
    paused: Boolean,
    onPause: () -> Unit,
    controls: MapControlsViewModel,
    onPlaces: () -> Unit,
    onHistory: () -> Unit,
    modifier: Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Dimens.GapTight)) {
        RoundButton(
            if (paused) Icons.Default.PlayCircle else Icons.Default.PauseCircle,
            if (paused) R.string.pause_resume else R.string.pause_action,
        ) { if (paused) controls.resume() else onPause() }
        RoundButton(Icons.Default.Sensors, R.string.live_action, controls::requestLive)
        RoundButton(Icons.Default.Bookmarks, R.string.places_action, onPlaces)
        RoundButton(Icons.Default.History, R.string.history_action, onHistory)
    }
}

@Composable
internal fun SharingBanner(
    paused: Boolean,
    note: Int?,
    onResume: () -> Unit,
) {
    if (!paused && note == null) return
    Surface(
        shape = RoundedCornerShape(Dimens.RadiusLarge),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.CardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight),
        ) {
            Text(
                stringResource(note ?: R.string.pause_banner),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(vertical = Dimens.GapField),
            )
            if (paused && note == null) {
                TextButton(onClick = onResume, modifier = Modifier.heightIn(min = Dimens.MinTouch)) {
                    Text(stringResource(R.string.pause_resume))
                }
            }
        }
    }
}

@Composable
internal fun NotificationPermissionRequest() {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    var asked by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    LaunchedEffect(asked) {
        val needed =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        if (needed && !asked) {
            asked = true
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

/** Place name or address, then the partner battery: the second line of the panel (PRD 03, PRD 05). */
@Composable
internal fun spotDetail(
    spot: PartnerSpot,
    now: java.time.Instant,
): String? {
    val where = (spot.placeName ?: spot.address)?.takeIf { it.isNotBlank() }
    val battery = spot.batteryPct?.let { stringResource(R.string.map_battery, it) }
    val status =
        when {
            spot.moving -> stringResource(R.string.map_moving)
            spot.stationarySince != null -> {
                val span = stationarySpan(spot.stationarySince, now)
                stringResource(R.string.map_stationary, span)
            }
            else -> null
        }
    return listOfNotNull(status, where, battery).takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

@Composable
private fun stationarySpan(
    since: java.time.Instant,
    now: java.time.Instant,
): String {
    val minutes =
        java.time.Duration
            .between(since, now)
            .toMinutes()
            .coerceAtLeast(0)
    return if (minutes < MINUTES_PER_HOUR) {
        stringResource(R.string.map_span_minutes, minutes.toInt())
    } else {
        stringResource(R.string.map_span_hours, (minutes / MINUTES_PER_HOUR).toInt())
    }
}

private const val MINUTES_PER_HOUR = 60
