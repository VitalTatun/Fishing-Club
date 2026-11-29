package com.example.fishing.ui.map

import com.example.fishing.model.FishingMethod
import com.example.fishing.model.FishingType
import com.example.fishing.model.MarkerDomain
import com.example.fishing.ui.components.MarkerShape
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.maplibre.geojson.Point

class MapMarkersTest {

    @Test
    fun `marker becomes a feature with the properties used by layers`() {
        val id = UUID.randomUUID()
        val marker = marker(id = id, type = FishingType.HAUL, method = FishingMethod.SPINNING)

        val feature = MapMarkers.feature(marker, MarkerShape.CIRCLE)

        assertEquals(id.toString(), feature.getStringProperty(MapMarkers.PROP_ID))
        assertEquals(true, feature.getBooleanProperty(MapMarkers.PROP_IS_HAUL))
        assertEquals("SPINNING", feature.getStringProperty(MapMarkers.PROP_METHOD))
        assertEquals(
            "marker_circle_haul_spinning",
            feature.getStringProperty(MapMarkers.PROP_ICON)
        )
        val point = feature.geometry() as Point
        assertEquals(27.5, point.longitude(), 0.0)
        assertEquals(53.9, point.latitude(), 0.0)
    }

    @Test
    fun `regular marker uses the regular icon`() {
        val feature = MapMarkers.feature(
            marker(type = FishingType.FISHING_LOG, method = FishingMethod.NONE),
            MarkerShape.CIRCLE
        )

        assertEquals(false, feature.getBooleanProperty(MapMarkers.PROP_IS_HAUL))
        assertEquals(
            "marker_circle_regular_none",
            feature.getStringProperty(MapMarkers.PROP_ICON)
        )
    }

    @Test
    fun `selected collection is empty without a marker`() {
        val collection = MapMarkers.selected(null, MarkerShape.DOT)

        assertTrue(collection.features().orEmpty().isEmpty())
    }

    @Test
    fun `selected marker uses the requested shape`() {
        val collection = MapMarkers.selected(
            marker(type = FishingType.HAUL, method = FishingMethod.NONE),
            MarkerShape.DOT
        )

        assertEquals(
            "marker_dot_haul_none",
            collection.features().orEmpty().single().getStringProperty(MapMarkers.PROP_ICON)
        )
    }

    @Test
    fun `collection keeps every marker`() {
        val collection = MapMarkers.collection(
            listOf(marker(), marker(type = FishingType.HAUL))
        )

        assertEquals(2, collection.features().orEmpty().size)
    }

    private fun marker(
        id: UUID = UUID.randomUUID(),
        type: FishingType = FishingType.FISHING_LOG,
        method: FishingMethod = FishingMethod.BOBBER
    ) = MarkerDomain(
        id = id,
        name = "reporter",
        waterName = "Test water",
        waterLat = 53.9,
        waterLng = 27.5,
        type = type,
        fishingMethod = method,
        fishingStartAt = null,
        isPublic = true
    )
}
