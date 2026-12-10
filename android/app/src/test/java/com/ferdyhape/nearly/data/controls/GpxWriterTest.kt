package com.ferdyhape.nearly.data.controls

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class GpxWriterTest {
    @Test
    fun writesEveryPointWithTimeAndEscapesName() {
        val gpx =
            GpxWriter.write(
                "A & B <1>",
                listOf(
                    TrailPoint(-7.98, 112.63, Instant.parse("2026-12-09T01:00:00Z")),
                    TrailPoint(-7.981234567, 112.631, Instant.parse("2026-12-09T01:05:00Z")),
                ),
            )
        assertEquals(2, "<trkpt".toRegex().findAll(gpx).count())
        assertTrue(gpx.contains("<name>A &amp; B &lt;1&gt;</name>"))
        assertTrue(gpx.contains("""lat="-7.981235" lon="112.631000"><time>2026-12-09T01:05:00Z</time>"""))
    }

    @Test
    fun emptyTrailIsStillValid() {
        val gpx = GpxWriter.write("x", emptyList())
        assertTrue(gpx.contains("<trkseg>") && gpx.contains("</gpx>"))
        assertEquals(0, "<trkpt".toRegex().findAll(gpx).count())
    }
}
