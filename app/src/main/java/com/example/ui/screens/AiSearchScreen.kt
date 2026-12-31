package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.AiMatchResult
import com.example.data.model.ArtistProfile
import com.example.data.model.ExploreFilterState
import com.example.data.model.MediaEntry
import com.example.data.model.MediaType
import com.example.data.model.PlaylistCollection
import com.example.data.model.PublicReviewItem
import com.example.data.model.PublicUserProfile
import com.example.data.model.SearchCategoryTab
import com.example.data.model.SearchHubMode
import com.example.data.model.StatusTag
import com.example.data.model.UserMediaState
import com.example.data.model.UserPreferences
import com.example.ui.components.CollectionPosterMosaic
import com.example.ui.components.CollapsibleFiltersPanel
import com.example.ui.components.headerSwipe
import com.example.ui.components.EditorialPoster
import com.example.ui.components.HairlineBadge
import com.example.ui.components.MediaRowItem
import com.example.ui.components.MonogramAvatar
import com.example.ui.components.StatusBadge
import com.example.ui.components.sharePublicCollection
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
    hubMode: SearchHubMode,
    categoryTab: SearchCategoryTab,
    unifiedQuery: String,
    unifiedFilmResults: List<MediaEntry>,
    unifiedPeopleResults: List<ArtistProfile>,
    isUnifiedSearching: Boolean,
    searchHistory: List<String>,
    searchFilter: ExploreFilterState,
    savedCollectionIds: Set<String>,
    currentUserId: String,
    catalog: List<MediaEntry>,
    mediaById: Map<String, MediaEntry>,
    playlists: List<PlaylistCollection>,
    publicCollections: List<PlaylistCollection>,
    publicReviews: List<PublicReviewItem>,
    publicProfiles: List<PublicUserProfile>,
    query: String,
    filter: ExploreFilterState,
    uiState: AiSearchUiState,
    mediaStates: Map<String, UserMediaState>,
    prefs: UserPreferences,
    activeAiProviderLabel: String,
    onSelectHubMode: (SearchHubMode) -> Unit,
    onSelectCategoryTab: (SearchCategoryTab) -> Unit,
    onUnifiedQueryChange: (String) -> Unit,
    onRunUnifiedSearch: (String?) -> Unit,
    onSelectSearchHistory: (String) -> Unit,
    onRemoveSearchHistory: (String) -> Unit,
    onClearSearchHistory: () -> Unit,
    onUpdateSearchFilter: ((ExploreFilterState) -> ExploreFilterState) -> Unit,
    onResetSearchFilters: () -> Unit,
    onToggleSavedCollection: (PlaylistCollection) -> Unit,
    onQueryChange: (String) -> Unit,
    onRunSearch: (String?) -> Unit,
    onUpdateFilter: ((ExploreFilterState) -> ExploreFilterState) -> Unit,
    onResetFilters: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onOpenAddToCollection: (MediaEntry) -> Unit,
    onStatusChange: (String, StatusTag?) -> Unit,
    onTogglePlaylist: (PlaylistCollection, String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPublicProfile: (String) -> Unit,
    onOpenPublicCollection: (PlaylistCollection) -> Unit,
    onOpenAiSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    var filtersExpanded by remember { mutableStateOf(false) }
    var searchFiltersExpanded by remember { mutableStateOf(false) }

    val matchingReviews = remember(unifiedQuery, publicReviews) {
        val q = unifiedQuery.trim().lowercase()
        if (q.isBlank()) {
            publicReviews.take(25)
        } else {
            publicReviews.filter { r ->
                r.mediaTitle.lowercase().contains(q) ||
                    r.reviewText.lowercase().contains(q) ||
                    r.authorName.lowercase().contains(q) ||
                    r.authorHandle.lowercase().contains(q)
            }
        }
    }

    val matchingCollections = remember(unifiedQuery, publicCollections, playlists) {
        val q = unifiedQuery.trim().lowercase()
        val merged = (publicCollections + playlists.filter { it.isPublic })
            .distinctBy { it.id } +
            playlists.filter { !it.isPublic }
        val deduped = merged.distinctBy { it.id }
        if (q.isBlank()) {
            deduped
        } else {
            deduped.filter { col ->
                col.name.lowercase().contains(q) ||
                    col.description.lowercase().contains(q) ||
                    col.ownerName.lowercase().contains(q) ||
                    col.ownerHandle.lowercase().contains(q)
            }
        }
    }

    val displayFilms = remember(unifiedQuery, unifiedFilmResults, catalog, searchFilter) {
        val source = if (unifiedQuery.isBlank()) {
            catalog
        } else if (unifiedFilmResults.isNotEmpty()) {
            unifiedFilmResults
        } else {
            val q = unifiedQuery.trim().lowercase()
            catalog.filter {
                it.title.lowercase().contains(q) ||
                    it.director.lowercase().contains(q) ||
                    it.genres.any { g -> g.lowercase().contains(q) } ||
                    it.platform.lowercase().contains(q)
            }
        }
        val filtered = source.filter { entry ->
            (searchFilter.selectedMediaType == null || entry.mediaType == searchFilter.selectedMediaType) &&
                (searchFilter.selectedGenre == null || entry.genres.any { it.equals(searchFilter.selectedGenre, ignoreCase = true) }) &&
                (searchFilter.selectedPlatform == null || entry.platform.equals(searchFilter.selectedPlatform, ignoreCase = true)) &&
                (searchFilter.minRating == null || (entry.voteAverage ?: 0.0) >= searchFilter.minRating) &&
                (searchFilter.yearFrom == null || entry.releaseYear >= searchFilter.yearFrom) &&
                (searchFilter.yearTo == null || entry.releaseYear <= searchFilter.yearTo)
        }
        if (unifiedQuery.isBlank()) filtered.take(30) else filtered
    }

    val displayPeople = remember(unifiedPeopleResults, categoryTab) {
        if (categoryTab == SearchCategoryTab.DIRECTORS) {
            unifiedPeopleResults.filter {
                it.primaryRole.contains("director", ignoreCase = true) ||
                    it.primaryRole.contains("creator", ignoreCase = true)
            }.ifEmpty { unifiedPeopleResults }
        } else {
            unifiedPeopleResults
        }
    }

    val matchingUsers = remember(unifiedQuery, publicProfiles, currentUserId, prefs, playlists, mediaStates) {
        val withSelf = buildList {
            addAll(publicProfiles)
            if (currentUserId.isNotBlank() && publicProfiles.none { it.userId == currentUserId }) {
                add(
                    PublicUserProfile(
                        userId = currentUserId,
                        displayName = prefs.displayName.ifBlank { "Monolog User" },
                        handle = prefs.handle.ifBlank { "@monolog" },
                        bio = prefs.bio,
                        favoriteMedium = prefs.favoriteMedium,
                        avatarDataOrUrl = prefs.avatarDataOrUrl,
                        bannerDataOrUrl = prefs.bannerDataOrUrl,
                        profileFrameStyle = prefs.profileFrameStyle,
                        publicCollectionCount = playlists.count { it.isPublic },
                        reviewCount = mediaStates.values.count { it.reviewText.isNotBlank() },
                    ),
                )
            }
        }.distinctBy { it.userId }

        val rawQ = unifiedQuery.trim().lowercase()
        val handleQ = rawQ.removePrefix("@")
        if (rawQ.isBlank()) {
            withSelf.sortedWith(
                compareByDescending<PublicUserProfile> { it.userId == currentUserId }
                    .thenBy { it.displayName.lowercase() },
            )
        } else {
            withSelf.mapNotNull { profile ->
                val name = profile.displayName.lowercase()
                val handle = profile.handle.lowercase().removePrefix("@")
                val bio = profile.bio.lowercase()
                val medium = profile.favoriteMedium.lowercase()
                val rank = when {
                    handle == handleQ || name == rawQ -> 0
                    handle.startsWith(handleQ) || name.startsWith(rawQ) -> 1
                    handle.contains(handleQ) || name.contains(rawQ) -> 2
                    bio.contains(rawQ) || medium.contains(rawQ) -> 3
                    else -> return@mapNotNull null
                }
                rank to profile
            }.sortedWith(
                compareBy<Pair<Int, PublicUserProfile>> { it.first }
                    .thenByDescending { it.second.userId == currentUserId }
                    .thenBy { it.second.displayName.lowercase() },
            ).map { it.second }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .headerSwipe(
                index = hubMode.ordinal,
                count = SearchHubMode.entries.size,
                onIndexChange = { onSelectHubMode(SearchHubMode.entries[it]) },
            )
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Top Segmented Header: Search | AI Search
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchHubMode.entries.forEach { mode ->
                val selected = hubMode == mode
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else ext.hairlineBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectHubMode(mode) }
                        .testTag("search_hub_mode_${mode.name.lowercase()}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (mode == SearchHubMode.SEARCH) Icons.Outlined.Search else Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (hubMode == SearchHubMode.SEARCH) {
            OutlinedTextField(
                value = unifiedQuery,
                onValueChange = onUnifiedQueryChange,
                placeholder = { Text("Search films, reviews, collections, cast, users...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (unifiedQuery.isNotEmpty()) {
                        IconButton(onClick = { onUnifiedQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("unified_search_input"),
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Category sub-header below Search bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchCategoryTab.entries.forEach { tab ->
                    val selected = categoryTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCategoryTab(tab) },
                        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.testTag("search_category_${tab.name.lowercase()}"),
                    )
                }
            }

            if (categoryTab == SearchCategoryTab.FILMS) {
                Spacer(modifier = Modifier.height(6.dp))
                CollapsibleFiltersPanel(
                    filter = searchFilter,
                    expanded = searchFiltersExpanded,
                    onToggleExpanded = { searchFiltersExpanded = !searchFiltersExpanded },
                    onUpdateFilter = onUpdateSearchFilter,
                    onReset = onResetSearchFilters,
                    includeSortOrder = true,
                    includeMediaTypeSelector = true,
                )
            }

            if (isUnifiedSearching) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                )
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (unifiedQuery.isBlank()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "RECENT SEARCHES · ${categoryTab.label.uppercase()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ext.mutedText,
                                )
                                Text(
                                    text = "Only ${categoryTab.label.lowercase()} history is shown here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText,
                                )
                            }
                            TextButton(
                                onClick = onClearSearchHistory,
                                enabled = searchHistory.isNotEmpty(),
                                modifier = Modifier.testTag("clear_search_history_button"),
                            ) {
                                Text("Clear All")
                            }
                        }
                    }
                    if (searchHistory.isEmpty()) {
                        item {
                            SearchEmptyCard(
                                title = "No recent searches",
                                body = "Search ${categoryTab.label.lowercase()} to build history for this category.",
                            )
                        }
                    } else {
                        items(searchHistory, key = { "history_$it" }) { historyQuery ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectSearchHistory(historyQuery) }
                                    .testTag("search_history_item_$historyQuery"),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, ext.hairlineBorder),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.History,
                                        contentDescription = null,
                                        tint = ext.mutedText,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = historyQuery,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    IconButton(
                                        onClick = { onRemoveSearchHistory(historyQuery) },
                                        modifier = Modifier.testTag("remove_search_history_item_$historyQuery"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Remove $historyQuery from history",
                                            tint = ext.mutedText,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else when (categoryTab) {
                    SearchCategoryTab.FILMS -> {
                        if (displayFilms.isEmpty()) {
                            item {
                                SearchEmptyCard(
                                    title = "No matching titles",
                                    body = "Try a different film, TV show, or anime title, or switch to AI Search to describe a plot.",
                                )
                            }
                        } else {
                            items(displayFilms, key = { it.id }) { entry ->
                                MediaRowItem(
                                    entry = entry,
                                    state = mediaStates[entry.id],
                                    playlists = playlists,
                                    grayscaleArtwork = prefs.grayscaleArtwork,
                                    hideRatings = prefs.hideRatingsOnCards,
                                    compactDensity = prefs.compactDensity,
                                    onClick = { onOpenDetail(entry.id) },
                                    onStatusChange = { status -> onStatusChange(entry.id, status) },
                                    onTogglePlaylist = { pl -> onTogglePlaylist(pl, entry.id) },
                                    onOpenAddToCollection = onOpenAddToCollection,
                                )
                            }
                        }
                    }

                    SearchCategoryTab.REVIEWS -> {
                        if (matchingReviews.isEmpty()) {
                            item {
                                SearchEmptyCard(
                                    title = "No matching reviews",
                                    body = if (unifiedQuery.isBlank()) {
                                        "Community reviews will appear here as archivists publish them."
                                    } else {
                                        "No reviews matched \"$unifiedQuery\"."
                                    },
                                )
                            }
                        } else {
                            items(matchingReviews, key = { it.id }) { review ->
                                SearchReviewCard(
                                    review = review,
                                    onOpenMedia = { onOpenDetail(review.mediaId) },
                                    onOpenAuthor = { if (review.userId.isNotBlank()) onOpenPublicProfile(review.userId) },
                                )
                            }
                        }
                    }

                    SearchCategoryTab.COLLECTIONS -> {
                        if (matchingCollections.isEmpty()) {
                            item {
                                SearchEmptyCard(
                                    title = "No matching collections",
                                    body = "Try searching another collection name or creator handle.",
                                )
                            }
                        } else {
                            items(matchingCollections, key = { it.id }) { col ->
                                SearchCollectionCard(
                                    collection = col,
                                    mediaById = mediaById,
                                    grayscaleArtwork = prefs.grayscaleArtwork,
                                    currentUserId = currentUserId,
                                    isSaved = col.id in savedCollectionIds,
                                    onToggleSaved = { onToggleSavedCollection(col) },
                                    onOpenCollection = { onOpenPublicCollection(col) },
                                    onOpenOwner = { if (col.ownerId.isNotBlank()) onOpenPublicProfile(col.ownerId) },
                                )
                            }
                        }
                    }

                    SearchCategoryTab.CAST_CREW,
                    SearchCategoryTab.DIRECTORS -> {
                        val isDirTab = categoryTab == SearchCategoryTab.DIRECTORS
                        if (unifiedQuery.trim().length < 2) {
                            item {
                                SearchEmptyCard(
                                    title = if (isDirTab) "Search directors" else "Search cast & crew",
                                    body = "Type at least 2 characters above to search actors, directors, composers, and anime staff live.",
                                )
                            }
                        } else if (!isUnifiedSearching && displayPeople.isEmpty()) {
                            item {
                                SearchEmptyCard(
                                    title = "No people found",
                                    body = "No ${if (isDirTab) "directors" else "cast or crew"} matched \"$unifiedQuery\".",
                                )
                            }
                        } else {
                            items(displayPeople, key = { it.id }) { person ->
                                SearchPersonCard(
                                    person = person,
                                    onClick = { onOpenArtist(person.id) },
                                )
                            }
                        }
                    }

                    SearchCategoryTab.USERS -> {
                        if (matchingUsers.isEmpty()) {
                            item {
                                SearchEmptyCard(
                                    title = "No users found",
                                    body = if (unifiedQuery.isBlank()) {
                                        "Community profiles will appear here as users join Monolog."
                                    } else {
                                        "No users matched \"$unifiedQuery\". Try searching by display name or @handle."
                                    },
                                )
                            }
                        } else {
                            items(matchingUsers, key = { it.userId }) { profile ->
                                SearchUserCard(
                                    profile = profile,
                                    isCurrentUser = profile.userId == currentUserId,
                                    onClick = { onOpenPublicProfile(profile.userId) },
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // AI Search tab
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("AI STORY SEARCH", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Describe a plot, atmosphere, or philosophical dilemma across Movies, TV Shows, and Anime.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mutedText,
                        )
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ext.elevatedSurface,
                        border = BorderStroke(1.dp, ext.hairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenAiSettings)
                            .testTag("ai_provider_pill"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Key,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = activeAiProviderLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            HairlineBadge(text = "CONFIGURE")
                        }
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
                            text = "Search",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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
                            SearchEmptyCard(
                                title = "Ready to match stories",
                                body = "Enter a prompt above or tap an example chip to rank matching titles with relevance explanations.",
                            )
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
    }
}

@Composable
private fun SearchEmptyCard(
    title: String,
    body: String,
) {
    val ext = LocalMonologColors.current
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
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
        }
    }
}

@Composable
private fun SearchReviewCard(
    review: PublicReviewItem,
    onOpenMedia: () -> Unit,
    onOpenAuthor: () -> Unit,
) {
    val ext = LocalMonologColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenMedia),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.hairlineBorder),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenAuthor),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MonogramAvatar(
                        name = review.authorName,
                        imageUrl = review.authorAvatar,
                        size = 28.dp,
                    )
                    Column {
                        Text(review.authorName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(review.authorHandle.ifBlank { "@monolog" }, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                    }
                }
                if (review.rating != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(Icons.Outlined.Star, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("${review.rating}/10", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HairlineBadge(text = review.mediaType.label.uppercase(), filled = true)
                Text(
                    text = review.mediaTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (review.reviewText.isNotBlank()) {
                Text(
                    text = review.reviewText,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SearchCollectionCard(
    collection: PlaylistCollection,
    mediaById: Map<String, MediaEntry>,
    grayscaleArtwork: Boolean,
    currentUserId: String,
    isSaved: Boolean,
    onToggleSaved: () -> Unit,
    onOpenCollection: () -> Unit,
    onOpenOwner: () -> Unit,
) {
    val ext = LocalMonologColors.current
    val context = LocalContext.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenCollection),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.hairlineBorder),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val resolvedPosters = remember(collection, mediaById) {
                (collection.posterUrls + collection.mediaIds.mapNotNull { mediaById[it]?.posterUrl })
                    .filter { it.isNotBlank() }
                    .distinct()
                    .take(4)
            }
            CollectionPosterMosaic(
                posterUrls = resolvedPosters,
                grayscaleArtwork = grayscaleArtwork,
                modifier = Modifier
                    .width(68.dp)
                    .height(68.dp)
                    .clip(RoundedCornerShape(8.dp)),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = collection.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    HairlineBadge(text = if (collection.isPublic) "PUBLIC" else "PRIVATE", filled = collection.isPublic)
                }
                if (collection.description.isNotBlank()) {
                    Text(
                        text = collection.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${collection.mediaIds.size} titles · ${collection.saveCount} saves",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText,
                    )
                    if (collection.ownerName.isNotBlank()) {
                        Text(
                            text = "by ${collection.ownerName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable(onClick = onOpenOwner),
                        )
                    }
                }
            }
            val canSave = collection.ownerId.isNotBlank() && collection.ownerId != currentUserId
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (canSave) {
                    IconButton(
                        onClick = onToggleSaved,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("search_save_collection_${collection.id}"),
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isSaved) "Remove saved collection" else "Save collection",
                            tint = if (isSaved) MaterialTheme.colorScheme.primary else ext.mutedText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                if (collection.isPublic) {
                    IconButton(
                        onClick = { sharePublicCollection(context, collection, mediaById) },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("search_share_collection_${collection.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share collection",
                            tint = ext.mutedText,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchPersonCard(
    person: ArtistProfile,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalMonologColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("search_person_card_${person.id}"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.hairlineBorder),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (person.profileImageUrl.isNotBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(person.profileImageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = person.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape),
                )
            } else {
                Surface(
                    shape = CircleShape,
                    color = ext.elevatedSurface,
                    border = BorderStroke(1.dp, ext.hairlineBorder),
                    modifier = Modifier.size(52.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = null,
                            tint = ext.mutedText,
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = person.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = person.primaryRole.ifBlank { "Cast / Crew" },
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.mutedText,
                    maxLines = 1,
                )
            }
            HairlineBadge(text = "PROFILE")
        }
    }
}

@Composable
private fun SearchUserCard(
    profile: PublicUserProfile,
    isCurrentUser: Boolean,
    onClick: () -> Unit,
) {
    val ext = LocalMonologColors.current
    val normalizedHandle = remember(profile.handle) {
        val trimmed = profile.handle.trim()
        when {
            trimmed.isBlank() -> "@monolog"
            trimmed.startsWith("@") -> trimmed
            else -> "@$trimmed"
        }
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag("search_user_card_${profile.userId}"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.hairlineBorder),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MonogramAvatar(
                name = profile.displayName.ifBlank { "User" },
                imageUrl = profile.avatarDataOrUrl,
                size = 50.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = profile.displayName.ifBlank { "Monolog User" },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isCurrentUser) {
                        HairlineBadge(text = "YOU", filled = true)
                    }
                }
                Text(
                    text = normalizedHandle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (profile.bio.isNotBlank()) {
                    Text(
                        text = profile.bio,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val stats = buildList {
                    if (profile.favoriteMedium.isNotBlank() && !profile.favoriteMedium.equals("All", ignoreCase = true)) {
                        add(profile.favoriteMedium)
                    }
                    add("${profile.publicCollectionCount} ${if (profile.publicCollectionCount == 1) "collection" else "collections"}")
                    add("${profile.reviewCount} ${if (profile.reviewCount == 1) "review" else "reviews"}")
                }.joinToString(" · ")
                Text(
                    text = stats,
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            HairlineBadge(text = "PROFILE")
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
