package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ExploreFilterState
import com.example.data.model.MonologTaxonomies
import com.example.data.model.StatusFilter
import com.example.ui.theme.LocalMonologColors
import java.util.Calendar

@Composable
fun FullPageFilterDialog(
    currentFilter: ExploreFilterState,
    onApply: (ExploreFilterState) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = LocalMonologColors.current
    var draft by remember(currentFilter) { mutableStateOf(currentFilter) }

    val genres = remember(draft.selectedMediaType) {
        listOf<String?>(null) + MonologTaxonomies.genresForMediaType(draft.selectedMediaType)
    }
    val platforms = remember {
        listOf<String?>(null) + MonologTaxonomies.STREAMING_PLATFORMS
    }
    val languages = remember {
        listOf<Pair<String?, String>>(null to "Any Language") +
            MonologTaxonomies.LANGUAGES.map { it.first to it.second }
    }
    val yearOptions = remember {
        val maxYear = Calendar.getInstance().get(Calendar.YEAR) + 1
        listOf<Int?>(null) + (maxYear downTo 1950).toList()
    }
    val ratingOptions = remember {
        listOf<Int?>(null, 5, 6, 7, 8, 9)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("filter_page_close"),
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "Close filters")
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("FILTERS", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = if (draft.activeFilterCount > 0) "${draft.activeFilterCount} active" else "Refine catalog",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.mutedText,
                                )
                            }
                            Spacer(modifier = Modifier.padding(horizontal = 24.dp))
                        }
                        HorizontalDivider(color = ext.hairlineBorder)
                    }
                }
            },
            bottomBar = {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Column {
                        HorizontalDivider(color = ext.hairlineBorder)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onReset()
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("filter_page_reset"),
                            ) {
                                Text("Reset")
                            }
                            Button(
                                onClick = {
                                    onApply(draft)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .weight(1.4f)
                                    .heightIn(min = 48.dp)
                                    .testTag("filter_page_apply"),
                            ) {
                                Text("Apply Filters")
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                FilterSectionCard(title = "GENRE") {
                    EditorialDropdownField(
                        label = "Select Genre",
                        selectedOption = draft.selectedGenre,
                        options = genres,
                        optionLabel = { it ?: "Any Genre" },
                        onSelect = { draft = draft.copy(selectedGenre = it) },
                        testTag = "filter_dropdown_genre",
                    )
                }

                FilterSectionCard(title = "PLATFORM") {
                    EditorialDropdownField(
                        label = "Select Streaming Platform",
                        selectedOption = draft.selectedPlatform,
                        options = platforms,
                        optionLabel = { it ?: "Any Platform" },
                        onSelect = { draft = draft.copy(selectedPlatform = it) },
                        testTag = "filter_dropdown_platform",
                    )
                }

                FilterSectionCard(title = "LANGUAGE") {
                    val selectedLangPair = languages.firstOrNull { it.first == draft.selectedLanguage } ?: languages.first()
                    EditorialDropdownField(
                        label = "Select Language",
                        selectedOption = selectedLangPair,
                        options = languages,
                        optionLabel = { it.second },
                        onSelect = { draft = draft.copy(selectedLanguage = it.first) },
                        testTag = "filter_dropdown_language",
                    )
                }

                FilterSectionCard(title = "RELEASE YEAR") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        EditorialDropdownField(
                            label = "From Year",
                            selectedOption = draft.yearFrom,
                            options = yearOptions,
                            optionLabel = { it?.toString() ?: "Any" },
                            onSelect = { from ->
                                val adjustedTo = if (from != null && draft.yearTo != null && draft.yearTo!! < from) from else draft.yearTo
                                draft = draft.copy(yearFrom = from, yearTo = adjustedTo)
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "filter_dropdown_year_from",
                        )
                        EditorialDropdownField(
                            label = "To Year",
                            selectedOption = draft.yearTo,
                            options = yearOptions,
                            optionLabel = { it?.toString() ?: "Any" },
                            onSelect = { to ->
                                val adjustedFrom = if (to != null && draft.yearFrom != null && draft.yearFrom!! > to) to else draft.yearFrom
                                draft = draft.copy(yearFrom = adjustedFrom, yearTo = to)
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "filter_dropdown_year_to",
                        )
                    }
                }

                FilterSectionCard(title = "MINIMUM RATING") {
                    EditorialDropdownField(
                        label = "Select Minimum Score",
                        selectedOption = draft.minRating,
                        options = ratingOptions,
                        optionLabel = { if (it == null) "Any Rating" else "$it+ / 10" },
                        onSelect = { draft = draft.copy(minRating = it) },
                        testTag = "filter_dropdown_rating",
                    )
                }

                FilterSectionCard(title = "STATUS TAG") {
                    EditorialDropdownField(
                        label = "Select Library Status",
                        selectedOption = draft.selectedStatus,
                        options = StatusFilter.entries,
                        optionLabel = { it.label },
                        onSelect = { draft = draft.copy(selectedStatus = it) },
                        testTag = "filter_dropdown_status",
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> EditorialDropdownField(
    label: String,
    selectedOption: T,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String? = null,
) {
    val ext = LocalMonologColors.current
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = !expanded },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = optionLabel(selectedOption),
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && enabled) },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = ext.hairlineBorder,
                focusedContainerColor = ext.elevatedSurface,
                unfocusedContainerColor = ext.elevatedSurface,
            ),
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = enabled)
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .let { if (testTag != null) it.testTag(testTag) else it },
        )

        ExposedDropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 300.dp),
        ) {
            options.forEach { option ->
                val isSelected = option == selectedOption
                DropdownMenuItem(
                    text = {
                        Text(
                            text = optionLabel(option),
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    },
                    trailingIcon = {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

@Composable
private fun FilterSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val ext = LocalMonologColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.hairlineBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
            content()
        }
    }
}
