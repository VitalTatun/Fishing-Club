package com.example.fishing.model

import java.io.Serializable

/**
 * A geographic point in the project's own model.
 *
 * Replaces `org.osmdroid.util.GeoPoint` everywhere except the two remaining
 * osmdroid-backed screens (they convert at the map boundary). `Serializable`
 * keeps `rememberSaveable` working for the location form without pulling in
 * Parcelize for two doubles.
 */
data class GeoPoint(
    val latitude: Double,
    val longitude: Double
) : Serializable {

    companion object {
        private const val serialVersionUID: Long = 1L
    }
}
