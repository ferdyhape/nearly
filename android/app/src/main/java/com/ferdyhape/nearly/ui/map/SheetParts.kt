package com.ferdyhape.nearly.ui.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.location.PartnerSpot
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.nearly

@Composable
internal fun FactsRow(spot: PartnerSpot) {
    val unknown = stringResource(R.string.value_unknown)
    val place = spot.placeName.ifBlank { spot.address }.ifBlank { unknown }
    val placeLabel = if (spot.placeName.isNotBlank()) R.string.map_fact_near else R.string.map_fact_address
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight)) {
        FactTile(stringResource(placeLabel), place, Modifier.weight(1f))
        FactTile(
            stringResource(R.string.map_fact_battery),
            spot.batteryPct?.let { stringResource(R.string.map_battery_value, it) } ?: unknown,
            Modifier.weight(1f),
        )
        FactTile(
            stringResource(R.string.map_fact_accuracy),
            stringResource(R.string.map_accuracy_value, spot.accuracyM.toInt()),
            Modifier.weight(1f),
        )
    }
}

@Composable
internal fun FactTile(
    label: String,
    value: String,
    modifier: Modifier,
) {
    Surface(
        shape = RoundedCornerShape(Dimens.RadiusMedium),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(Dimens.Space12)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
