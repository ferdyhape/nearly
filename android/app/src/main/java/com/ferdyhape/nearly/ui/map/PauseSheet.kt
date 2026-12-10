package com.ferdyhape.nearly.ui.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.theme.Dimens
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

private const val ONE_HOUR = 60
private const val THREE_HOURS = 180
private const val WAKE_HOUR = 6

/** Minutes from [now] until 06:00 the next morning. */
internal fun minutesUntilTomorrow(now: LocalDateTime = LocalDateTime.now()): Int {
    val wake = now.toLocalDate().plusDays(1).atTime(LocalTime.of(WAKE_HOUR, 0))
    return ChronoUnit.MINUTES
        .between(now, wake)
        .toInt()
        .coerceAtLeast(1)
}

/** Centred modal (as in the mockup) to choose how long to stop sharing, then "until I resume" (PRD 08). */
@Composable
fun PauseSheet(
    onPick: (minutes: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(Dimens.RadiusLarge),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = Dimens.ElevationFloating,
            modifier = Modifier.padding(horizontal = Dimens.ScreenPadding),
        ) {
            Column(modifier = Modifier.padding(vertical = Dimens.ScreenPadding)) {
                Text(
                    stringResource(R.string.pause_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.GapTight),
                )
                Text(
                    stringResource(R.string.pause_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Dimens.ScreenPadding),
                )
                Column(
                    modifier = Modifier.padding(top = Dimens.GapField),
                    verticalArrangement = Arrangement.spacedBy(Dimens.GapTight),
                ) {
                    PauseOption(R.string.pause_1h) { onPick(ONE_HOUR) }
                    PauseOption(R.string.pause_3h) { onPick(THREE_HOURS) }
                    PauseOption(R.string.pause_tomorrow) { onPick(minutesUntilTomorrow()) }
                    PauseOption(R.string.pause_manual) { onPick(0) }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End).padding(horizontal = Dimens.GapTight),
                ) { Text(stringResource(R.string.pairing_cancel)) }
            }
        }
    }
}

@Composable
private fun PauseOption(
    label: Int,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Dimens.RadiusSmall),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.padding(horizontal = Dimens.ScreenPadding).fillMaxWidth(),
    ) {
        Text(
            stringResource(label),
            style = MaterialTheme.typography.labelLarge,
            modifier =
                Modifier
                    .heightIn(min = Dimens.RowHeight)
                    .wrapContentHeight(Alignment.CenterVertically)
                    .padding(horizontal = Dimens.GapField),
        )
    }
}
