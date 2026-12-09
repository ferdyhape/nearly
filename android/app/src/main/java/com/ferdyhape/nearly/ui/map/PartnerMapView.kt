package com.ferdyhape.nearly.ui.map

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ferdyhape.nearly.BuildConfig
import com.ferdyhape.nearly.data.location.PartnerSpot
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdate
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource

private const val PARTNER_SOURCE = "partner-source"
private const val OWN_SOURCE = "own-source"
private const val ACCURACY_LAYER = "partner-accuracy"
private const val PARTNER_LAYER = "partner-dot"
private const val OWN_LAYER = "own-dot"
private const val MAX_ZOOM = 22
private const val ATTRIBUTION_START_DP = 8
private const val ATTRIBUTION_ABOVE_PANEL_DP = 190
private const val METERS_PER_PIXEL_ZOOM0 = 156_543.03
private const val SINGLE_POINT_ZOOM = 15.0
private const val BOUNDS_PADDING_PX = 96
private const val DOT_RADIUS = 8f
private const val DOT_STROKE = 3f
private const val ACCURACY_ALPHA = 0.18f
private const val PARTNER_COLOR = "#7A3E8E"
private const val OWN_COLOR = "#2B6CB0"
private const val DEGREES_TO_RADIANS = Math.PI / 180.0

private const val EMPTY_JSON = """{"type":"FeatureCollection","features":[]}"""

private fun styleUrl() = "https://api.maptiler.com/maps/streets-v2/style.json?key=${BuildConfig.MAP_KEY}"

private fun pointJson(
    lat: Double,
    lng: Double,
) = """{"type":"Feature","geometry":{"type":"Point","coordinates":[$lng,$lat]},"properties":{}}"""

/**
 * The map itself (MapLibre Native, vector tiles). It draws once per data
 * change and has no timers; the partner's dot sits inside a circle showing
 * how precise the position is (PRD 02 F2).
 */
@Composable
fun PartnerMapView(
    state: PartnerMapState.Shown,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val mapView = remember { createMapView(context) }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf(false) }

    MapLifecycle(mapView)
    DisposableEffect(mapView) {
        mapView.getMapAsync { m ->
            map = m
            m.uiSettings.isRotateGesturesEnabled = false
            m.uiSettings.isAttributionEnabled = true
            m.uiSettings.isLogoEnabled = false
            val density = mapView.resources.displayMetrics.density
            m.uiSettings.setAttributionMargins(
                (ATTRIBUTION_START_DP * density).toInt(),
                0,
                0,
                (ATTRIBUTION_ABOVE_PANEL_DP * density).toInt(),
            )
            m.setStyle(Style.Builder().fromUri(styleUrl())) { style ->
                addLayers(style)
                styleReady = true
            }
        }
        onDispose {}
    }
    LaunchedEffect(map, styleReady, state) {
        val m = map
        if (m != null && styleReady) m.getStyle { showSpots(m, it, state) }
    }
    AndroidView(factory = { mapView }, modifier = modifier)
}

@SuppressLint("ClickableViewAccessibility")
private fun createMapView(context: Context): MapView {
    MapLibre.getInstance(context)
    return MapView(context).apply {
        // Let the map take its own drags instead of the scrolling screen around it.
        setOnTouchListener { view, _ ->
            view.parent?.requestDisallowInterceptTouchEvent(true)
            false
        }
    }
}

@Composable
private fun MapLifecycle(mapView: MapView) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, mapView) {
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> mapView.onStart()
                    Lifecycle.Event.ON_RESUME -> mapView.onResume()
                    Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                    Lifecycle.Event.ON_STOP -> mapView.onStop()
                    else -> Unit
                }
            }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) mapView.onStart()
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onResume()
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }
}

private fun addLayers(style: Style) {
    style.addSource(GeoJsonSource(PARTNER_SOURCE))
    style.addSource(GeoJsonSource(OWN_SOURCE))
    style.addLayer(
        CircleLayer(ACCURACY_LAYER, PARTNER_SOURCE).withProperties(
            PropertyFactory.circleColor(PARTNER_COLOR),
            PropertyFactory.circleOpacity(ACCURACY_ALPHA),
        ),
    )
    style.addLayer(dotLayer(OWN_LAYER, OWN_SOURCE, OWN_COLOR))
    style.addLayer(dotLayer(PARTNER_LAYER, PARTNER_SOURCE, PARTNER_COLOR))
}

private fun dotLayer(
    id: String,
    source: String,
    color: String,
) = CircleLayer(id, source).withProperties(
    PropertyFactory.circleRadius(DOT_RADIUS),
    PropertyFactory.circleColor(color),
    PropertyFactory.circleStrokeColor("#FFFFFF"),
    PropertyFactory.circleStrokeWidth(DOT_STROKE),
)

private fun showSpots(
    map: MapLibreMap,
    style: Style,
    state: PartnerMapState.Shown,
) {
    val spot = state.spot
    style.getSourceAs<GeoJsonSource>(PARTNER_SOURCE)?.setGeoJson(
        spot?.let { pointJson(it.latitude, it.longitude) } ?: EMPTY_JSON,
    )
    style.getSourceAs<GeoJsonSource>(OWN_SOURCE)?.setGeoJson(
        state.own?.let { pointJson(it.latitude, it.longitude) } ?: EMPTY_JSON,
    )
    if (spot != null) showAccuracy(style, spot)
    map.moveCamera(cameraFor(state))
}

// The accuracy circle is in metres; convert to pixels at every zoom so it keeps its real size.
private fun showAccuracy(
    style: Style,
    spot: PartnerSpot,
) {
    val metersPerPixelAtZoom0 = METERS_PER_PIXEL_ZOOM0 * Math.cos(spot.latitude * DEGREES_TO_RADIANS)
    val pixelsAtZoom0 = spot.accuracyM / metersPerPixelAtZoom0
    style.getLayerAs<CircleLayer>(ACCURACY_LAYER)?.setProperties(
        PropertyFactory.circleRadius(
            Expression.interpolate(
                Expression.exponential(2),
                Expression.zoom(),
                Expression.stop(0, pixelsAtZoom0),
                Expression.stop(MAX_ZOOM, pixelsAtZoom0 * (1L shl MAX_ZOOM)),
            ),
        ),
    )
}

private fun cameraFor(state: PartnerMapState.Shown): CameraUpdate {
    val partner = state.spot?.let { LatLng(it.latitude, it.longitude) }
    val own = state.own?.let { LatLng(it.latitude, it.longitude) }
    return when {
        partner != null && own != null ->
            CameraUpdateFactory.newLatLngBounds(
                LatLngBounds
                    .Builder()
                    .include(partner)
                    .include(own)
                    .build(),
                BOUNDS_PADDING_PX,
            )
        else -> CameraUpdateFactory.newLatLngZoom(partner ?: own ?: LatLng(), SINGLE_POINT_ZOOM)
    }
}
