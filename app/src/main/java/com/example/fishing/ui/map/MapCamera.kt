package com.example.fishing.ui.map

import com.example.fishing.model.GeoPoint
import com.example.fishing.model.MapBounds
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds

internal fun GeoPoint.toLatLng(): LatLng = LatLng(latitude, longitude)

internal fun LatLng.toGeoPoint(): GeoPoint = GeoPoint(latitude, longitude)

internal fun MapBounds.toLatLngBounds(): LatLngBounds =
    LatLngBounds.from(north, east, south, west)

internal fun LatLngBounds.toMapBounds(): MapBounds = MapBounds(
    south = latitudeSouth,
    north = latitudeNorth,
    west = longitudeWest,
    east = longitudeEast
)
