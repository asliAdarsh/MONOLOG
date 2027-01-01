package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.ExploreCarouselSection
import com.example.data.model.ExploreCategoryPageState
import com.example.data.model.ExploreFilterState
import com.example.data.model.ExploreSectionTab
import com.example.data.model.ExploreShowcaseCategory
import com.example.data.model.MediaEntry
import com.example.data.model.MediaType
import com.example.data.model.PlaylistCollection
import com.example.data.model.PublicReviewItem
import com.example.data.model.SortOrder
import com.example.data.model.StatusTag
import com.example.data.model.UpNextItem
import com.example.data.model.UserMediaState
import com.example.data.model.UserPreferences
import com.example.data.model.ViewMode
import com.example.ui.components.CategoryGridSkeleton
import com.example.ui.components.CollectionPosterMosaic
import com.example.ui.components.DropdownSelector
import com.example.ui.components.ExploreCarouselSkeleton
import com.example.ui.components.MediaListSkeleton
import com.example.ui.components.rememberSlowLoading
import com.example.ui.components.SkeletonPosterCard
import com.example.ui.components.FullPageFilterDialog
import com.example.ui.components.HairlineBadge
import com.example.ui.components.headerSwipe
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
    networkError: Boolean,
    sectionTab: ExploreSectionTab,
    showBannerCarousel: Boolean,
    showcaseSections: List<ExploreCarouselSection>,
    forYouEntries: List<MediaEntry>,
    upNextItems: List<UpNextItem>,
    onMarkUpNextEpisodeWatched: (UpNextItem) -> Unit,
    categoryPageState: ExploreCategoryPageState,
    publicCollections: List<PlaylistCollection>,
    publicCollectionsRefreshing: Boolean,
    publicCollectionsLoadingMore: Boolean,
    canLoadMorePublicCollections: Boolean,
    onRefreshPublicCollections: () -> Unit,
    onLoadMorePublicCollections: () -> Unit,
    publicReviews: List<PublicReviewItem>,
    reviewsSearchQuery: String,
    mediaById: Map<String, MediaEntry>,
    currentUserId: String,
    savedCollectionIds: Set<String>,
    onToggleSavedCollection: (PlaylistCollection) -> Unit,
    onSelectSectionTab: (ExploreSectionTab) -> Unit,
    onToggleBannerCarousel: () -> Unit,
    onReviewsSearchQueryChange: (String) -> Unit,
    onOpenPublicProfile: (String) -> Unit,
    onOpenPublicCollection: (PlaylistCollection) -> Unit,
    onOpenShowcaseCategory: (ExploreShowcaseCategory) -> Unit,
    onRetryShowcaseCategory: () -> Unit,
    onLoadMoreShowcaseCategory: () -> Unit,
    onCloseShowcaseCategory: () -> Unit,
    onUpdateFilter: ((ExploreFilterState) -> ExploreFilterState) -> Unit,
    onResetFilters: () -> Unit,
    onLoadMore: () -> Unit,
    onRefresh: () -> Unit,
    onGoOfflineMode: () -> Unit,
    onToggleViewMode: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onOpenAddToCollection: (MediaEntry) -> Unit,
    onIgnoreForNow: (String) -> Unit,
    onRestoreIgnoredTitle: (String) -> Unit,
    swipeSeenIds: Set<String>,
    swipeTutorialCompleted: Boolean,
    onMarkSwipeSeen: (String, String) -> Unit,
    onUnmarkSwipeSeen: (String) -> Unit,
    onResetSwipeDiscovery: () -> Unit,
    onCompleteSwipeTutorial: () -> Unit,
    onCreateCollectionWithMedia: (String, Boolean, String) -> Unit,
    onStatusChange: (String, StatusTag?) -> Unit,
    onTogglePlaylist: (PlaylistCollection, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    var showFullPageFilters by remember { mutableStateOf(false) }
    var showSwipeDiscovery by remember { mutableStateOf(false) }

    if (categoryPageState.category != null) {
        ExploreCategoryPageContent(
            state = categoryPageState,
            mediaStates = mediaStates,
            playlists = playlists,
            prefs = prefs,
            onOpenDetail = onOpenDetail,
            onOpenAddToCollection = onOpenAddToCollection,
            onIgnoreForNow = onIgnoreForNow,
            onStatusChange = onStatusChange,
            onTogglePlaylist = onTogglePlaylist,
            onLoadMore = onLoadMoreShowcaseCategory,
            onRetry = onRetryShowcaseCategory,
            onClose = onCloseShowcaseCategory,
            onGoOfflineMode = onGoOfflineMode,
            modifier = modifier,
        )
        return
    }

    if (showSwipeDiscovery) {
        SwipeDiscoveryScreen(
            entries = entries,
            filter = filter,
            playlists = playlists,
            mediaStates = mediaStates,
            prefs = prefs,
            onUpdateFilter = onUpdateFilter,
            onResetFilters = onResetFilters,
            onStatusChange = onStatusChange,
            onTogglePlaylist = onTogglePlaylist,
            onIgnoreForNow = onIgnoreForNow,
            onRestoreIgnoredTitle = onRestoreIgnoredTitle,
            seenIds = swipeSeenIds,
            tutorialCompleted = swipeTutorialCompleted,
            onMarkSwipeSeen = onMarkSwipeSeen,
            onUnmarkSwipeSeen = onUnmarkSwipeSeen,
            onResetSwipeDiscovery = onResetSwipeDiscovery,
            onCompleteSwipeTutorial = onCompleteSwipeTutorial,
            onCreateCollection = onCreateCollectionWithMedia,
            onOpenDetail = onOpenDetail,
            onBack = { showSwipeDiscovery = false },
            modifier = modifier,
        )
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .headerSwipe(
                index = sectionTab.ordinal,
                count = ExploreSectionTab.entries.size,
                onIndexChange = { onSelectSectionTab(ExploreSectionTab.entries[it]) },
            )
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Header + contextual actions (Filter icon + Grid/List toggle only — no Search, Sort, or Carousel button)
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
                        onClick = { showFullPageFilters = true },
                        modifier = Modifier.testTag("explore_filter_button"),
                    ) {
                        if (filter.activeFilterCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge { Text(filter.activeFilterCount.toString()) }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = "Open full-page filters",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Open full-page filters",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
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

        Spacer(modifier = Modifier.height(8.dp))

        if (sectionTab == ExploreSectionTab.FILMS && upNextItems.isNotEmpty()) {
            UpNextStrip(
                items = upNextItems,
                onOpenDetail = onOpenDetail,
                onMarkWatched = onMarkUpNextEpisodeWatched,
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        when (sectionTab) {
            ExploreSectionTab.FILMS -> {
                FilmsExploreContent(
                    entries = entries,
                    filter = filter,
                    mediaStates = mediaStates,
                    playlists = playlists,
                    prefs = prefs,
                    showcaseSections = showcaseSections,
                    forYouEntries = forYouEntries,
                    onOpenShowcaseCategory = onOpenShowcaseCategory,
                    isLoading = isLoading,
                    isLoadingMore = isLoadingMore,
                    canLoadMore = canLoadMore,
                    noticeMessage = noticeMessage,
                    networkError = networkError,
                    onGoOfflineMode = onGoOfflineMode,
                    onUpdateFilter = onUpdateFilter,
                    onResetFilters = onResetFilters,
                    onLoadMore = onLoadMore,
                    onRefresh = onRefresh,
                    onOpenDetail = onOpenDetail,
                    onOpenAddToCollection = onOpenAddToCollection,
                    onIgnoreForNow = onIgnoreForNow,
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
                    currentUserId = currentUserId,
                    savedCollectionIds = savedCollectionIds,
                    onToggleSavedCollection = onToggleSavedCollection,
                    onOpenCollection = onOpenPublicCollection,
                    onOpenProfile = onOpenPublicProfile,
                    isRefreshing = publicCollectionsRefreshing,
                    isLoadingMore = publicCollectionsLoadingMore,
                    canLoadMore = canLoadMorePublicCollections,
                    onRefresh = onRefreshPublicCollections,
                    onLoadMore = onLoadMorePublicCollections,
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
    if (sectionTab == ExploreSectionTab.FILMS) {
        FloatingActionButton(
            onClick = { showSwipeDiscovery = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("explore_swipe_discovery_button"),
        ) {
            Icon(Icons.Outlined.SwapHoriz, contentDescription = "Open Swipe Discovery")
        }
    }
    }

    if (showFullPageFilters) {
        FullPageFilterDialog(
            currentFilter = filter,
            onApply = { updated -> onUpdateFilter { updated.copy(query = "", sortOrder = com.example.data.model.SortOrder.DEFAULT) } },
            onReset = onResetFilters,
            onDismiss = { showFullPageFilters = false },
        )
    }
}

@Composable
private fun FilmsExploreContent(
    entries: List<MediaEntry>,
    filter: ExploreFilterState,
    mediaStates: Map<String, UserMediaState>,
    playlists: List<PlaylistCollection>,
    prefs: UserPreferences,
    showcaseSections: List<ExploreCarouselSection>,
    forYouEntries: List<MediaEntry>,
    onOpenShowcaseCategory: (ExploreShowcaseCategory) -> Unit,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    canLoadMore: Boolean,
    noticeMessage: String?,
    networkError: Boolean,
    onGoOfflineMode: () -> Unit,
    onUpdateFilter: ((ExploreFilterState) -> ExploreFilterState) -> Unit,
    onResetFilters: () -> Unit,
    onLoadMore: () -> Unit,
    onRefresh: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onOpenAddToCollection: (MediaEntry) -> Unit,
    onIgnoreForNow: (String) -> Unit,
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
    val bannerItems = remember(entries) {
        entries.filter { it.backdropUrl.isNotBlank() || it.posterUrl.isNotBlank() }.take(8)
    }
    val showShowcase = filter.query.isBlank() &&
        filter.activeFilterCount == 0 &&
        filter.selectedMediaType == null
    val showSlowSkeleton = rememberSlowLoading(isLoading && entries.isEmpty())

    @Composable
    fun ExploreHeaderItems() {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DropdownSelector(
                    label = "Sort",
                    currentValue = filter.sortOrder.label,
                    options = SortOrder.entries,
                    optionLabel = { it.label },
                    onSelect = { sort -> onUpdateFilter { it.copy(sortOrder = sort) } },
                    modifier = Modifier.fillMaxWidth().testTag("explore_sort_dropdown"),
                )
            }

            // Permanent full-bleed carousel placed inside scroll container so cards never slide behind it
            if (bannerItems.isNotEmpty()) {
                EditorialBannerCarousel(
                    items = bannerItems,
                    grayscaleArtwork = prefs.grayscaleArtwork,
                    onOpenDetail = onOpenDetail,
                )
            }

            if (!noticeMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ext.elevatedSurface,
                    border = BorderStroke(1.dp, ext.hairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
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
        }
    }

    if (networkError && entries.isEmpty()) {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "explore_header") { ExploreHeaderItems() }
            item(key = "explore_network_error") {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    NetworkOfflineError(
                        onRetry = onRefresh,
                        onGoOffline = onGoOfflineMode,
                    )
                }
            }
        }
    } else if (showShowcase) {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(key = "explore_header") { ExploreHeaderItems() }
            if (forYouEntries.isNotEmpty()) {
                item(key = "explore_for_you") {
                    ExploreShowcaseCarousel(
                        section = ExploreCarouselSection(
                            category = ExploreShowcaseCategory(
                                id = "for_you",
                                title = "For You",
                                subtitle = "Picked locally from your library and collections",
                                filter = ExploreFilterState(),
                            ),
                            entries = forYouEntries,
                        ),
                        mediaStates = mediaStates,
                        playlists = playlists,
                        prefs = prefs,
                        onOpenDetail = onOpenDetail,
                        onOpenAddToCollection = onOpenAddToCollection,
                        onIgnoreForNow = onIgnoreForNow,
                        onStatusChange = onStatusChange,
                        onTogglePlaylist = onTogglePlaylist,
                    )
                }
            }
            items(showcaseSections, key = { it.category.id }) { section ->
                ExploreShowcaseCarousel(
                    section = section,
                    mediaStates = mediaStates,
                    playlists = playlists,
                    prefs = prefs,
                    onOpenDetail = onOpenDetail,
                    onOpenAddToCollection = onOpenAddToCollection,
                    onIgnoreForNow = onIgnoreForNow,
                    onStatusChange = onStatusChange,
                    onTogglePlaylist = onTogglePlaylist,
                    onSeeMore = { onOpenShowcaseCategory(section.category) },
                )
            }
        }
    } else if (isLoading && entries.isEmpty()) {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "explore_header") { ExploreHeaderItems() }
            item(key = "explore_loading") {
                if (showSlowSkeleton) {
                    ExploreCarouselSkeleton()
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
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
                }
            }
        }
    } else if (entries.isEmpty()) {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "explore_header") { ExploreHeaderItems() }
            item(key = "explore_empty") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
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
                            "Try broadening your genre, platform, language, rating, or release year filters.",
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
            }
        }
    } else if (prefs.viewMode == ViewMode.GRID) {
        BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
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
                item(key = "explore_header", span = { GridItemSpan(maxLineSpan) }) {
                    ExploreHeaderItems()
                }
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
    onOpenAddToCollection = onOpenAddToCollection,
    onIgnoreForNow = onIgnoreForNow,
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
            modifier = modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(if (prefs.compactDensity) 6.dp else 10.dp),
        ) {
            item(key = "explore_header") {
                ExploreHeaderItems()
            }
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
    onOpenAddToCollection = onOpenAddToCollection,
    onIgnoreForNow = onIgnoreForNow,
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

@Composable
private fun UpNextStrip(
    items: List<UpNextItem>,
    onOpenDetail: (String) -> Unit,
    onMarkWatched: (UpNextItem) -> Unit,
) {
    val ext = LocalMonologColors.current
    Column(
        modifier = Modifier.fillMaxWidth().testTag("explore_up_next_row"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "UP NEXT",
            style = MaterialTheme.typography.labelLarge,
            color = ext.mutedText,
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items, key = { it.show.id }) { item ->
                Surface(
                    modifier = Modifier
                        .widthIn(min = 220.dp, max = 280.dp)
                        .clickable { onOpenDetail(item.show.id) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.hairlineBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = item.show.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "S${item.seasonNumber} · E${item.episode.episodeNumber} · ${item.episode.title}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TextButton(
                            onClick = { onMarkWatched(item) },
                            modifier = Modifier.testTag("up_next_plus_one_${item.show.id}"),
                        ) {
                            Text("+1")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreShowcaseCarousel(
    section: ExploreCarouselSection,
    mediaStates: Map<String, UserMediaState>,
    playlists: List<PlaylistCollection>,
    prefs: UserPreferences,
    onOpenDetail: (String) -> Unit,
    onOpenAddToCollection: (MediaEntry) -> Unit,
    onIgnoreForNow: (String) -> Unit,
    onStatusChange: (String, StatusTag?) -> Unit,
    onTogglePlaylist: (PlaylistCollection, String) -> Unit,
    onSeeMore: (() -> Unit)? = null,
) {
    val ext = LocalMonologColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("explore_carousel_${section.category.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = section.category.title,
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = section.category.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.mutedText,
                )
            }
            if (onSeeMore != null) {
                TextButton(
                    onClick = onSeeMore,
                    modifier = Modifier.testTag("explore_see_more_${section.category.id}"),
                ) {
                    Text("See More")
                }
            }
        }
        when {
            section.isLoading -> {
                val slowSkeleton = rememberSlowLoading(section.isLoading)
                if (slowSkeleton) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        repeat(3) { SkeletonPosterCard() }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        repeat(3) {
                            Surface(
                                modifier = Modifier
                                    .width(132.dp)
                                    .height(190.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, ext.hairlineBorder),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                }
                            }
                        }
                    }
                }
            }
            section.entries.isEmpty() -> Text(
                text = section.errorMessage ?: "No titles available in this category right now.",
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText,
            )
            else -> LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 8.dp),
            ) {
                items(section.entries, key = { it.id }) { entry ->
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
    onOpenAddToCollection = onOpenAddToCollection,
    onIgnoreForNow = onIgnoreForNow,
                        modifier = Modifier.width(132.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreCategoryPageContent(
    state: ExploreCategoryPageState,
    mediaStates: Map<String, UserMediaState>,
    playlists: List<PlaylistCollection>,
    prefs: UserPreferences,
    onOpenDetail: (String) -> Unit,
    onOpenAddToCollection: (MediaEntry) -> Unit,
    onIgnoreForNow: (String) -> Unit,
    onStatusChange: (String, StatusTag?) -> Unit,
    onTogglePlaylist: (PlaylistCollection, String) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    onGoOfflineMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val category = state.category ?: return
    val ext = LocalMonologColors.current
    val showSlowSkeleton = rememberSlowLoading(state.isLoading && state.entries.isEmpty())
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("explore_category_back"),
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to Explore")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = category.subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.mutedText,
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        when {
            state.isLoading && state.entries.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                if (showSlowSkeleton) {
                    CategoryGridSkeleton(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 8.dp),
                    )
                } else {
                    CircularProgressIndicator(modifier = Modifier.size(30.dp))
                }
            }
            state.networkError -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                NetworkOfflineError(
                    onRetry = onRetry,
                    onGoOffline = onGoOfflineMode,
                )
            }
            state.entries.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.hairlineBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = state.errorMessage ?: "No titles available in this category.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mutedText,
                        )
                        Button(
                            onClick = onRetry,
                            modifier = Modifier.testTag("explore_category_retry"),
                        ) {
                            Text("Retry")
                        }
                    }
                }
            }
            prefs.viewMode == ViewMode.GRID -> BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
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
                    items(state.entries, key = { it.id }) { entry ->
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
    onOpenAddToCollection = onOpenAddToCollection,
    onIgnoreForNow = onIgnoreForNow,
                        )
                    }
                    if (state.canLoadMore) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            LoadMoreButton(isLoadingMore = state.isLoadingMore, onLoadMore = onLoadMore)
                        }
                    }
                }
            }
            else -> LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(if (prefs.compactDensity) 6.dp else 10.dp),
            ) {
                items(state.entries, key = { it.id }) { entry ->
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
    onOpenAddToCollection = onOpenAddToCollection,
    onIgnoreForNow = onIgnoreForNow,
                    )
                }
                if (state.canLoadMore) {
                    item {
                        LoadMoreButton(isLoadingMore = state.isLoadingMore, onLoadMore = onLoadMore)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PublicCollectionsFeed(
    collections: List<PlaylistCollection>,
    mediaById: Map<String, MediaEntry>,
    grayscaleArtwork: Boolean,
    currentUserId: String,
    savedCollectionIds: Set<String>,
    onToggleSavedCollection: (PlaylistCollection) -> Unit,
    onOpenCollection: (PlaylistCollection) -> Unit,
    onOpenProfile: (String) -> Unit,
    isRefreshing: Boolean,
    isLoadingMore: Boolean,
    canLoadMore: Boolean,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    val context = LocalContext.current
    val showSlowSkeleton = rememberSlowLoading(collections.isEmpty() && isRefreshing)
    if (collections.isEmpty() && showSlowSkeleton) {
        MediaListSkeleton(
            count = 4,
            modifier = modifier.padding(top = 8.dp),
        )
    } else if (collections.isEmpty()) {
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
                    TextButton(onClick = onRefresh) { Text(if (isRefreshing) "Refreshing…" else "Refresh") }
                }
            }
        }
        return
    }

    val listState = rememberLazyListState()
    LaunchedEffect(listState, collections.size, canLoadMore) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { lastVisible ->
                if (canLoadMore && !isLoadingMore && lastVisible >= collections.lastIndex - 2) {
                    onLoadMore()
                }
            }
    }
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxWidth(),
    ) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxWidth(),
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
                            HairlineBadge(text = "${pl.mediaIds.size} TITLES · ${pl.saveCount} SAVES")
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
                    val isSaved = pl.id in savedCollectionIds
                    val canSave = pl.ownerId.isNotBlank() && pl.ownerId != currentUserId
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (canSave) {
                            IconButton(
                                onClick = { onToggleSavedCollection(pl) },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("save_collection_${pl.id}"),
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = if (isSaved) "Remove saved collection" else "Save collection",
                                    tint = if (isSaved) MaterialTheme.colorScheme.primary else ext.mutedText,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        if (canLoadMore) {
            item(key = "public_collections_load_more") {
                TextButton(
                    onClick = onLoadMore,
                    enabled = !isLoadingMore,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (isLoadingMore) "Loading more…" else "Load More Collections")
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

@Composable
private fun NetworkOfflineError(
    onRetry: () -> Unit,
    onGoOffline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.hairlineBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("explore_network_error"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.WifiOff,
                contentDescription = null,
                tint = ext.mutedText,
                modifier = Modifier.size(34.dp),
            )
            Text(
                text = "No internet connection",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Text(
                text = "Check your connection and retry, or continue with your cached library in Offline Mode.",
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            ) {
                Button(
                    onClick = onRetry,
                    modifier = Modifier.testTag("explore_network_retry"),
                ) {
                    Text("Retry")
                }
                OutlinedButton(
                    onClick = onGoOffline,
                    modifier = Modifier.testTag("explore_go_offline"),
                ) {
                    Text("Go Offline Mode")
                }
            }
        }
    }
}
