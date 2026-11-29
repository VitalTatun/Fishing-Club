package com.example.fishing

import androidx.lifecycle.SavedStateHandle
import com.example.fishing.data.geo.PlaceId
import com.example.fishing.data.geo.PlaceKind
import com.example.fishing.data.geo.PlaceResult
import com.example.fishing.data.geo.SearchRepository
import com.example.fishing.model.GeoPoint
import com.example.fishing.testutil.MainDispatcherRule
import com.example.fishing.viewmodel.LocationSearchError
import com.example.fishing.viewmodel.LocationSearchViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LocationSearchViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = mockk<SearchRepository>()

    @Before
    fun setUp() {
        every { repository.mySpots } returns MutableStateFlow(emptyList())
        every { repository.localSpots(any(), any()) } returns emptyList()
    }

    @Test
    fun `network failure is visible and retry can succeed`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val place = place()
            var calls = 0
            coEvery { repository.searchPlaces("Минск", null) } answers {
                calls += 1
                if (calls == 1) throw RuntimeException("offline") else listOf(place)
            }
            val viewModel = LocationSearchViewModel(repository, SavedStateHandle())

            viewModel.onQueryChanged("Минск")
            advanceTimeBy(350)
            runCurrent()

            assertEquals(LocationSearchError.NETWORK, viewModel.uiState.value.error)
            assertFalse(viewModel.uiState.value.isSearching)
            assertTrue(viewModel.uiState.value.places.isEmpty())

            viewModel.retry()
            advanceTimeBy(350)
            runCurrent()

            assertNull(viewModel.uiState.value.error)
            assertEquals(listOf(place), viewModel.uiState.value.places)
            coVerify(exactly = 2) { repository.searchPlaces("Минск", null) }
        }

    @Test
    fun `short queries do not call the provider`() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = LocationSearchViewModel(repository, SavedStateHandle())

        viewModel.onQueryChanged("А")
        advanceTimeBy(1_000)
        runCurrent()

        assertEquals("А", viewModel.uiState.value.query)
        assertFalse(viewModel.uiState.value.isSearching)
        coVerify(exactly = 0) { repository.searchPlaces(any(), any()) }
    }

    @Test
    fun `restored query is saved and searched again`() = runTest(mainDispatcherRule.testDispatcher) {
        val savedStateHandle = SavedStateHandle(mapOf("location_search_query" to "Минск"))
        coEvery { repository.searchPlaces("Минск", null) } returns emptyList()
        val viewModel = LocationSearchViewModel(repository, savedStateHandle)

        advanceTimeBy(350)
        runCurrent()

        assertEquals("Минск", viewModel.uiState.value.query)
        coVerify(exactly = 1) { repository.searchPlaces("Минск", null) }
    }

    @Test
    fun `rate limit is reported separately from a network error`() =
        runTest(mainDispatcherRule.testDispatcher) {
            coEvery { repository.searchPlaces("Минск", null) } throws
                com.example.fishing.data.geo.RateLimitedException(retryAfterSeconds = 7)
            val viewModel = LocationSearchViewModel(repository, SavedStateHandle())

            viewModel.onQueryChanged("Минск")
            advanceTimeBy(350)
            runCurrent()

            assertEquals(LocationSearchError.RATE_LIMITED, viewModel.uiState.value.error)
            assertEquals(7L, viewModel.uiState.value.retryAfterSeconds)
        }

    private fun place() = PlaceResult(
        id = PlaceId("R59195"),
        name = "Минск",
        subtitle = "город · Беларусь",
        point = GeoPoint(53.9, 27.56),
        bbox = null,
        kind = PlaceKind.SETTLEMENT
    )
}
