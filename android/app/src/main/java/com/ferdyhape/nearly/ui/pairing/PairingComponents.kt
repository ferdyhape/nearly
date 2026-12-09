package com.ferdyhape.nearly.ui.pairing

import android.content.ClipData
import android.os.PersistableBundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.theme.CodeTextStyle
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.RecoveryKeyTextStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant

private const val COUNTDOWN_TICK_MS = 1_000L
private const val SECONDS_PER_MINUTE = 60
private const val IS_SENSITIVE_EXTRA = "android.content.extra.IS_SENSITIVE"
private const val KEY_GROUP_SIZE = 4
private const val KEY_GROUPS_PER_LINE = 4

/** Hero icon, title and optional subtitle, centered: the one focal point at the top of a screen. */
@Composable
fun ScreenHeader(
    kind: HeroKind,
    title: String,
    subtitle: String? = null,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.GapHeader),
    ) {
        HeroIcon(kind)
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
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

@Composable
fun BusyButton(
    text: String,
    onClick: () -> Unit,
    busy: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    outlined: Boolean = false,
) {
    val content: @Composable () -> Unit = {
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(Dimens.SpinnerSize),
                strokeWidth = Dimens.SpinnerStroke,
            )
        } else {
            Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        }
    }
    val buttonModifier = modifier.fillMaxWidth().heightIn(min = Dimens.ButtonHeight)
    // While busy the button stays in place but ignores taps (also blocked in the ViewModel).
    if (outlined) {
        OutlinedButton(onClick, buttonModifier, enabled = enabled && !busy, shape = CircleShape) { content() }
    } else {
        Button(onClick, buttonModifier, enabled = enabled && !busy, shape = CircleShape) { content() }
    }
}

/** Four groups of four per line (display only; copy keeps the raw key). */
private fun String.groupedForReading(): String =
    chunked(KEY_GROUP_SIZE).chunked(KEY_GROUPS_PER_LINE).joinToString("\n") { it.joinToString(" ") }

/** A code in the display style, selectable, with a copy button; wraps instead of clipping. */
@Composable
fun CodeCard(
    code: String,
    sensitive: Boolean = false,
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var copied by remember(code) { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Dimens.CardPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.GapTight),
        ) {
            val shown = if (sensitive) code.groupedForReading() else code
            SelectionContainer {
                Text(
                    shown,
                    style = if (sensitive) RecoveryKeyTextStyle else CodeTextStyle,
                    textAlign = TextAlign.Center,
                )
            }
            TextButton(
                onClick = {
                    scope.launch {
                        val clip = ClipData.newPlainText("code", code)
                        if (sensitive) {
                            clip.description.extras = PersistableBundle().apply { putBoolean(IS_SENSITIVE_EXTRA, true) }
                        }
                        clipboard.setClipEntry(ClipEntry(clip))
                        copied = true
                    }
                },
                modifier = Modifier.heightIn(min = Dimens.MinTouch),
            ) {
                Text(stringResource(if (copied) R.string.pairing_copied else R.string.pairing_copy))
            }
        }
    }
}

/** A small pill for a short status such as the time left on a code. */
@Composable
fun StatusChip(text: String) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = CircleShape) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = Dimens.GapField, vertical = Dimens.GapTight),
        )
    }
}

enum class HeroKind { Partners, Linked, Alert, Key }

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
