package com.example.fishing.ui.map

import com.example.fishing.data.geo.GeoPolygon
import com.example.fishing.data.geo.PlaceGeometry
import com.example.fishing.model.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Polygon

class MapSearchLayerTest {

    @Test
    fun `polygon with a hole becomes one feature with an inner ring`() {
        val geometry = PlaceGeometry(
            polygons = listOf(
                GeoPolygon(
                    outer = ring(53.9, 27.5, 0.1),
                    holes = listOf(ring(53.93, 27.53, 0.01))
                )
            )
        )

        val features = MapSearchLayer.features(geometry)

        assertEquals(1, features.size)
        val polygon = features.single().geometry() as Polygon
        assertEquals(5, polygon.coordinates().first().size)
        assertEquals(1, polygon.coordinates().drop(1).size)
    }

    @Test
    fun `multipolygon keeps every part as a separate feature`() {
        val geometry = PlaceGeometry(
            polygons = listOf(
                GeoPolygon(ring(53.9, 27.5, 0.1)),
                GeoPolygon(ring(54.5, 28.5, 0.1))
            )
        )

        assertEquals(2, MapSearchLayer.features(geometry).size)
    }

    @Test
    fun `line geometry is drawn as a line`() {
        val geometry = PlaceGeometry(
            lines = listOf(
                listOf(GeoPoint(53.9, 27.5), GeoPoint(53.95, 27.55), GeoPoint(54.0, 27.6))
            )
        )

        val feature = MapSearchLayer.features(geometry).single()
        assertTrue(feature.geometry() is LineString)
    }

    @Test
    fun `empty geometry produces no features`() {
        assertTrue(MapSearchLayer.features(null).isEmpty())
        assertTrue(MapSearchLayer.features(PlaceGeometry()).isEmpty())
    }

    private fun ring(lat: Double, lng: Double, size: Double): List<GeoPoint> = listOf(
        GeoPoint(lat, lng),
        GeoPoint(lat, lng + size),
        GeoPoint(lat + size, lng + size),
        GeoPoint(lat + size, lng),
        GeoPoint(lat, lng)
    )
}
