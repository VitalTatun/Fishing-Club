package com.example.fishing.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaterNameMatcherTest {

    private val base = GeoPoint(53.9, 27.5)

    @Test
    fun `contained name is the same place`() {
        val suggestion = WaterNameMatcher.suggest(
            newPoint = base,
            newName = "озеро Дукора",
            ownSpots = listOf(candidate("Озеро у деревни Новая Дукора", 100))
        )

        assertNotNull(suggestion)
        assertEquals("Озеро у деревни Новая Дукора", suggestion!!.suggestedName)
        assertTrue(suggestion.distanceMeters <= 200)
    }

    @Test
    fun `unrelated names are not suggested`() {
        assertNull(
            WaterNameMatcher.suggest(
                newPoint = base,
                newName = "Дукора",
                ownSpots = listOf(candidate("Докшицы", 100))
            )
        )
    }

    @Test
    fun `equal names need no hint`() {
        assertNull(
            WaterNameMatcher.suggest(
                newPoint = base,
                newName = "  озеро   ДУКОРА ",
                ownSpots = listOf(candidate("Озеро Дукора", 50))
            )
        )
    }

    @Test
    fun `similar name within five hundred metres is suggested`() {
        assertNotNull(
            WaterNameMatcher.suggest(
                newPoint = base,
                newName = "Озеро Лесное",
                ownSpots = listOf(candidate("озеро лесное старое", 400))
            )
        )
    }

    @Test
    fun `similar name two kilometres away is not suggested`() {
        assertNull(
            WaterNameMatcher.suggest(
                newPoint = base,
                newName = "Озеро Лесное",
                ownSpots = listOf(candidate("озеро лесное старое", 2_000))
            )
        )
    }

    @Test
    fun `almost the same point is suggested even with a different name`() {
        assertNotNull(
            WaterNameMatcher.suggest(
                newPoint = base,
                newName = "Котлован",
                ownSpots = listOf(candidate("Озеро Лесное", 40))
            )
        )
    }

    @Test
    fun `empty name suggests a close named spot`() {
        val suggestion = WaterNameMatcher.suggest(
            newPoint = base,
            newName = "",
            ownSpots = listOf(candidate("Озеро у деревни Новая Дукора", 100))
        )

        assertNotNull(suggestion)
        assertTrue(suggestion!!.emptyName)
        assertEquals("Озеро у деревни Новая Дукора", suggestion.suggestedName)
    }

    @Test
    fun `empty name does not reach a spot further than one hundred fifty metres`() {
        assertNull(
            WaterNameMatcher.suggest(
                newPoint = base,
                newName = " ",
                ownSpots = listOf(candidate("Озеро у деревни Новая Дукора", 300))
            )
        )
    }

    @Test
    fun `levenshtein and jaccard catch small differences`() {
        assertEquals(1, WaterNameMatcher.levenshtein("дукора", "дукорa"))
        assertEquals(1.0 / 3.0, WaterNameMatcher.jaccard("озеро дукора", "озеро лесное"), 0.001)
    }

    private fun candidate(name: String, northMeters: Int): WaterNameCandidate {
        val latitude = base.latitude + northMeters / 111_320.0
        return WaterNameCandidate(
            name = name,
            point = GeoPoint(latitude, base.longitude),
            lastUsedAt = null
        )
    }
}
