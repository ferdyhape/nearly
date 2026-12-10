package com.ferdyhape.nearly.ui.map

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.content.ContextCompat
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.location.PartnerSpot
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.nearly

/** My sharing state as a pill: tap to pause, or to resume while paused (PRD 08). */
@Composable
internal fun SharingPill(
    paused: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val status = MaterialTheme.nearly
    val description = stringResource(if (paused) R.string.pause_resume else R.string.pause_action)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = Dimens.ElevationFloating,
        modifier = modifier.heightIn(min = Dimens.MinTouch).semantics { contentDescription = description },
    ) {
        Row(
            modifier = Modifier.padding(start = Dimens.GapTight, end = Dimens.GapField),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(Dimens.Avatar32)
                        .background(if (paused) status.warnContainer else status.okContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (paused) Icons.Default.Pause else Icons.Default.Sensors,
                    contentDescription = null,
                    tint = if (paused) status.warn else status.ok,
                    modifier = Modifier.size(Dimens.Icon16),
                )
            }
            Text(
                stringResource(if (paused) R.string.paused_label else R.string.sharing_on),
                style = MaterialTheme.typography.labelLarge,
            )
            if (!paused) {
                Icon(Icons.Default.ExpandMore, contentDescription = null, modifier = Modifier.size(Dimens.Icon16))
            }
        }
    }
}

/** The note under the top bar: "you paused sharing", or the short result of the last action. */
@Composable
internal fun SharingBanner(
    paused: Boolean,
    note: Int?,
) {
    if (!paused && note == null) return
    val status = MaterialTheme.nearly
    val scheme = MaterialTheme.colorScheme
    val warn = paused && note == null
    Surface(
        shape = RoundedCornerShape(Dimens.RadiusMedium),
        color = if (warn) status.warnContainer else scheme.primaryContainer,
        contentColor = if (warn) status.warn else scheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.GapField, vertical = Dimens.Space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
        ) {
            if (warn) Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(Dimens.Icon20))
            Text(stringResource(note ?: R.string.pause_banner), style = MaterialTheme.typography.labelLarge)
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

/** "Moving", or "Stationary · 12 min" once the partner has stayed put; null when neither is known (PRD 05). */
@Composable
internal fun movementLabel(
    spot: PartnerSpot,
    now: java.time.Instant,
): String? =
    when {
        spot.moving -> stringResource(R.string.map_moving)
        spot.stationarySince != null ->
            stringResource(R.string.map_stationary, stationarySpan(spot.stationarySince, now))
        else -> null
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
