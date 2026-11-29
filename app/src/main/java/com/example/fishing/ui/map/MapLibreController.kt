package com.example.fishing.ui.map

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.example.fishing.model.GeoPoint
import com.example.fishing.model.MapBounds
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.location.LocationComponent
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

/**
 * Bridge between the Compose screen and the imperative MapLibre map.
 *
 * The screen owns camera state in the ViewModel; this controller applies the
 * commands and exposes the current viewport. It survives recomposition and is
 * empty until [attach] runs from `getMapAsync`.
 */
class MapLibreController {

    private var map: MapLibreMap? = null
    private var mapView: MapView? = null
    private var locationComponent: LocationComponent? = null
    private var locationEnabled = false
    private var appContext: Context? = null
    private var currentStyle: Style? = null
    private var pendingCamera: Pair<GeoPoint, Double>? = null
    private var pendingFit: Pair<MapBounds, Int>? = null

    internal fun attach(mapView: MapView, map: MapLibreMap) {
        this.mapView = mapView
        this.map = map
    }

    /** Applies a camera request that arrived before the map was ready. */
    internal fun applyPendingCamera() {
        val map = map ?: return
        pendingCamera?.let { (point, zoom) ->
            pendingCamera = null
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(point.toLatLng(), zoom))
        }
        pendingFit?.let { (bounds, padding) ->
            pendingFit = null
            map.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds.toLatLngBounds(), padding))
        }
    }

    internal fun detach() {
        map = null
        mapView = null
        locationComponent = null
        appContext = null
        currentStyle = null
    }

    internal fun attachLocation(context: Context, style: Style) {
        appContext = context.applicationContext
        currentStyle = style
        activateLocationIfPossible()
    }

    /**
     * Re-checks the permission and activates the location component when it
     * arrives after the style. Safe to call on every resume.
     */
    @SuppressLint("MissingPermission")
    fun retryLocation() {
        activateLocationIfPossible()
        if (locationEnabled) {
            runCatching { locationComponent?.setLocationComponentEnabled(true) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun activateLocationIfPossible() {
        if (locationComponent != null) return
        val context = appContext ?: return
        val style = currentStyle ?: return
        val map = map ?: return
        if (!hasLocationPermission(context)) return
        runCatching {
            val component = map.locationComponent
            component.activateLocationComponent(
                LocationComponentActivationOptions.builder(context, style)
                    .useDefaultLocationEngine(true)
                    .build()
            )
            component.setLocationComponentEnabled(locationEnabled)
            locationComponent = component
        }
    }

    @SuppressLint("MissingPermission")
    fun setLocationEnabled(enabled: Boolean) {
        locationEnabled = enabled
        if (enabled) activateLocationIfPossible()
        runCatching { locationComponent?.setLocationComponentEnabled(enabled) }
        if (!enabled) {
            runCatching { locationComponent?.setCameraMode(CameraMode.NONE) }
        }
    }

    fun animateTo(point: GeoPoint, zoom: Double, durationMillis: Long = 500) {
        val map = map
        if (map == null) {
            pendingFit = null
            pendingCamera = point to zoom
            return
        }
        map.animateCamera(
            CameraUpdateFactory.newLatLngZoom(point.toLatLng(), zoom),
            durationMillis.toInt()
        )
    }

    /** Moves to a saved camera without animation (first frame / restore). */
    fun jumpTo(point: GeoPoint, zoom: Double) {
        val map = map
        if (map == null) {
            pendingFit = null
            pendingCamera = point to zoom
            return
        }
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(point.toLatLng(), zoom))
    }

    /** Fits a water-body extent with a screen padding in physical pixels. */
    fun fit(bounds: MapBounds, paddingPx: Int = 64) {
        val map = map
        if (map == null) {
            pendingCamera = null
            pendingFit = bounds to paddingPx
            return
        }
        map.animateCamera(
            CameraUpdateFactory.newLatLngBounds(bounds.toLatLngBounds(), paddingPx),
            600
        )
    }

    fun currentBounds(): MapBounds? {
        val map = map ?: return null
        val view = mapView ?: return null
        if (view.width <= 0 || view.height <= 0) return null
        return map.projection.visibleRegion.latLngBounds.toMapBounds()
    }

    fun currentZoom(): Double? = map?.cameraPosition?.zoom

    fun currentCenter(): GeoPoint? = map?.cameraPosition?.target?.toGeoPoint()

    /** Centres the camera on the current (or last known) fix. */
    fun recenterOnUserLocation(zoom: Double = MapStyle.LOCATION_ZOOM): Boolean {
        val target = locationComponent?.userLocation
            ?: locationComponent?.lastKnownLocation?.let { LatLng(it.latitude, it.longitude) }
            ?: return false
        map?.animateCamera(CameraUpdateFactory.newLatLngZoom(target, zoom), 500)
        return true
    }

    /** Last known fix without waiting for the location component to warm up. */
    @SuppressLint("MissingPermission")
    fun lastKnownLocation(context: Context): GeoPoint? {
        if (!hasLocationPermission(context)) return null
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        return listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
            .maxByOrNull { it.time }
            ?.let { GeoPoint(it.latitude, it.longitude) }
    }

    private fun hasLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
}
