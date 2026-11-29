package com.example.fishing.data.geo

import com.example.fishing.model.GeoPoint
import com.example.fishing.model.MapBounds
import java.time.Instant

/**
 * Stable OSM identity: `"W12345"`, `"N..."` or `"R..."`.
 *
 * The prefix is exactly what Nominatim `/lookup` expects in `osm_ids`.
 */
@JvmInline
value class PlaceId(val value: String) {

    val osmType: String
        get() = value.take(1)

    companion object {
        fun fromOsm(osmType: String?, osmId: Long?): PlaceId? {
            if (osmId == null) return null
            val prefix = when (osmType?.lowercase()) {
                "n", "node" -> "N"
                "w", "way" -> "W"
                "r", "relation" -> "R"
                else -> return null
            }
            return PlaceId("$prefix$osmId")
        }
    }
}

enum class PlaceKind { SETTLEMENT, WATER, ADDRESS, POI, OTHER }

data class PlaceResult(
    val id: PlaceId,
    val name: String,
    val subtitle: String?,
    val point: GeoPoint,
    val bbox: MapBounds?,
    val kind: PlaceKind,
    val distanceMeters: Int? = null
)

/** One polygon with its outer ring and holes. */
data class GeoPolygon(
    val outer: List<GeoPoint>,
    val holes: List<List<GeoPoint>> = emptyList()
)

/**
 * Geometry of the selected water body. A MultiPolygon keeps its polygons
 * separate so holes and multiple parts are drawn correctly.
 */
data class PlaceGeometry(
    val polygons: List<GeoPolygon> = emptyList(),
    val lines: List<List<GeoPoint>> = emptyList()
) {
    val isEmpty: Boolean get() = polygons.isEmpty() && lines.isEmpty()
}

data class MySpot(
    /** `null` when the underlying report has no water name. */
    val name: String?,
    val point: GeoPoint,
    val lastUsedAt: Instant?,
    val reportsCount: Int,
    val distanceMeters: Int = 0
)

data class SearchResults(
    val mySpots: List<MySpot>,
    val places: List<PlaceResult>
)

/** What to do with a selection: set a point or only move the camera. */
sealed interface SearchTarget {
    /** A past spot of the user: sets the coordinate and the saved name. */
    data class Own(val spot: MySpot) : SearchTarget

    /** A geocoder result: moves the camera; a water body also loads geometry. */
    data class Found(val place: PlaceResult) : SearchTarget
}

/** Resolved selection delivered to the navigation layer. */
data class SearchSelection(
    val point: GeoPoint,
    /** Only set for [SearchTarget.Own]; geocoder results never fill the name. */
    val name: String?,
    val geometry: PlaceGeometry?,
    val bbox: MapBounds?
)
