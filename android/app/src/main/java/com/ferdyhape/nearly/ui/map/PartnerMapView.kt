package com.ferdyhape.nearly.ui.map

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.doOnLayout
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ferdyhape.nearly.BuildConfig
import com.ferdyhape.nearly.data.controls.Place
import com.ferdyhape.nearly.data.location.Fix
import com.ferdyhape.nearly.data.location.PartnerSpot
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.Motion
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
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.layers.TransitionOptions
import org.maplibre.android.style.sources.GeoJsonSource

private const val PARTNER_SOURCE = "partner-source"
private const val OWN_SOURCE = "own-source"
private const val ACCURACY_LAYER = "partner-accuracy"
private const val PARTNER_LAYER = "partner-dot"
private const val AVATAR_IMAGE = "partner-avatar"
private const val OWN_AVATAR_IMAGE = "own-avatar"
private const val OWN_LAYER = "own-dot"
private const val PULSE_LAYER = "partner-pulse"
private const val PULSE_GROWTH = 20f
private const val PULSE_ALPHA = 0.4f
private const val LINE_SOURCE = "link-source"
private const val LINE_LAYER = "link-line"
private const val LINE_LABEL_LAYER = "link-label"
private const val LINE_WIDTH = 2f
private const val DASH_ON = 2f
private const val DASH_OFF = 2f
private const val LABEL_SIZE = 13f
private const val LABEL_HALO = 2f
private const val MAX_ZOOM = 22
private const val ATTRIBUTION_START_DP = 8
private const val ATTRIBUTION_ABOVE_PANEL_DP = 190
private const val METERS_PER_PIXEL_ZOOM0 = 156_543.03
private const val SINGLE_POINT_ZOOM = 15.0

// Insets keep framed points clear of the round buttons (side, top) and the bottom panel.
private const val INSET_SIDE_DP = 80
private const val INSET_TOP_DP = 100
private const val INSET_BOTTOM_DP = 230
private const val ACCURACY_ALPHA = 0.18f
private const val PARTNER_COLOR = "#7A3E8E"
private const val OWN_COLOR = "#2B6CB0"
private const val DEGREES_TO_RADIANS = Math.PI / 180.0

private fun styleUrl() = "https://api.maptiler.com/maps/streets-v2/style.json?key=${BuildConfig.MAP_KEY}"

/**
 * The map itself (MapLibre Native, vector tiles). It draws once per data
 * change and has no timers; the partner's dot sits inside a circle showing
 * how precise the position is (PRD 02 F2).
 */
@Composable
fun PartnerMapView(
    state: PartnerMapState.Shown,
    distanceLabel: String?,
    live: Boolean,
    dim: Boolean,
    focus: MapFocus?,
    places: PlaceLayerState,
    onPick: (FocusTarget?) -> Unit,
    onPickPlace: (Place) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val mapView = remember { createMapView(context) }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf(false) }
    var framed by remember { mutableStateOf(false) }
    val pick by rememberUpdatedState(onPick)
    val placePicked by rememberUpdatedState(onPickPlace)
    val latest by rememberUpdatedState(state)
    val latestPlaces by rememberUpdatedState(places.places)
    val pins = rememberPinBitmaps()
    val dp = context.resources.displayMetrics.density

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
                addLayers(style, pins)
                styleReady = true
            }
            m.addOnMapClickListener { latLng ->
                val hit = pickAt(m, latLng, density, latest)
                val place = if (hit == null) pickPlace(m, latLng, density, latestPlaces) else null
                if (place != null) placePicked(place) else pick(hit)
                hit != null || place != null
            }
        }
        onDispose {}
    }
    var lastPartner by remember { mutableStateOf<LatLng?>(null) }
    LaunchedEffect(map, styleReady, state, distanceLabel) {
        val m = map
        if (m != null && styleReady) {
            val target = state.spot?.let { LatLng(it.latitude, it.longitude) }
            val from = lastPartner
            lastPartner = target
            // While live, glide the dot to the new point instead of jumping.
            if (live && from != null && target != null && from != target && distanceM(from, target) < GLIDE_MAX_M) {
                val style = m.style
                if (style != null) {
                    showSpots(style, state, distanceLabel, skipPartner = true)
                    animate(0f, 1f, animationSpec = tween(Motion.SLOW)) { t, _ ->
                        val lat = from.latitude + (target.latitude - from.latitude) * t
                        val lng = from.longitude + (target.longitude - from.longitude) * t
                        style.getSourceAs<GeoJsonSource>(PARTNER_SOURCE)?.setGeoJson(pointJson(lat, lng))
                    }
                }
            } else {
                m.getStyle { showSpots(it, state, distanceLabel) }
            }
            // Frame both points once; later polls must not undo where the user panned to.
            if (!framed) {
                framed = true
                mapView.doOnLayout { m.moveCamera(cameraFor(state, FocusTarget.Both, dp)) }
            }
        }
    }
    LaunchedEffect(map, styleReady, places) {
        val style = if (styleReady) map?.style else null
        if (style != null) showPlaces(style, places.places, places.areas)
    }
    LaunchedEffect(map, styleReady, state.partnerName, state.partnerPhoto) {
        val style = if (styleReady) map?.style else null
        style?.addImage(
            AVATAR_IMAGE,
            avatarMarker(state.partnerName, state.partnerPhoto, Color.parseColor(PARTNER_COLOR), dp),
        )
    }
    LaunchedEffect(map, styleReady, state.ownName, state.ownPhoto) {
        val style = if (styleReady) map?.style else null
        style?.addImage(
            OWN_AVATAR_IMAGE,
            avatarMarker(state.ownName, state.ownPhoto, Color.parseColor(OWN_COLOR), dp),
        )
    }
    LaunchedEffect(map, styleReady, live) {
        val style = if (styleReady) map?.style else null
        if (style != null) pulsePartner(style, live)
    }
    LaunchedEffect(map, styleReady, dim) {
        val style = if (styleReady) map?.style else null
        if (style != null) dimPartner(style, dim)
    }
    LaunchedEffect(focus) {
        val m = map
        if (m != null && focus != null) {
            val at = focus.at
            m.animateCamera(
                if (at != null) CameraUpdateFactory.newLatLngZoom(at, placeZoom()) else cameraFor(state, focus.target, dp),
            )
        }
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

private fun addLayers(
    style: Style,
    pins: Map<String, android.graphics.Bitmap>,
) {
    style.addSource(GeoJsonSource(PARTNER_SOURCE))
    style.addSource(GeoJsonSource(OWN_SOURCE))
    style.addSource(GeoJsonSource(LINE_SOURCE))
    style.addLayer(
        LineLayer(LINE_LAYER, LINE_SOURCE).withProperties(
            PropertyFactory.lineColor(PARTNER_COLOR),
            PropertyFactory.lineWidth(LINE_WIDTH),
            PropertyFactory.lineDasharray(arrayOf(DASH_ON, DASH_OFF)),
        ),
    )
    style.addLayer(
        SymbolLayer(LINE_LABEL_LAYER, LINE_SOURCE).withProperties(
            PropertyFactory.symbolPlacement("line-center"),
            PropertyFactory.textField(Expression.get("label")),
            PropertyFactory.textFont(arrayOf("Noto Sans Regular")),
            PropertyFactory.textSize(LABEL_SIZE),
            PropertyFactory.textColor(PARTNER_COLOR),
            PropertyFactory.textHaloColor("#FFFFFF"),
            PropertyFactory.textHaloWidth(LABEL_HALO),
            PropertyFactory.textAllowOverlap(true),
        ),
    )
    style.addLayer(
        CircleLayer(ACCURACY_LAYER, PARTNER_SOURCE).withProperties(
            PropertyFactory.circleColor(PARTNER_COLOR),
            PropertyFactory.circleOpacity(ACCURACY_ALPHA),
        ),
    )
    addPlaceLayers(style, pins)
    style.addLayer(
        CircleLayer(PULSE_LAYER, PARTNER_SOURCE).withProperties(
            PropertyFactory.circleColor(PARTNER_COLOR),
            PropertyFactory.circleRadius(MARKER_RADIUS_DP),
            PropertyFactory.circleOpacity(0f),
        ),
    )
    style.addLayer(
        SymbolLayer(OWN_LAYER, OWN_SOURCE).withProperties(
            PropertyFactory.iconImage(OWN_AVATAR_IMAGE),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
        ),
    )
    style.addLayer(
        SymbolLayer(PARTNER_LAYER, PARTNER_SOURCE).withProperties(
            PropertyFactory.iconImage(AVATAR_IMAGE),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
        ),
    )
}

/** Fades the partner's pin when the position is old or sharing is paused (the mockup's dimmed pin). */
private fun dimPartner(
    style: Style,
    dim: Boolean,
) {
    val alpha = if (dim) Dimens.OpacityDim else 1f
    val layer = style.getLayerAs<SymbolLayer>(PARTNER_LAYER) ?: return
    layer.setIconOpacityTransition(TransitionOptions(Motion.SLOW.toLong(), 0))
    layer.setProperties(PropertyFactory.iconOpacity(alpha))
}

/** A ring that grows and fades around the partner's dot while a live session runs; off otherwise. */
private suspend fun pulsePartner(
    style: Style,
    live: Boolean,
) {
    val layer = style.getLayerAs<CircleLayer>(PULSE_LAYER) ?: return
    if (!live) {
        layer.setProperties(PropertyFactory.circleOpacity(0f))
        return
    }
    animate(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(Motion.LOOP, easing = Motion.EaseOut)),
    ) { t, _ ->
        layer.setProperties(
            PropertyFactory.circleRadius(MARKER_RADIUS_DP + PULSE_GROWTH * t),
            PropertyFactory.circleOpacity(PULSE_ALPHA * (1f - t)),
        )
    }
}

private const val GLIDE_MAX_M = 1_000.0

private fun distanceM(
    a: LatLng,
    b: LatLng,
): Double = a.distanceTo(b)

private fun showSpots(
    style: Style,
    state: PartnerMapState.Shown,
    distanceLabel: String?,
    skipPartner: Boolean = false,
) {
    val spot = state.spot
    if (!skipPartner) {
        style.getSourceAs<GeoJsonSource>(PARTNER_SOURCE)?.setGeoJson(
            spot?.let { pointJson(it.latitude, it.longitude) } ?: EMPTY_JSON,
        )
    }
    style.getSourceAs<GeoJsonSource>(OWN_SOURCE)?.setGeoJson(
        state.own?.let { pointJson(it.latitude, it.longitude) } ?: EMPTY_JSON,
    )
    if (spot != null) showAccuracy(style, spot)
    val own = state.own
    style.getSourceAs<GeoJsonSource>(LINE_SOURCE)?.setGeoJson(
        if (spot != null && own != null) lineJson(own, spot, distanceLabel.orEmpty()) else EMPTY_JSON,
    )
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

private fun cameraFor(
    state: PartnerMapState.Shown,
    target: FocusTarget,
    density: Float,
): CameraUpdate {
    val partner = state.spot?.let { LatLng(it.latitude, it.longitude) }
    val own = state.own?.let { LatLng(it.latitude, it.longitude) }
    return when {
        target == FocusTarget.Partner && partner != null ->
            CameraUpdateFactory.newLatLngZoom(partner, SINGLE_POINT_ZOOM)
        target == FocusTarget.Me && own != null ->
            CameraUpdateFactory.newLatLngZoom(own, SINGLE_POINT_ZOOM)
        partner != null && own != null ->
            CameraUpdateFactory.newLatLngBounds(
                LatLngBounds
                    .Builder()
                    .include(partner)
                    .include(own)
                    .build(),
                (INSET_SIDE_DP * density).toInt(),
                (INSET_TOP_DP * density).toInt(),
                (INSET_SIDE_DP * density).toInt(),
                (INSET_BOTTOM_DP * density).toInt(),
            )
        else -> CameraUpdateFactory.newLatLngZoom(partner ?: own ?: LatLng(), SINGLE_POINT_ZOOM)
    }
}

/** Which point the camera or the detail card is about. */
enum class FocusTarget { Me, Partner, Both, Place }

/** The saved places drawn on the map; [areas] shows their radius circles. */
data class PlaceLayerState(
    val places: List<Place>,
    val areas: Boolean,
)

/** A focus request; the counter makes tapping the same button twice move the camera again. [at] centres on a place. */
data class MapFocus(
    val target: FocusTarget,
    val nonce: Int,
    val at: LatLng? = null,
)
