package com.example.fishing.data.geo

import com.example.fishing.data.AuthRepository
import com.example.fishing.data.FishingRepository
import com.example.fishing.model.AuthState
import com.example.fishing.model.GeoPoint
import com.example.fishing.model.MarkerDomain
import com.example.fishing.model.distanceMeters
import com.example.fishing.model.normalizeWaterName
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Past points of the user derived from `report_details`; no network needed. */
interface MySpotsSource {
    fun observe(): Flow<List<MySpot>>
}

@Singleton
class DefaultMySpotsSource @Inject constructor(
    private val authRepository: AuthRepository,
    private val fishingRepository: FishingRepository
) : MySpotsSource {

    override fun observe(): Flow<List<MySpot>> =
        authRepository.authState
            .map { state -> (state as? AuthState.Authenticated)?.user?.id }
            .distinctUntilChanged()
            .flatMapLatest { userId ->
                if (userId == null) {
                    flowOf(emptyList())
                } else {
                    fishingRepository.observeOwnMapMarkers(userId).map(::groupMySpots)
                }
            }
}

/**
 * Groups own reports into places:
 *
 * - named rows by normalized water name (the same lake written differently is
 *   one place);
 * - unnamed rows by proximity (~200 m), because there is nothing to group by.
 *
 * The coordinate and the display name come from the most recent report in the
 * group, [MySpot.reportsCount] counts all rows.
 */
internal fun groupMySpots(markers: List<MarkerDomain>): List<MySpot> {
    data class Group(
        val name: String?,
        var point: GeoPoint,
        var latestUsed: Instant?,
        var latestRank: Instant?,
        var reports: Int
    )

    val named = LinkedHashMap<String, Group>()
    val unnamed = mutableListOf<Group>()

    markers.forEach { marker ->
        val rawName = marker.waterName.trim()
        val normalized = normalizeWaterName(rawName)
        val point = GeoPoint(marker.waterLat, marker.waterLng)
        val existing = if (normalized.isNotEmpty()) {
            named.getOrPut(normalized) {
                Group(
                    name = rawName,
                    point = point,
                    latestUsed = marker.fishingStartAt,
                    latestRank = marker.fishingStartAt,
                    reports = 0
                )
            }
        } else {
            unnamed.firstOrNull { group -> distanceMeters(group.point, point) <= ANONYMOUS_RADIUS_METERS }
                ?: Group(
                    name = null,
                    point = point,
                    latestUsed = marker.fishingStartAt,
                    latestRank = marker.fishingStartAt,
                    reports = 0
                ).also { unnamed.add(it) }
        }

        existing.reports += 1
        val used = marker.fishingStartAt
        if (used != null) {
            val rank = existing.latestRank
            if (rank == null || used.isAfter(rank)) {
                existing.latestRank = used
                existing.latestUsed = used
                existing.point = point
            }
        }
    }

    return (named.values + unnamed).map { group ->
        MySpot(
            name = group.name,
            point = group.point,
            lastUsedAt = group.latestUsed,
            reportsCount = group.reports
        )
    }
}

private const val ANONYMOUS_RADIUS_METERS = 200
