package com.ferdyhape.nearly.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.controls.PlaceVisit
import com.ferdyhape.nearly.ui.components.riseIn
import com.ferdyhape.nearly.ui.theme.Dimens
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private const val FIRST_STAGGER = 2

/** Today's stays at saved places, on a vertical line. A failed read shows nothing; the trail has its own retry. */
@Composable
fun TodayTimeline(visits: List<PlaceVisit>?) {
    if (visits == null) return
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    Column(
        modifier = Modifier.fillMaxWidth().riseIn(1),
        verticalArrangement = Arrangement.spacedBy(Dimens.GapTight),
    ) {
        Text(stringResource(R.string.history_today), style = MaterialTheme.typography.titleMedium)
        if (visits.isEmpty()) {
            Text(
                stringResource(R.string.history_today_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(Dimens.GapField),
                modifier =
                    Modifier.drawBehind {
                        val x = Dimens.Icon24.toPx() / 2
                        drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), Dimens.Stroke.toPx())
                    },
            ) {
                visits.forEachIndexed { i, visit -> VisitRow(visit, Modifier.riseIn(i + FIRST_STAGGER)) }
            }
        }
    }
}

@Composable
private fun VisitRow(
    visit: PlaceVisit,
    modifier: Modifier,
) {
    val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withZone(ZoneId.systemDefault())
    val span =
        if (visit.ongoing) {
            stringResource(R.string.history_visit_since, time.format(visit.from))
        } else {
            stringResource(R.string.history_visit_span, time.format(visit.from), time.format(visit.to))
        }
    val dot = MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = Dimens.MinTouch),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
    ) {
        Box(
            Modifier
                .size(Dimens.Icon24)
                .background(MaterialTheme.colorScheme.surface, CircleShape)
                .border(Dimens.Stroke, dot, CircleShape),
        )
        Column {
            Text(
                visit.place,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                span,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
