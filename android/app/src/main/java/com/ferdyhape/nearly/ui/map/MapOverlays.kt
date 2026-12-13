package com.ferdyhape.nearly.ui.map

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.controls.Place
import com.ferdyhape.nearly.ui.places.PlaceIcons
import com.ferdyhape.nearly.ui.places.PlaceMeta
import com.ferdyhape.nearly.data.location.STALE_AFTER_MINUTES
import com.ferdyhape.nearly.ui.components.rememberReducedMotion
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.Motion
import java.time.Duration
import java.time.Instant

/** One round button that cycles the camera both → partner → me, like the mockup's target button (PRD 02 US3). */
@Composable
fun FocusButton(
    next: FocusTarget,
    onFocus: (FocusTarget) -> Unit,
) {
    val label =
        when (next) {
            FocusTarget.Partner -> R.string.map_focus_partner
            FocusTarget.Me -> R.string.map_focus_me
            FocusTarget.Both, FocusTarget.Place -> R.string.map_focus_both
        }
    RoundButton(Icons.Default.MyLocation, label) { onFocus(next) }
}

@Composable
fun RoundButton(
    icon: ImageVector,
    label: Int,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        shadowElevation = Dimens.ElevationFloating,
        modifier = Modifier.size(Dimens.MinTouch),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = stringResource(label),
                tint = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/** The tapped place: its icon, name, area size and who added it, with Edit (the mockup's place card). */
@Composable
internal fun PlaceCard(
    place: Place,
    onEdit: () -> Unit,
    onClose: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(Dimens.RadiusMedium),
        color = scheme.surface,
        shadowElevation = Dimens.ElevationFloating,
        modifier = Modifier.fillMaxWidth().slideDown(),
    ) {
        Row(
            modifier = Modifier.padding(Dimens.CardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.GapField),
        ) {
            Box(
                modifier = Modifier.size(Dimens.Avatar48).background(scheme.primaryContainer, RoundedCornerShape(Dimens.RadiusSmall)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(PlaceIcons.vector(place.icon), contentDescription = null, tint = scheme.onPrimaryContainer)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(place.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                PlaceMeta(place)
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(Dimens.MinTouch)) {
                Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.map_place_edit))
            }
            FilledTonalIconButton(onClick = onClose, modifier = Modifier.size(Dimens.MinTouch)) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = stringResource(R.string.map_close),
                    modifier = Modifier.size(Dimens.Icon20),
                )
            }
        }
    }
}

/** What a tapped dot says: who, how precise, how old, and the address when known (the mockup's `.detail`). */
@Composable
fun DetailCard(
    title: String,
    lines: List<String>,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(Dimens.RadiusMedium),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = Dimens.ElevationFloating,
        modifier = modifier.fillMaxWidth().slideDown(),
    ) {
        Row(modifier = Modifier.padding(Dimens.CardPadding), verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                lines.forEach {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            FilledTonalIconButton(
                onClick = onClose,
                modifier = Modifier.size(Dimens.MinTouch).offset(x = Dimens.GapTight, y = -Dimens.GapTight),
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = stringResource(R.string.map_close),
                    modifier = Modifier.size(Dimens.Icon20),
                )
            }
        }
    }
}

/** The mockup's `slideDown`: fades in while dropping in from 12 dp above, once, over BASE. */
@Composable
internal fun Modifier.slideDown(): Modifier {
    val reduced = rememberReducedMotion()
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    val offset = with(LocalDensity.current) { Dimens.Space12.toPx() }
    LaunchedEffect(Unit) {
        if (progress.value < 1f) progress.animateTo(1f, tween(Motion.BASE, easing = Motion.Standard))
    }
    return graphicsLayer {
        alpha = progress.value
        translationY = (progress.value - 1f) * offset
    }
}

/** The card for the tapped point: mine, or my partner's with place or address and when the phone was last used. */
@Composable
internal fun PickedCard(
    target: FocusTarget,
    state: PartnerMapState.Shown,
    now: Instant,
    onClose: () -> Unit,
) {
    val spot = state.spot
    val own = state.own
    if (target == FocusTarget.Partner && spot != null) {
        val minutes = Duration.between(spot.recordedAt, now).toMinutes().coerceAtLeast(0)
        val place =
            when {
                spot.placeName.isNotBlank() -> stringResource(R.string.map_card_place, spot.placeName)
                else -> spot.address
            }
        DetailCard(
            title = state.partnerName.ifBlank { stringResource(R.string.map_partner_label) },
            lines =
                listOfNotNull(
                    stringResource(R.string.map_card_accuracy, spot.accuracyM.toInt()),
                    ageText(minutes),
                    place.ifBlank { null },
                    lastUsedText(spot),
                ),
            onClose = onClose,
        )
    } else if (target == FocusTarget.Me && own != null) {
        DetailCard(
            title = state.ownName.ifBlank { stringResource(R.string.map_card_you) },
            lines =
                listOf(
                    stringResource(R.string.map_card_accuracy, own.accuracyM.toInt()),
                    stringResource(R.string.map_updated_just_now),
                ),
            onClose = onClose,
        )
    }
}

@Composable
private fun ageText(minutes: Long): String =
    updatedText(minutes) +
        if (minutes >= STALE_AFTER_MINUTES) " · " + stringResource(R.string.map_old_position) else ""
