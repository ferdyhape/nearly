package com.ferdyhape.nearly.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.Motion
import com.ferdyhape.nearly.ui.theme.nearly

/** Number of onboarding steps: recovery key, name, link, then the two location steps. */
const val ONBOARDING_STEPS = 5

/** Position of the name step in the [StepBar]. */
const val NAME_STEP = 2

/** Position of the link step in the [StepBar]. */
const val LINK_STEP = 3

/** A thin progress bar for the first-run steps; [current] bars are filled. */
@Composable
fun StepBar(
    current: Int,
    modifier: Modifier = Modifier,
    total: Int = ONBOARDING_STEPS,
) {
    val description = stringResource(R.string.onboarding_step, current, total)
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth().semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(Dimens.GapTight),
    ) {
        repeat(total) { index ->
            val color by animateColorAsState(
                targetValue = if (index < current) scheme.primary else scheme.outlineVariant,
                animationSpec = tween(Motion.BASE),
                label = "step",
            )
            Box(Modifier.weight(1f).height(Dimens.Space4).background(color, CircleShape))
        }
    }
}

/** A hairline with a short word in the middle, such as "or". */
@Composable
fun OrDivider(
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.GapField),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** Text field colours: the strong control border (readable on the background) and the primary colour in focus. */
@Composable
fun nearlyFieldColors(): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        unfocusedBorderColor = MaterialTheme.nearly.controlBorder,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
    )
