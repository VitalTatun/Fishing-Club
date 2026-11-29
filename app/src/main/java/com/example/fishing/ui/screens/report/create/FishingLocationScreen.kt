package com.example.fishing.ui.screens.report.create

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.fishing.R
import com.example.fishing.model.FishingMethod
import com.example.fishing.model.FishingType
import com.example.fishing.model.GeoPoint
import com.example.fishing.model.MapFocus
import com.example.fishing.model.MarkerDomain
import com.example.fishing.ui.map.MapLibreController
import com.example.fishing.ui.map.MapLibreMapView
import com.example.fishing.ui.theme.FishingTheme
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FishingLocationScreen(
    onBackClick: () -> Unit,
    onSaveClick: (GeoPoint) -> Unit,
    modifier: Modifier = Modifier,
    initialLocation: GeoPoint? = null,
    onSearchClick: () -> Unit = {},
    searchLocation: GeoPoint? = null,
) {
    val context = LocalContext.current
    val controller = remember { MapLibreController() }

    var selectedLocation by rememberSaveable { mutableStateOf(initialLocation) }

    // Stable id for the single picker pin: it must survive recomposition so the
    // selected layer keeps showing the same feature.
    val pickerMarkerId = remember { UUID.nameUUIDFromBytes("fishing-location-picker".toByteArray()) }

    LaunchedEffect(searchLocation) {
        searchLocation?.let { selectedLocation = it }
    }

    val markers = remember(selectedLocation, pickerMarkerId) {
        selectedLocation?.let { point ->
            listOf(
                MarkerDomain(
                    id = pickerMarkerId,
                    name = "",
                    waterName = "",
                    waterLat = point.latitude,
                    waterLng = point.longitude,
                    // HAUL is used only to pick the trophy (yellow) DROP icon.
                    type = FishingType.HAUL,
                    fishingMethod = FishingMethod.NONE,
                    fishingStartAt = null,
                    isPublic = false
                )
            )
        }.orEmpty()
    }

    val startPoint = selectedLocation ?: initialLocation

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.fishing_place),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onSearchClick) {
                        Icon(Icons.Default.Search, contentDescription = stringResource(R.string.search))
                    }
                    IconButton(
                        onClick = { selectedLocation?.let { onSaveClick(it) } },
                        enabled = selectedLocation != null
                    ) {
                        Icon(Icons.Default.Check, contentDescription = stringResource(R.string.save))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(top = paddingValues.calculateTopPadding())
                .fillMaxSize()
        ) {
            MapLibreMapView(
                modifier = Modifier.fillMaxSize(),
                markers = markers,
                controller = controller,
                onMarkerClick = {},
                selectedMarkerId = if (selectedLocation != null) pickerMarkerId else null,
                selectedMarkerDotStyle = false,
                markersInteractive = false,
                isLocationEnabled = true,
                initialCenterLat = startPoint?.latitude,
                initialCenterLng = startPoint?.longitude,
                initialZoom = 15.0,
                requestedFocus = searchLocation?.let { MapFocus(it, zoom = 15.0) },
                recenterOnFirstFix = startPoint == null && searchLocation == null,
                onMapClick = { selectedLocation = it },
                trophyColor = FishingTheme.colors.trophyYellow.toArgb(),
                regularColor = MaterialTheme.colorScheme.primary.toArgb(),
                trophyIconColor = android.graphics.Color.parseColor("#50250A")
            )

            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 16.dp, end = 16.dp),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(32.dp),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .width(IntrinsicSize.Min)
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val isMarkerSet = selectedLocation != null
                    IconButton(
                        onClick = {
                            selectedLocation?.let { controller.animateTo(it, 15.0) }
                        },
                        enabled = isMarkerSet
                    ) {
                        Icon(
                            imageVector = Icons.Default.Place,
                            contentDescription = null,
                            tint = if (isMarkerSet) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.width(24.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    IconButton(
                        onClick = {
                            if (!controller.recenterOnUserLocation()) {
                                controller.lastKnownLocation(context)?.let { point ->
                                    controller.animateTo(point, 15.0)
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = stringResource(R.string.my_location),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
