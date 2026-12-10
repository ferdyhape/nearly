package com.ferdyhape.nearly.ui.map

import com.ferdyhape.nearly.data.location.Fix
import com.ferdyhape.nearly.data.location.PartnerSpot
import org.json.JSONObject
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

internal const val EMPTY_JSON = """{"type":"FeatureCollection","features":[]}"""
private const val PICK_RADIUS_DP = 32

internal fun lineJson(
    a: Fix,
    b: PartnerSpot,
    label: String,
): String {
    val coordinates = "[[${a.longitude},${a.latitude}],[${b.longitude},${b.latitude}]]"
    return """{"type":"Feature","geometry":{"type":"LineString","coordinates":$coordinates},""" +
        """"properties":{"label":${JSONObject.quote(label)}}}"""
}

internal fun pointJson(
    lat: Double,
    lng: Double,
) = """{"type":"Feature","geometry":{"type":"Point","coordinates":[$lng,$lat]},"properties":{}}"""

internal fun pickAt(
    map: MapLibreMap,
    tap: LatLng,
    density: Float,
    state: PartnerMapState.Shown,
): FocusTarget? {
    val at = map.projection.toScreenLocation(tap)
    val limit = PICK_RADIUS_DP * density

    fun near(
        lat: Double,
        lng: Double,
    ): Boolean {
        val p = map.projection.toScreenLocation(LatLng(lat, lng))
        return Math.hypot((p.x - at.x).toDouble(), (p.y - at.y).toDouble()) <= limit
    }
    return when {
        state.spot?.let { near(it.latitude, it.longitude) } == true -> FocusTarget.Partner
        state.own?.let { near(it.latitude, it.longitude) } == true -> FocusTarget.Me
        else -> null
    }
}
