package com.example.fishing.data.geo

import com.example.fishing.model.FishingMethod
import com.example.fishing.model.FishingType
import com.example.fishing.model.MarkerDomain
import java.time.Instant
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MySpotsGroupingTest {

    @Test
    fun `normalized names form one place and take the latest point`() {
        val latest = Instant.parse("2026-06-14T10:00:00Z")
        val older = Instant.parse("2026-05-01T10:00:00Z")
        val newestMarker = marker(
            name = "озеро у деревни новая дукора ",
            lat = 54.0,
            lng = 27.0,
            usedAt = latest
        )
        val olderMarker = marker(
            name = "Озеро у деревни Новая Дукора",
            lat = 54.01,
            lng = 27.01,
            usedAt = older
        )

        val spots = groupMySpots(listOf(newestMarker, olderMarker))

        assertEquals(1, spots.size)
        assertEquals("озеро у деревни новая дукора", spots.single().name)
        assertEquals(54.0, spots.single().point.latitude, 0.0)
        assertEquals(latest, spots.single().lastUsedAt)
        assertEquals(2, spots.single().reportsCount)
    }

    @Test
    fun `unnamed points within two hundred metres are one place`() {
        val spots = groupMySpots(
            listOf(
                marker(name = "", lat = 53.9000, lng = 27.5000),
                marker(name = "", lat = 53.9009, lng = 27.5000)
            )
        )

        assertEquals(1, spots.size)
        assertNull(spots.single().name)
        assertEquals(2, spots.single().reportsCount)
    }

    @Test
    fun `unnamed points five hundred metres apart stay separate`() {
        val spots = groupMySpots(
            listOf(
                marker(name = "", lat = 53.9000, lng = 27.5000),
                marker(name = "", lat = 53.9045, lng = 27.5000)
            )
        )

        assertEquals(2, spots.size)
        assertEquals(2, spots.sumOf { it.reportsCount })
    }

    private fun marker(
        name: String,
        lat: Double,
        lng: Double,
        usedAt: Instant? = null
    ) = MarkerDomain(
        id = UUID.randomUUID(),
        name = "",
        waterName = name,
        waterLat = lat,
        waterLng = lng,
        type = FishingType.FISHING_LOG,
        fishingMethod = FishingMethod.NONE,
        fishingStartAt = usedAt,
        isPublic = false
    )
}
