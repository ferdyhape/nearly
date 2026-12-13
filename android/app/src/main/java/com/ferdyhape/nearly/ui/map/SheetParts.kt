package com.ferdyhape.nearly.ui.map

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.location.PartnerSpot
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.Motion
import java.time.Duration
import java.time.Instant
import java.util.Locale

@Composable
internal fun FactsRow(
    spot: PartnerSpot,
    stale: Boolean,
) {
    val unknown = stringResource(R.string.value_unknown)
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.GapTight)) {
        SmallFacts(spot, unknown, stale)
        if (spot.placeName.isBlank() || spot.address.isNotBlank()) {
            FactTile(
                stringResource(R.string.map_fact_address),
                spot.address.ifBlank { "%.5f, %.5f".format(Locale.US, spot.latitude, spot.longitude) },
                Modifier.fillMaxWidth(),
                maxLines = ADDRESS_MAX_LINES,
            )
        }
    }
}

private const val ADDRESS_MAX_LINES = 3

@Composable
private fun SmallFacts(
    spot: PartnerSpot,
    unknown: String,
    stale: Boolean,
) {
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight),
    ) {
        if (spot.placeName.isNotBlank()) {
            FactTile(stringResource(R.string.map_fact_near), spot.placeName, Modifier.weight(1f).fillMaxHeight())
        }
        FactTile(
            stringResource(R.string.map_fact_battery),
            if (stale) unknown else spot.batteryPct?.let { stringResource(R.string.map_battery_value, it) } ?: unknown,
            Modifier.weight(1f).fillMaxHeight(),
        )
        FactTile(
            stringResource(R.string.map_fact_accuracy),
            stringResource(R.string.map_accuracy_value, spot.accuracyM.toInt()),
            Modifier.weight(1f).fillMaxHeight(),
        )
    }
}

private const val MINUTES_PER_HOUR = 60

/** "Phone last used" under the facts; hidden when the partner's phone has not reported an unlock. */
@Composable
internal fun LastUsedLine(spot: PartnerSpot) {
    val text = lastUsedText(spot) ?: return
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun lastUsedText(spot: PartnerSpot): String? {
    val used = spot.lastUsed ?: return null
    val minutes = Duration.between(used, Instant.now()).toMinutes().coerceAtLeast(0)
    return when {
        minutes < 1 -> stringResource(R.string.map_used_just_now)
        minutes < MINUTES_PER_HOUR -> stringResource(R.string.map_used_minutes, minutes.toInt())
        else -> stringResource(R.string.map_used_hours, (minutes / MINUTES_PER_HOUR).toInt())
    }
}

/** The one number the screen is about, then what it means; it counts to a new value instead of jumping. */
@Composable
internal fun DistanceReadout(
    distance: Double?,
    dim: Boolean,
    stale: Boolean,
) {
    val shown by animateFloatAsState(
        targetValue = (distance ?: 0.0).toFloat(),
        animationSpec = tween(Motion.SLOW * COUNT_STRETCH_NUM / COUNT_STRETCH_DEN, easing = Motion.EaseOut),
        label = "distance",
    )
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val text =
        if (distance != null) formatDistanceValue(shown.toDouble()) else stringResource(R.string.map_distance_unknown)
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight)) {
        Text(
            text = text,
            style =
                if (distance != null) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleMedium,
            color = if (distance != null && !dim) Color.Unspecified else muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.alignByBaseline().weight(1f, fill = false),
        )
        if (distance != null) {
            Text(
                text = stringResource(if (stale) R.string.map_last_known else R.string.map_from_you),
                style = MaterialTheme.typography.bodyLarge,
                color = muted,
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}

// The mockup tweens the number over 1.5 x its --dur-3.
private const val COUNT_STRETCH_NUM = 3
private const val COUNT_STRETCH_DEN = 2
private const val METERS_PER_KM = 1000

/** "2.4 km" or "850 m", without the words around it. */
@Composable
internal fun formatDistanceValue(meters: Double): String =
    if (meters < METERS_PER_KM) {
        stringResource(R.string.map_distance_value_m, meters.toInt())
    } else {
        val locale = LocalConfiguration.current.locales[0]
        stringResource(R.string.map_distance_value_km, String.format(locale, "%.1f", meters / METERS_PER_KM))
    }

@Composable
internal fun FactTile(
    label: String,
    value: String,
    modifier: Modifier,
    maxLines: Int = 2,
) {
    Surface(
        shape = RoundedCornerShape(Dimens.RadiusMedium),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(Dimens.Space12)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = MaterialTheme.typography.labelLarge,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
