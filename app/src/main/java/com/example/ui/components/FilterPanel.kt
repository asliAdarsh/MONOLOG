package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ExploreFilterState
import com.example.data.model.MediaType
import com.example.data.model.MonologTaxonomies
import com.example.data.model.SortOrder
import com.example.data.model.StatusFilter
import com.example.ui.theme.LocalMonologColors
import com.example.ui.theme.LocalReduceMotion

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CollapsibleFiltersPanel(
    filter: ExploreFilterState,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onUpdateFilter: ((ExploreFilterState) -> ExploreFilterState) -> Unit,
    onReset: () -> Unit,
    includeSortOrder: Boolean = true,
    includeMediaTypeSelector: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    val reduceMotion = LocalReduceMotion.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onToggleExpanded,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ext.hairlineBorder),
                modifier = Modifier.testTag("filters_toggle_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.FilterList,
                    contentDescription = "Toggle filters",
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (filter.activeFilterCount > 0) "Filters (${filter.activeFilterCount})" else "Filters",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }

            if (filter.activeFilterCount > 0 || filter.query.isNotBlank()) {
                TextButton(
                    onClick = onReset,
                    modifier = Modifier.testTag("reset_filters_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Text("Reset", modifier = Modifier.padding(start = 4.dp))
                }
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = if (reduceMotion) EnterTransition.None else fadeIn() + expandVertically(),
            exit = if (reduceMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.hairlineBorder),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (includeMediaTypeSelector) {
                        Text("Media Type", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val types: List<MediaType?> = listOf(null) + MediaType.entries
                            types.forEach { t ->
                                FilterChip(
                                    selected = filter.selectedMediaType == t,
                                    onClick = {
                                        onUpdateFilter { it.copy(selectedMediaType = t, selectedGenre = null) }
                                    },
                                    label = { Text(t?.label ?: "All") },
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DropdownSelector(
                            label = "Genre",
                            currentValue = filter.selectedGenre ?: "All Genres",
                            options = listOf<String?>(null) + MonologTaxonomies.genresForMediaType(filter.selectedMediaType),
                            optionLabel = { it ?: "All Genres" },
                            onSelect = { g -> onUpdateFilter { it.copy(selectedGenre = g) } },
                            modifier = Modifier.weight(1f),
                        )

                        DropdownSelector(
                            label = "Platform",
                            currentValue = filter.selectedPlatform ?: "All Platforms",
                            options = listOf<String?>(null) + MonologTaxonomies.STREAMING_PLATFORMS,
                            optionLabel = { it ?: "All Platforms" },
                            onSelect = { p -> onUpdateFilter { it.copy(selectedPlatform = p) } },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    DropdownSelector(
                        label = "Language",
                        currentValue = MonologTaxonomies.languageLabel(filter.selectedLanguage),
                        options = listOf<String?>(null) + MonologTaxonomies.LANGUAGES.map { it.first },
                        optionLabel = { code -> MonologTaxonomies.languageLabel(code) },
                        onSelect = { lang -> onUpdateFilter { it.copy(selectedLanguage = lang) } },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text("Status Tag", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StatusFilter.entries.forEach { st ->
                            FilterChip(
                                selected = filter.selectedStatus == st,
                                onClick = { onUpdateFilter { it.copy(selectedStatus = st) } },
                                label = { Text(st.label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                            )
                        }
                    }

                    Text("Minimum Rating", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(null to "Any", 9 to "9+", 8 to "8+", 7 to "7+", 6 to "6+").forEach { (valInt, lbl) ->
                            FilterChip(
                                selected = filter.minRating == valInt,
                                onClick = { onUpdateFilter { it.copy(minRating = valInt) } },
                                label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = filter.yearFrom?.toString().orEmpty(),
                            onValueChange = { txt ->
                                val parsed = txt.filter { it.isDigit() }.take(4).toIntOrNull()
                                onUpdateFilter { it.copy(yearFrom = parsed) }
                            },
                            label = { Text("Year From") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = filter.yearTo?.toString().orEmpty(),
                            onValueChange = { txt ->
                                val parsed = txt.filter { it.isDigit() }.take(4).toIntOrNull()
                                onUpdateFilter { it.copy(yearTo = parsed) }
                            },
                            label = { Text("Year To") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (includeSortOrder) {
                        DropdownSelector(
                            label = "Sort Order",
                            currentValue = filter.sortOrder.label,
                            options = SortOrder.entries,
                            optionLabel = { it.label },
                            onSelect = { sort -> onUpdateFilter { it.copy(sortOrder = sort) } },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun <T> DropdownSelector(
    label: String,
    currentValue: String,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ext.hairlineBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                Text(currentValue, style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
            Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                )
            }
        }
    }
}
