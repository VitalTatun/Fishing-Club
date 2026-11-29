package com.example.fishing.data.geo

import com.example.fishing.data.ApplicationScope
import com.example.fishing.model.GeoPoint
import com.example.fishing.model.distanceMeters
import com.example.fishing.model.normalizeWaterName
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@Singleton
class SearchRepository @Inject constructor(
    private val mySpotsSource: MySpotsSource,
    private val placeSearch: PlaceSearch,
    @ApplicationScope scope: CoroutineScope
) {

    /** Own past points, kept live from `report_details`. */
    val mySpots: StateFlow<List<MySpot>> = mySpotsSource.observe()
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun localSpots(query: String, bias: GeoPoint?, limit: Int = MY_SPOTS_LIMIT): List<MySpot> =
        rankMySpots(mySpots.value, query, bias, limit)

    suspend fun searchPlaces(query: String, bias: GeoPoint?): List<PlaceResult> =
        rankPlaces(placeSearch.suggest(query, bias), query, bias)

    suspend fun geometry(id: PlaceId): PlaceGeometry? = placeSearch.geometry(id)

    private companion object {
        const val MY_SPOTS_LIMIT = 5
    }
}

internal fun rankMySpots(
    spots: List<MySpot>,
    query: String,
    bias: GeoPoint?,
    limit: Int = 5
): List<MySpot> {
    val normalizedQuery = normalizeWaterName(query)
    return spots
        .asSequence()
        .filter { spot ->
            normalizedQuery.isEmpty() ||
                spot.name?.let { normalizeWaterName(it).contains(normalizedQuery) } == true
        }
        .map { spot ->
            spot.copy(distanceMeters = bias?.let { distanceMeters(it, spot.point) } ?: 0)
        }
        .sortedWith(
            compareBy<MySpot> { it.distanceMeters }
                .thenByDescending { it.lastUsedAt }
                .thenByDescending { it.reportsCount }
        )
        .take(limit)
        .toList()
}

internal fun rankPlaces(
    places: List<PlaceResult>,
    query: String,
    bias: GeoPoint?,
    limit: Int = 10
): List<PlaceResult> {
    val normalizedQuery = normalizeWaterName(query)
    val withDistance = places
        .distinctBy { it.id }
        .map { place ->
            place.copy(
                distanceMeters = bias?.let { distanceMeters(it, place.point) }
            )
        }
    return withDistance
        .sortedWith(
            compareBy<PlaceResult> { placeKindPriority(it.kind) }
                .thenBy { place ->
                    if (normalizeWaterName(place.name).startsWith(normalizedQuery)) 0 else 1
                }
                .thenBy { it.distanceMeters ?: Int.MAX_VALUE }
        )
        .take(limit)
}

private fun placeKindPriority(kind: PlaceKind): Int = when (kind) {
    PlaceKind.SETTLEMENT -> 0
    PlaceKind.WATER -> 1
    PlaceKind.ADDRESS, PlaceKind.POI -> 2
    PlaceKind.OTHER -> 3
}
