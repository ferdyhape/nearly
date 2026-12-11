package com.ferdyhape.nearly.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.Motion
import com.ferdyhape.nearly.ui.theme.nearly

private const val ENTER_SCALE_FROM = 0.97f
private const val ENTER_RISE_FRACTION = 0.5f

/**
 * The mockup's `.modal`: a centred sheet (radius 28, padding 24) over a scrim that enters like `mIn`
 * (fade, scale .97 to 1, slight rise). Put the content in [content]; use [DialogButtons] for the action row.
 */
@Composable
fun NearlyDialog(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reduced = rememberReducedMotion()
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    val offset = with(LocalDensity.current) { Dimens.GapSection.toPx() * ENTER_RISE_FRACTION }
    val scrim = MaterialTheme.nearly.scrim
    LaunchedEffect(Unit) {
        if (progress.value < 1f) progress.animateTo(1f, tween(Motion.BASE))
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        // The system dim is black; the mockup's scrim is aubergine, so draw our own.
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setDimAmount(0f) }
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .drawBehind { drawRect(scrim, alpha = progress.value) }
                    .clickable(interactionSource = null, indication = null, onClick = onDismiss)
                    .imePadding(),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(Dimens.RadiusLarge),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = Dimens.ElevationFloating,
                modifier =
                    Modifier
                        .padding(horizontal = Dimens.ScreenPadding)
                        .pointerInput(Unit) { detectTapGestures { } }
                        .graphicsLayer {
                            val p = progress.value
                            alpha = p
                            val s = ENTER_SCALE_FROM + (1f - ENTER_SCALE_FROM) * p
                            scaleX = s
                            scaleY = s
                            translationY = (1f - p) * offset
                        },
            ) {
                Column(
                    modifier =
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(Dimens.ScreenPadding),
                    verticalArrangement = Arrangement.spacedBy(Dimens.GapField),
                ) {
                    content()
                }
            }
        }
    }
}

/** The modal's title, in the mockup's `titleLarge`. */
@Composable
fun DialogTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { heading() },
    )
}

/** Right-aligned action row of a modal; put TextButtons or a filled button in [content]. */
@Composable
fun DialogButtons(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content()
    }
}

/** A text button in the danger colour (mockup `btn text danger`). */
@Composable
fun DangerTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(onClick = onClick, modifier = modifier) {
        Text(text, color = MaterialTheme.colorScheme.error)
    }
}

/** One choice of a [ChoiceChips] row. */
data class Choice<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null,
)

/** The mockup's `.chips`: pill choices, 40 dp high; the chosen one is primary-container with a 2 dp primary ring. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChoiceChips(
    choices: List<Choice<T>>,
    selected: T,
    onPick: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight),
        verticalArrangement = Arrangement.spacedBy(Dimens.GapTight),
    ) {
        choices.forEach { choice ->
            val on = choice.value == selected
            val shape = RoundedCornerShape(Dimens.RadiusLarge)
            val ring = if (on) BorderStroke(Dimens.Stroke, MaterialTheme.colorScheme.primary) else null
            val fill = if (on) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
            Row(
                modifier =
                    Modifier
                        .heightIn(min = Dimens.ChipHeight)
                        .clip(shape)
                        .background(fill)
                        .then(if (ring != null) Modifier.border(ring, shape) else Modifier)
                        .semantics {
                            role = Role.RadioButton
                            this.selected = on
                        }.clickable { onPick(choice.value) }
                        .padding(horizontal = Dimens.GapField),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                choice.icon?.let {
                    Icon(it, contentDescription = null, modifier = Modifier.size(Dimens.Icon20))
                    Spacer(Modifier.width(Dimens.GapTight))
                }
                Text(
                    choice.label,
                    style = MaterialTheme.typography.labelLarge,
                    color =
                        if (on) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )
            }
        }
    }
}
