package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.example.data.model.AiMatchResult
import com.example.data.model.ExploreFilterState
import com.example.data.model.UserMediaState
import com.example.data.model.UserPreferences
import com.example.ui.components.CollapsibleFiltersPanel
import com.example.ui.components.EditorialPoster
import com.example.ui.components.HairlineBadge
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalMonologColors
import com.example.ui.viewmodel.AiSearchUiState

private val EXAMPLE_STORY_PROMPTS = listOf(
    "A slow-burn sci-fi mystery involving time loops",
    "Rain-soaked detective neo-noir with moral ambiguity",
    "Corporate identity fracture and psychological dread",
    "Quiet contemplation of grief and passing time",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiSearchScreen(
    query: String,
    filter: ExploreFilterState,
    uiState: AiSearchUiState,
    mediaStates: Map<String, UserMediaState>,
    prefs: UserPreferences,
    onQueryChange: (String) -> Unit,
    onRunSearch: (String?) -> Unit,
    onUpdateFilter: ((ExploreFilterState) -> ExploreFilterState) -> Unit,
    onResetFilters: () -> Unit,
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    var filtersExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("AI STORY SEARCH", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Describe a plot, atmosphere, or philosophical dilemma across Movies, TV Shows, and Anime.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.mutedText,
                )
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HairlineBadge(text = "MIN MATCH ${prefs.aiMatchThreshold}%")
                HairlineBadge(
                    text = if (prefs.aiIncludePlanToWatch) "INCLUDES PLAN TO WATCH" else "EXCLUDES PLAN TO WATCH",
                )
                if (prefs.offlineModeEnabled) {
                    HairlineBadge(text = "OFFLINE FALLBACK", filled = true)
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                label = { Text("Describe a story, mood, or scenario") },
                placeholder = { Text("e.g., a slow-burn sci-fi mystery involving time loops") },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear story query")
                        }
                    }
                },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_story_input"),
            )
        }

        item {
            Button(
                onClick = { onRunSearch(null) },
                enabled = query.isNotBlank() && uiState !is AiSearchUiState.Loading,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_search_button"),
            ) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(
                    text = if (prefs.offlineModeEnabled) "Search Offline Index" else "Search with Gemini AI",
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }

        item {
            Text("EXAMPLE PROMPTS", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                EXAMPLE_STORY_PROMPTS.forEach { sample ->
                    AssistChip(
                        onClick = { onRunSearch(sample) },
                        label = { Text(sample, style = MaterialTheme.typography.bodySmall) },
                    )
                }
            }
        }

        item {
            CollapsibleFiltersPanel(
                filter = filter,
                expanded = filtersExpanded,
                onToggleExpanded = { filtersExpanded = !filtersExpanded },
                onUpdateFilter = onUpdateFilter,
                onReset = onResetFilters,
                includeSortOrder = false,
                includeMediaTypeSelector = true,
            )
        }

        when (uiState) {
            AiSearchUiState.Idle -> {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.hairlineBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("Ready to match stories", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Enter a prompt above or tap an example chip to rank matching titles with relevance explanations.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                            )
                        }
                    }
                }
            }

            AiSearchUiState.Loading -> {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.hairlineBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            Text("Analyzing catalog plots and thematic resonance...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            is AiSearchUiState.Error -> {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("AI Search Error", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                            Text(uiState.message, style = MaterialTheme.typography.bodySmall)
                            Button(onClick = { onRunSearch(null) }) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }

            is AiSearchUiState.Success -> {
                if (uiState.results.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.hairlineBorder),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("No matches met your ${prefs.aiMatchThreshold}% threshold", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Try lowering your minimum match threshold in More, clearing active filters, or rephrasing your story prompt.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText,
                                )
                                Button(onClick = onResetFilters) {
                                    Text("Clear Filters")
                                }
                            }
                        }
                    }
                } else {
                    items(uiState.results, key = { it.entry.id }) { match ->
                        AiMatchCard(
                            match = match,
                            state = mediaStates[match.entry.id],
                            grayscaleArtwork = prefs.grayscaleArtwork,
                            hideRatings = prefs.hideRatingsOnCards,
                            onClick = { onOpenDetail(match.entry.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiMatchCard(
    match: AiMatchResult,
    state: UserMediaState?,
    grayscaleArtwork: Boolean,
    hideRatings: Boolean,
    onClick: () -> Unit,
) {
    val ext = LocalMonologColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("ai_match_card_${match.entry.id}"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.hairlineBorder),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EditorialPoster(
                    entry = match.entry,
                    grayscaleArtwork = grayscaleArtwork,
                    showEditorialOverlay = false,
                    modifier = Modifier
                        .width(60.dp)
                        .height(84.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HairlineBadge(text = "${match.relevancePercent}% MATCH", filled = true)
                        HairlineBadge(text = match.entry.mediaType.label.uppercase())
                        if (match.fromOfflineFallback) {
                            HairlineBadge(text = "OFFLINE")
                        }
                    }
                    Text(match.entry.title, style = MaterialTheme.typography.titleMedium)
                    val metaLine = listOfNotNull(
                        match.entry.releaseYear.takeIf { it > 0 }?.toString(),
                        match.entry.platform.takeIf { it.isNotBlank() },
                        match.entry.director.takeIf { it.isNotBlank() },
                    ).ifEmpty { listOf(match.entry.mediaType.label) }.joinToString(" · ")
                    Text(
                        metaLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (state?.statusTag != null) {
                            StatusBadge(status = state.statusTag)
                        }
                        if (!hideRatings && state?.rating != null) {
                            HairlineBadge(text = "${state.rating}/10")
                        }
                    }
                }
            }

            LinearProgressIndicator(
                progress = { (match.relevancePercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = ext.elevatedSurface,
            )

            Text(
                text = match.explanation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
