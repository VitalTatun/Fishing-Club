package com.example.fishing.model

import java.io.Serializable

/**
 * A geographic point in the project's own model.
 *
 * Single coordinate type for the model, ViewModels, navigation, saved state and
 * the MapLibre layer. `Serializable` keeps `rememberSaveable` working for the
 * location form without pulling in Parcelize for two doubles.
 */
data class GeoPoint(
    val latitude: Double,
    val longitude: Double
) : Serializable {

    companion object {
        private const val serialVersionUID: Long = 1L
    }
}
