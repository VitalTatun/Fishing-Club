package com.example.fishing.ui.screens.report.create

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fishing.R
import com.example.fishing.model.GeoPoint
import com.example.fishing.ui.components.FishingBadge
import com.example.fishing.ui.map.MapLibreController
import com.example.fishing.ui.map.MapLibreMapView
import com.example.fishing.ui.theme.FishingTheme

@Composable
internal fun WaterSection(
    location: GeoPoint? = null,
    fishingFromShore: Boolean = true,
    isPaidWater: Boolean = false,
) {
    val hasLocation = location != null

    SectionCard(contentPadding = PaddingValues(start = 0.dp, end = 0.dp, bottom = 0.dp)) {



        if (hasLocation) {
            Spacer(Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Badges
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isPaidWater) {
                        FishingBadge(
                            text = stringResource(R.string.paid)
                        )
                    }
                    FishingBadge(
                        text = stringResource(
                            if (fishingFromShore) R.string.fishing_from_shore else R.string.fishing_from_boat
                        )
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        HorizontalDivider(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.outlineVariant
        )
    }
}

@Composable
internal fun MapPreview(
    location: GeoPoint?,
    modifier: Modifier = Modifier
) {
    val isPreview = LocalInspectionMode.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp)
            .clipToBounds()
            .background(Color(0xFFBFE3EA))
    ) {
        if ((location != null) && !isPreview) {
            MapLibreMapView(
                modifier = Modifier.matchParentSize(),
                markers = emptyList(),
                controller = remember { MapLibreController() },
                onMarkerClick = {},
                markersInteractive = false,
                gesturesEnabled = false,
                isLocationEnabled = false,
                initialCenterLat = location.latitude,
                initialCenterLng = location.longitude,
                initialZoom = 15.0,
                trophyColor = FishingTheme.colors.trophyYellow.toArgb(),
                regularColor = MaterialTheme.colorScheme.primary.toArgb()
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFFB8E4EC),
                                Color(0xFFEAF4D0),
                                Color(0xFFCDE8B8)
                            )
                        )
                    )
            )
        }

        Icon(
            imageVector = Icons.Default.Place,
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.Center)
                .size(36.dp),
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

@Preview(showBackground = true, name = "Без данных")
@Composable
private fun WaterSectionEmptyPreview() {
    FishingTheme {
        WaterSection()
    }
}

@Preview(showBackground = true, name = "С данными")
@Composable
private fun WaterSectionWithDataPreview() {
    FishingTheme {
        WaterSection(
            location = GeoPoint(52.0, 105.0),
            fishingFromShore = true,
            isPaidWater = false,
        )
    }
}
