package com.ferdyhape.nearly.data.controls

import java.util.Locale

/** Builds the GPX backup of a trail (PRD 06 US3, Decision #29). */
object GpxWriter {
    fun write(
        name: String,
        points: List<TrailPoint>,
    ): String {
        val body =
            points.joinToString("\n") { p ->
                val lat = String.format(Locale.US, "%.6f", p.latitude)
                val lon = String.format(Locale.US, "%.6f", p.longitude)
                """      <trkpt lat="$lat" lon="$lon"><time>${p.time}</time></trkpt>"""
            }
        return buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine("""<gpx version="1.1" creator="Nearly" xmlns="http://www.topografix.com/GPX/1/1">""")
            appendLine("  <trk>")
            appendLine("    <name>${name.escapeXml()}</name>")
            appendLine("    <trkseg>")
            if (body.isNotEmpty()) appendLine(body)
            appendLine("    </trkseg>")
            appendLine("  </trk>")
            appendLine("</gpx>")
        }
    }

    private fun String.escapeXml() = replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
}
