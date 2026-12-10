package com.ferdyhape.nearly.data.widget

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetSnapshotTest {
    private val base = WidgetSnapshot(WidgetKind.Shown, distanceM = 10_000.0, batteryPct = 80, asOfMillis = 1L)

    @Test
    fun smallDistanceChangeIsIgnored() {
        assertFalse(base.copy(distanceM = 10_500.0, asOfMillis = 2L).needsRedrawFrom(base))
    }

    @Test
    fun movingMoreThanTenPercentRedraws() {
        assertTrue(base.copy(distanceM = 11_100.0).needsRedrawFrom(base))
    }

    @Test
    fun shortDistancesUseTheTenPercentRule() {
        val near = base.copy(distanceM = 200.0)
        assertTrue(near.copy(distanceM = 260.0).needsRedrawFrom(near))
    }

    @Test
    fun batteryOrKindChangeRedraws() {
        assertTrue(base.copy(batteryPct = 79).needsRedrawFrom(base))
        assertTrue(base.copy(kind = WidgetKind.Paused).needsRedrawFrom(base))
    }

    @Test
    fun distanceBecomingKnownRedraws() {
        assertTrue(base.needsRedrawFrom(base.copy(distanceM = null)))
    }
}
