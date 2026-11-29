package com.example.fishing.model

import java.time.Instant

/**
 * "This is the same place?" hint shown before saving a report.
 *
 * The rule is deliberately conservative: a hint is shown only for a nearby own
 * point whose name is equal (no hint), contains the other name, is similar
 * enough, or is physically almost the same point. Nothing is renamed
 * automatically; the UI asks the user.
 */
data class WaterNameCandidate(
    val name: String,
    val point: GeoPoint,
    val lastUsedAt: Instant?
)

data class WaterNameSuggestion(
    val suggestedName: String,
    val distanceMeters: Int,
    val lastUsedAt: Instant?,
    /** True when the entered name was empty and only the point is close. */
    val emptyName: Boolean
)

object WaterNameMatcher {

    const val SEARCH_RADIUS_METERS = 500
    const val EMPTY_NAME_RADIUS_METERS = 150
    const val SAME_POINT_METERS = 50
    private const val LEVENSHTEIN_MAX = 3
    private const val LEVENSHTEIN_MIN_LENGTH = 7
    private const val JACCARD_MIN = 0.6

    fun suggest(
        newPoint: GeoPoint,
        newName: String,
        ownSpots: List<WaterNameCandidate>
    ): WaterNameSuggestion? {
        val named = ownSpots.filter { it.name.isNotBlank() }
        val normalizedNew = normalizeWaterName(newName)

        if (normalizedNew.isEmpty()) {
            return named
                .map { spot -> spot to distanceMeters(newPoint, spot.point) }
                .filter { (_, distance) -> distance <= EMPTY_NAME_RADIUS_METERS }
                .minByOrNull { (_, distance) -> distance }
                ?.let { (spot, distance) ->
                    WaterNameSuggestion(
                        suggestedName = spot.name,
                        distanceMeters = distance,
                        lastUsedAt = spot.lastUsedAt,
                        emptyName = true
                    )
                }
        }

        return named
            .mapNotNull { spot ->
                val normalizedExisting = normalizeWaterName(spot.name)
                if (normalizedExisting == normalizedNew) return@mapNotNull null

                val distance = distanceMeters(newPoint, spot.point)
                if (distance > SEARCH_RADIUS_METERS) return@mapNotNull null

                val similar = normalizedExisting.contains(normalizedNew) ||
                    normalizedNew.contains(normalizedExisting) ||
                    tokensSubset(normalizedExisting, normalizedNew) ||
                    tokensSubset(normalizedNew, normalizedExisting) ||
                    (normalizedExisting.length >= LEVENSHTEIN_MIN_LENGTH &&
                        normalizedNew.length >= LEVENSHTEIN_MIN_LENGTH &&
                        levenshtein(normalizedExisting, normalizedNew) <= LEVENSHTEIN_MAX) ||
                    jaccard(normalizedExisting, normalizedNew) >= JACCARD_MIN ||
                    distance <= SAME_POINT_METERS

                if (similar) spot to distance else null
            }
            .minByOrNull { (_, distance) -> distance }
            ?.let { (spot, distance) ->
                WaterNameSuggestion(
                    suggestedName = spot.name,
                    distanceMeters = distance,
                    lastUsedAt = spot.lastUsedAt,
                    emptyName = false
                )
            }
    }

    internal fun levenshtein(first: String, second: String): Int {
        if (first == second) return 0
        if (first.isEmpty()) return second.length
        if (second.isEmpty()) return first.length

        var previous = IntArray(second.length + 1) { it }
        var current = IntArray(second.length + 1)

        first.forEachIndexed { i, firstChar ->
            current[0] = i + 1
            second.forEachIndexed { j, secondChar ->
                val cost = if (firstChar == secondChar) 0 else 1
                current[j + 1] = minOf(
                    current[j] + 1,
                    previous[j + 1] + 1,
                    previous[j] + cost
                )
            }
            val swap = previous
            previous = current
            current = swap
        }
        return previous[second.length]
    }

    private fun tokensSubset(first: String, second: String): Boolean {
        val left = first.split(' ').filter { it.isNotEmpty() }.toSet()
        val right = second.split(' ').filter { it.isNotEmpty() }.toSet()
        return left.isNotEmpty() && left.all { it in right }
    }

    internal fun jaccard(first: String, second: String): Double {
        val left = first.split(' ').filter { it.isNotEmpty() }.toSet()
        val right = second.split(' ').filter { it.isNotEmpty() }.toSet()
        if (left.isEmpty() || right.isEmpty()) return 0.0
        val intersection = left.intersect(right).size
        val union = left.union(right).size
        return intersection.toDouble() / union
    }
}
