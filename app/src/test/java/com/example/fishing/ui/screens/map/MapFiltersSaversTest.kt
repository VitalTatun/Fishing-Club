package com.example.fishing.ui.screens.map

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import com.example.fishing.model.FishingMethod
import com.example.fishing.model.SelectedFish
import com.example.fishing.viewmodel.filter.ReportFilters
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The draft codec is covered directly as well as through the screen's
 * `StateRestorationTester` test, so a regression is located without UI noise.
 */
class MapFiltersSaversTest {

    private object AlwaysSaveable : SaverScope {
        override fun canBeSaved(value: Any): Boolean = true
    }

    private fun <T> Saver<T, *>.saveForTest(value: T): Any? =
        with(AlwaysSaveable) { save(value) }

    @Suppress("UNCHECKED_CAST")
    private fun save(filters: ReportFilters): List<Any> =
        ReportFiltersSaver.saveForTest(filters) as List<Any>

    @Test
    fun `saver round trips the whole draft`() {
        val filters = ReportFilters(
            isFavoritesSelected = true,
            isTrophySelected = true,
            isPaidSelected = true,
            isOwnOnly = true,
            selectedFish = listOf(
                SelectedFish("Щука, окунь", null),
                SelectedFish("Лещ", "abramis_brama")
            ),
            selectedMethods = setOf(FishingMethod.SPINNING, FishingMethod.FLY_FISHING)
        )

        assertEquals(filters, ReportFiltersSaver.restore(save(filters)))
    }

    @Test
    fun `saver skips unknown methods and blank fish`() {
        val restored = ReportFiltersSaver.restore(
            listOf(
                false,
                false,
                false,
                false,
                arrayListOf("abramis_brama"),
                arrayListOf(""),
                arrayListOf("NOT_A_METHOD", FishingMethod.FEEDER.name)
            )
        )

        assertEquals(emptyList<SelectedFish>(), restored?.selectedFish)
        assertEquals(setOf(FishingMethod.FEEDER), restored?.selectedMethods)
    }
}
