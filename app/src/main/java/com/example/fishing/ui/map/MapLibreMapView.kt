package com.example.fishing.ui.map

import android.graphics.Color
import android.graphics.PointF
import android.view.ViewGroup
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
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.fishing.data.geo.PlaceGeometry
import com.example.fishing.model.GeoPoint
import com.example.fishing.model.MapBounds
import com.example.fishing.model.MapFocus
import com.example.fishing.model.MarkerDomain
import com.example.fishing.ui.components.MarkerShape
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleOpacity
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.iconAnchor
import org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.iconSize
import org.maplibre.android.style.layers.PropertyFactory.textAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.textColor
import org.maplibre.android.style.layers.PropertyFactory.textField
import org.maplibre.android.style.layers.PropertyFactory.textFont
import org.maplibre.android.style.layers.PropertyFactory.textIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Point
import java.util.UUID

/**
 * Compose wrapper around MapLibre's [MapView].
 *
 * The map is configured once, then every marker/selection/polygon change
 * updates the GeoJSON sources rather than recreating overlays. Below the zoom
 * threshold the screen already passes an empty marker list, so the zoom rule
 * stays in `MapCoordinator`.
 */
@Composable
fun MapLibreMapView(
    modifier: Modifier = Modifier,
    markers: List<MarkerDomain>,
    controller: MapLibreController,
    onMarkerClick: (MarkerDomain) -> Unit,
    onMarkerSelected: (UUID?) -> Unit = {},
    selectedMarkerId: UUID? = null,
    selectedMarkerDotStyle: Boolean = false,
    markersInteractive: Boolean = true,
    gesturesEnabled: Boolean = true,
    isLocationEnabled: Boolean = true,
    initialCenterLat: Double? = null,
    initialCenterLng: Double? = null,
    initialZoom: Double = MapStyle.DEFAULT_ZOOM,
    fallbackCenter: GeoPoint = GeoPoint(
        MapStyle.DEFAULT_CENTER_LAT,
        MapStyle.DEFAULT_CENTER_LNG
    ),
    highlightedArea: PlaceGeometry? = null,
    requestedFocus: MapFocus? = null,
    /** Called for any tap that did not open a marker; used by the point picker. */
    onMapClick: ((GeoPoint) -> Unit)? = null,
    onRequestedFocusHandled: () -> Unit = {},
    /** First start without a saved camera: centre on the last known fix. */
    recenterOnFirstFix: Boolean = false,
    onCameraIdle: (center: GeoPoint, zoom: Double, bounds: MapBounds) -> Unit = { _, _, _ -> },
    trophyColor: Int,
    regularColor: Int,
    trophyIconColor: Int = Color.WHITE
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val currentOnMarkerClick by rememberUpdatedState(onMarkerClick)
    val currentOnMarkerSelected by rememberUpdatedState(onMarkerSelected)
    val currentSelectedMarkerId by rememberUpdatedState(selectedMarkerId)
    val currentMarkers by rememberUpdatedState(markers)
    val currentMarkersInteractive by rememberUpdatedState(markersInteractive)
    val currentOnMapClick by rememberUpdatedState(onMapClick)
    val currentOnCameraIdle by rememberUpdatedState(onCameraIdle)

    val mapView = remember { MapView(context) }
    var loadedStyle by remember { mutableStateOf<Style?>(null) }

    val iconBitmaps = remember(trophyColor, regularColor, trophyIconColor) {
        MarkerIcons.bitmaps(context, trophyColor, regularColor, trophyIconColor)
    }

    DisposableEffect(lifecycleOwner, mapView) {
        var destroyed = false
        mapView.onCreate(null)

        fun destroy() {
            if (destroyed) return
            destroyed = true
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> {
                    mapView.onResume()
                    controller.retryLocation()
                }
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> destroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            mapView.onStart()
        }
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            mapView.onResume()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            controller.detach()
            destroy()
        }
    }

    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            controller.attach(mapView, map)
            map.uiSettings.apply {
                isAttributionEnabled = true
                isLogoEnabled = false
                isCompassEnabled = false
                isRotateGesturesEnabled = false
                isTiltGesturesEnabled = false
                setAllGesturesEnabled(gesturesEnabled)
            }
            map.setMinZoomPreference(3.0)
            map.setMaxZoomPreference(19.0)

            // Listeners are installed before the first camera move: the idle
            // event of the restored/requested camera is what triggers the
            // first viewport load.
            map.addOnCameraIdleListener {
                val camera = map.cameraPosition
                val bounds = controller.currentBounds()
                val target = camera.target
                if (bounds != null && target != null) {
                    currentOnCameraIdle(target.toGeoPoint(), camera.zoom, bounds)
                }
            }

            map.addOnMapClickListener { latLng ->
                val handledByMarker = currentMarkersInteractive && handleMapClick(
                    map = map,
                    point = map.projection.toScreenLocation(latLng),
                    markers = currentMarkers,
                    selectedId = currentSelectedMarkerId,
                    onSelected = { currentOnMarkerSelected(it) },
                    onMarkerClick = { currentOnMarkerClick(it) }
                )
                if (handledByMarker) {
                    true
                } else {
                    currentOnMapClick?.let { click ->
                        click(latLng.toGeoPoint())
                        true
                    } ?: false
                }
            }

            val start = if (initialCenterLat != null && initialCenterLng != null) {
                GeoPoint(initialCenterLat, initialCenterLng)
            } else {
                fallbackCenter
            }
            map.moveCamera(
                CameraUpdateFactory.newLatLngZoom(start.toLatLng(), initialZoom)
            )
            controller.applyPendingCamera()

            map.setStyle(
                Style.Builder().fromUri(MapStyle.STYLE_URL)
            ) { style ->
                loadedStyle = style
                controller.attachLocation(context, style)
                mapView.post {
                    val camera = map.cameraPosition
                    val bounds = controller.currentBounds()
                    val target = camera.target
                    if (bounds != null && target != null) {
                        currentOnCameraIdle(target.toGeoPoint(), camera.zoom, bounds)
                    }
                }
            }
        }
    }

    LaunchedEffect(loadedStyle, markers, selectedMarkerId, selectedMarkerDotStyle, highlightedArea) {
        val style = loadedStyle ?: return@LaunchedEffect
        ensureLayers(style, iconBitmaps, regularColor)
        updateSources(
            style = style,
            markers = markers,
            selectedMarkerId = selectedMarkerId,
            selectedMarkerDotStyle = selectedMarkerDotStyle,
            highlightedArea = highlightedArea
        )
    }

    LaunchedEffect(loadedStyle, isLocationEnabled) {
        val style = loadedStyle ?: return@LaunchedEffect
        controller.attachLocation(context, style)
        controller.setLocationEnabled(isLocationEnabled)
        if (isLocationEnabled && recenterOnFirstFix) {
            val target = controller.lastKnownLocation(context)
            if (target != null) {
                controller.jumpTo(target, MapStyle.LOCATION_ZOOM)
            }
        }
    }

    LaunchedEffect(requestedFocus) {
        val focus = requestedFocus ?: return@LaunchedEffect
        val bounds = focus.bounds
        if (bounds != null) {
            controller.fit(bounds)
        } else {
            controller.animateTo(focus.point, focus.zoom)
        }
        onRequestedFocusHandled()
    }

    AndroidView(
        factory = { parent ->
            (mapView.parent as? ViewGroup)?.removeView(mapView)
            mapView
        },
        modifier = modifier
    )
}

/**
 * Handles a tap in one pass: cluster first, then a report marker, so a cluster
 * that overlaps a marker always expands instead of opening the wrong report.
 */
private fun handleMapClick(
    map: MapLibreMap,
    point: PointF,
    markers: List<MarkerDomain>,
    selectedId: UUID?,
    onSelected: (UUID?) -> Unit,
    onMarkerClick: (MarkerDomain) -> Unit
): Boolean {
    if (map.style == null) return false
    if (expandCluster(map, point, MapStyle.LAYER_PUBLIC_CLUSTERS, MapStyle.SOURCE_PUBLIC)) return true
    if (expandCluster(map, point, MapStyle.LAYER_OWN_CLUSTERS, MapStyle.SOURCE_OWN)) return true

    val feature = map.queryRenderedFeatures(
        point,
        MapStyle.LAYER_SELECTED_MARKER,
        MapStyle.LAYER_OWN_MARKERS,
        MapStyle.LAYER_PUBLIC_MARKERS
    ).firstOrNull() ?: return false
    val id = feature.getStringProperty(MapMarkers.PROP_ID)
        ?.let { runCatching { UUID.fromString(it) }.getOrNull() }
        ?: return false
    val marker = markers.firstOrNull { it.id == id } ?: return false

    onSelected(if (selectedId == id) null else id)
    onMarkerClick(marker)
    return true
}

private fun expandCluster(
    map: MapLibreMap,
    point: PointF,
    layerId: String,
    sourceId: String
): Boolean {
    val cluster = map.queryRenderedFeatures(point, layerId).firstOrNull() ?: return false
    val geometry = cluster.geometry() as? Point ?: return false
    val source = map.style?.getSourceAs<GeoJsonSource>(sourceId) ?: return false
    val currentZoom = map.cameraPosition.zoom
    val expansionZoom = runCatching { source.getClusterExpansionZoom(cluster) }
        .getOrDefault(-1)
        .toDouble()
    val targetZoom = if (expansionZoom > currentZoom) expansionZoom else currentZoom + 2.0
    map.animateCamera(
        CameraUpdateFactory.newLatLngZoom(
            LatLng(geometry.latitude(), geometry.longitude()),
            targetZoom
        ),
        350
    )
    return true
}

private fun ensureLayers(
    style: Style,
    iconBitmaps: Map<String, android.graphics.Bitmap>,
    regularColor: Int
) {
    if (style.getSource(MapStyle.SOURCE_PUBLIC) != null) return

    iconBitmaps.forEach { (name, bitmap) ->
        if (style.getImage(name) == null) style.addImage(name, bitmap)
    }

    MapSearchLayer.ensure(style)

    style.addSource(
        GeoJsonSource(
            MapStyle.SOURCE_PUBLIC,
            MapMarkers.empty(),
            clusterOptions()
        )
    )
    style.addSource(
        GeoJsonSource(
            MapStyle.SOURCE_OWN,
            MapMarkers.empty(),
            clusterOptions()
        )
    )
    style.addSource(
        GeoJsonSource(
            MapStyle.SOURCE_SELECTED,
            MapMarkers.empty()
        )
    )

    style.addLayer(clusterLayer(MapStyle.LAYER_PUBLIC_CLUSTERS, MapStyle.SOURCE_PUBLIC, regularColor))
    style.addLayer(clusterCountLayer(MapStyle.LAYER_PUBLIC_CLUSTER_COUNT, MapStyle.SOURCE_PUBLIC))
    style.addLayer(markerLayer(MapStyle.LAYER_PUBLIC_MARKERS, MapStyle.SOURCE_PUBLIC))
    style.addLayer(clusterLayer(MapStyle.LAYER_OWN_CLUSTERS, MapStyle.SOURCE_OWN, regularColor))
    style.addLayer(clusterCountLayer(MapStyle.LAYER_OWN_CLUSTER_COUNT, MapStyle.SOURCE_OWN))
    style.addLayer(markerLayer(MapStyle.LAYER_OWN_MARKERS, MapStyle.SOURCE_OWN))
    style.addLayer(
        SymbolLayer(MapStyle.LAYER_SELECTED_MARKER, MapStyle.SOURCE_SELECTED).withProperties(
            iconImage(Expression.get(MapMarkers.PROP_ICON)),
            iconSize(1f),
            iconAllowOverlap(true),
            iconIgnorePlacement(true),
            iconAnchor("bottom")
        )
    )
}

private fun clusterOptions(): GeoJsonOptions = GeoJsonOptions()
    .withCluster(true)
    .withClusterRadius(MapStyle.CLUSTER_RADIUS)
    .withClusterMaxZoom(MapStyle.CLUSTER_MAX_ZOOM)

private fun clusterLayer(layerId: String, sourceId: String, color: Int): CircleLayer =
    CircleLayer(layerId, sourceId)
        .withFilter(Expression.has("point_count"))
        .withProperties(
            circleColor(color),
            circleRadius(18f),
            circleStrokeColor(Color.WHITE),
            circleStrokeWidth(2f),
            circleOpacity(0.92f)
        )

private fun clusterCountLayer(layerId: String, sourceId: String): SymbolLayer =
    SymbolLayer(layerId, sourceId)
        .withFilter(Expression.has("point_count"))
        .withProperties(
            textField(Expression.toString(Expression.get("point_count"))),
            textFont(arrayOf("Noto Sans Bold")),
            textSize(12f),
            textColor(Color.WHITE),
            textAllowOverlap(true),
            textIgnorePlacement(true)
        )

private fun markerLayer(layerId: String, sourceId: String): SymbolLayer =
    SymbolLayer(layerId, sourceId)
        .withFilter(
            Expression.all(
                Expression.not(Expression.has("point_count")),
                Expression.neq(Expression.get(MapMarkers.PROP_ID), "")
            )
        )
        .withProperties(
            iconImage(Expression.get(MapMarkers.PROP_ICON)),
            iconSize(1f),
            iconAllowOverlap(true),
            iconIgnorePlacement(true),
            iconAnchor("center")
        )

private fun updateSources(
    style: Style,
    markers: List<MarkerDomain>,
    selectedMarkerId: UUID?,
    selectedMarkerDotStyle: Boolean,
    highlightedArea: PlaceGeometry?
) {
    val publicMarkers = markers.filter { it.isPublic }
    val ownMarkers = markers.filterNot { it.isPublic }

    style.getSourceAs<GeoJsonSource>(MapStyle.SOURCE_PUBLIC)
        ?.setGeoJson(MapMarkers.collection(publicMarkers))
    style.getSourceAs<GeoJsonSource>(MapStyle.SOURCE_OWN)
        ?.setGeoJson(MapMarkers.collection(ownMarkers))

    val selectedMarker = markers.firstOrNull { it.id == selectedMarkerId }
    val selectedShape = if (selectedMarkerDotStyle) MarkerShape.DOT else MarkerShape.DROP
    style.getSourceAs<GeoJsonSource>(MapStyle.SOURCE_SELECTED)
        ?.setGeoJson(MapMarkers.selected(selectedMarker, selectedShape))

    // The selected marker is drawn by its own layer; hide its base copy so it
    // does not turn into a circle under the DOT/DROP icon.
    val selectedKey = selectedMarkerId?.toString().orEmpty()
    listOf(MapStyle.LAYER_PUBLIC_MARKERS, MapStyle.LAYER_OWN_MARKERS).forEach { layerId ->
        (style.getLayer(layerId) as? SymbolLayer)?.setFilter(
            Expression.all(
                Expression.not(Expression.has("point_count")),
                Expression.neq(Expression.get(MapMarkers.PROP_ID), selectedKey)
            )
        )
    }

    (style.getLayer(MapStyle.LAYER_SELECTED_MARKER) as? SymbolLayer)?.withProperties(
        iconImage(Expression.get(MapMarkers.PROP_ICON)),
        iconAnchor(if (selectedMarkerDotStyle) "center" else "bottom")
    )

    MapSearchLayer.update(style, highlightedArea)
}
