package com.example.fishing.ui.components

import android.content.ClipData
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.fishing.R
import com.example.fishing.model.*
import com.example.fishing.ui.map.MapLibreController
import com.example.fishing.ui.map.MapLibreMapView
import com.example.fishing.ui.theme.FishingTheme
import kotlinx.coroutines.launch
import java.util.*
import androidx.compose.ui.text.font.FontWeight

@Composable
fun ReportLocationSection(
    report: FishingReport,
    modifier: Modifier = Modifier,
    onMapClick: () -> Unit = {}
) {
    SectionGroup(
        showDivider = false
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(16.dp))
        ) {
            val inPreview = LocalInspectionMode.current

            if (inPreview) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.map_label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Marker Preview
                    val markerColor = MaterialTheme.colorScheme.primary

                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .background(Color.Black.copy(alpha = 0.2f), shape = RoundedCornerShape(50.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(markerColor, shape = RoundedCornerShape(50.dp))
                                .padding(2.dp)
                                .background(Color.White, shape = RoundedCornerShape(50.dp))
                                .padding(2.dp)
                                .background(markerColor, shape = RoundedCornerShape(50.dp))
                        )
                    }
                }
            } else {
                val markerColorInt = MaterialTheme.colorScheme.primary.toArgb()

                val markerId = remember(report.id) { UUID.randomUUID() }
                val marker = remember(markerId, report.water.latitude, report.water.longitude) {
                    MarkerDomain(
                        id = markerId,
                        name = "",
                        waterName = "",
                        waterLat = report.water.latitude,
                        waterLng = report.water.longitude,
                        type = FishingType.FISHING_LOG,
                        fishingMethod = report.fishingMethod,
                        fishingStartAt = null,
                        isPublic = false
                    )
                }
                MapLibreMapView(
                    modifier = Modifier.fillMaxSize(),
                    markers = listOf(marker),
                    controller = remember { MapLibreController() },
                    onMarkerClick = {},
                    selectedMarkerId = markerId,
                    selectedMarkerDotStyle = true,
                    markersInteractive = false,
                    gesturesEnabled = false,
                    isLocationEnabled = false,
                    initialCenterLat = report.water.latitude,
                    initialCenterLng = report.water.longitude,
                    initialZoom = 15.0,
                    trophyColor = FishingTheme.colors.trophyYellow.toArgb(),
                    regularColor = markerColorInt,
                    trophyIconColor = android.graphics.Color.WHITE
                )

                // Block all touch events on the map
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { }
                )
            }

            // Zoom button
            OverlayIconButton(
                icon = Icons.Default.ZoomOutMap,
                onClick = onMapClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
                contentDescription = stringResource(R.string.open_map)
            )
        }

        // Water info as list item
        val clipboard = LocalClipboard.current
        val scope = rememberCoroutineScope()

        FishingListItem(
            overlineContent = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.water_body),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (report.water.isPaid == report.water.isPaid) {
                        PaidBadge()
                    }
                }
            },
            overlineText = "Водоем",
            title = report.water.waterName.ifBlank { stringResource(R.string.not_specified) },
            leadingIcon = Icons.Default.LocationOn,
            titleStyle = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Medium
            ),
            supportingText = "${"%.5f".format(report.water.latitude)} - ${"%.5f".format(report.water.longitude)}",
            trailingContent = {
                FilledTonalIconButton(
                    onClick = {
                        scope.launch {
                            clipboard.setClipEntry(
                                ClipEntry(
                                    ClipData.newPlainText(
                                        "Coordinates",
                                        "${report.water.latitude}, ${report.water.longitude}"
                                    )
                                )
                            )
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = stringResource(R.string.copy_coordinates)
                    )
                }
            }
        )

    }
}

@Preview(showBackground = true)
@Composable
fun ReportLocationSectionPreview() {
    FishingTheme {
        val sampleReport = FishingReport(
            id = UUID.randomUUID(),
            userId = UUID.randomUUID(),
            type = FishingType.HAUL,
            name = "Тестовый отчет",
            water = Water(
                waterName = "Заславское водохранилище, Дамба",
                latitude = 54.32344,
                longitude = 54.23425,
                isPaid = true
            ),
            photos = listOf(),
            fishingStartAt = java.time.Instant.now().minusSeconds(3600 * 3),
            fishingEndAt = java.time.Instant.now(),
            weight = 0.0,
            fish = listOf(),
            fishingMethod = FishingMethod.SPINNING,
            bait = listOf(),
            comment = "",
            user = User(name = "Иван Иванов", image = "", email = ""),
            fishingFromTheShore = true,
            isPublic = true
        )
        ReportLocationSection(report = sampleReport)
    }
}
