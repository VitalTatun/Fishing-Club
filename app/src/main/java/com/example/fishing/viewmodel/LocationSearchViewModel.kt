package com.example.fishing.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.fishing.data.geo.MySpot
import com.example.fishing.data.geo.PlaceKind
import com.example.fishing.data.geo.PlaceResult
import com.example.fishing.data.geo.RateLimitedException
import com.example.fishing.data.geo.SearchRepository
import com.example.fishing.data.geo.SearchSelection
import com.example.fishing.data.geo.SearchTarget
import com.example.fishing.model.GeoPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.max
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LocationSearchError { NETWORK, RATE_LIMITED }

data class LocationSearchUiState(
    val query: String = "",
    val mySpots: List<MySpot> = emptyList(),
    val places: List<PlaceResult> = emptyList(),
    val isSearching: Boolean = false,
    val isResolvingSelection: Boolean = false,
    val error: LocationSearchError? = null,
    val retryAfterSeconds: Long? = null
) {
    val hasQuery: Boolean get() = query.trim().length >= MIN_QUERY_LENGTH

    val showEmptyResult: Boolean
        get() = hasQuery && !isSearching && error == null && places.isEmpty()

    companion object {
        const val MIN_QUERY_LENGTH = 2
    }
}

@HiltViewModel
class LocationSearchViewModel @Inject constructor(
    private val repository: SearchRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val restoredQuery = savedStateHandle[QUERY_KEY] ?: ""
    private val _uiState = MutableStateFlow(LocationSearchUiState(query = restoredQuery))
    val uiState = _uiState.asStateFlow()

    private val _selections = MutableSharedFlow<SearchSelection>(extraBufferCapacity = 1)
    val selections: SharedFlow<SearchSelection> = _selections.asSharedFlow()

    private var searchJob: Job? = null
    private var bias: GeoPoint? = null
    private var cooldownUntilMillis: Long = 0L

    init {
        viewModelScope.launch {
            repository.mySpots.collect { refreshLocalSpots() }
        }
        if (restoredQuery.trim().length >= LocationSearchUiState.MIN_QUERY_LENGTH) {
            scheduleSearch(restoredQuery)
        }
    }

    /** Camera centre passed from the map or the report form. */
    fun setBias(point: GeoPoint?) {
        if (point == bias) return
        bias = point
        refreshLocalSpots()
        if (_uiState.value.query.trim().length >= LocationSearchUiState.MIN_QUERY_LENGTH) {
            scheduleSearch(_uiState.value.query)
        }
    }

    fun onQueryChanged(query: String) {
        savedStateHandle[QUERY_KEY] = query
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                query = query,
                places = emptyList(),
                isSearching = false,
                error = null,
                retryAfterSeconds = null
            )
        }
        refreshLocalSpots()

        if (query.trim().length < LocationSearchUiState.MIN_QUERY_LENGTH) return
        scheduleSearch(query)
    }

    fun retry() {
        val query = _uiState.value.query
        if (query.trim().length < LocationSearchUiState.MIN_QUERY_LENGTH) return
        scheduleSearch(query)
    }

    fun onTargetSelected(target: SearchTarget) {
        when (target) {
            is SearchTarget.Own -> {
                viewModelScope.launch {
                    _selections.emit(
                        SearchSelection(
                            point = target.spot.point,
                            name = target.spot.name,
                            geometry = null,
                            bbox = null
                        )
                    )
                }
            }

            is SearchTarget.Found -> {
                if (target.place.kind != PlaceKind.WATER) {
                    viewModelScope.launch {
                        _selections.emit(
                            SearchSelection(
                                point = target.place.point,
                                name = null,
                                geometry = null,
                                bbox = target.place.bbox
                            )
                        )
                    }
                } else {
                    resolveWaterSelection(target.place)
                }
            }
        }
    }

    private fun resolveWaterSelection(place: PlaceResult) {
        if (_uiState.value.isResolvingSelection) return
        viewModelScope.launch {
            _uiState.update { it.copy(isResolvingSelection = true, error = null) }
            val geometry = try {
                repository.geometry(place.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: RateLimitedException) {
                cooldownUntilMillis = cooldownFrom(e.retryAfterSeconds)
                _uiState.update {
                    it.copy(
                        isResolvingSelection = false,
                        error = LocationSearchError.RATE_LIMITED,
                        retryAfterSeconds = e.retryAfterSeconds
                    )
                }
                return@launch
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isResolvingSelection = false,
                        error = LocationSearchError.NETWORK
                    )
                }
                return@launch
            }
            _uiState.update { it.copy(isResolvingSelection = false) }
            _selections.emit(
                SearchSelection(
                    point = place.point,
                    name = null,
                    geometry = geometry,
                    bbox = place.bbox
                )
            )
        }
    }

    private fun refreshLocalSpots() {
        val state = _uiState.value
        val spots = repository.localSpots(state.query, bias)
        _uiState.update { it.copy(mySpots = spots) }
    }

    private fun scheduleSearch(query: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val cooldownWait = (cooldownUntilMillis - System.currentTimeMillis()).coerceAtLeast(0)
            delay(max(SEARCH_DEBOUNCE_MILLIS, cooldownWait))
            search(query)
        }
    }

    private suspend fun search(query: String) {
        _uiState.update {
            it.copy(
                isSearching = true,
                error = null,
                retryAfterSeconds = null
            )
        }
        val places = try {
            repository.searchPlaces(query, bias)
        } catch (e: CancellationException) {
            throw e
        } catch (e: RateLimitedException) {
            cooldownUntilMillis = cooldownFrom(e.retryAfterSeconds)
            if (_uiState.value.query == query) {
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        places = emptyList(),
                        error = LocationSearchError.RATE_LIMITED,
                        retryAfterSeconds = e.retryAfterSeconds
                    )
                }
            }
            return
        } catch (_: Exception) {
            if (_uiState.value.query == query) {
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        places = emptyList(),
                        error = LocationSearchError.NETWORK
                    )
                }
            }
            return
        }

        if (_uiState.value.query != query) return
        _uiState.update {
            it.copy(
                places = places,
                isSearching = false,
                error = null
            )
        }
    }

    private fun cooldownFrom(retryAfterSeconds: Long?): Long =
        System.currentTimeMillis() + (retryAfterSeconds ?: DEFAULT_COOLDOWN_SECONDS) * 1_000L

    private companion object {
        const val SEARCH_DEBOUNCE_MILLIS = 350L
        const val DEFAULT_COOLDOWN_SECONDS = 5L
        const val QUERY_KEY = "location_search_query"
    }
}
