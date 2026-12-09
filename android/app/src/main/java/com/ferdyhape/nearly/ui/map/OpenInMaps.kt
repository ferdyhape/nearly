package com.ferdyhape.nearly.ui.map

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Hands a point to whichever maps app the user has (spec Decision #50). It runs
 * only when the user taps the button; Nearly sends nothing itself. Falls back
 * to the OpenStreetMap website when no app handles `geo:`.
 */
fun openInMaps(
    context: Context,
    latitude: Double,
    longitude: Double,
    label: String,
) {
    val geo = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude(${Uri.encode(label)})")
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, geo).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        val web = Uri.parse("https://www.openstreetmap.org/?mlat=$latitude&mlon=$longitude#map=17/$latitude/$longitude")
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, web).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}
