package com.example.fishing.ui.map

import com.example.fishing.model.FishingType
import com.example.fishing.model.MarkerDomain
import com.example.fishing.ui.components.MarkerShape
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

/**
 * `MarkerDomain` → GeoJSON `Feature`. Properties intentionally stay small:
 * they are read by layer expressions and by click handling.
 */
internal object MapMarkers {
    const val PROP_ID = "id"
    const val PROP_IS_HAUL = "isHaul"
    const val PROP_METHOD = "method"
    const val PROP_NAME = "name"
    const val PROP_ICON = "icon"

    fun feature(marker: MarkerDomain, shape: MarkerShape): Feature =
        Feature.fromGeometry(Point.fromLngLat(marker.waterLng, marker.waterLat)).apply {
            addStringProperty(PROP_ID, marker.id.toString())
            addBooleanProperty(PROP_IS_HAUL, marker.type == FishingType.HAUL)
            addStringProperty(PROP_METHOD, marker.fishingMethod.name)
            addStringProperty(PROP_NAME, marker.waterName)
            addStringProperty(
                PROP_ICON,
                MarkerIcons.imageName(shape, marker.type == FishingType.HAUL, marker.fishingMethod)
            )
        }

    fun collection(markers: List<MarkerDomain>): FeatureCollection =
        FeatureCollection.fromFeatures(markers.map { feature(it, MarkerShape.CIRCLE) })

    fun selected(marker: MarkerDomain?, shape: MarkerShape): FeatureCollection =
        if (marker == null) {
            empty()
        } else {
            FeatureCollection.fromFeature(feature(marker, shape))
        }

    fun empty(): FeatureCollection = FeatureCollection.fromFeatures(emptyList())
}
