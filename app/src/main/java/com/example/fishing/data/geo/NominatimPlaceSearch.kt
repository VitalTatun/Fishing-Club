package com.example.fishing.data.geo

import com.example.fishing.data.network.NominatimLookupResult
import com.example.fishing.data.network.NominatimResponse
import com.example.fishing.data.network.NominatimSearchResult
import com.example.fishing.data.network.NominatimService
import com.example.fishing.data.network.resolvedCategory
import com.example.fishing.model.GeoPoint
import com.example.fishing.model.MapBounds
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Nominatim use is limited to two jobs: a fallback suggestion when Photon is
 * down, and the geometry of the selected water body.
 */
@Singleton
class NominatimPlaceSearch @Inject constructor(
    private val service: NominatimService
) {

    suspend fun suggest(query: String): List<PlaceResult> =
        when (val result = service.search(query)) {
            is NominatimSearchResult.Success -> result.results.mapNotNull(::toPlaceResult)
            is NominatimSearchResult.RateLimited -> throw RateLimitedException(result.retryAfterSeconds)
            NominatimSearchResult.Failure -> throw PlaceSearchUnavailableException()
        }

    suspend fun geometry(id: PlaceId): PlaceGeometry? =
        when (val result = service.lookup(id.value)) {
            is NominatimLookupResult.Success -> parseNominatimGeometry(result.result?.geojson)
            is NominatimLookupResult.RateLimited -> throw RateLimitedException(result.retryAfterSeconds)
            NominatimLookupResult.Failure -> throw PlaceSearchUnavailableException()
        }
}

internal fun toPlaceResult(response: NominatimResponse): PlaceResult? {
    val id = PlaceId.fromOsm(response.osmType, response.osmId) ?: return null
    val latitude = response.lat.toDoubleOrNull() ?: return null
    val longitude = response.lon.toDoubleOrNull() ?: return null
    val kind = nominatimKind(response.resolvedCategory, response.type)
    return PlaceResult(
        id = id,
        name = response.displayName.substringBefore(',').trim().ifBlank { response.displayName },
        subtitle = nominatimSubtitle(kind, response.resolvedCategory, response.type, response.displayName),
        point = GeoPoint(latitude, longitude),
        bbox = response.boundingBox.toBounds(),
        kind = kind
    )
}

internal fun parseNominatimGeometry(geojson: JsonElement?): PlaceGeometry? {
    val obj = geojson?.jsonObject ?: return null
    val type = obj["type"]?.jsonPrimitive?.contentOrNull ?: return null
    val coordinates = obj["coordinates"]?.jsonArray ?: return null
    return when (type) {
        "Polygon" -> {
            val polygon = coordinates.toPolygon()
            if (polygon == null) null else PlaceGeometry(polygons = listOf(polygon))
        }
        "MultiPolygon" -> {
            val polygons = coordinates.mapNotNull { it.jsonArray.toPolygon() }
            if (polygons.isEmpty()) null else PlaceGeometry(polygons = polygons)
        }
        "LineString" -> {
            val line = coordinates.toLine()
            if (line == null) null else PlaceGeometry(lines = listOf(line))
        }
        "MultiLineString" -> {
            val lines = coordinates.mapNotNull { it.jsonArray.toLine() }
            if (lines.isEmpty()) null else PlaceGeometry(lines = lines)
        }
        else -> null
    }
}

private fun List<String>?.toBounds(): MapBounds? {
    if (this == null || size != 4) return null
    // Nominatim boundingbox is [south, north, west, east].
    val south = getOrNull(0)?.toDoubleOrNull() ?: return null
    val north = getOrNull(1)?.toDoubleOrNull() ?: return null
    val west = getOrNull(2)?.toDoubleOrNull() ?: return null
    val east = getOrNull(3)?.toDoubleOrNull() ?: return null
    if (south >= north || west >= east) return null
    return MapBounds(south = south, north = north, west = west, east = east)
}

private fun JsonArray.toPolygon(): GeoPolygon? {
    val rings = mapNotNull { it.jsonArray.toLine() }
    val outer = rings.firstOrNull() ?: return null
    if (outer.size < 3) return null
    return GeoPolygon(outer = outer, holes = rings.drop(1))
}

private fun JsonArray.toLine(): List<GeoPoint>? {
    if (size < 2 && size != 2) return null
    val points = mapNotNull { element ->
        val values = element.jsonArray
        val longitude = values.getOrNull(0)?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
        val latitude = values.getOrNull(1)?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
        GeoPoint(latitude, longitude)
    }
    return points.takeIf { it.size >= 2 }
}
