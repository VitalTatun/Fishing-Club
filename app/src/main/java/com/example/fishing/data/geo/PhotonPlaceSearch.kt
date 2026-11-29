package com.example.fishing.data.geo

import com.example.fishing.model.GeoPoint
import com.example.fishing.model.MapBounds
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

/**
 * Photon suggestion endpoint. Accepts typos and returns an `extent` for every
 * object, which makes it suitable for the search box; Nominatim is only used
 * as a fallback and for the selected water geometry.
 */
@Singleton
class PhotonPlaceSearch @Inject constructor(
    private val client: HttpClient
) {

    suspend fun suggest(query: String, bias: GeoPoint?, limit: Int = MAX_RESULTS): List<PlaceResult> {
        val response = try {
            client.get(ENDPOINT) {
                parameter("q", query)
                parameter("limit", limit)
                if (bias != null) {
                    parameter("lat", bias.latitude)
                    parameter("lon", bias.longitude)
                    parameter("zoom", BIAS_ZOOM)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw PlaceSearchUnavailableException(e)
        }

        if (response.status.value == 429) {
            throw RateLimitedException(response.retryAfterSeconds())
        }
        if (!response.status.isSuccess()) {
            throw PlaceSearchUnavailableException()
        }

        val payload = try {
            response.body<PhotonResponse>()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw PlaceSearchUnavailableException(e)
        }

        return mapPhotonResponse(payload)
    }

    private companion object {
        const val ENDPOINT = "https://photon.komoot.io/api/"
        const val BIAS_ZOOM = 12
        const val MAX_RESULTS = 10
    }
}

internal fun mapPhotonResponse(payload: PhotonResponse): List<PlaceResult> =
    payload.features.mapNotNull { feature ->
        val properties = feature.properties
        val id = PlaceId.fromOsm(properties.osmType, properties.osmId) ?: return@mapNotNull null
        val point = feature.geometry?.point() ?: return@mapNotNull null
        val kind = photonKind(properties.osmKey, properties.osmValue)
        val name = properties.name
            ?: listOfNotNull(properties.street, properties.housenumber)
                .joinToString(" ")
                .ifBlank { null }
            ?: properties.city
            ?: properties.district
            ?: return@mapNotNull null

        PlaceResult(
            id = id,
            name = name,
            subtitle = photonSubtitle(
                kind = kind,
                osmKey = properties.osmKey,
                osmValue = properties.osmValue,
                state = properties.state,
                county = properties.county,
                country = properties.country
            ),
            point = point,
            bbox = properties.extent?.toBounds(),
            kind = kind
        )
    }

internal fun HttpResponse.retryAfterSeconds(): Long? =
    headers[HttpHeaders.RetryAfter]?.trim()?.toLongOrNull()

private fun PhotonGeometry.point(): GeoPoint? {
    if (type != "Point") return null
    val coordinates = coordinates?.jsonArray ?: return null
    val longitude = coordinates.getOrNull(0)?.jsonPrimitive?.doubleOrNull ?: return null
    val latitude = coordinates.getOrNull(1)?.jsonPrimitive?.doubleOrNull ?: return null
    return GeoPoint(latitude, longitude)
}

private fun List<Double>.toBounds(): MapBounds? {
    if (size != 4) return null
    // Photon extent is [minLon, maxLat, maxLon, minLat].
    val south = this[3]
    val north = this[1]
    val west = this[0]
    val east = this[2]
    if (south >= north || west >= east) return null
    return MapBounds(south = south, north = north, west = west, east = east)
}

@Serializable
internal data class PhotonResponse(
    val features: List<PhotonFeature> = emptyList()
)

@Serializable
internal data class PhotonFeature(
    val geometry: PhotonGeometry? = null,
    val properties: PhotonProperties = PhotonProperties()
)

@Serializable
internal data class PhotonGeometry(
    val type: String? = null,
    val coordinates: JsonArray? = null
)

@Serializable
internal data class PhotonProperties(
    @SerialName("osm_type") val osmType: String? = null,
    @SerialName("osm_id") val osmId: Long? = null,
    @SerialName("osm_key") val osmKey: String? = null,
    @SerialName("osm_value") val osmValue: String? = null,
    val name: String? = null,
    val country: String? = null,
    val state: String? = null,
    val county: String? = null,
    val city: String? = null,
    val district: String? = null,
    val street: String? = null,
    val housenumber: String? = null,
    val type: String? = null,
    val extent: List<Double>? = null
)
