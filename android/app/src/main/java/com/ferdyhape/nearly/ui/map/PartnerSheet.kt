package com.ferdyhape.nearly.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.location.PartnerSpot
import com.ferdyhape.nearly.data.location.STALE_AFTER_MINUTES
import com.ferdyhape.nearly.data.location.distanceMeters
import com.ferdyhape.nearly.ui.components.ChipKind
import com.ferdyhape.nearly.ui.components.InfoNote
import com.ferdyhape.nearly.ui.components.PersonDot
import com.ferdyhape.nearly.ui.components.StatusChip
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.nearly
import java.time.Duration
import java.time.Instant

private const val METERS_PER_KM = 1000
private const val MINUTES_PER_HOUR = 60
private const val LARGE_FONT_SCALE = 1.3f

/** What the sheet needs to know about my own sharing: paused, the last short note, and a request in flight. */
internal data class SharingUi(
    val paused: Boolean,
    val note: Int?,
    val busy: Boolean,
)

/** What the sheet's buttons do. */
internal data class SheetActions(
    val onLive: () -> Unit,
    val onResume: () -> Unit,
    val onRefresh: () -> Unit,
)

internal data class ChipSpec(
    val text: String,
    val kind: ChipKind,
)

/** The bottom sheet: who, how fresh, how far (the one big number), three facts, one main action. */
@Composable
internal fun PartnerSheet(
    state: PartnerMapState.Shown,
    now: Instant,
    sharing: SharingUi,
    actions: SheetActions,
) {
    val spot = state.spot
    val minutes = spot?.let { Duration.between(it.recordedAt, now).toMinutes().coerceAtLeast(0) }
    val distance =
        state.own?.let { own ->
            spot?.let { distanceMeters(own.latitude, own.longitude, it.latitude, it.longitude) }
        }
    Surface(
        shape = RoundedCornerShape(topStart = Dimens.RadiusLarge, topEnd = Dimens.RadiusLarge),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = Dimens.ElevationFloating,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
                Modifier.padding(
                    start = Dimens.ScreenPadding,
                    end = Dimens.ScreenPadding,
                    top = Dimens.GapTight,
                    bottom = Dimens.ScreenPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(Dimens.GapField),
        ) {
            GrabHandle(Modifier.align(Alignment.CenterHorizontally))
            SheetHeader(spot, minutes, state.partnerPaused, now)
            if (spot != null && minutes != null) {
                DistanceReadout(distance)
                FactsRow(spot)
            } else {
                InfoNote(
                    text = stringResource(if (state.partnerPaused) R.string.map_partner_paused else R.string.map_empty),
                    warn = state.partnerPaused,
                )
            }
            SheetActionsRow(spot, sharing, actions)
        }
    }
}

@Composable
private fun GrabHandle(modifier: Modifier) {
    Box(
        modifier
            .size(width = Dimens.GrabWidth, height = Dimens.GrabHeight)
            .background(MaterialTheme.colorScheme.outlineVariant, CircleShape),
    )
}

@Composable
private fun SheetHeader(
    spot: PartnerSpot?,
    minutes: Long?,
    partnerPaused: Boolean,
    now: Instant,
) {
    val label = stringResource(R.string.map_partner_label)
    val chip = partnerChip(spot, minutes, partnerPaused, now)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.GapField)) {
        PersonDot(initial = label.take(1).uppercase(), size = Dimens.Avatar48, partner = true)
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (minutes != null) {
                Text(
                    text = updatedText(minutes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(),
                )
            }
        }
        chip?.let { StatusChip(it.text, it.kind) }
    }
}

@Composable
private fun partnerChip(
    spot: PartnerSpot?,
    minutes: Long?,
    partnerPaused: Boolean,
    now: Instant,
): ChipSpec? =
    when {
        partnerPaused -> ChipSpec(stringResource(R.string.paused_label), ChipKind.Warn)
        spot == null || minutes == null -> null
        minutes >= STALE_AFTER_MINUTES -> ChipSpec(stringResource(R.string.map_old_position), ChipKind.Error)
        else -> movementLabel(spot, now)?.let { ChipSpec(it, if (spot.moving) ChipKind.Ok else ChipKind.Neutral) }
    }

/** The one number the screen is about, then what it means. */
@Composable
private fun DistanceReadout(distance: Double?) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight)) {
        Text(
            text = distance?.let { formatDistanceValue(it) } ?: stringResource(R.string.map_distance_unknown),
            style = MaterialTheme.typography.displaySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.alignByBaseline().weight(1f, fill = false),
        )
        if (distance != null) {
            Text(
                text = stringResource(R.string.map_from_you),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}

@Composable
private fun SheetActionsRow(
    spot: PartnerSpot?,
    sharing: SharingUi,
    actions: SheetActions,
) {
    val context = LocalContext.current
    val label = stringResource(R.string.map_partner_label)
    val largeText = LocalDensity.current.fontScale > LARGE_FONT_SCALE
    val icons: @Composable () -> Unit = {
        if (spot != null) {
            FilledTonalIconButton(
                onClick = { openInMaps(context, spot.latitude, spot.longitude, label) },
                modifier = Modifier.size(Dimens.MinTouch),
            ) {
                Icon(Icons.Default.Navigation, contentDescription = stringResource(R.string.map_open_in_maps))
            }
        }
        FilledTonalIconButton(onClick = actions.onRefresh, modifier = Modifier.size(Dimens.MinTouch)) {
            Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.map_refresh))
        }
    }
    // With a large system font the main button gets the full width and the icon buttons drop below it.
    if (largeText) {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.GapTight)) {
            PrimaryAction(sharing, actions, Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight)) { icons() }
        }
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight),
        ) {
            PrimaryAction(sharing, actions, Modifier.weight(1f))
            icons()
        }
    }
}

/** The one filled button: ask for live position, or resume while I am paused (PRD 04, PRD 08). */
@Composable
private fun PrimaryAction(
    sharing: SharingUi,
    actions: SheetActions,
    modifier: Modifier,
) {
    Button(
        onClick = if (sharing.paused) actions.onResume else actions.onLive,
        enabled = !sharing.busy,
        contentPadding = PaddingValues(horizontal = Dimens.Space12),
        modifier = modifier.heightIn(min = Dimens.MinTouch),
    ) {
        Icon(
            if (sharing.paused) Icons.Default.PlayArrow else Icons.Default.Sensors,
            contentDescription = null,
            modifier = Modifier.size(Dimens.Icon20),
        )
        Spacer(Modifier.width(Dimens.GapTight))
        Text(
            stringResource(if (sharing.paused) R.string.pause_resume else R.string.live_action),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun updatedText(minutes: Long): String =
    when {
        minutes < 1 -> stringResource(R.string.map_updated_just_now)
        minutes < MINUTES_PER_HOUR -> stringResource(R.string.map_updated_minutes, minutes.toInt())
        else -> stringResource(R.string.map_updated_hours, (minutes / MINUTES_PER_HOUR).toInt())
    }

/** "2.4 km" or "850 m", without the words around it. */
@Composable
internal fun formatDistanceValue(meters: Double): String =
    if (meters < METERS_PER_KM) {
        stringResource(R.string.map_distance_value_m, meters.toInt())
    } else {
        val locale = LocalConfiguration.current.locales[0]
        stringResource(R.string.map_distance_value_km, String.format(locale, "%.1f", meters / METERS_PER_KM))
    }
