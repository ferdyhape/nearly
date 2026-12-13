package com.ferdyhape.nearly.ui.map

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.ferdyhape.nearly.data.controls.Place
import com.ferdyhape.nearly.ui.places.PlaceIcons
import org.json.JSONObject
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource

private const val PLACE_SOURCE = "place-source"
private const val PLACE_AREA_LAYER = "place-area"
private const val PLACE_PIN_LAYER = "place-pin"
private const val PLACE_IMAGE_PREFIX = "place-icon-"
private const val PLACE_COLOR = "#C2571A"
private const val PIN_DP = 36f
private const val PIN_RING_DP = 3f
private const val PIN_ICON_RATIO = 0.55f
private const val AREA_ALPHA = 0.14f
private const val AREA_STROKE_ALPHA = 0.5f
private const val AREA_STROKE_WIDTH = 1.5f
private const val PLACE_PICK_RADIUS_DP = 28
private const val PLACE_ZOOM = 16.0
private const val METERS_PER_PIXEL_ZOOM0 = 156_543.03
private const val MAX_ZOOM = 22
private const val DEGREES_TO_RADIANS = Math.PI / 180.0

/** The pin picture for every icon key, drawn once from the same vectors the list uses. */
@Composable
internal fun rememberPinBitmaps(): Map<String, Bitmap> {
    val painters = PlaceIcons.keys.map { it to rememberVectorPainter(PlaceIcons.vector(it)) }
    val density = LocalDensity.current
    return remember(density) { painters.associate { (key, painter) -> key to pinBitmap(painter, density) } }
}

private fun pinBitmap(
    icon: Painter,
    density: Density,
): Bitmap {
    val size = (PIN_DP * density.density).toInt()
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    bitmap.density = (density.density * android.util.DisplayMetrics.DENSITY_DEFAULT).toInt()
    val canvas = Canvas(bitmap)
    val center = size / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = Color.WHITE
    canvas.drawCircle(center, center, center, paint)
    paint.color = Color.parseColor(PLACE_COLOR)
    canvas.drawCircle(center, center, center - PIN_RING_DP * density.density, paint)
    val glyph = size * PIN_ICON_RATIO
    val offset = (size - glyph) / 2f
    val target = androidx.compose.ui.graphics.ImageBitmap(size, size)
    CanvasDrawScope().draw(
        density,
        LayoutDirection.Ltr,
        androidx.compose.ui.graphics.Canvas(target),
        Size(size.toFloat(), size.toFloat()),
    ) {
        translate(offset, offset) {
            with(icon) {
                draw(Size(glyph, glyph), colorFilter = ColorFilter.tint(androidx.compose.ui.graphics.Color.White))
            }
        }
    }
    canvas.drawBitmap(target.asAndroidBitmap(), 0f, 0f, null)
    return bitmap
}

internal fun addPlaceLayers(
    style: Style,
    pins: Map<String, Bitmap>,
) {
    pins.forEach { (key, bitmap) -> style.addImage(PLACE_IMAGE_PREFIX + key, bitmap) }
    style.addSource(GeoJsonSource(PLACE_SOURCE))
    style.addLayerBelow(
        CircleLayer(PLACE_AREA_LAYER, PLACE_SOURCE).withProperties(
            PropertyFactory.circleColor(PLACE_COLOR),
            PropertyFactory.circleOpacity(AREA_ALPHA),
            PropertyFactory.circleStrokeColor(PLACE_COLOR),
            PropertyFactory.circleStrokeOpacity(AREA_STROKE_ALPHA),
            PropertyFactory.circleStrokeWidth(AREA_STROKE_WIDTH),
            PropertyFactory.circlePitchAlignment("map"),
            PropertyFactory.circleRadius(
                Expression.interpolate(
                    Expression.exponential(2),
                    Expression.zoom(),
                    Expression.stop(0, Expression.get("p0")),
                    Expression.stop(MAX_ZOOM, Expression.product(Expression.get("p0"), Expression.literal(1L shl MAX_ZOOM))),
                ),
            ),
            PropertyFactory.visibility("none"),
        ),
        "partner-accuracy",
    )
    style.addLayer(
        SymbolLayer(PLACE_PIN_LAYER, PLACE_SOURCE).withProperties(
            PropertyFactory.iconImage(Expression.concat(Expression.literal(PLACE_IMAGE_PREFIX), Expression.get("icon"))),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
        ),
    )
}

internal fun showPlaces(
    style: Style,
    places: List<Place>,
    areas: Boolean,
) {
    val features =
        places.joinToString(",") { place ->
            val key = place.icon?.takeIf { it in PlaceIcons.keys } ?: "pin"
            val mpp0 = METERS_PER_PIXEL_ZOOM0 * Math.cos(place.latitude * DEGREES_TO_RADIANS)
            """{"type":"Feature","geometry":{"type":"Point","coordinates":[${place.longitude},${place.latitude}]},""" +
                """"properties":{"id":${JSONObject.quote(place.id)},"icon":"$key","p0":${place.radiusM / mpp0}}}"""
        }
    style.getSourceAs<GeoJsonSource>(PLACE_SOURCE)?.setGeoJson("""{"type":"FeatureCollection","features":[$features]}""")
    style.getLayerAs<CircleLayer>(PLACE_AREA_LAYER)?.setProperties(PropertyFactory.visibility(if (areas) "visible" else "none"))
}

/** The place whose pin is under the tap, if any. */
internal fun pickPlace(
    map: MapLibreMap,
    tap: LatLng,
    density: Float,
    places: List<Place>,
): Place? {
    val at = map.projection.toScreenLocation(tap)
    val limit = PLACE_PICK_RADIUS_DP * density
    return places
        .map { it to map.projection.toScreenLocation(LatLng(it.latitude, it.longitude)) }
        .map { (place, p) -> place to Math.hypot((p.x - at.x).toDouble(), (p.y - at.y).toDouble()) }
        .filter { it.second <= limit }
        .minByOrNull { it.second }
        ?.first
}

internal fun placeZoom() = PLACE_ZOOM
