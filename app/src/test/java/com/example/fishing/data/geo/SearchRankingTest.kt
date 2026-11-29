package com.example.fishing.data.geo

import com.example.fishing.model.GeoPoint
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchRankingTest {

    @Test
    fun `settlements rank above water and distance breaks ties`() {
        val water = place("W1", "Заболотье", PlaceKind.WATER, GeoPoint(54.0, 27.0))
        val village = place("N1", "Заболотье", PlaceKind.SETTLEMENT, GeoPoint(54.01, 27.01))

        val ranked = rankPlaces(
            places = listOf(water, village),
            query = "Заболотье",
            bias = GeoPoint(54.01, 27.01)
        )

        assertEquals(PlaceKind.SETTLEMENT, ranked.first().kind)
        assertEquals("N1", ranked.first().id.value)
    }

    @Test
    fun `prefix matches rank above middle matches`() {
        val middle = place("W1", "Озеро Дукора", PlaceKind.WATER, GeoPoint(54.0, 27.0))
        val prefix = place("W2", "Дукора", PlaceKind.WATER, GeoPoint(54.5, 27.5))

        val ranked = rankPlaces(listOf(middle, prefix), query = "Дукора", bias = null)

        assertEquals("W2", ranked.first().id.value)
    }

    @Test
    fun `duplicate place ids are collapsed`() {
        val first = place("R1", "Дукора", PlaceKind.SETTLEMENT, GeoPoint(54.0, 27.0))
        val duplicate = first.copy(name = "Дукора, центр")

        val ranked = rankPlaces(listOf(first, duplicate), query = "Дукора", bias = null)

        assertEquals(1, ranked.size)
    }

    @Test
    fun `distance is measured from the camera bias`() {
        val near = place("W1", "Близко", PlaceKind.WATER, GeoPoint(54.001, 27.001))
        val far = place("W2", "Далеко", PlaceKind.WATER, GeoPoint(54.2, 27.2))

        val ranked = rankPlaces(listOf(far, near), query = "озеро", bias = GeoPoint(54.0, 27.0))

        assertEquals("W1", ranked.first().id.value)
        assertTrue(ranked.first().distanceMeters!! < ranked.last().distanceMeters!!)
    }

    @Test
    fun `my spots use distance then freshness then report count`() {
        val now = Instant.parse("2026-06-14T10:00:00Z")
        val older = Instant.parse("2026-05-01T10:00:00Z")
        val spots = listOf(
            MySpot("дальше", GeoPoint(55.0, 28.0), now, 10),
            MySpot("свежее", GeoPoint(54.0, 27.0), now, 1),
            MySpot("старее", GeoPoint(54.0, 27.0), older, 20)
        )

        val ranked = rankMySpots(spots, query = "", bias = GeoPoint(54.0, 27.0))

        assertEquals(listOf("свежее", "старее", "дальше"), ranked.map { it.name })
    }

    private fun place(
        id: String,
        name: String,
        kind: PlaceKind,
        point: GeoPoint
    ) = PlaceResult(
        id = PlaceId(id),
        name = name,
        subtitle = null,
        point = point,
        bbox = null,
        kind = kind
    )
}
