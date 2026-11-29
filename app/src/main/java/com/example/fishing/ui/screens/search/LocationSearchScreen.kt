package com.example.fishing.ui.screens.search

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Water
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.fishing.R
import com.example.fishing.data.geo.MySpot
import com.example.fishing.data.geo.PlaceKind
import com.example.fishing.data.geo.PlaceResult
import com.example.fishing.data.geo.SearchTarget
import com.example.fishing.ui.components.ContentWidths
import com.example.fishing.ui.components.SearchInputField
import com.example.fishing.viewmodel.LocationSearchError
import com.example.fishing.viewmodel.LocationSearchUiState
import kotlin.math.roundToInt

@Composable
fun LocationSearchScreen(
    state: LocationSearchUiState,
    onQueryChange: (String) -> Unit,
    onRetry: () -> Unit,
    onTargetSelected: (SearchTarget) -> Unit,
    onBack: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val density = LocalDensity.current
    val navigationBarBottom = if (WindowInsets.ime.getBottom(density) == 0) {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    } else {
        0.dp
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = ContentWidths.Search)
                        .fillMaxWidth()
                ) {
                    SearchFieldHeader(
                        query = state.query,
                        onQueryChange = onQueryChange,
                        onBack = onBack,
                        focusRequester = focusRequester,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            ) {
                when {
                    !state.hasQuery && state.mySpots.isEmpty() ->
                        EmptySearchPlaceholder(isLoading = false)

                    else -> LazyColumn(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .widthIn(max = ContentWidths.Search)
                            .fillMaxWidth()
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(
                            start = 8.dp,
                            top = 8.dp,
                            end = 8.dp,
                            bottom = 8.dp + navigationBarBottom
                        ),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (state.mySpots.isNotEmpty()) {
                            item(key = "section-my-spots") {
                                SearchSectionHeader(
                                    text = stringResource(R.string.search_my_places)
                                )
                            }
                            items(state.mySpots, key = { "spot:${it.point}:${it.name}" }) { spot ->
                                MySpotItem(
                                    spot = spot,
                                    onClick = { onTargetSelected(SearchTarget.Own(spot)) }
                                )
                            }
                        }

                        if (state.hasQuery) {
                            item(key = "section-results") {
                                SearchSectionHeader(
                                    text = stringResource(R.string.search_results)
                                )
                            }

                            when {
                                state.isSearching -> item(key = "loading") {
                                    SearchLoadingRow()
                                }
                                state.error == LocationSearchError.RATE_LIMITED -> item(key = "rate-limited") {
                                    SearchErrorPlaceholder(
                                        message = stringResource(R.string.search_rate_limited),
                                        onRetry = onRetry
                                    )
                                }
                                state.error == LocationSearchError.NETWORK -> item(key = "error") {
                                    SearchErrorPlaceholder(
                                        message = stringResource(R.string.location_search_error),
                                        onRetry = onRetry
                                    )
                                }
                                state.places.isEmpty() -> item(key = "empty") {
                                    SearchEmptyRow(text = stringResource(R.string.nothing_found))
                                }
                                else -> items(state.places, key = { "place:${it.id.value}" }) { place ->
                                    PlaceItem(
                                        place = place,
                                        onClick = { onTargetSelected(SearchTarget.Found(place)) }
                                    )
                                }
                            }
                        } else {
                            item(key = "hint") {
                                Text(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 20.dp),
                                    text = stringResource(R.string.enter_place_name),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.isResolvingSelection) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { }
            )
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.search_loading_contour),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun SearchSectionHeader(text: String) {
    Text(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun MySpotItem(spot: MySpot, onClick: () -> Unit) {
    val distance = formatDistance(spot.distanceMeters)
    val reports = pluralStringResource(
        R.plurals.search_reports_count,
        spot.reportsCount,
        spot.reportsCount
    )
    val meta = if (spot.distanceMeters > 0) "$distance · $reports" else reports
    SearchResultCard(
        icon = Icons.Default.Place,
        title = spot.name ?: stringResource(R.string.search_untitled_place),
        subtitle = meta,
        onClick = onClick
    )
}

@Composable
private fun PlaceItem(place: PlaceResult, onClick: () -> Unit) {
    val distance = place.distanceMeters?.let { formatDistance(it) }
    val subtitle = listOfNotNull(place.subtitle, distance).joinToString(" · ")
    SearchResultCard(
        icon = place.kind.icon(),
        title = place.name,
        subtitle = subtitle,
        onClick = onClick
    )
}

@Composable
private fun SearchResultCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchLoadingRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(modifier = Modifier.size(32.dp))
    }
}

@Composable
private fun SearchEmptyRow(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SearchErrorPlaceholder(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onRetry) {
            Text(stringResource(R.string.retry))
        }
    }
}

@Composable
private fun EmptySearchPlaceholder(isLoading: Boolean = false) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier.padding(top = 120.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(48.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Text(
                    text = stringResource(R.string.search_places),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.enter_place_name),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SearchFieldHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    focusRequester: FocusRequester,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        SearchInputField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = stringResource(R.string.search_placeholder),
            modifier = Modifier.fillMaxWidth(),
            focusRequester = focusRequester,
            leadingContent = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                    )
                }
            },
            trailingContent = {
                AnimatedVisibility(
                    visible = query.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.clear),
                        )
                    }
                }
            },
        )
    }
}

@Composable
private fun formatDistance(meters: Int): String =
    if (meters < 1_000) {
        stringResource(R.string.distance_format_m, meters)
    } else {
        stringResource(R.string.distance_format_km, (meters / 1_000.0).roundToInt())
    }

private fun PlaceKind.icon(): ImageVector = when (this) {
    PlaceKind.SETTLEMENT -> Icons.Default.LocationCity
    PlaceKind.WATER -> Icons.Default.Water
    PlaceKind.ADDRESS -> Icons.Default.Home
    PlaceKind.POI, PlaceKind.OTHER -> Icons.Default.Place
}
