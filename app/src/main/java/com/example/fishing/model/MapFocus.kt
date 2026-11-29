package com.example.fishing.model

/**
 * One-shot camera request for the map screen.
 *
 * [bounds] wins over [point]: a water body is fitted by its extent, a
 * settlement or address just centres at [zoom]. The request is cleared after
 * the map consumes it.
 */
data class MapFocus(
    val point: GeoPoint,
    val bounds: MapBounds? = null,
    val zoom: Double = 14.0
)
