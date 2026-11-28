package com.example.fishing.ui.screens.map

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import com.example.fishing.model.FishingMethod
import com.example.fishing.model.SelectedFish
import com.example.fishing.viewmodel.filter.ReportFilters

/**
 * Bundle-friendly codec for the map filter draft.
 *
 * The draft is local screen state, but it must survive a configuration change
 * (rotation, theme switch) and process death while the screen is on the back
 * stack. Fish are stored as two parallel lists: the display name is free-form
 * and may contain any separator, so no string encoding is involved. Unknown
 * method names and blank entries are skipped instead of throwing, because a
 * restored draft is a best-effort cache and must never crash the screen.
 */
internal val ReportFiltersSaver: Saver<ReportFilters, Any> = listSaver(
    save = { filters ->
        listOf(
            filters.isFavoritesSelected,
            filters.isTrophySelected,
            filters.isPaidSelected,
            filters.isOwnOnly,
            ArrayList(filters.selectedFish.map { it.speciesId.orEmpty() }),
            ArrayList(filters.selectedFish.map { it.name }),
            ArrayList(filters.selectedMethods.map { it.name })
        )
    },
    restore = { saved ->
        val fishIds = saved.getOrNull(FISH_IDS_INDEX).asStringList()
        val fishNames = saved.getOrNull(FISH_NAMES_INDEX).asStringList()
        ReportFilters(
            isFavoritesSelected = saved.getOrNull(FAVORITES_INDEX) as? Boolean ?: false,
            isTrophySelected = saved.getOrNull(TROPHY_INDEX) as? Boolean ?: false,
            isPaidSelected = saved.getOrNull(PAID_INDEX) as? Boolean ?: false,
            isOwnOnly = saved.getOrNull(OWN_INDEX) as? Boolean ?: false,
            selectedFish = fishNames.mapIndexedNotNull { index, name ->
                if (name.isBlank()) {
                    null
                } else {
                    SelectedFish(
                        name = name,
                        speciesId = fishIds.getOrNull(index)?.takeIf { it.isNotEmpty() }
                    )
                }
            },
            selectedMethods = saved.getOrNull(METHODS_INDEX).asStringList()
                .mapNotNull { name ->
                    FishingMethod.entries.firstOrNull { it.name == name }
                }
                .toSet()
        )
    }
)

private fun Any?.asStringList(): List<String> =
    (this as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

private const val FAVORITES_INDEX = 0
private const val TROPHY_INDEX = 1
private const val PAID_INDEX = 2
private const val OWN_INDEX = 3
private const val FISH_IDS_INDEX = 4
private const val FISH_NAMES_INDEX = 5
private const val METHODS_INDEX = 6
