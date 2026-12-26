package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.ExploreFilterState
import com.example.data.model.ExploreSectionTab
import com.example.data.model.MediaEntry
import com.example.data.model.MediaType
import com.example.data.model.PlaylistCollection
import com.example.data.model.PublicReviewItem
import com.example.data.model.SortOrder
import com.example.data.model.StatusTag
import com.example.data.model.UserMediaState
import com.example.data.model.UserPreferences
import com.example.data.model.ViewMode
import com.example.ui.components.CollapsibleFiltersPanel
import com.example.ui.components.CollectionPosterMosaic
import com.example.ui.components.HairlineBadge
import com.example.ui.components.MediaGridCard
import com.example.ui.components.MediaRowItem
import com.example.ui.components.MonogramAvatar
import com.example.ui.theme.LocalMonologColors
import com.example.ui.theme.LocalReduceMotion
import java.util.Locale

@Composable
fun ExploreScreen(
    entries: List<MediaEntry>,
    filter: ExploreFilterState,
    mediaStates: Map<String, UserMediaState>,
    playlists: List<PlaylistCollection>,
    prefs: UserPreferences,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    canLoadMore: Boolean,
    noticeMessage: String?,
    sectionTab: ExploreSectionTab,
    showBannerCarousel: Boolean,
    publicCollections: List<PlaylistCollection>,
    publicReviews: List<PublicReviewItem>,
    reviewsSearchQuery: String,
    mediaById: Map<String, MediaEntry>,
    onSelectSectionTab: (ExploreSectionTab) -> Unit,
    onToggleBannerCarousel: () -> Unit,
    onReviewsSearchQueryChange: (String) -> Unit,
    onOpenPublicProfile: (String) -> Unit,
    onOpenPublicCollection: (PlaylistCollection) -> Unit,
    onUpdateFilter: ((ExploreFilterState) -> ExploreFilterState) -> Unit,
    onResetFilters: () -> Unit,
    onLoadMore: () -> Unit,
    onRefresh: () -> Unit,
    onToggleViewMode: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onStatusChange: (String, StatusTag?) -> Unit,
    onTogglePlaylist: (PlaylistCollection, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    var filtersExpanded by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Header + contextual actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("EXPLORE", style = MaterialTheme.typography.headlineLarge)
                val subtitle = when (sectionTab) {
                    ExploreSectionTab.FILMS -> "${entries.size} cataloged titles"
                    ExploreSectionTab.COLLECTIONS -> "${publicCollections.size} public collections"
                    ExploreSectionTab.REVIEWS -> "${publicReviews.size} community reviews"
                }
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.mutedText,
                )
            }
            if (sectionTab == ExploreSectionTab.FILMS) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleBannerCarousel,
                        modifier = Modifier.testTag("toggle_banner_carousel"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ViewCarousel,
                            contentDescription = "Toggle banner carousel",
                            tint = if (showBannerCarousel) MaterialTheme.colorScheme.primary else ext.mutedText,
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { sortMenuExpanded = true },
                            modifier = Modifier.testTag("explore_sort_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Sort,
                                contentDescription = "Sort titles",
                                tint = if (filter.sortOrder != SortOrder.DEFAULT) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false },
                        ) {
                            SortOrder.entries.forEach { sort ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (filter.sortOrder == sort) "• ${sort.label}" else sort.label,
                                            fontWeight = if (filter.sortOrder == sort) FontWeight.SemiBold else FontWeight.Normal,
                                        )
                                    },
                                    onClick = {
                                        onUpdateFilter { it.copy(sortOrder = sort) }
                                        sortMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onToggleViewMode,
                        modifier = Modifier.testTag("view_mode_toggle"),
                    ) {
                        Icon(
                            imageVector = if (prefs.viewMode == ViewMode.GRID) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                            contentDescription = "Switch between Grid and Rows view",
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Header Section Switcher: Films | Collections | Reviews
        TabRow(
            selectedTabIndex = sectionTab.ordinal,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            ExploreSectionTab.entries.forEach { tab ->
                Tab(
                    selected = sectionTab == tab,
                    onClick = { onSelectSectionTab(tab) },
                    text = { Text(tab.label, maxLines = 1) },
                    modifier = Modifier.testTag("explore_section_${tab.name.lowercase()}"),
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (sectionTab) {
            ExploreSectionTab.FILMS -> {
                FilmsExploreContent(
                    entries = entries,
                    filter = filter,
                    mediaStates = mediaStates,
                    playlists = playlists,
                    prefs = prefs,
                    isLoading = isLoading,
                    isLoadingMore = isLoadingMore,
                    canLoadMore = canLoadMore,
                    noticeMessage = noticeMessage,
                    showBannerCarousel = showBannerCarousel,
                    filtersExpanded = filtersExpanded,
                    onToggleFiltersExpanded = { filtersExpanded = !filtersExpanded },
                    onUpdateFilter = onUpdateFilter,
                    onResetFilters = onResetFilters,
                    onLoadMore = onLoadMore,
                    onRefresh = onRefresh,
                    onOpenDetail = onOpenDetail,
                    onStatusChange = onStatusChange,
                    onTogglePlaylist = onTogglePlaylist,
                    modifier = Modifier.weight(1f),
                )
            }

            ExploreSectionTab.COLLECTIONS -> {
                PublicCollectionsFeed(
                    collections = publicCollections,
                    mediaById = mediaById,
                    grayscaleArtwork = prefs.grayscaleArtwork,
                    onOpenCollection = onOpenPublicCollection,
                    onOpenProfile = onOpenPublicProfile,
                    modifier = Modifier.weight(1f),
                )
            }

            ExploreSectionTab.REVIEWS -> {
                PublicReviewsFeed(
                    reviews = publicReviews,
                    searchQuery = reviewsSearchQuery,
                    grayscaleArtwork = prefs.grayscaleArtwork,
                    onSearchQueryChange = onReviewsSearchQueryChange,
                    onOpenMedia = onOpenDetail,
                    onOpenProfile = onOpenPublicProfile,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun FilmsExploreContent(
    entries: List<MediaEntry>,
    filter: ExploreFilterState,
    mediaStates: Map<String, UserMediaState>,
    playlists: List<PlaylistCollection>,
    prefs: UserPreferences,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    canLoadMore: Boolean,
    noticeMessage: String?,
    showBannerCarousel: Boolean,
    filtersExpanded: Boolean,
    onToggleFiltersExpanded: () -> Unit,
    onUpdateFilter: ((ExploreFilterState) -> ExploreFilterState) -> Unit,
    onResetFilters: () -> Unit,
    onLoadMore: () -> Unit,
    onRefresh: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onStatusChange: (String, StatusTag?) -> Unit,
    onTogglePlaylist: (PlaylistCollection, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    val mediaTabs: List<Pair<MediaType?, String>> = listOf(
        null to "All",
        MediaType.MOVIE to "Movies",
        MediaType.TV_SHOW to "TV Shows",
        MediaType.ANIME to "Anime",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        // Media Type Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            mediaTabs.forEach { (type, label) ->
                val active = filter.selectedMediaType == type
                FilterChip(
                    selected = active,
                    onClick = { onUpdateFilter { it.copy(selectedMediaType = type, selectedGenre = null) } },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier.testTag("explore_tab_${label.lowercase().replace(" ", "_")}"),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Live Text Search
        OutlinedTextField(
            value = filter.query,
            onValueChange = { q -> onUpdateFilter { it.copy(query = q) } },
            placeholder = { Text("Search titles, directors, genres...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (filter.query.isNotEmpty()) {
                    IconButton(onClick = { onUpdateFilter { it.copy(query = "") } }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("explore_search_input"),
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Filters panel (Platform, Genre, Language, Year, Status, Min Rating) + active sort indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                CollapsibleFiltersPanel(
                    filter = filter,
                    expanded = filtersExpanded,
                    onToggleExpanded = onToggleFiltersExpanded,
                    onUpdateFilter = onUpdateFilter,
                    onReset = onResetFilters,
                    includeSortOrder = false,
                )
            }
        }

        if (filter.sortOrder != SortOrder.DEFAULT && !filtersExpanded) {
            Row(
                modifier = Modifier.padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                HairlineBadge(text = "SORT: ${filter.sortOrder.label.uppercase()}", filled = true)
            }
        }

        // Optional Full-Bleed Banner Carousel
        val bannerItems = remember(entries) {
            entries.filter { it.backdropUrl.isNotBlank() || it.posterUrl.isNotBlank() }.take(8)
        }
        AnimatedVisibility(visible = showBannerCarousel && bannerItems.isNotEmpty()) {
            EditorialBannerCarousel(
                items = bannerItems,
                grayscaleArtwork = prefs.grayscaleArtwork,
                onOpenDetail = onOpenDetail,
                modifier = Modifier.padding(top = 10.dp),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!noticeMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ext.elevatedSurface,
                border = BorderStroke(1.dp, ext.hairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = noticeMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onRefresh) { Text("Retry") }
                }
            }
        }

        if (isLoading && entries.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Loading live catalog from TMDB & AniList...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.mutedText,
                )
            }
        } else if (entries.isEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.hairlineBorder),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("No matching titles found", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Try broadening your search, language, platform, genre, or release year filters.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onResetFilters,
                            modifier = Modifier.testTag("empty_reset_explore"),
                        ) {
                            Text("Reset Filters")
                        }
                        OutlinedButton(onClick = onRefresh) { Text("Refresh") }
                    }
                }
            }
        } else if (prefs.viewMode == ViewMode.GRID) {
            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                val columns = when {
                    maxWidth >= 900.dp -> 4
                    maxWidth >= 600.dp -> 3
                    else -> 2
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(if (prefs.compactDensity) 8.dp else 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (prefs.compactDensity) 8.dp else 12.dp),
                ) {
                    items(entries, key = { it.id }) { entry ->
                        MediaGridCard(
                            entry = entry,
                            state = mediaStates[entry.id],
                            playlists = playlists,
                            grayscaleArtwork = prefs.grayscaleArtwork,
                            compactDensity = prefs.compactDensity,
                            hideRatings = prefs.hideRatingsOnCards,
                            onClick = { onOpenDetail(entry.id) },
                            onStatusChange = { tag -> onStatusChange(entry.id, tag) },
                            onTogglePlaylist = { pl -> onTogglePlaylist(pl, entry.id) },
                        )
                    }
                    if (canLoadMore) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            LoadMoreButton(isLoadingMore = isLoadingMore, onLoadMore = onLoadMore)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(if (prefs.compactDensity) 6.dp else 10.dp),
            ) {
                items(entries, key = { it.id }) { entry ->
                    MediaRowItem(
                        entry = entry,
                        state = mediaStates[entry.id],
                        playlists = playlists,
                        grayscaleArtwork = prefs.grayscaleArtwork,
                        compactDensity = prefs.compactDensity,
                        hideRatings = prefs.hideRatingsOnCards,
                        onClick = { onOpenDetail(entry.id) },
                        onStatusChange = { tag -> onStatusChange(entry.id, tag) },
                        onTogglePlaylist = { pl -> onTogglePlaylist(pl, entry.id) },
                    )
                }
                if (canLoadMore) {
                    item {
                        LoadMoreButton(isLoadingMore = isLoadingMore, onLoadMore = onLoadMore)
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialBannerCarousel(
    items: List<MediaEntry>,
    grayscaleArtwork: Boolean,
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val reduceMotion = LocalReduceMotion.current
    val pagerState = rememberPagerState(pageCount = { items.size })
    val grayscaleFilter = remember(grayscaleArtwork) {
        if (grayscaleArtwork) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(196.dp)
                .testTag("explore_banner_carousel"),
        ) { page ->
            val entry = items[page]
            val bannerUrl = entry.backdropUrl.ifBlank { entry.posterUrl }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onOpenDetail(entry.id) },
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(bannerUrl)
                        .crossfade(!reduceMotion)
                        .build(),
                    contentDescription = "${entry.title} banner",
                    contentScale = ContentScale.Crop,
                    colorFilter = grayscaleFilter,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.12f),
                                    Color.Black.copy(alpha = 0.45f),
                                    Color.Black.copy(alpha = 0.86f),
                                ),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HairlineBadge(text = entry.mediaType.label.uppercase(), filled = true)
                        if (entry.releaseYear > 0) HairlineBadge(text = entry.releaseYear.toString())
                        entry.voteAverage?.let { avg ->
                            HairlineBadge(text = String.format(Locale.US, "★ %.1f", avg))
                        }
                    }
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (entry.synopsis.isNotBlank()) {
                        Text(
                            text = entry.synopsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(items.size) { idx ->
                val active = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .size(width = if (active) 18.dp else 6.dp, height = 6.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) MaterialTheme.colorScheme.primary
                            else LocalMonologColors.current.hairlineBorder,
                        ),
                )
            }
        }
    }
}

@Composable
private fun LoadMoreButton(
    isLoadingMore: Boolean,
    onLoadMore: () -> Unit,
) {
    OutlinedButton(
        onClick = onLoadMore,
        enabled = !isLoadingMore,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .testTag("explore_load_more"),
    ) {
        if (isLoadingMore) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            Text("Loading...", modifier = Modifier.padding(start = 8.dp))
        } else {
            Text("Load More Titles")
        }
    }
}

@Composable
private fun PublicCollectionsFeed(
    collections: List<PlaylistCollection>,
    mediaById: Map<String, MediaEntry>,
    grayscaleArtwork: Boolean,
    onOpenCollection: (PlaylistCollection) -> Unit,
    onOpenProfile: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    if (collections.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.hairlineBorder),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.Public, contentDescription = null, tint = ext.mutedText, modifier = Modifier.size(32.dp))
                    Text("No public collections yet", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Open the Collection tab and toggle any collection to Public to feature it here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(collections, key = { it.id }) { pl ->
            val posters = remember(pl.posterUrls, pl.mediaIds, mediaById) {
                if (pl.posterUrls.isNotEmpty()) pl.posterUrls
                else pl.mediaIds.mapNotNull { mediaById[it]?.posterUrl?.takeIf(String::isNotBlank) }.take(4)
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenCollection(pl) }
                    .testTag("public_collection_${pl.id}"),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.hairlineBorder),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CollectionPosterMosaic(
                        posterUrls = posters,
                        grayscaleArtwork = grayscaleArtwork,
                        modifier = Modifier
                            .width(86.dp)
                            .aspectRatio(0.82f),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HairlineBadge(text = "PUBLIC", filled = true)
                            HairlineBadge(text = "${pl.mediaIds.size} TITLES")
                        }
                        Text(
                            text = pl.name,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (pl.description.isNotBlank()) {
                            Text(
                                text = pl.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    if (pl.ownerId.isNotBlank()) onOpenProfile(pl.ownerId)
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MonogramAvatar(name = pl.ownerName.ifBlank { "Archivist" }, size = 24.dp)
                            Text(
                                text = "${pl.ownerName.ifBlank { "Archivist" }} · ${pl.ownerHandle.ifBlank { "@monolog" }}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PublicReviewsFeed(
    reviews: List<PublicReviewItem>,
    searchQuery: String,
    grayscaleArtwork: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onOpenMedia: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    val context = LocalContext.current
    val reduceMotion = LocalReduceMotion.current
    val grayscaleFilter = remember(grayscaleArtwork) {
        if (grayscaleArtwork) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null
    }
    val filteredReviews = remember(reviews, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) reviews
        else reviews.filter { r ->
            r.mediaTitle.lowercase().contains(q) ||
                r.authorName.lowercase().contains(q) ||
                r.authorHandle.lowercase().contains(q) ||
                r.reviewText.lowercase().contains(q)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search film reviews by title or user...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Clear film search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("reviews_film_search_input"),
        )

        if (filteredReviews.isEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.hairlineBorder),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (searchQuery.isBlank()) "No community reviews yet" else "No reviews matching \"$searchQuery\"",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = "Open any film, TV show, or anime and save a written review to publish it here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filteredReviews, key = { it.id }) { rev ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenMedia(rev.mediaId) }
                            .testTag("public_review_${rev.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.hairlineBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                if (rev.mediaPosterUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(rev.mediaPosterUrl)
                                            .crossfade(!reduceMotion)
                                            .build(),
                                        contentDescription = rev.mediaTitle,
                                        contentScale = ContentScale.Crop,
                                        colorFilter = grayscaleFilter,
                                        modifier = Modifier
                                            .width(56.dp)
                                            .aspectRatio(0.72f)
                                            .clip(RoundedCornerShape(8.dp)),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        HairlineBadge(text = rev.mediaType.label.uppercase())
                                        if (rev.releaseYear > 0) HairlineBadge(text = rev.releaseYear.toString())
                                        rev.rating?.let { score ->
                                            HairlineBadge(text = "★ $score/10", filled = true)
                                        }
                                    }
                                    Text(
                                        text = rev.mediaTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable {
                                                if (rev.userId.isNotBlank()) onOpenProfile(rev.userId)
                                            }
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        MonogramAvatar(
                                            name = rev.authorName,
                                            imageUrl = rev.authorAvatar,
                                            size = 24.dp,
                                        )
                                        Text(
                                            text = "${rev.authorName} · ${rev.authorHandle}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            Text(
                                text = rev.reviewText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}
