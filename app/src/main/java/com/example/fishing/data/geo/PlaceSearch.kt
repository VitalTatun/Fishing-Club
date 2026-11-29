package com.example.fishing.data.geo

import com.example.fishing.model.GeoPoint

interface PlaceSearch {
    suspend fun suggest(query: String, bias: GeoPoint? = null): List<PlaceResult>

    /** Only called for [PlaceKind.WATER] when the user selects a result. */
    suspend fun geometry(id: PlaceId): PlaceGeometry?
}

/** The provider asked us to slow down; [retryAfterSeconds] is optional. */
class RateLimitedException(
    val retryAfterSeconds: Long? = null
) : Exception("Place search is rate limited")

/** Provider is down or returned an unusable payload. */
class PlaceSearchUnavailableException(cause: Throwable? = null) :
    Exception("Place search is unavailable", cause)
