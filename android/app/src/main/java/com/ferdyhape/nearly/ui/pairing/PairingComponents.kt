package com.ferdyhape.nearly.ui.pairing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ferdyhape.nearly.ui.theme.Dimens
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant

private const val COUNTDOWN_TICK_MS = 1_000L
private const val SECONDS_PER_MINUTE = 60

// The mockup dims a disabled button to half (--o-disabled) instead of Material's 12% wash.
private const val DISABLED_ALPHA = 0.5f

/** The mark, title and optional subtitle, centered: the one focal point at the top of a screen. */
@Composable
fun ScreenHeader(
    kind: HeroKind,
    title: String,
    subtitle: String? = null,
    bottomGap: Dp = Dimens.GapTight,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = Dimens.GapField, bottom = bottomGap),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.GapHeader),
    ) {
        HeroIcon(kind)
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = Dimens.GapField).semantics { heading() },
        )
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Groups one task (its fields and action) directly on the screen background, no card frame. */
@Composable
fun SectionCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.GapField),
        content = content,
    )
}

/** The mockup's `.btn`: pill, primary fill (or tonal). [compact] keeps it content-wide and 48 dp high. */
@Composable
fun BusyButton(
    text: String,
    onClick: () -> Unit,
    busy: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    outlined: Boolean = false,
    compact: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val container = if (outlined) scheme.primaryContainer else scheme.primary
    val label = if (outlined) scheme.onPrimaryContainer else scheme.onPrimary
    val size =
        if (compact) {
            modifier.heightIn(min = Dimens.MinTouch)
        } else {
            modifier.fillMaxWidth().heightIn(min = Dimens.ButtonHeight)
        }
    // While busy the button stays in place but ignores taps (also blocked in the ViewModel).
    Button(
        onClick,
        size,
        enabled = enabled && !busy,
        shape = CircleShape,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = container,
                contentColor = label,
                disabledContainerColor = container.copy(alpha = DISABLED_ALPHA),
                disabledContentColor = label.copy(alpha = DISABLED_ALPHA),
            ),
    ) {
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(Dimens.SpinnerSize),
                strokeWidth = Dimens.SpinnerStroke,
                color = label,
            )
        } else {
            Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        }
    }
}

fun formatCountdown(seconds: Long): String {
    val minutes = seconds / SECONDS_PER_MINUTE
    return "%d:%02d".format(minutes, seconds % SECONDS_PER_MINUTE)
}

/** Seconds left until [expiresAt] (null if unknown); ticks only while the screen is visible. */
@Composable
fun rememberSecondsLeft(expiresAt: String?): Long? {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val instant = remember(expiresAt) { expiresAt?.let { runCatching { Instant.parse(it) }.getOrNull() } }
    val left by produceState<Long?>(initialValue = null, instant) {
        if (instant == null) return@produceState
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val seconds = Duration.between(Instant.now(), instant).seconds.coerceAtLeast(0)
                value = seconds
                if (seconds == 0L) break
                delay(COUNTDOWN_TICK_MS)
            }
        }
    }
    return left
}
