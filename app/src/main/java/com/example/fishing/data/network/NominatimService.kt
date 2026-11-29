package com.example.fishing.data.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.Closeable
import javax.inject.Inject
import javax.inject.Singleton

sealed interface NominatimSearchResult {
    data class Success(val results: List<NominatimResponse>) : NominatimSearchResult
    data class RateLimited(val retryAfterSeconds: Long?) : NominatimSearchResult
    data object Failure : NominatimSearchResult
}

sealed interface NominatimLookupResult {
    data class Success(val result: NominatimResponse?) : NominatimLookupResult
    data class RateLimited(val retryAfterSeconds: Long?) : NominatimLookupResult
    data object Failure : NominatimLookupResult
}

/**
 * Nominatim client with the usage policy baked in: one request per second,
 * no autocomplete (only the selected water body is looked up) and no
 * `polygon_geojson` on the fallback search.
 */
@Singleton
class NominatimService @Inject constructor(
    private val client: HttpClient
) : Closeable {

    private val throttle = Mutex()
    private var lastRequestAtMillis: Long = 0L

    suspend fun search(query: String): NominatimSearchResult = try {
        throttle()
        val response = client.get(SEARCH_ENDPOINT) {
            parameter("q", query)
            parameter("format", "jsonv2")
            parameter("limit", 10)
            parameter("accept-language", "ru")
        }
        when {
            response.status.value == 429 ->
                NominatimSearchResult.RateLimited(response.retryAfterSeconds())
            response.status.isSuccess() ->
                NominatimSearchResult.Success(response.body())
            else -> NominatimSearchResult.Failure
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        NominatimSearchResult.Failure
    }

    suspend fun lookup(osmIds: String): NominatimLookupResult = try {
        throttle()
        val response = client.get(LOOKUP_ENDPOINT) {
            parameter("osm_ids", osmIds)
            parameter("format", "jsonv2")
            parameter("polygon_geojson", 1)
            parameter("polygon_threshold", "0.0001")
            parameter("accept-language", "ru")
        }
        when {
            response.status.value == 429 ->
                NominatimLookupResult.RateLimited(response.retryAfterSeconds())
            response.status.isSuccess() ->
                NominatimLookupResult.Success(response.body<List<NominatimResponse>>().firstOrNull())
            else -> NominatimLookupResult.Failure
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        NominatimLookupResult.Failure
    }

    private suspend fun throttle() {
        throttle.withLock {
            val elapsed = System.currentTimeMillis() - lastRequestAtMillis
            if (elapsed < MIN_INTERVAL_MILLIS) {
                delay(MIN_INTERVAL_MILLIS - elapsed)
            }
            lastRequestAtMillis = System.currentTimeMillis()
        }
    }

    override fun close() {
        client.close()
    }

    private companion object {
        const val SEARCH_ENDPOINT = "https://nominatim.openstreetmap.org/search"
        const val LOOKUP_ENDPOINT = "https://nominatim.openstreetmap.org/lookup"
        const val MIN_INTERVAL_MILLIS = 1_000L
    }
}

internal fun HttpResponse.retryAfterSeconds(): Long? =
    headers[HttpHeaders.RetryAfter]?.trim()?.toLongOrNull()
