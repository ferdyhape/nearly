package com.ferdyhape.nearly.ui.pairing

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.ferdyhape.nearly.ui.components.ChipKind
import com.ferdyhape.nearly.ui.components.StepBar
import com.ferdyhape.nearly.ui.components.rememberReducedMotion
import com.ferdyhape.nearly.ui.components.riseIn
import com.ferdyhape.nearly.ui.components.slideIn
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.Motion
import com.ferdyhape.nearly.ui.theme.nearly
import kotlinx.coroutines.launch

// Mockup keyframes `pop`: 0.6 -> 1.08 (at 70%) -> 1, fading in.
private const val POP_FROM = 0.6f
private const val POP_PEAK = 1.08f
private const val POP_PEAK_AT = 0.7f

// The hero glyph is 48 of the 112 dp circle in the mockup.
private const val HERO_ICON_FRACTION = 0.43f

enum class HeroKind { Partners, Linked, Alert, Key, Pin, Lock, Unrecognized }

/** The mockup's `pop`: scales up with a small overshoot while fading in. Plays once. */
fun Modifier.popIn(): Modifier =
    composed {
        val reduced = rememberReducedMotion()
        val scale = remember { Animatable(if (reduced) 1f else POP_FROM) }
        val alpha = remember { Animatable(if (reduced) 1f else 0f) }
        LaunchedEffect(Unit) {
            if (alpha.value < 1f) {
                launch { alpha.animateTo(1f, tween(Motion.SLOW, easing = Motion.Standard)) }
                scale.animateTo(
                    1f,
                    keyframes {
                        durationMillis = Motion.SLOW
                        POP_PEAK at (Motion.SLOW * POP_PEAK_AT).toInt() using Motion.Standard
                    },
                )
            }
        }
        graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
            this.alpha = alpha.value
        }
    }

private fun HeroKind.icon(): ImageVector =
    when (this) {
        HeroKind.Partners, HeroKind.Linked -> Icons.Default.Favorite
        HeroKind.Alert -> Icons.Default.Warning
        HeroKind.Key -> Icons.Default.Key
        HeroKind.Pin -> Icons.Default.Place
        HeroKind.Lock, HeroKind.Unrecognized -> Icons.Default.Lock
    }

/** The mockup's 112 dp hero: a soft circle with one glyph (error colours for alerts). Decorative. */
@Composable
fun HeroIcon(kind: HeroKind) {
    val scheme = MaterialTheme.colorScheme
    val error = kind == HeroKind.Alert || kind == HeroKind.Unrecognized
    Box(
        modifier =
            Modifier
                .size(Dimens.HeroIconSize)
                .popIn()
                .background(if (error) scheme.errorContainer else scheme.primaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            kind.icon(),
            contentDescription = null,
            tint = if (error) scheme.error else scheme.primary,
            modifier = Modifier.fillMaxSize(HERO_ICON_FRACTION),
        )
    }
}

/**
 * The mockup's `.pg`: optional step bar on top, the content centred in the middle (scrolls if it
 * does not fit), and the actions pinned at the bottom. The page slides in once.
 */
@Composable
fun OnboardingPage(
    foot: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    step: Int? = null,
    mid: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .slideIn()
                .imePadding()
                .padding(
                    start = Dimens.ScreenPadding,
                    end = Dimens.ScreenPadding,
                    top = Dimens.GapSection + Dimens.GapTight,
                    bottom = Dimens.ScreenPadding,
                ),
    ) {
        step?.let { StepBar(it) }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Dimens.GapField),
                content = mid,
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = Dimens.GapSection),
            verticalArrangement = Arrangement.spacedBy(Dimens.GapTight),
            content = foot,
        )
    }
}

/** Title and one line of help, centred. With [riseFrom] they rise in one after the other (mockup `data-st`). */
@Composable
fun OnboardingHeading(
    title: String,
    lead: String?,
    riseFrom: Int? = null,
) {
    Text(
        title,
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
        modifier = Modifier.then(riseFrom?.let { Modifier.riseIn(it) } ?: Modifier).semantics { heading() },
    )
    if (lead != null) {
        Text(
            lead,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.then(riseFrom?.let { Modifier.riseIn(it + 1) } ?: Modifier),
        )
    }
}

/** The mockup's `.btn.text` in the page foot: full width, primary colour. */
@Composable
fun FootTextButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    TextButton(onClick, Modifier.fillMaxWidth().heightIn(min = Dimens.MinTouch), enabled = enabled) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** The mockup's code-box chip: no dot, just a short phrase. */
@Composable
fun CodeChip(
    text: String,
    kind: ChipKind,
) {
    val scheme = MaterialTheme.colorScheme
    val status = MaterialTheme.nearly
    val (container, content) =
        when (kind) {
            ChipKind.Warn -> status.warnContainer to status.warn
            ChipKind.Error -> scheme.errorContainer to scheme.error
            else -> scheme.primaryContainer to scheme.onPrimaryContainer
        }
    Surface(color = container, contentColor = content, shape = CircleShape) {
        Box(
            modifier = Modifier.heightIn(min = Dimens.BadgeHeight).padding(horizontal = Dimens.Space12),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, style = MaterialTheme.typography.labelMedium)
        }
    }
}
