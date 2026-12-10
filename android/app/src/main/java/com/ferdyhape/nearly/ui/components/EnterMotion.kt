package com.ferdyhape.nearly.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.Motion

/** True when the user turned system animations off; every entrance below then shows at once (mockup reduced-motion). */
@Composable
fun rememberReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/** The mockup's `rise`: an item fades in while moving up 12 dp, delayed by [index] x STAGGER. Plays once. */
fun Modifier.riseIn(index: Int = 0): Modifier =
    composed {
        val reduced = rememberReducedMotion()
        val progress = remember { Animatable(if (reduced) 1f else 0f) }
        val offset = with(LocalDensity.current) { Dimens.GapField.times(RISE_FRACTION).toPx() }
        LaunchedEffect(Unit) {
            if (progress.value < 1f) {
                progress.animateTo(1f, tween(Motion.SLOW, delayMillis = index * Motion.STAGGER))
            }
        }
        graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * offset
        }
    }

/** The mockup's `slideIn` for a whole page: fades in while moving in from the right by 24 dp. Plays once. */
fun Modifier.slideIn(): Modifier =
    composed {
        val reduced = rememberReducedMotion()
        val progress = remember { Animatable(if (reduced) 1f else 0f) }
        val offset = with(LocalDensity.current) { Dimens.GapSection.toPx() }
        LaunchedEffect(Unit) {
            if (progress.value < 1f) progress.animateTo(1f, tween(Motion.BASE))
        }
        graphicsLayer {
            alpha = progress.value
            translationX = (1f - progress.value) * offset
        }
    }

private const val RISE_FRACTION = 0.75f
