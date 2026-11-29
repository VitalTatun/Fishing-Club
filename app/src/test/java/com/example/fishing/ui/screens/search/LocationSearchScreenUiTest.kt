package com.example.fishing.ui.screens.search

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.fishing.ui.theme.FishingTheme
import com.example.fishing.viewmodel.LocationSearchError
import com.example.fishing.viewmodel.LocationSearchUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [36],
    application = Application::class,
    qualifiers = "w411dp-h891dp"
)
class LocationSearchScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `search error offers retry`() {
        var retryCount = 0
        composeRule.setContent {
            FishingTheme(darkTheme = false, dynamicColor = false) {
                LocationSearchScreen(
                    state = LocationSearchUiState(
                        query = "Минск",
                        error = LocationSearchError.NETWORK
                    ),
                    onQueryChange = {},
                    onRetry = { retryCount++ },
                    onTargetSelected = {},
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText(
            "Не удалось выполнить поиск. Проверьте подключение и попробуйте ещё раз."
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Повторить").performClick()

        assertEquals(1, retryCount)
    }

    @Test
    fun `my places and geocoder results are shown in separate sections`() {
        composeRule.setContent {
            FishingTheme(darkTheme = false, dynamicColor = false) {
                LocationSearchScreen(
                    state = LocationSearchUiState(
                        query = "Дукора",
                        mySpots = listOf(
                            com.example.fishing.data.geo.MySpot(
                                name = "Озеро у деревни Новая Дукора",
                                point = com.example.fishing.model.GeoPoint(53.9, 27.5),
                                lastUsedAt = null,
                                reportsCount = 4,
                                distanceMeters = 12_000
                            )
                        ),
                        places = listOf(
                            com.example.fishing.data.geo.PlaceResult(
                                id = com.example.fishing.data.geo.PlaceId("R1"),
                                name = "Дукора",
                                subtitle = "деревня · Минская область",
                                point = com.example.fishing.model.GeoPoint(53.8, 27.4),
                                bbox = null,
                                kind = com.example.fishing.data.geo.PlaceKind.SETTLEMENT,
                                distanceMeters = 1_200
                            )
                        )
                    ),
                    onQueryChange = {},
                    onRetry = {},
                    onTargetSelected = {},
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText("Мои места").assertIsDisplayed()
        composeRule.onNodeWithText("Результаты поиска").assertIsDisplayed()
        composeRule.onNodeWithText("Озеро у деревни Новая Дукора").assertIsDisplayed()
        composeRule.onNodeWithText("деревня · Минская область · 1 км").assertIsDisplayed()
    }
}
