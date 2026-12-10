package com.ferdyhape.nearly.data.widget

import kotlin.math.abs

private const val REDRAW_DISTANCE_M = 1_000.0
private const val REDRAW_DISTANCE_FRACTION = 0.1

enum class WidgetKind { Empty, Paused, Shown }

/** What the home-screen widget shows (PRD 07). Distance is null while either position is unknown. */
data class WidgetSnapshot(
    val kind: WidgetKind = WidgetKind.Empty,
    val distanceM: Double? = null,
    val batteryPct: Int? = null,
    val asOfMillis: Long = 0L,
) {
    /**
     * Spec Decision #30: redraw only when the distance moved more than 1 km or 10%,
     * or the kind or battery changed. Everything else keeps the widget as it is.
     */
    fun needsRedrawFrom(previous: WidgetSnapshot): Boolean {
        if (kind != previous.kind || batteryPct != previous.batteryPct) return true
        val now = distanceM
        val before = previous.distanceM
        return if (now == null || before == null) {
            now != before
        } else {
            val moved = abs(now - before)
            moved > REDRAW_DISTANCE_M || moved > before * REDRAW_DISTANCE_FRACTION
        }
    }
}
