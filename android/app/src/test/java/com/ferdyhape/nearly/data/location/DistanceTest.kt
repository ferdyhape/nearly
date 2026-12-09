package com.ferdyhape.nearly.data.location

import org.junit.Assert.assertEquals
import org.junit.Test

class DistanceTest {
    @Test
    fun samePointIsZero() {
        assertEquals(0.0, distanceMeters(-6.2, 106.8, -6.2, 106.8), 0.001)
    }

    @Test
    fun oneDegreeOfLatitudeIsAbout111Km() {
        assertEquals(111_195.0, distanceMeters(0.0, 106.8, 1.0, 106.8), 100.0)
    }
}
