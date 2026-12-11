package com.ferdyhape.nearly.ui.map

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.location.PartnerSpot
import com.ferdyhape.nearly.ui.components.riseIn
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.nearly
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private val PILL_TIME: DateTimeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)

/** My sharing state as a pill: tap to pause, or to resume while paused (PRD 08). */
@Composable
internal fun SharingPill(
    paused: Boolean,
    pausedUntil: Instant?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val status = MaterialTheme.nearly
    val description = stringResource(if (paused) R.string.pause_resume else R.string.pause_action)
    val label =
        when {
            !paused -> stringResource(R.string.sharing_on)
            pausedUntil == null -> stringResource(R.string.pause_pill_manual)
            else -> {
                val time = pausedUntil.atZone(ZoneId.systemDefault()).format(PILL_TIME)
                stringResource(R.string.pause_pill_until, time)
            }
        }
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
            Text(label, style = MaterialTheme.typography.labelLarge)
            if (!paused) {
                Icon(Icons.Default.ExpandMore, contentDescription = null, modifier = Modifier.size(Dimens.Icon16))
            }
        }
    }
}

/** The banner under the top bar while I am paused (the mockup's `.banner`). */
@Composable
internal fun SharingBanner(paused: Boolean) {
    if (!paused) return
    val status = MaterialTheme.nearly
    Surface(
        shape = RoundedCornerShape(Dimens.RadiusMedium),
        color = status.warnContainer,
        contentColor = status.warn,
        modifier = Modifier.fillMaxWidth().riseIn(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.GapField, vertical = Dimens.Space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
        ) {
            Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(Dimens.Icon24))
            Text(stringResource(R.string.pause_banner), style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** While a live session runs: "Sharing your exact position…" with the time left (the mockup's `.track`). */
@Composable
internal fun TrackBanner(clock: String) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(Dimens.RadiusMedium),
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth().riseIn(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.GapField, vertical = Dimens.Space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
        ) {
            Icon(Icons.Default.Sensors, contentDescription = null, modifier = Modifier.size(Dimens.Icon20))
            Text(
                stringResource(R.string.live_sharing),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
            )
            Text(clock, style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace))
        }
    }
}

/** Seconds left until [until] as "m:ss", ticking once a second only while a live session runs; null otherwise. */
@Composable
internal fun rememberLiveClock(until: Instant?): String? {
    val left by produceState(0L, until) {
        while (until != null) {
            value = Duration.between(Instant.now(), until).seconds.coerceAtLeast(0)
            if (value == 0L) break
            delay(CLOCK_TICK_MS)
        }
    }
    if (until == null) return null
    return String.format(Locale.ROOT, "%d:%02d", left / SECONDS_PER_MINUTE, left % SECONDS_PER_MINUTE)
}

private const val CLOCK_TICK_MS = 1_000L
private const val SECONDS_PER_MINUTE = 60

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
