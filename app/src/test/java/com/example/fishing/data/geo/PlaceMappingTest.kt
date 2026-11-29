package com.example.fishing.data.geo

import com.example.fishing.model.GeoPoint
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceMappingTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `photon water key maps to a water body`() {
        assertEquals(PlaceKind.WATER, photonKind("water", "lake"))
        assertEquals(PlaceKind.WATER, photonKind("natural", "water"))
        assertEquals(PlaceKind.WATER, photonKind("waterway", "river"))
        assertEquals(PlaceKind.SETTLEMENT, photonKind("place", "village"))
        assertEquals(PlaceKind.ADDRESS, photonKind("highway", "residential"))
    }

    @Test
    fun `photon response maps id, point, extent and subtitle`() {
        val payload = json.decodeFromString<PhotonResponse>(
            """
            {"features":[{
              "geometry":{"type":"Point","coordinates":[27.3708,53.9769]},
              "properties":{
                "osm_type":"R","osm_id":28758,"osm_key":"water","osm_value":"reservoir",
                "name":"Заслаўскае вадасховішча","state":"Минская область","country":"Беларусь",
                "extent":[27.3281,54.0031,27.4645,53.9506]
              }
            }]}
            """.trimIndent()
        )

        val result = mapPhotonResponse(payload).single()
        assertEquals("R28758", result.id.value)
        assertEquals(53.9769, result.point.latitude, 0.0)
        assertEquals(27.3708, result.point.longitude, 0.0)
        assertEquals(PlaceKind.WATER, result.kind)
        assertNotNull(result.bbox)
        assertEquals(53.9506, result.bbox!!.south, 0.0)
        assertEquals(54.0031, result.bbox!!.north, 0.0)
        assertTrue(result.subtitle!!.contains("водоём"))
        assertTrue(result.subtitle!!.contains("Минская область"))
    }

    @Test
    fun `nominatim polygon keeps its hole`() {
        val geometry = parseNominatimGeometry(
            json.parseToJsonElement(
                """
                {"type":"Polygon","coordinates":[
                  [[27.0,54.0],[27.1,54.0],[27.1,54.1],[27.0,54.0]],
                  [[27.02,54.02],[27.03,54.02],[27.03,54.03],[27.02,54.02]]
                ]}
                """.trimIndent()
            )
        )

        assertNotNull(geometry)
        assertEquals(1, geometry!!.polygons.size)
        assertEquals(4, geometry.polygons.single().outer.size)
        assertEquals(1, geometry.polygons.single().holes.size)
    }

    @Test
    fun `nominatim multipolygon keeps polygons separate`() {
        val geometry = parseNominatimGeometry(
            json.parseToJsonElement(
                """
                {"type":"MultiPolygon","coordinates":[
                  [[[27.0,54.0],[27.1,54.0],[27.1,54.1],[27.0,54.0]]],
                  [[[28.0,55.0],[28.1,55.0],[28.1,55.1],[28.0,55.0]]]
                ]}
                """.trimIndent()
            )
        )

        assertEquals(2, geometry!!.polygons.size)
    }

    @Test
    fun `nominatim line is a line not a polygon`() {
        val geometry = parseNominatimGeometry(
            json.parseToJsonElement(
                """
                {"type":"LineString","coordinates":[[27.0,54.0],[27.1,54.1]]}
                """.trimIndent()
            )
        )

        assertEquals(1, geometry!!.lines.size)
        assertTrue(geometry.polygons.isEmpty())
    }

    @Test
    fun `nominatim place uses bounding box and city kind`() {
        val result = toPlaceResult(
            com.example.fishing.data.network.NominatimResponse(
                placeId = 1,
                licence = "",
                osmType = "relation",
                osmId = 59195,
                lat = "53.9024716",
                lon = "27.5618225",
                displayName = "Мінск, Беларусь",
                category = "",
                categoryV2 = "place",
                type = "city",
                importance = 0.9,
                boundingBox = listOf("53.79", "53.97", "27.37", "28.08")
            )
        )

        assertEquals("R59195", result!!.id.value)
        assertEquals(PlaceKind.SETTLEMENT, result.kind)
        assertEquals(53.79, result.bbox!!.south, 0.0)
    }
}
