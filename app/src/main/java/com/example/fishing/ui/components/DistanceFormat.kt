package com.example.fishing.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.fishing.R
import kotlin.math.roundToInt

/** "350 м" or "12 км" for list subtitles and hints. */
@Composable
fun formatDistanceMeters(meters: Int): String =
    if (meters < 1_000) {
        stringResource(R.string.distance_format_m, meters)
    } else {
        stringResource(R.string.distance_format_km, (meters / 1_000.0).roundToInt())
    }
