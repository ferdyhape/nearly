package com.ferdyhape.nearly.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing

/** Durations (ms) and easings for every animation; screens never use raw numbers. */
object Motion {
    const val FAST = 150
    const val BASE = 250
    const val SLOW = 400
    const val GLIDE = 800
    const val LOOP = 1600

    /** How long the "you are linked" moment stays before the flow moves on. */
    const val CELEBRATE = 1500L

    /** How long a toast stays on screen. */
    const val TOAST = 3200L

    /** Delay between items that appear one after another. */
    const val STAGGER = 50

    val Standard: Easing = FastOutSlowInEasing
    val EaseOut: Easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
}
