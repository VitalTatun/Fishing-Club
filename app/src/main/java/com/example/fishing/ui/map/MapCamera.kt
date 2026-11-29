package com.example.fishing.ui.map

import com.example.fishing.model.MapBounds
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds

/**
 * Small coordinate pair used by the MapLibre layer.
 *
 * The rest of the app still talks to osmdroid's `GeoPoint` until MAP-02b
 * replaces it with the project's own model. Keeping the conversion at the
 * screen boundary means the MapLibre code never depends on osmdroid.
 */
data class MapLatLng(
    val latitude: Double,
    val longitude: Double
) {
    fun toLatLng(): LatLng = LatLng(latitude, longitude)
}

internal fun LatLng.toMapLatLng(): MapLatLng = MapLatLng(latitude, longitude)

internal fun MapBounds.toLatLngBounds(): LatLngBounds =
    LatLngBounds.from(north, east, south, west)

internal fun LatLngBounds.toMapBounds(): MapBounds = MapBounds(
    south = latitudeSouth,
    north = latitudeNorth,
    west = longitudeWest,
    east = longitudeEast
)
