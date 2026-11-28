package com.example.fishing.ui.screens.map

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.fishing.R
import com.example.fishing.model.FishSpecies
import com.example.fishing.model.FishingMethod
import com.example.fishing.model.SelectedFish
import com.example.fishing.model.searchFishSpecies
import com.example.fishing.ui.components.ContentWidths
import com.example.fishing.ui.components.SectionGroup
import com.example.fishing.ui.theme.FishingTheme
import com.example.fishing.viewmodel.filter.ReportFilters
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first

/**
 * Map filter screen: a draft is edited locally and only reaches the map when
 * the check action is pressed. Back discards the draft. The draft is saveable,
 * so rotation and process death do not lose in-progress changes.
 */
@Composable
fun MapFiltersScreen(
    initialFilters: ReportFilters,
    onApply: (ReportFilters) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MapFiltersViewModel = hiltViewModel()
) {
    val species by viewModel.species.collectAsStateWithLifecycle()
    MapFiltersContent(
        initialFilters = initialFilters,
        species = species,
        onApply = onApply,
        onBack = onBack,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MapFiltersContent(
    initialFilters: ReportFilters,
    species: List<FishSpecies>,
    onApply: (ReportFilters) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by rememberSaveable(initialFilters, stateSaver = ReportFiltersSaver) {
        mutableStateOf(initialFilters)
    }
    val hasChanges = draft != initialFilters

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.map_filters_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { draft = draft.withMapFiltersCleared() },
                        enabled = draft.hasMapFilters,
                        modifier = Modifier.testTag("map_filters_reset")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(
                                R.string.map_filters_reset
                            )
                        )
                    }
                    FilledIconButton(
                        onClick = { onApply(draft) },
                        enabled = hasChanges,
                        modifier = Modifier.testTag("map_filters_apply")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = stringResource(R.string.map_filters_apply)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = ContentWidths.Form)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                SectionGroup(
                    title = stringResource(R.string.map_filter_fish_label),
                    showDivider = false
                ) {
                    FishFilterField(
                        species = species,
                        selectedFish = draft.selectedFish,
                        onToggle = { fish ->
                            val exists = draft.selectedFish.any { it.sameAs(fish) }
                            val next = when {
                                exists -> draft.selectedFish.filterNot { it.sameAs(fish) }
                                draft.selectedFish.size >= MAX_SELECTED_FISH ->
                                    draft.selectedFish
                                else -> draft.selectedFish + fish
                            }
                            draft = draft.copy(selectedFish = next)
                        },
                        onClear = { draft = draft.copy(selectedFish = emptyList()) }
                    )
                }

                SectionGroup(
                    title = stringResource(R.string.map_filters_section_misc),
                    showDivider = false
                ) {
                    FilterChipRow {
                        MapFilterChip(
                            selected = draft.isOwnOnly,
                            onClick = { draft = draft.copy(isOwnOnly = !draft.isOwnOnly) },
                            label = stringResource(R.string.map_filter_own)
                        )
                        MapFilterChip(
                            selected = draft.isTrophySelected,
                            onClick = {
                                draft = draft.copy(isTrophySelected = !draft.isTrophySelected)
                            },
                            label = stringResource(R.string.trophy)
                        )
                        MapFilterChip(
                            selected = draft.isPaidSelected,
                            onClick = {
                                draft = draft.copy(isPaidSelected = !draft.isPaidSelected)
                            },
                            label = stringResource(R.string.paid_water)
                        )
                    }
                }

                SectionGroup(
                    title = stringResource(R.string.fishing_method),
                    showDivider = false
                ) {
                    FilterChipRow {
                        METHOD_ORDER.forEach { method ->
                            val selected = method in draft.selectedMethods
                            MapFilterChip(
                                selected = selected,
                                onClick = {
                                    draft = draft.copy(
                                        selectedMethods = if (selected) {
                                            draft.selectedMethods - method
                                        } else {
                                            draft.selectedMethods + method
                                        }
                                    )
                                },
                                label = stringResource(method.labelRes)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

private const val MAX_SELECTED_FISH = 3

/** The filters this screen owns; the map ignores report-list-only fields. */
private val ReportFilters.hasMapFilters: Boolean
    get() = isOwnOnly || isTrophySelected || isPaidSelected ||
        selectedFish.isNotEmpty() || selectedMethods.isNotEmpty()

/**
 * Reset clears only what this screen edits, so fields owned by the report list
 * (favourites) are not silently dropped from the shared [ReportFilters].
 */
private fun ReportFilters.withMapFiltersCleared(): ReportFilters = copy(
    isOwnOnly = false,
    isTrophySelected = false,
    isPaidSelected = false,
    selectedFish = emptyList(),
    selectedMethods = emptySet()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FishFilterField(
    species: List<FishSpecies>,
    selectedFish: List<SelectedFish>,
    onToggle: (SelectedFish) -> Unit,
    onClear: () -> Unit
) {
    val searchLabel = stringResource(R.string.search)
    val limitReached = selectedFish.size >= MAX_SELECTED_FISH
    val fieldShape = RoundedCornerShape(8.dp)
    val scrollState = rememberScrollState()
    var expanded by remember { mutableStateOf(false) }
    // rememberTextFieldState is rememberSaveable-backed, so the typed query
    // survives configuration changes and process death on its own.
    val textState = rememberTextFieldState()
    val query = textState.text.toString()

    val results = remember(query, species) {
        if (query.isBlank()) species else searchFishSpecies(query, species)
    }

    // Typing reopens the menu after an explicit dismiss. The first emission is
    // the restored text, and it must not open the menu on its own.
    LaunchedEffect(textState) {
        snapshotFlow { textState.text }
            .drop(1)
            .collect { expanded = true }
    }

    // Chips and the input share one horizontally scrolling row. Once the row
    // overflows, keep the caret and a freshly added chip in view instead of
    // leaving them off-screen to the right.
    LaunchedEffect(selectedFish.size, query) {
        snapshotFlow { scrollState.maxValue }.first { it > 0 }
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        BasicTextField(
            state = textState,
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, enabled = true)
                .fillMaxWidth()
                .testTag("map_filter_fish_field")
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown &&
                        event.key == Key.Backspace &&
                        textState.text.isEmpty() &&
                        selectedFish.isNotEmpty()
                    ) {
                        onToggle(selectedFish.last())
                        true
                    } else {
                        false
                    }
                },
            decorator = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(fieldShape)
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                            shape = fieldShape
                        )
                        .padding(horizontal = 16.dp, vertical = 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // "Поиск" is pinned and must not scroll with the chips.
                    Text(
                        text = searchLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(scrollState),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        selectedFish.forEach { fish ->
                            InputChip(
                                selected = true,
                                onClick = {
                                    onToggle(fish)
                                    // The field's menu anchor also sees this tap;
                                    // keep the removal from opening the menu.
                                    expanded = false
                                },
                                label = { Text(fish.name) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(
                                            R.string.map_filter_fish_remove,
                                            fish.name
                                        ),
                                        modifier = Modifier.size(InputChipDefaults.IconSize)
                                    )
                                },
                                modifier = Modifier.testTag(
                                    "fish_chip_" + (fish.speciesId ?: fish.name)
                                )
                            )
                        }
                        Box(
                            modifier = Modifier.widthIn(min = 72.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            innerTextField()
                        }
                    }
                }
            }
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MenuDefaults.groupStandardContainerColor,
            modifier = Modifier.exposedDropdownSize(),
            shape = MenuDefaults.standaloneGroupShape
        ) {
            val optionCount = results.size + 1
            SelectableDropdownMenuItem(
                shapes = MenuDefaults.itemShape(0, optionCount),
                text = { Text(stringResource(R.string.map_filter_fish_all)) },
                selected = selectedFish.isEmpty() && query.isBlank(),
                onClick = {
                    onClear()
                    textState.clearText()
                },
                selectedLeadingIcon = { SelectedCheckIcon() },
                contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
            )
            results.forEachIndexed { index, item ->
                val candidate = SelectedFish(item.canonicalName, item.id)
                SelectableDropdownMenuItem(
                    shapes = MenuDefaults.itemShape(index + 1, optionCount),
                    text = {
                        Text(
                            text = item.canonicalName,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    },
                    selected = selectedFish.any { it.sameAs(candidate) },
                    enabled = selectedFish.any { it.sameAs(candidate) } || !limitReached,
                    onClick = {
                        onToggle(candidate)
                        textState.clearText()
                    },
                    selectedLeadingIcon = { SelectedCheckIcon() },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
            if (query.isNotBlank() && results.isEmpty()) {
                Text(
                    text = stringResource(R.string.map_filter_fish_not_found),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
            if (limitReached) {
                Text(
                    text = stringResource(R.string.map_filter_fish_limit, MAX_SELECTED_FISH),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun SelectedCheckIcon() {
    Icon(
        imageVector = Icons.Default.Check,
        contentDescription = null,
        modifier = Modifier.size(MenuDefaults.LeadingIconSize)
    )
}

@Composable
private fun MapFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
        },
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            null
        },
        shape = RoundedCornerShape(8.dp)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterChipRow(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        content()
    }
}

private val METHOD_ORDER = listOf(
    FishingMethod.BOBBER,
    FishingMethod.FEEDER,
    FishingMethod.SPINNING,
    FishingMethod.FLY_FISHING
)

@Preview(showBackground = true, widthDp = 412, heightDp = 860)
@Composable
private fun MapFiltersContentWithFishPreview() {
    FishingTheme(dynamicColor = false) {
        MapFiltersContent(
            initialFilters = ReportFilters(
                selectedFish = listOf(
                    SelectedFish("Щука", "esox_lucius"),
                    SelectedFish("Окунь", "perca_fluviatilis")
                ),
                selectedMethods = setOf(FishingMethod.SPINNING, FishingMethod.FEEDER)
            ),
            species = listOf(
                FishSpecies("esox_lucius", "Щука", isPopular = true, sortOrder = 1),
                FishSpecies("perca_fluviatilis", "Окунь", isPopular = true, sortOrder = 2),
                FishSpecies("rutilus_rutilus", "Плотва", isPopular = true, sortOrder = 3)
            ),
            onApply = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 860)
@Composable
private fun MapFiltersContentPreview() {
    FishingTheme(dynamicColor = false) {
        MapFiltersContent(
            initialFilters = ReportFilters(),
            species = listOf(
                FishSpecies("esox_lucius", "Щука", isPopular = true, sortOrder = 1),
                FishSpecies("perca_fluviatilis", "Окунь", isPopular = true, sortOrder = 2),
                FishSpecies("rutilus_rutilus", "Плотва", isPopular = true, sortOrder = 3)
            ),
            onApply = {},
            onBack = {}
        )
    }
}
