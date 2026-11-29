package com.example.fishing.data.geo

import com.example.fishing.model.GeoPoint
import com.example.fishing.model.distanceMeters
import com.example.fishing.model.normalizeWaterName
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.round
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Photon first, Nominatim search as a single fallback. Results are cached in
 * memory; geometry for a selected water body is cached for the session.
 */
@Singleton
class DefaultPlaceSearch @Inject constructor(
    private val photon: PhotonPlaceSearch,
    private val nominatim: NominatimPlaceSearch
) : PlaceSearch {

    private data class Cached(
        val results: List<PlaceResult>,
        val storedAtMillis: Long
    )

    private val mutex = Mutex()
    private val searchCache = LinkedHashMap<String, Cached>()
    private val geometryCache = LinkedHashMap<PlaceId, PlaceGeometry>()

    override suspend fun suggest(query: String, bias: GeoPoint?): List<PlaceResult> =
        mutex.withLock {
            val key = cacheKey(query, bias)
            val now = System.currentTimeMillis()
            searchCache[key]?.takeIf { now - it.storedAtMillis <= CACHE_TTL_MILLIS }
                ?.let { return@withLock it.results }

            val results = try {
                val photonResults = photon.suggest(query, bias)
                val relevant = photonResults.filterByLocalRelevance(bias)
                // Photon indexes local names only, so a Russian query for a
                // Belarusian water often returns a distant namesake or a POI.
                // Fall back to Nominatim when nothing local and meaningful
                // (settlement/water) was found; the shared throttle keeps this
                // at one request per second.
                if (shouldFallback(relevant, bias)) {
                    val fallback = nominatim.suggest(query)
                    fallback.filterByLocalRelevance(bias).ifEmpty { fallback }
                } else {
                    photonResults
                }
            } catch (e: RateLimitedException) {
                throw e
            } catch (e: PlaceSearchUnavailableException) {
                nominatim.suggest(query)
            }

            searchCache.remove(key)
            searchCache[key] = Cached(results, now)
            prune()
            results
        }

    override suspend fun geometry(id: PlaceId): PlaceGeometry? = mutex.withLock {
        geometryCache[id]?.let { return@withLock it }
        nominatim.geometry(id)?.also { geometry ->
            geometryCache[id] = geometry
            while (geometryCache.size > MAX_GEOMETRY_ENTRIES) {
                geometryCache.remove(geometryCache.keys.first())
            }
        }
    }

    private fun List<PlaceResult>.filterByLocalRelevance(bias: GeoPoint?): List<PlaceResult> =
        if (bias == null) this else filter { distanceMeters(bias, it.point) <= LOCAL_RADIUS_METERS }

    private fun shouldFallback(relevant: List<PlaceResult>, bias: GeoPoint?): Boolean =
        relevant.isEmpty() ||
            (bias != null && relevant.none { it.kind == PlaceKind.SETTLEMENT || it.kind == PlaceKind.WATER })

    private fun prune() {
        while (searchCache.size > MAX_SEARCH_ENTRIES) {
            searchCache.remove(searchCache.keys.first())
        }
    }

    private fun cacheKey(query: String, bias: GeoPoint?): String {
        val normalized = normalizeWaterName(query)
        val lat = bias?.latitude?.let { round(it * 100) / 100 }
        val lon = bias?.longitude?.let { round(it * 100) / 100 }
        return "$normalized|$lat|$lon"
    }

    private companion object {
        const val CACHE_TTL_MILLIS = 10 * 60 * 1_000L
        const val MAX_SEARCH_ENTRIES = 40
        const val MAX_GEOMETRY_ENTRIES = 50
        const val LOCAL_RADIUS_METERS = 200_000
    }
}
