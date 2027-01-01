package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AddonPlatform
import com.example.data.model.AiMatchResult
import com.example.data.model.ArtistProfile
import com.example.data.model.ByokProvider
import com.example.data.model.DiscussionComment
import com.example.data.model.DiscussionSortMode
import com.example.data.model.DiscussionThread
import com.example.data.model.DuplicateStrategy
import com.example.data.model.ExploreCarouselSection
import com.example.data.model.ExploreCategoryPageState
import com.example.data.model.ExploreFilterState
import com.example.data.model.ExploreSectionTab
import com.example.data.model.ExploreShowcaseCategory
import com.example.data.model.ImportPreview
import com.example.data.model.JsonImportPreview
import com.example.data.model.LibrarySnapshot
import com.example.data.model.MediaEntry
import com.example.data.model.MediaType
import com.example.data.model.OpenCodePlan
import com.example.data.model.PlaylistCollection
import com.example.data.model.PlaylistSortMode
import com.example.data.model.PostMediaType
import com.example.data.model.ProfileFrameStyle
import com.example.data.model.PublicReviewItem
import com.example.data.model.PublicUserProfile
import com.example.data.model.SearchCategoryTab
import com.example.data.model.SearchHubMode
import com.example.data.model.SortOrder
import com.example.data.model.StatusFilter
import com.example.data.model.StatusTag
import com.example.data.model.TvEpisode
import com.example.data.model.UpNextItem
import com.example.data.model.UserMediaState
import com.example.data.model.UserPreferences
import com.example.data.model.ViewMode
import com.example.data.model.buildForYouRecommendations
import com.example.data.model.buildUpNextItems
import com.example.data.model.defaultExploreShowcaseCategories
import com.example.data.model.filterExploreShowcaseEntries
import com.example.data.model.forYouExploreShowcaseCategories
import com.example.data.remote.AiSearchRepository
import com.example.data.remote.AppUpdateUiState
import com.example.data.remote.ByokKeyVault
import com.example.data.remote.ByokLlmClient
import com.example.data.remote.CatalogPageResult
import com.example.data.remote.CatalogRepository
import com.example.data.remote.isNetworkUnavailableError
import com.example.data.remote.GiphyClient
import com.example.data.remote.GiphyGif
import com.example.data.remote.MonologAppUpdateController
import com.example.data.remote.MonologSyncRepository
import com.example.data.remote.PortabilityService
import com.example.data.remote.isSafeExternalMediaUrl
import com.example.data.remote.isValidHandleKey
import com.example.data.remote.profileHandleUpdateKey
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AiSearchUiState {
    data object Idle : AiSearchUiState
    data object Loading : AiSearchUiState
    data class Success(val results: List<AiMatchResult>) : AiSearchUiState
    data class Error(val message: String) : AiSearchUiState
}

enum class MainTab(val label: String) {
    EXPLORE("Explore"),
    FOLDERS("Collection"),
    AI_SEARCH("Search"),
    DISCUSSION("Discussion"),
    MORE("More"),
}

@OptIn(ExperimentalCoroutinesApi::class)
class MonologViewModel(
    private val syncRepository: MonologSyncRepository,
    private val catalogRepository: CatalogRepository,
    private val aiRepository: AiSearchRepository,
    private val portabilityService: PortabilityService,
    val currentUserId: String,
    private val giphyClient: GiphyClient = GiphyClient(),
    private val byokKeyVault: ByokKeyVault? = null,
    private val byokLlmClient: ByokLlmClient = ByokLlmClient(),
    private val appUpdateController: MonologAppUpdateController,
) : ViewModel() {

    val appUpdateState: StateFlow<AppUpdateUiState> = appUpdateController.state

    val isOmdbConfigured: Boolean
        get() = catalogRepository.isOmdbConfigured()

    val isGiphyConfigured: Boolean
        get() = giphyClient.isConfigured()

    val preferences: StateFlow<UserPreferences> = syncRepository.observePreferences()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserPreferences())

    val cachedMedia: StateFlow<List<MediaEntry>> = catalogRepository.observeCachedMedia()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val mediaById: StateFlow<Map<String, MediaEntry>> = cachedMedia
        .map { list -> list.associateBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val cachedArtists: StateFlow<List<ArtistProfile>> = catalogRepository.observeCachedArtists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val artistById: StateFlow<Map<String, ArtistProfile>> = cachedArtists
        .map { list -> list.associateBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val mediaStates: StateFlow<Map<String, UserMediaState>> = syncRepository.observeMediaStates()
        .map { list -> list.associateBy { it.mediaId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val episodeProgress: StateFlow<Map<String, Set<String>>> = syncRepository.observeEpisodeProgress()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    private val dismissedTitleIds: StateFlow<Set<String>> = syncRepository.observeDismissedTitles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val swipeDiscoverySeenIds: StateFlow<Set<String>> = syncRepository.observeSwipeDiscoverySeen()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val swipeTutorialCompleted: StateFlow<Boolean> = syncRepository.observeSwipeTutorialCompleted()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val upNextShows: StateFlow<List<UpNextItem>> = combine(
        cachedMedia,
        mediaStates,
        episodeProgress,
    ) { catalog, states, progress ->
        buildUpNextItems(catalog, states, progress)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val playlists: StateFlow<List<PlaylistCollection>> = syncRepository.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val savedCollections: StateFlow<List<PlaylistCollection>> = syncRepository.observeSavedCollections()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val localDiscussions: StateFlow<List<DiscussionThread>> = syncRepository.observeDiscussions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val remoteCommunityPosts: StateFlow<List<DiscussionThread>> = syncRepository.observeCommunityPosts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _upvotedPostIds = MutableStateFlow<Set<String>>(emptySet())
    private val _likedCommentIds = MutableStateFlow<Set<String>>(emptySet())

    val discussions: StateFlow<List<DiscussionThread>> = combine(
        remoteCommunityPosts,
        localDiscussions,
        _upvotedPostIds,
        preferences,
    ) { remote, local, upvoted, prefs ->
        val base = if (prefs.offlineModeEnabled) {
            local
        } else {
            val remoteIds = remote.map { it.id }.toSet()
            val localExtras = local.filter { it.id !in remoteIds }
            (remote + localExtras).sortedByDescending { it.createdAtEpochMs }
        }
        base.map { thread ->
            val isUp = thread.id in upvoted || thread.upvotedByUser
            thread.copy(upvotedByUser = isUp)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val comments: StateFlow<List<DiscussionComment>> = syncRepository.observeComments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val publicProfiles: StateFlow<List<PublicUserProfile>> = syncRepository.observePublicProfiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val publicCollections: StateFlow<List<PlaylistCollection>> = syncRepository.observePublicCollections()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _publicCollectionsRefreshing = MutableStateFlow(false)
    val publicCollectionsRefreshing: StateFlow<Boolean> = _publicCollectionsRefreshing.asStateFlow()
    private val _publicCollectionsLoadingMore = MutableStateFlow(false)
    val publicCollectionsLoadingMore: StateFlow<Boolean> = _publicCollectionsLoadingMore.asStateFlow()
    private val _canLoadMorePublicCollections = MutableStateFlow(true)
    val canLoadMorePublicCollections: StateFlow<Boolean> = _canLoadMorePublicCollections.asStateFlow()

    private val _communityPostsRefreshing = MutableStateFlow(false)
    val communityPostsRefreshing: StateFlow<Boolean> = _communityPostsRefreshing.asStateFlow()
    private val _communityPostsLoadingMore = MutableStateFlow(false)
    val communityPostsLoadingMore: StateFlow<Boolean> = _communityPostsLoadingMore.asStateFlow()
    private val _canLoadMoreCommunityPosts = MutableStateFlow(true)
    val canLoadMoreCommunityPosts: StateFlow<Boolean> = _canLoadMoreCommunityPosts.asStateFlow()

    val publicReviews: StateFlow<List<PublicReviewItem>> = syncRepository.observePublicReviews()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val snapshots: StateFlow<List<LibrarySnapshot>> = syncRepository.observeSnapshots()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val pendingSyncCount: StateFlow<Int> = syncRepository.observePendingSyncCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    private val _selectedTab = MutableStateFlow(MainTab.EXPLORE)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _exploreSectionTab = MutableStateFlow(ExploreSectionTab.FILMS)
    val exploreSectionTab: StateFlow<ExploreSectionTab> = _exploreSectionTab.asStateFlow()

    private val _showBannerCarousel = MutableStateFlow(false)
    val showBannerCarousel: StateFlow<Boolean> = _showBannerCarousel.asStateFlow()

    private val _reviewsSearchQuery = MutableStateFlow("")
    val reviewsSearchQuery: StateFlow<String> = _reviewsSearchQuery.asStateFlow()

    private val _exploreFilter = MutableStateFlow(ExploreFilterState())
    val exploreFilter: StateFlow<ExploreFilterState> = _exploreFilter.asStateFlow()

    private val _rawExploreFeed = MutableStateFlow<List<MediaEntry>>(emptyList())
    private val _explorePage = MutableStateFlow(1)

    private val _isExploreLoading = MutableStateFlow(true)
    val isExploreLoading: StateFlow<Boolean> = _isExploreLoading.asStateFlow()

    private val _isExploreLoadingMore = MutableStateFlow(false)
    val isExploreLoadingMore: StateFlow<Boolean> = _isExploreLoadingMore.asStateFlow()

    private val _canLoadMoreExplore = MutableStateFlow(true)
    val canLoadMoreExplore: StateFlow<Boolean> = _canLoadMoreExplore.asStateFlow()

    private val _exploreNotice = MutableStateFlow<String?>(null)
    val exploreNotice: StateFlow<String?> = _exploreNotice.asStateFlow()

    private val _exploreNetworkError = MutableStateFlow(false)
    val exploreNetworkError: StateFlow<Boolean> = _exploreNetworkError.asStateFlow()

    private val _exploreShowcase = MutableStateFlow(
        (forYouExploreShowcaseCategories() + defaultExploreShowcaseCategories()).map {
            ExploreCarouselSection(it, isLoading = true)
        },
    )
    val exploreShowcase: StateFlow<List<ExploreCarouselSection>> = combine(
        _exploreShowcase,
        dismissedTitleIds,
    ) { sections, dismissed ->
        sections.map { section ->
            section.copy(entries = section.entries.filterNot { it.id in dismissed })
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        (forYouExploreShowcaseCategories() + defaultExploreShowcaseCategories()).map {
            ExploreCarouselSection(it, isLoading = true)
        },
    )

    private val _exploreCategoryPage = MutableStateFlow(ExploreCategoryPageState())
    val exploreCategoryPage: StateFlow<ExploreCategoryPageState> = combine(
        _exploreCategoryPage,
        dismissedTitleIds,
    ) { page, dismissed ->
        page.copy(entries = page.entries.filterNot { it.id in dismissed })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ExploreCategoryPageState())

    val exploreForYou: StateFlow<List<MediaEntry>> = combine(
        cachedMedia,
        _rawExploreFeed,
        mediaStates,
        playlists,
        dismissedTitleIds,
    ) { cached, raw, states, userPlaylists, dismissed ->
        val libraryIds = states.keys + userPlaylists.flatMap { it.mediaIds }
        buildForYouRecommendations((cached + raw).distinctBy { it.id }, libraryIds, states)
            .filterNot { it.id in dismissed }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _aiFilter = MutableStateFlow(ExploreFilterState())
    val aiFilter: StateFlow<ExploreFilterState> = _aiFilter.asStateFlow()

    private val _aiQuery = MutableStateFlow("")
    val aiQuery: StateFlow<String> = _aiQuery.asStateFlow()

    private val _aiSearchState = MutableStateFlow<AiSearchUiState>(AiSearchUiState.Idle)
    val aiSearchState: StateFlow<AiSearchUiState> = _aiSearchState.asStateFlow()

    // Unified Search Hub state
    private val _searchHubMode = MutableStateFlow(SearchHubMode.SEARCH)
    val searchHubMode: StateFlow<SearchHubMode> = _searchHubMode.asStateFlow()

    private val _searchCategoryTab = MutableStateFlow(SearchCategoryTab.FILMS)
    val searchCategoryTab: StateFlow<SearchCategoryTab> = _searchCategoryTab.asStateFlow()

    private val _searchMediaType = MutableStateFlow<MediaType?>(null)
    val searchMediaType: StateFlow<MediaType?> = _searchMediaType.asStateFlow()

    private val _searchFilter = MutableStateFlow(ExploreFilterState())
    val searchFilter: StateFlow<ExploreFilterState> = _searchFilter.asStateFlow()

    private val _unifiedSearchQuery = MutableStateFlow("")
    val unifiedSearchQuery: StateFlow<String> = _unifiedSearchQuery.asStateFlow()

    private val _unifiedFilmResults = MutableStateFlow<List<MediaEntry>>(emptyList())
    val unifiedFilmResults: StateFlow<List<MediaEntry>> = _unifiedFilmResults.asStateFlow()

    private val _unifiedPeopleResults = MutableStateFlow<List<ArtistProfile>>(emptyList())
    val unifiedPeopleResults: StateFlow<List<ArtistProfile>> = _unifiedPeopleResults.asStateFlow()

    private val _isUnifiedSearching = MutableStateFlow(false)
    val isUnifiedSearching: StateFlow<Boolean> = _isUnifiedSearching.asStateFlow()

    private val _searchHistoryByCategory = MutableStateFlow<Map<SearchCategoryTab, List<String>>>(emptyMap())
    val searchHistoryByCategory: StateFlow<Map<SearchCategoryTab, List<String>>> =
        _searchHistoryByCategory.asStateFlow()

    // BYOK AI state
    private val _fallbackConfiguredProviders = MutableStateFlow<Set<ByokProvider>>(emptySet())
    val configuredByokProviders: StateFlow<Set<ByokProvider>> =
        byokKeyVault?.configuredProviders ?: _fallbackConfiguredProviders.asStateFlow()

    private val _byokTestStatus = MutableStateFlow<Pair<Boolean, String>?>(null)
    val byokTestStatus: StateFlow<Pair<Boolean, String>?> = _byokTestStatus.asStateFlow()

    private val _isTestingByok = MutableStateFlow(false)
    val isTestingByok: StateFlow<Boolean> = _isTestingByok.asStateFlow()

    private val _availableByokModels = MutableStateFlow<List<String>>(emptyList())
    val availableByokModels: StateFlow<List<String>> = _availableByokModels.asStateFlow()

    private val _isFetchingByokModels = MutableStateFlow(false)
    val isFetchingByokModels: StateFlow<Boolean> = _isFetchingByokModels.asStateFlow()

    private val _byokModelsStatus = MutableStateFlow<String?>(null)
    val byokModelsStatus: StateFlow<String?> = _byokModelsStatus.asStateFlow()

    private var byokModelsJob: Job? = null

    private val _discussionQuery = MutableStateFlow("")
    val discussionQuery: StateFlow<String> = _discussionQuery.asStateFlow()

    private val _discussionMediaType = MutableStateFlow<MediaType?>(null)
    val discussionMediaType: StateFlow<MediaType?> = _discussionMediaType.asStateFlow()

    private val _discussionFilter = MutableStateFlow(ExploreFilterState())
    val discussionFilter: StateFlow<ExploreFilterState> = _discussionFilter.asStateFlow()

    private val _discussionSort = MutableStateFlow(DiscussionSortMode.LATEST)
    val discussionSort: StateFlow<DiscussionSortMode> = _discussionSort.asStateFlow()

    private val _discussionPickerResults = MutableStateFlow<List<MediaEntry>>(emptyList())
    val discussionPickerResults: StateFlow<List<MediaEntry>> = _discussionPickerResults.asStateFlow()

    private val _collectionPickerResults = MutableStateFlow<List<MediaEntry>>(emptyList())
    val collectionPickerResults: StateFlow<List<MediaEntry>> = _collectionPickerResults.asStateFlow()
    private var collectionPickerJob: Job? = null

    private val _selectedMediaId = MutableStateFlow<String?>(null)
    val selectedMediaId: StateFlow<String?> = _selectedMediaId.asStateFlow()

    private val _selectedArtistId = MutableStateFlow<String?>(null)
    val selectedArtistId: StateFlow<String?> = _selectedArtistId.asStateFlow()

    private val _selectedDiscussionId = MutableStateFlow<String?>(null)
    val selectedDiscussionId: StateFlow<String?> = _selectedDiscussionId.asStateFlow()

    private val _selectedPublicProfileId = MutableStateFlow<String?>(null)
    val selectedPublicProfileId: StateFlow<String?> = _selectedPublicProfileId.asStateFlow()

    private val _selectedPublicCollection = MutableStateFlow<PlaylistCollection?>(null)
    val selectedPublicCollection: StateFlow<PlaylistCollection?> = _selectedPublicCollection.asStateFlow()

    private val _giphySearchResults = MutableStateFlow<List<GiphyGif>>(emptyList())
    val giphySearchResults: StateFlow<List<GiphyGif>> = _giphySearchResults.asStateFlow()

    private val _isSearchingGiphy = MutableStateFlow(false)
    val isSearchingGiphy: StateFlow<Boolean> = _isSearchingGiphy.asStateFlow()

    val activeDiscussionComments: StateFlow<List<DiscussionComment>> = _selectedDiscussionId
        .flatMapLatest { postId ->
            if (postId.isNullOrBlank()) flowOf(emptyList())
            else combine(
                syncRepository.observeCommunityComments(postId),
                comments,
                _likedCommentIds,
                preferences,
            ) { remote, localAll, liked, prefs ->
                val localForPost = localAll.filter { it.discussionId == postId }
                val base = if (prefs.offlineModeEnabled) {
                    localForPost
                } else {
                    val remoteIds = remote.map { it.id }.toSet()
                    (remote + localForPost.filter { it.id !in remoteIds })
                        .sortedBy { it.createdAtEpochMs }
                }
                base.map { c -> c.copy(likedByUser = c.id in liked || c.likedByUser) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _importPreview = MutableStateFlow<ImportPreview?>(null)
    val importPreview: StateFlow<ImportPreview?> = _importPreview.asStateFlow()

    private val _jsonImportPreview = MutableStateFlow<JsonImportPreview?>(null)
    val jsonImportPreview: StateFlow<JsonImportPreview?> = _jsonImportPreview.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private var exploreJob: Job? = null
    private var exploreShowcaseJob: Job? = null
    private var exploreCategoryJob: Job? = null
    private var exploreCategoryPageNumber: Int = 1
    private var discussionSearchJob: Job? = null
    private var aiSearchJob: Job? = null
    private var unifiedSearchJob: Job? = null
    private var giphyJob: Job? = null

    private val filteredCatalogBase: StateFlow<List<MediaEntry>> = combine(
        _rawExploreFeed,
        mediaById,
        _exploreFilter,
        mediaStates,
        preferences,
    ) { feed, cachedMap, filter, states, prefs ->
        val hydratedFeed = feed.map { cachedMap[it.id] ?: it }
        val isLiveFeed = hydratedFeed.isNotEmpty() || !prefs.offlineModeEnabled
        val base = if (isLiveFeed) {
            hydratedFeed
        } else {
            cachedMap.values.toList()
        }
        applyClientFilters(
            source = base,
            filter = filter,
            states = states,
            defaultSort = prefs.defaultSort,
            applyQueryFilter = !isLiveFeed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val filteredCatalog: StateFlow<List<MediaEntry>> = combine(
        filteredCatalogBase,
        dismissedTitleIds,
    ) { base, dismissed ->
        base.filterNot { it.id in dismissed }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        appUpdateController.checkForUpdates(showPopup = true, silent = true)
        viewModelScope.launch {
            syncRepository.ensureSeeded()
        }
        syncRepository.observeRemoteMediaStates()
            .onEach { res ->
                res.onSuccess { remote ->
                    if (!preferences.value.offlineModeEnabled) {
                        syncRepository.applyRemoteMediaStates(remote)
                        catalogRepository.hydrateMissingIds(remote.map { it.mediaId }, offlineMode = false)
                    }
                }
            }
            .launchIn(viewModelScope)

        syncRepository.observeRemotePlaylists()
            .onEach { res ->
                res.onSuccess { remote ->
                    if (!preferences.value.offlineModeEnabled) {
                        syncRepository.applyRemotePlaylists(remote)
                        catalogRepository.hydrateMissingIds(remote.flatMap { it.mediaIds }, offlineMode = false)
                    }
                }
            }
            .launchIn(viewModelScope)

        syncRepository.observeSearchHistory()
            .onEach { history ->
                _searchHistoryByCategory.value = SearchCategoryTab.entries.associateWith { tab ->
                    history.filter { it.category == tab.name }.map { it.query }
                }
            }
            .launchIn(viewModelScope)

        refreshExploreFeed(debounce = false)
        refreshExploreShowcase()
        loadPublicCollectionsPage(forceRefresh = false)
        loadCommunityPostsPage(forceRefresh = false)
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
        when (tab) {
            MainTab.EXPLORE, MainTab.FOLDERS -> loadPublicCollectionsPage(forceRefresh = false)
            MainTab.DISCUSSION -> loadCommunityPostsPage(forceRefresh = false)
            else -> Unit
        }
    }

    fun refreshPublicCollections() {
        loadPublicCollectionsPage(forceRefresh = true)
    }

    fun loadMorePublicCollections() {
        loadPublicCollectionsPage(forceRefresh = false, loadMore = true)
    }

    private fun loadPublicCollectionsPage(forceRefresh: Boolean, loadMore: Boolean = false) {
        if (loadMore && _publicCollectionsLoadingMore.value) return
        if (!loadMore && _publicCollectionsRefreshing.value && forceRefresh) return
        val prefs = preferences.value
        if (prefs.offlineModeEnabled && forceRefresh) {
            _statusBanner.value = "Turn off Offline Mode to refresh public collections."
            return
        }
        viewModelScope.launch {
            if (loadMore) _publicCollectionsLoadingMore.value = true else _publicCollectionsRefreshing.value = true
            val result = syncRepository.loadPublicCollectionsPage(forceRefresh = forceRefresh, loadMore = loadMore)
            if (loadMore) _publicCollectionsLoadingMore.value = false else _publicCollectionsRefreshing.value = false
            result.fold(
                onSuccess = { count -> if (loadMore) _canLoadMorePublicCollections.value = count > 0 },
                onFailure = { err ->
                    if (forceRefresh) _statusBanner.value = "Could not refresh collections: ${err.localizedMessage ?: "try again"}"
                },
            )
        }
    }

    fun refreshCommunityPosts() {
        loadCommunityPostsPage(forceRefresh = true)
    }

    fun loadMoreCommunityPosts() {
        loadCommunityPostsPage(forceRefresh = false, loadMore = true)
    }

    private fun loadCommunityPostsPage(forceRefresh: Boolean, loadMore: Boolean = false) {
        if (loadMore && _communityPostsLoadingMore.value) return
        if (!loadMore && _communityPostsRefreshing.value && forceRefresh) return
        val prefs = preferences.value
        if (prefs.offlineModeEnabled && forceRefresh) {
            _statusBanner.value = "Turn off Offline Mode to refresh discussion posts."
            return
        }
        viewModelScope.launch {
            if (loadMore) _communityPostsLoadingMore.value = true else _communityPostsRefreshing.value = true
            val result = syncRepository.loadCommunityPostsPage(forceRefresh = forceRefresh, loadMore = loadMore)
            if (loadMore) _communityPostsLoadingMore.value = false else _communityPostsRefreshing.value = false
            result.fold(
                onSuccess = { count -> if (loadMore) _canLoadMoreCommunityPosts.value = count > 0 },
                onFailure = { err ->
                    if (forceRefresh) _statusBanner.value = "Could not refresh discussion: ${err.localizedMessage ?: "try again"}"
                },
            )
        }
    }

    fun selectExploreSectionTab(tab: ExploreSectionTab) {
        _exploreSectionTab.value = tab
    }

    fun toggleBannerCarousel() {
        _showBannerCarousel.value = !_showBannerCarousel.value
    }

    fun setReviewsSearchQuery(query: String) {
        _reviewsSearchQuery.value = query
    }

    fun openPublicProfile(userId: String?) {
        _selectedPublicProfileId.value = userId
    }

     fun openPublicCollection(collection: PlaylistCollection?) {
         _selectedPublicCollection.value = collection
         if (collection != null && !preferences.value.offlineModeEnabled) {
             viewModelScope.launch {
                 catalogRepository.hydrateMissingIds(collection.mediaIds.take(24), offlineMode = false)
             }
         }
     }

    fun openPublicCollectionById(collectionId: String) {
        val id = collectionId.trim()
        if (id.isBlank()) return
        viewModelScope.launch {
            val prefs = preferences.value
            if (prefs.offlineModeEnabled) {
                _statusBanner.value = "Turn off Offline Mode to open shared collections."
                return@launch
            }
            syncRepository.fetchPublicCollection(id).fold(
                onSuccess = { collection ->
                    if (collection == null) {
                        _statusBanner.value = "Collection not found or is no longer public."
                    } else {
                        openPublicCollection(collection)
                    }
                },
                onFailure = { err ->
                    _statusBanner.value = "Could not open shared collection: ${err.localizedMessage ?: "try again"}"
                },
            )
        }
    }

    fun toggleSavedCollection(collection: PlaylistCollection) {
        val currentlySaved = savedCollections.value.any { it.id == collection.id }
        val canTrackRemoteCount = collection.ownerId.isNotBlank() && collection.ownerId != currentUserId
        viewModelScope.launch {
            val result = if (currentlySaved) {
                syncRepository.deleteSavedCollection(collection.id)
            } else {
                syncRepository.savePublicCollection(collection)
            }
            result.fold(
                onSuccess = {
                    val prefs = preferences.value
                    if (canTrackRemoteCount && !prefs.offlineModeEnabled) {
                        val countResult = syncRepository.updatePublicCollectionSaveCount(
                            collectionId = collection.id,
                            increment = !currentlySaved,
                        )
                        countResult.fold(
                            onSuccess = { nextCount ->
                                if (!currentlySaved) {
                                    syncRepository.savePublicCollection(
                                        collection.copy(saveCount = nextCount),
                                    )
                                }
                                _statusBanner.value = if (currentlySaved) {
                                    "Collection removed from saved"
                                } else {
                                    "Collection saved · $nextCount saves"
                                }
                            },
                            onFailure = { err ->
                                _statusBanner.value = if (currentlySaved) {
                                    "Collection removed locally · save count sync pending"
                                } else {
                                    "Collection saved locally · save count sync pending: ${err.localizedMessage ?: "try again"}"
                                }
                            },
                        )
                    } else {
                        _statusBanner.value = if (currentlySaved) {
                            "Collection removed from saved"
                        } else {
                            "Collection saved"
                        }
                    }
                },
                onFailure = { err ->
                    _statusBanner.value = "Could not update saved collections: ${err.localizedMessage ?: "try again"}"
                },
            )
        }
    }

    fun openPostFromProfile(postId: String) {
        _selectedPublicProfileId.value = null
        _selectedPublicCollection.value = null
        _selectedDiscussionId.value = postId
        _selectedTab.value = MainTab.DISCUSSION
    }

    fun setEpisodeWatched(mediaId: String, seasonNumber: Int, episodeNumber: Int, watched: Boolean) {
        viewModelScope.launch {
            syncRepository.setEpisodeWatched(mediaId, seasonNumber, episodeNumber, watched)
        }
    }

    fun setSeasonProgress(
        mediaId: String,
        seasonNumber: Int,
        episodes: List<TvEpisode>,
        watchedCount: Int,
    ) {
        viewModelScope.launch {
            syncRepository.setSeasonEpisodeProgress(
                mediaId = mediaId,
                seasonNumber = seasonNumber,
                episodeNumbers = episodes.sortedBy { it.episodeNumber }.map { it.episodeNumber },
                watchedCount = watchedCount,
            )
        }
    }

    fun markUpNextEpisodeWatched(item: UpNextItem) {
        setEpisodeWatched(
            mediaId = item.show.id,
            seasonNumber = item.seasonNumber,
            episodeNumber = item.episode.episodeNumber,
            watched = true,
        )
    }

    fun openMediaDetail(mediaId: String?) {
        _selectedMediaId.value = mediaId
        if (mediaId != null) {
            viewModelScope.launch {
                catalogRepository.ensureMediaHydrated(mediaId, preferences.value.offlineModeEnabled)
            }
        }
    }

    fun openArtistProfile(artistId: String?) {
        _selectedArtistId.value = artistId
        if (artistId != null) {
            viewModelScope.launch {
                catalogRepository.ensureArtistHydrated(artistId, preferences.value.offlineModeEnabled)
            }
        }
    }

    fun openDiscussionThread(discussionId: String?) {
        _selectedDiscussionId.value = discussionId
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun searchGifs(query: String) {
        giphyJob?.cancel()
        giphyJob = viewModelScope.launch {
            delay(300L)
            _isSearchingGiphy.value = true
            giphyClient.searchGifs(query).fold(
                onSuccess = { _giphySearchResults.value = it },
                onFailure = { _giphySearchResults.value = emptyList() },
            )
            _isSearchingGiphy.value = false
        }
    }

    fun clearGiphyResults() {
        _giphySearchResults.value = emptyList()
    }

    fun updateExploreFilter(transform: (ExploreFilterState) -> ExploreFilterState) {
        val prev = _exploreFilter.value
        val next = transform(prev)
        _exploreFilter.value = next
        val queryChanged = prev.query != next.query
        val serverFilterChanged = prev.selectedMediaType != next.selectedMediaType ||
            prev.selectedPlatform != next.selectedPlatform ||
            prev.selectedGenre != next.selectedGenre ||
            prev.selectedLanguage != next.selectedLanguage ||
            prev.minRating != next.minRating ||
            prev.yearFrom != next.yearFrom ||
            prev.yearTo != next.yearTo ||
            prev.sortOrder != next.sortOrder ||
            queryChanged
        if (serverFilterChanged) {
            refreshExploreFeed(debounce = queryChanged)
        }
    }

    fun resetExploreFilters() {
        _exploreFilter.value = ExploreFilterState()
        refreshExploreFeed(debounce = false)
    }

    fun refreshExploreFeed(debounce: Boolean = false, forceOffline: Boolean = false) {
        exploreJob?.cancel()
        exploreJob = viewModelScope.launch {
            if (debounce) delay(350L)
            _isExploreLoading.value = true
            _explorePage.value = 1
            val prefs = preferences.value
            val offline = prefs.offlineModeEnabled || forceOffline
            val filter = _exploreFilter.value
            val result = runCatching {
                catalogRepository.loadCatalogPage(
                    filter = filter,
                    page = 1,
                    defaultSort = prefs.defaultSort,
                    offlineMode = offline,
                )
            }.getOrElse { error ->
                CatalogPageResult(
                    entries = emptyList(),
                    warningMessage = "Unable to reach catalog APIs. Try again.",
                    networkUnavailable = isNetworkUnavailableError(error),
                )
            }
            _rawExploreFeed.value = result.entries
            _exploreNetworkError.value = result.networkUnavailable && result.entries.isEmpty()
            _exploreNotice.value = if (result.networkUnavailable) null else result.warningMessage
            _canLoadMoreExplore.value = !offline && result.entries.isNotEmpty()
            _isExploreLoading.value = false
        }
    }

    private suspend fun loadForYouEntries(
        category: ExploreShowcaseCategory,
        prefs: UserPreferences,
        offline: Boolean,
    ): Pair<List<MediaEntry>, String?> {
        val base = runCatching {
            catalogRepository.loadCatalogPage(
                filter = category.filter,
                page = 1,
                defaultSort = prefs.defaultSort,
                offlineMode = offline,
            )
        }.getOrNull()
        val source = if (offline) {
            cachedMedia.value
        } else {
            (cachedMedia.value + _rawExploreFeed.value + base?.entries.orEmpty()).distinctBy { it.id }
        }
        val libraryIds = mediaStates.value.keys + playlists.value.flatMap { it.mediaIds }
        val type = category.filter.selectedMediaType
        val entries = buildForYouRecommendations(
            candidates = source,
            libraryIds = libraryIds,
            states = mediaStates.value,
            limit = 80,
        )
            .filter { type == null || it.mediaType == type }
            .filterNot { it.id in dismissedTitleIds.value }
            .take(12)
        val error = if (entries.isEmpty()) {
            base?.warningMessage ?: "No titles available in this category right now."
        } else {
            null
        }
        return entries to error
    }

    fun refreshExploreShowcase(forceOffline: Boolean = false) {
        exploreShowcaseJob?.cancel()
        exploreShowcaseJob = viewModelScope.launch {
            val prefs = preferences.value
            val offline = prefs.offlineModeEnabled || forceOffline
            val categories = forYouExploreShowcaseCategories() + defaultExploreShowcaseCategories()
            _exploreShowcase.value = categories.map { ExploreCarouselSection(it, isLoading = true) }
            val sections = coroutineScope {
                categories.map { category ->
                    async {
                        if (category.id.startsWith("for_you_")) {
                            val (entries, errorMessage) = loadForYouEntries(category, prefs, offline)
                            ExploreCarouselSection(
                                category = category,
                                entries = entries,
                                isLoading = false,
                                errorMessage = errorMessage,
                            )
                        } else {
                            val result = runCatching {
                                catalogRepository.loadCatalogPage(
                                    filter = category.filter,
                                    page = 1,
                                    defaultSort = prefs.defaultSort,
                                    offlineMode = offline,
                                )
                            }.getOrNull()
                            val source = if (offline) cachedMedia.value else result?.entries.orEmpty()
                            val entries = filterExploreShowcaseEntries(source, category.filter).take(12)
                            ExploreCarouselSection(
                                category = category,
                                entries = entries,
                                isLoading = false,
                                errorMessage = if (entries.isEmpty()) {
                                    result?.warningMessage ?: "No titles available in this category right now."
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }.awaitAll()
            }
            _exploreShowcase.value = sections
        }
    }

    fun openExploreCategory(category: ExploreShowcaseCategory, forceOffline: Boolean = false) {
        exploreCategoryJob?.cancel()
        exploreCategoryPageNumber = 1
        _exploreCategoryPage.value = ExploreCategoryPageState(category = category, isLoading = true)
        exploreCategoryJob = viewModelScope.launch {
            val prefs = preferences.value
            val offline = prefs.offlineModeEnabled || forceOffline
            if (category.id.startsWith("for_you_")) {
                val (entries, errorMessage) = loadForYouEntries(category, prefs, offline)
                _exploreCategoryPage.value = ExploreCategoryPageState(
                    category = category,
                    entries = entries,
                    isLoading = false,
                    canLoadMore = false,
                    errorMessage = errorMessage,
                    networkError = entries.isEmpty() && !offline && errorMessage?.contains("internet", ignoreCase = true) == true,
                )
                return@launch
            }
            val result = runCatching {
                catalogRepository.loadCatalogPage(
                    filter = category.filter,
                    page = 1,
                    defaultSort = prefs.defaultSort,
                    offlineMode = offline,
                )
            }.getOrNull()
            val source = if (offline) cachedMedia.value else result?.entries.orEmpty()
            val entries = filterExploreShowcaseEntries(source, category.filter)
            _exploreCategoryPage.value = ExploreCategoryPageState(
                category = category,
                entries = entries,
                isLoading = false,
                canLoadMore = !offline && result?.entries.orEmpty().isNotEmpty(),
                errorMessage = if (entries.isEmpty()) {
                    result?.warningMessage ?: "No titles found in this category."
                } else {
                    null
                },
                networkError = entries.isEmpty() && result?.networkUnavailable == true,
            )
        }
    }

    fun switchToOfflineMode() {
        val next = preferences.value.copy(offlineModeEnabled = true)
        viewModelScope.launch { syncRepository.savePreferences(next) }
        _exploreNetworkError.value = false
        refreshExploreFeed(debounce = false, forceOffline = true)
        refreshExploreShowcase(forceOffline = true)
        _exploreCategoryPage.value.category?.let { openExploreCategory(it, forceOffline = true) }
    }

    fun loadMoreExploreCategory() {
        val current = _exploreCategoryPage.value
        val category = current.category ?: return
        if (current.isLoading || current.isLoadingMore || !current.canLoadMore) return
        exploreCategoryJob = viewModelScope.launch {
            _exploreCategoryPage.value = current.copy(isLoadingMore = true)
            val prefs = preferences.value
            val nextPage = exploreCategoryPageNumber + 1
            val result = runCatching {
                catalogRepository.loadCatalogPage(
                    filter = category.filter,
                    page = nextPage,
                    defaultSort = prefs.defaultSort,
                    offlineMode = false,
                )
            }.getOrNull()
            val incoming = filterExploreShowcaseEntries(result?.entries.orEmpty(), category.filter)
            if (incoming.isEmpty()) {
                _exploreCategoryPage.value = _exploreCategoryPage.value.copy(
                    isLoadingMore = false,
                    canLoadMore = false,
                )
            } else {
                exploreCategoryPageNumber = nextPage
                _exploreCategoryPage.value = _exploreCategoryPage.value.copy(
                    entries = (current.entries + incoming).distinctBy { it.id },
                    isLoadingMore = false,
                )
            }
        }
    }

    fun closeExploreCategory() {
        exploreCategoryJob?.cancel()
        _exploreCategoryPage.value = ExploreCategoryPageState()
    }

    fun loadNextExplorePage() {
        if (_isExploreLoading.value || _isExploreLoadingMore.value || !_canLoadMoreExplore.value) return
        if (preferences.value.offlineModeEnabled) return
        viewModelScope.launch {
            _isExploreLoadingMore.value = true
            val nextPage = _explorePage.value + 1
            val prefs = preferences.value
            val result = catalogRepository.loadCatalogPage(
                filter = _exploreFilter.value,
                page = nextPage,
                defaultSort = prefs.defaultSort,
                offlineMode = false,
            )
            if (result.entries.isEmpty()) {
                _canLoadMoreExplore.value = false
            } else {
                val combined = (_rawExploreFeed.value + result.entries).distinctBy { it.id }
                _rawExploreFeed.value = combined
                _explorePage.value = nextPage
            }
            _isExploreLoadingMore.value = false
        }
    }

    fun setSearchHubMode(mode: SearchHubMode) {
        _searchHubMode.value = mode
    }

     fun setSearchCategoryTab(tab: SearchCategoryTab) {
         _searchCategoryTab.value = tab
         if (_unifiedSearchQuery.value.trim().length >= 2 &&
             (tab == SearchCategoryTab.CAST_CREW || tab == SearchCategoryTab.DIRECTORS || tab == SearchCategoryTab.FILMS)
         ) {
             runUnifiedSearch(_unifiedSearchQuery.value, debounce = false)
         }
     }

    fun setSearchMediaType(type: MediaType?) {
        _searchMediaType.value = type
        _searchFilter.value = _searchFilter.value.copy(selectedMediaType = type, selectedGenre = null)
    }

    fun updateSearchFilter(transform: (ExploreFilterState) -> ExploreFilterState) {
        _searchFilter.value = transform(_searchFilter.value)
        _searchMediaType.value = _searchFilter.value.selectedMediaType
    }

    fun resetSearchFilters() {
        _searchFilter.value = ExploreFilterState()
        _searchMediaType.value = null
    }

    fun setUnifiedSearchQuery(query: String) {
        _unifiedSearchQuery.value = query
        runUnifiedSearch(query, debounce = true)
    }

    fun runUnifiedSearch(customQuery: String? = null, debounce: Boolean = false) {
        val q = (customQuery ?: _unifiedSearchQuery.value).trim()
        if (customQuery != null) _unifiedSearchQuery.value = customQuery
        unifiedSearchJob?.cancel()
        if (q.isBlank()) {
            _unifiedFilmResults.value = emptyList()
            _unifiedPeopleResults.value = emptyList()
            _isUnifiedSearching.value = false
            return
        }
        val searchCategory = _searchCategoryTab.value
        unifiedSearchJob = viewModelScope.launch {
            if (debounce) delay(320L)
            _isUnifiedSearching.value = true
            val offline = preferences.value.offlineModeEnabled
            try {
                coroutineScope {
                    val filmsDef = async { catalogRepository.searchAcrossAllSources(q, offline) }
                    val peopleDef = async {
                        catalogRepository.searchPeopleAcrossSources(
                            query = q,
                            directorsOnly = searchCategory == SearchCategoryTab.DIRECTORS,
                            offlineMode = offline,
                        )
                    }
                    _unifiedFilmResults.value = filmsDef.await()
                    _unifiedPeopleResults.value = peopleDef.await()
                }
                if (q.length >= 2) {
                    syncRepository.recordSearchHistory(searchCategory.name, q)
                }
            } finally {
                _isUnifiedSearching.value = false
            }
        }
    }

    fun removeSearchHistory(category: SearchCategoryTab, query: String) {
        viewModelScope.launch {
            syncRepository.removeSearchHistory(category.name, query)
        }
    }

    fun clearSearchHistory(category: SearchCategoryTab) {
        viewModelScope.launch {
            syncRepository.clearSearchHistory(category.name)
        }
    }

    fun activeAiProviderLabel(prefs: UserPreferences = preferences.value): String {
        val provider = prefs.byokProvider
        val hasKey = byokKeyVault?.hasKey(provider) == true
        return if (provider != ByokProvider.BUILT_IN && hasKey) {
            val modelName = prefs.byokModel.ifBlank { provider.effectiveCuratedModels(prefs.openCodePlan).firstOrNull().orEmpty() }
            val providerName = if (provider == ByokProvider.OPENCODE) prefs.openCodePlan.label else provider.shortLabel
            if (modelName.isNotBlank()) "BYOK · $providerName ($modelName)" else "BYOK · $providerName"
        } else {
            "No BYOK provider configured"
        }
    }

    fun hasSavedByokKey(provider: ByokProvider): Boolean = byokKeyVault?.hasKey(provider) == true

    fun saveByokConfig(
        provider: ByokProvider,
        model: String,
        customBaseUrl: String,
        newApiKeyInput: String?,
        openCodePlan: OpenCodePlan = preferences.value.openCodePlan,
    ) {
        if (provider == ByokProvider.BUILT_IN) {
            _statusBanner.value = "Choose a BYOK provider to configure."
            return
        }
        if (provider.requiresKey && !newApiKeyInput.isNullOrBlank()) {
            byokKeyVault?.saveKey(provider, newApiKeyInput.trim())
                ?.onFailure { err ->
                    _statusBanner.value = "Failed to encrypt key: ${err.localizedMessage}"
                    return
                }
        }
        val resolvedModel = model.trim().ifBlank { provider.effectiveCuratedModels(openCodePlan).firstOrNull().orEmpty() }
        updatePreferences { p ->
            p.copy(
                byokProvider = provider,
                openCodePlan = openCodePlan,
                byokModel = resolvedModel,
                byokCustomBaseUrl = customBaseUrl.trim(),
            )
        }
        _byokTestStatus.value = null
        val displayLabel = if (provider == ByokProvider.OPENCODE) openCodePlan.label else provider.shortLabel
        _statusBanner.value = "Saved $displayLabel settings on device"
    }

    fun deleteByokKey(provider: ByokProvider) {
        byokKeyVault?.deleteKey(provider)
        _byokTestStatus.value = null
        _availableByokModels.value = emptyList()
        _byokModelsStatus.value = null
        if (preferences.value.byokProvider == provider) {
            updatePreferences { p -> p.copy(byokProvider = ByokProvider.OPENAI, byokModel = "") }
        }
        _statusBanner.value = "Removed ${provider.shortLabel} API key from device"
    }

    fun fetchByokModels(
        provider: ByokProvider,
        openCodePlan: OpenCodePlan,
        customBaseUrl: String,
        apiKeyInput: String,
    ) {
        byokModelsJob?.cancel()
        val keyToUse = apiKeyInput.trim().ifBlank { byokKeyVault?.getKey(provider).orEmpty() }
        val fallbackModels = provider.effectiveCuratedModels(openCodePlan)
        if (keyToUse.isBlank()) {
            _availableByokModels.value = fallbackModels
            _byokModelsStatus.value = if (fallbackModels.isNotEmpty()) {
                "Showing curated list — add API key to load your plan models"
            } else {
                "Add an API key to load models"
            }
            _isFetchingByokModels.value = false
            return
        }
        byokModelsJob = viewModelScope.launch {
            _isFetchingByokModels.value = true
            _byokModelsStatus.value = "Loading models..."
            val res = byokLlmClient.fetchAvailableModels(
                provider = provider,
                apiKey = keyToUse,
                openCodePlan = openCodePlan,
                customBaseUrl = customBaseUrl,
            )
            _isFetchingByokModels.value = false
            res.fold(
                onSuccess = { fetched ->
                    _availableByokModels.value = fetched
                    _byokModelsStatus.value = "${fetched.size} models loaded"
                },
                onFailure = { err ->
                    _availableByokModels.value = fallbackModels
                    val hint = err.localizedMessage?.take(90) ?: "Could not load live list"
                    _byokModelsStatus.value = if (fallbackModels.isNotEmpty()) {
                        "Using curated list ($hint)"
                    } else {
                        hint
                    }
                },
            )
        }
    }

    fun clearByokModelsState() {
        byokModelsJob?.cancel()
        _availableByokModels.value = emptyList()
        _byokModelsStatus.value = null
        _isFetchingByokModels.value = false
    }

    fun testByokConnection(
        provider: ByokProvider,
        model: String,
        customBaseUrl: String,
        apiKeyInput: String,
        openCodePlan: OpenCodePlan = preferences.value.openCodePlan,
    ) {
        val keyToUse = apiKeyInput.trim().ifBlank { byokKeyVault?.getKey(provider).orEmpty() }
        viewModelScope.launch {
            _isTestingByok.value = true
            _byokTestStatus.value = null
            val res = byokLlmClient.testConnection(
                provider = provider,
                apiKey = keyToUse,
                model = model,
                customBaseUrl = customBaseUrl,
                openCodePlan = openCodePlan,
            )
            _isTestingByok.value = false
            res.fold(
                onSuccess = { msg -> _byokTestStatus.value = true to msg },
                onFailure = { err -> _byokTestStatus.value = false to (err.localizedMessage ?: "Connection failed") },
            )
        }
    }

    fun clearByokTestStatus() {
        _byokTestStatus.value = null
    }

    fun updateAiFilter(transform: (ExploreFilterState) -> ExploreFilterState) {
        _aiFilter.value = transform(_aiFilter.value)
    }

    fun resetAiFilters() {
        _aiFilter.value = ExploreFilterState()
    }

    fun setAiQuery(query: String) {
        _aiQuery.value = query
    }

    fun runAiStorySearch(customQuery: String? = null) {
        val query = (customQuery ?: _aiQuery.value).trim()
        if (customQuery != null) _aiQuery.value = customQuery
        if (query.isBlank()) {
            _aiSearchState.value = AiSearchUiState.Idle
            return
        }
        aiSearchJob?.cancel()
        aiSearchJob = viewModelScope.launch {
            _aiSearchState.value = AiSearchUiState.Loading
            val prefs = preferences.value
            val states = mediaStates.value
            val filter = _aiFilter.value

            if (prefs.offlineModeEnabled) {
                val eligibleCached = applyClientFilters(
                    source = cachedMedia.value,
                    filter = filter.copy(query = ""),
                    states = states,
                    defaultSort = prefs.defaultSort,
                ).filter { entry ->
                    prefs.aiIncludePlanToWatch || states[entry.id]?.statusTag != StatusTag.PLAN_TO_WATCH
                }
                val offlineResults = aiRepository.offlineMatch(query, eligibleCached, prefs.aiMatchThreshold)
                _aiSearchState.value = AiSearchUiState.Success(offlineResults)
                return@launch
            }

            val customKey = if (prefs.byokProvider != ByokProvider.BUILT_IN) {
                byokKeyVault?.getKey(prefs.byokProvider)
            } else {
                null
            }
            if (prefs.byokProvider == ByokProvider.BUILT_IN || customKey.isNullOrBlank()) {
                _aiSearchState.value = AiSearchUiState.Error(
                    "Configure a BYOK provider and API key in More → AI & Providers to use AI Search.",
                )
                return@launch
            }
            val identifiedResult = byokLlmClient.identifyMatchingStories(
                provider = prefs.byokProvider,
                apiKey = customKey,
                model = prefs.byokModel,
                customBaseUrl = prefs.byokCustomBaseUrl,
                query = query,
                filter = filter,
                minThreshold = prefs.aiMatchThreshold,
                openCodePlan = prefs.openCodePlan,
            )
            val suggestions = identifiedResult.getOrElse { error ->
                _aiSearchState.value = AiSearchUiState.Error(
                    error.localizedMessage ?: "AI story search failed.",
                )
                return@launch
            }

            if (suggestions.isEmpty()) {
                _aiSearchState.value = AiSearchUiState.Success(emptyList())
                return@launch
            }

            val resolutionBatch = catalogRepository.resolveAiSuggestions(suggestions)

            // If user filtered by a specific streaming platform, hydrate matched entries so real watch providers populate.
            if (filter.selectedPlatform != null && resolutionBatch.matches.isNotEmpty()) {
                coroutineScope {
                    resolutionBatch.matches.map { resolved ->
                        async {
                            catalogRepository.ensureMediaHydrated(resolved.entry.id, offlineMode = false)
                        }
                    }.awaitAll()
                }
            }

            val latestById = mediaById.value
            val filterForResolved = filter.copy(query = "")

            val liveMatched = resolutionBatch.matches.mapNotNull { (suggestion, baseEntry) ->
                val entry = latestById[baseEntry.id] ?: baseEntry
                val state = states[entry.id]
                val passesPlanToWatch = prefs.aiIncludePlanToWatch || state?.statusTag != StatusTag.PLAN_TO_WATCH
                val passesFilters = applyClientFilters(
                    source = listOf(entry),
                    filter = filterForResolved,
                    states = states,
                    defaultSort = SortOrder.DEFAULT,
                ).isNotEmpty()
                if (passesPlanToWatch && passesFilters) {
                    AiMatchResult(
                        entry = entry,
                        relevancePercent = suggestion.relevancePercent,
                        explanation = suggestion.explanation,
                        fromOfflineFallback = false,
                    )
                } else {
                    null
                }
            }

            if (liveMatched.isEmpty() && resolutionBatch.tmdbKeyMissing && suggestions.any { it.mediaType != MediaType.ANIME }) {
                val topTitles = suggestions.take(3).joinToString(", ") { it.title }
                _aiSearchState.value = AiSearchUiState.Error(
                    "Gemini matched $topTitles, but TMDB_API_KEY is missing in AI Studio Secrets to fetch Movie & TV metadata and original posters.",
                )
                return@launch
            }

            // Fallback to cached entries matching Gemini's suggested titles if live network lookup failed for all items.
            val finalResults = if (liveMatched.isEmpty()) {
                val cachedList = cachedMedia.value
                suggestions.mapNotNull { suggestion ->
                    val normTarget = suggestion.title.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
                    val hit = cachedList.firstOrNull { entry ->
                        entry.mediaType == suggestion.mediaType &&
                            entry.title.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim() == normTarget
                    } ?: return@mapNotNull null
                    val passesPlanToWatch = prefs.aiIncludePlanToWatch || states[hit.id]?.statusTag != StatusTag.PLAN_TO_WATCH
                    val passesFilters = applyClientFilters(listOf(hit), filterForResolved, states, SortOrder.DEFAULT).isNotEmpty()
                    if (passesPlanToWatch && passesFilters) {
                        AiMatchResult(
                            entry = hit,
                            relevancePercent = suggestion.relevancePercent,
                            explanation = suggestion.explanation,
                            fromOfflineFallback = false,
                        )
                    } else {
                        null
                    }
                }
            } else {
                liveMatched
            }

            _aiSearchState.value = AiSearchUiState.Success(
                finalResults.sortedByDescending { it.relevancePercent },
            )
        }
    }

    fun searchTitlesForDiscussionPicker(query: String) {
        discussionSearchJob?.cancel()
        discussionSearchJob = viewModelScope.launch {
            delay(300L)
            val results = catalogRepository.searchAcrossAllSources(
                query = query,
                offlineMode = preferences.value.offlineModeEnabled,
            )
            _discussionPickerResults.value = results.take(20)
        }
    }

    // Strict 1-to-1 Status Tag Assignment
    fun markSwipeSeen(mediaId: String, action: String) {
        viewModelScope.launch { syncRepository.markSwipeDiscoverySeen(mediaId, action) }
    }

    fun unmarkSwipeSeen(mediaId: String) {
        viewModelScope.launch { syncRepository.unmarkSwipeDiscoverySeen(mediaId) }
    }

    fun resetSwipeDiscoveryProgress() {
        viewModelScope.launch { syncRepository.clearSwipeDiscoverySeen() }
    }

    fun completeSwipeTutorial() {
        viewModelScope.launch { syncRepository.setSwipeTutorialCompleted(true) }
    }

    fun ignoreTitleForNow(mediaId: String) {
        viewModelScope.launch {
            syncRepository.dismissTitleForNow(mediaId)
            _statusBanner.value = "Hidden from Explore for now"
        }
    }

    fun restoreIgnoredTitle(mediaId: String) {
        viewModelScope.launch {
            syncRepository.restoreDismissedTitle(mediaId)
        }
    }

    fun setMediaStatus(mediaId: String, statusTag: StatusTag?) {
        val current = mediaStates.value[mediaId] ?: UserMediaState(mediaId = mediaId)
        val next = current.copy(statusTag = statusTag)
        viewModelScope.launch {
            syncRepository.upsertMediaState(next, preferences.value.offlineModeEnabled)
        }
    }

    fun setMediaRatingAndReview(mediaId: String, rating: Int?, reviewText: String) {
        val current = mediaStates.value[mediaId] ?: UserMediaState(mediaId = mediaId)
        val cleanReview = reviewText.trim()
        val next = current.copy(
            rating = rating?.coerceIn(1, 10),
            reviewText = cleanReview,
        )
        viewModelScope.launch {
            val prefs = preferences.value
            syncRepository.upsertMediaState(next, prefs.offlineModeEnabled)
            if (!prefs.offlineModeEnabled) {
                val entry = mediaById.value[mediaId]
                if (entry != null) {
                    if (cleanReview.isNotBlank()) {
                        syncRepository.pushPublicReview(entry, next, prefs)
                    } else {
                        syncRepository.deletePublicReview(mediaId)
                    }
                }
                pushCurrentPublicProfile(prefs)
            }
            _statusBanner.value = "Review saved"
        }
    }

    fun deleteMediaReview(mediaId: String) {
        val current = mediaStates.value[mediaId] ?: return
        val next = current.copy(rating = null, reviewText = "")
        viewModelScope.launch {
            val prefs = preferences.value
            syncRepository.upsertMediaState(next, prefs.offlineModeEnabled)
            if (!prefs.offlineModeEnabled) {
                syncRepository.deletePublicReview(mediaId)
                pushCurrentPublicProfile(prefs)
            }
            _statusBanner.value = "Review deleted"
        }
    }

    // Many-to-Many Collections
    fun createPlaylist(
        name: String,
        initialMediaId: String? = null,
        isPublic: Boolean = false,
        description: String = "",
    ) {
        val clean = name.trim()
        if (clean.isBlank()) return
        val prefs = preferences.value
        val pl = PlaylistCollection(
            id = "pl_${UUID.randomUUID().toString().take(8)}",
            name = clean,
            sortMode = PlaylistSortMode.CUSTOM,
            mediaIds = listOfNotNull(initialMediaId),
            isPublic = isPublic,
            description = description.trim().take(300),
            ownerId = currentUserId,
            ownerName = prefs.displayName,
            ownerHandle = prefs.handle,
        )
        viewModelScope.launch {
            syncRepository.upsertPlaylist(pl, prefs.offlineModeEnabled)
            if (isPublic && !prefs.offlineModeEnabled) {
                syncCollectionToPublic(pl, prefs)
                pushCurrentPublicProfile(prefs)
            }
            _statusBanner.value = if (isPublic) "Published collection \"$clean\"" else "Created collection \"$clean\""
        }
    }

    fun updatePlaylistDetails(
        playlist: PlaylistCollection,
        newName: String,
        description: String,
        isPublic: Boolean,
    ) {
        val clean = newName.trim().ifBlank { playlist.name }
        val updated = playlist.copy(
            name = clean,
            description = description.trim().take(300),
            isPublic = isPublic,
        )
        viewModelScope.launch {
            val prefs = preferences.value
            syncRepository.upsertPlaylist(updated, prefs.offlineModeEnabled)
            if (!prefs.offlineModeEnabled) {
                if (isPublic) {
                    syncCollectionToPublic(updated, prefs)
                } else {
                    syncRepository.deletePublicCollection(updated.id)
                }
                pushCurrentPublicProfile(prefs)
            }
            _statusBanner.value = if (isPublic) "Collection is now public" else "Collection set to private"
        }
    }

    fun togglePlaylistVisibility(playlist: PlaylistCollection, isPublic: Boolean) {
        updatePlaylistDetails(playlist, playlist.name, playlist.description, isPublic)
    }

    fun renamePlaylist(playlist: PlaylistCollection, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        updatePlaylistDetails(playlist, clean, playlist.description, playlist.isPublic)
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            val prefs = preferences.value
            syncRepository.deletePlaylist(playlistId, prefs.offlineModeEnabled)
            if (!prefs.offlineModeEnabled) {
                pushCurrentPublicProfile(prefs)
            }
            _statusBanner.value = "Collection deleted"
        }
    }

    fun toggleMediaInPlaylist(playlist: PlaylistCollection, mediaId: String) {
        val nextIds = if (mediaId in playlist.mediaIds) {
            playlist.mediaIds.filterNot { it == mediaId }
        } else {
            playlist.mediaIds + mediaId
        }
        val updated = playlist.copy(mediaIds = nextIds)
        viewModelScope.launch {
            val prefs = preferences.value
            syncRepository.upsertPlaylist(updated, prefs.offlineModeEnabled)
            if (updated.isPublic && !prefs.offlineModeEnabled) {
                syncCollectionToPublic(updated, prefs)
            }
        }
    }

    fun updatePlaylistSortMode(playlist: PlaylistCollection, sortMode: PlaylistSortMode) {
        val updated = playlist.copy(sortMode = sortMode)
        viewModelScope.launch {
            val prefs = preferences.value
            syncRepository.upsertPlaylist(updated, prefs.offlineModeEnabled)
            if (updated.isPublic && !prefs.offlineModeEnabled) {
                syncCollectionToPublic(updated, prefs)
            }
        }
    }

    fun addMediaIdsToPlaylist(playlist: PlaylistCollection, mediaIds: Collection<String>) {
        val newIds = (playlist.mediaIds + mediaIds).distinct()
        if (newIds.size == playlist.mediaIds.size) return
        val updated = playlist.copy(mediaIds = newIds)
        viewModelScope.launch {
            val prefs = preferences.value
            syncRepository.upsertPlaylist(updated, prefs.offlineModeEnabled)
            if (updated.isPublic && !prefs.offlineModeEnabled) {
                syncCollectionToPublic(updated, prefs)
            }
            _statusBanner.value = "Added ${newIds.size - playlist.mediaIds.size} titles to ${playlist.name}"
        }
    }

    fun reorderPlaylistMedia(playlist: PlaylistCollection, orderedMediaIds: List<String>) {
        val cleanIds = orderedMediaIds.distinct()
        if (cleanIds.isEmpty() || cleanIds == playlist.mediaIds) return
        val updated = playlist.copy(
            sortMode = PlaylistSortMode.CUSTOM,
            mediaIds = cleanIds,
        )
        viewModelScope.launch {
            val prefs = preferences.value
            syncRepository.upsertPlaylist(updated, prefs.offlineModeEnabled)
            if (updated.isPublic && !prefs.offlineModeEnabled) {
                syncCollectionToPublic(updated, prefs)
            }
        }
    }

    fun searchTitlesForCollectionPicker(query: String) {
        collectionPickerJob?.cancel()
        collectionPickerJob = viewModelScope.launch {
            val q = query.trim()
            if (q.length < 2) {
                _collectionPickerResults.value = cachedMedia.value.filter {
                    q.isBlank() || it.title.contains(q, ignoreCase = true)
                }.take(40)
                return@launch
            }
            delay(280L)
            val remote = catalogRepository.searchAcrossAllSources(
                query = q,
                offlineMode = preferences.value.offlineModeEnabled,
            )
            _collectionPickerResults.value = (remote + cachedMedia.value.filter {
                it.title.contains(q, ignoreCase = true)
            }).distinctBy { it.id }.take(40)
        }
    }

    fun movePlaylistItem(playlist: PlaylistCollection, fromIndex: Int, toIndex: Int) {
        val mutable = playlist.mediaIds.toMutableList()
        if (fromIndex !in mutable.indices || toIndex !in mutable.indices || fromIndex == toIndex) return
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        val updated = playlist.copy(sortMode = PlaylistSortMode.CUSTOM, mediaIds = mutable)
        viewModelScope.launch {
            val prefs = preferences.value
            syncRepository.upsertPlaylist(updated, prefs.offlineModeEnabled)
            if (updated.isPublic && !prefs.offlineModeEnabled) {
                syncCollectionToPublic(updated, prefs)
            }
        }
    }

    private suspend fun syncCollectionToPublic(playlist: PlaylistCollection, prefs: UserPreferences) {
        val lookup = mediaById.value
        val posterUrls = playlist.mediaIds.mapNotNull { id ->
            lookup[id]?.posterUrl?.takeIf { it.startsWith("https://") }
        }.distinct().take(4)
        syncRepository.pushPublicCollection(playlist, prefs, posterUrls)
    }

    private suspend fun pushCurrentPublicProfile(prefs: UserPreferences) {
        val publicCount = playlists.value.count { it.isPublic }
        val reviewCount = mediaStates.value.values.count { it.reviewText.isNotBlank() }
        syncRepository.pushPublicProfile(prefs, publicCount, reviewCount)
    }

    // Discussions & Comments (Reddit-style Community Posts)
    fun setDiscussionQuery(q: String) {
        _discussionQuery.value = q
    }

    fun setDiscussionMediaType(type: MediaType?) {
        _discussionMediaType.value = type
        _discussionFilter.value = _discussionFilter.value.copy(selectedMediaType = type, selectedGenre = null)
    }

    fun updateDiscussionFilter(transform: (ExploreFilterState) -> ExploreFilterState) {
        _discussionFilter.value = transform(_discussionFilter.value)
        _discussionMediaType.value = _discussionFilter.value.selectedMediaType
    }

    fun resetDiscussionFilters() {
        _discussionFilter.value = ExploreFilterState()
        _discussionMediaType.value = null
    }

    fun setDiscussionSort(sort: DiscussionSortMode) {
        _discussionSort.value = sort
    }

    fun createDiscussion(
        mediaId: String,
        title: String,
        body: String,
        hasSpoiler: Boolean,
        mediaAttachmentType: PostMediaType = PostMediaType.NONE,
        mediaAttachmentUrl: String = "",
    ) {
        val entry = mediaById.value[mediaId]
            ?: _discussionPickerResults.value.firstOrNull { it.id == mediaId }
            ?: return
        val cleanTitle = title.trim()
        val cleanBody = body.trim().ifBlank {
            if (mediaAttachmentType != PostMediaType.NONE) "Shared ${mediaAttachmentType.label.lowercase()} for ${entry.title}." else ""
        }
        if (cleanTitle.isBlank() || cleanBody.isBlank()) return
        val prefs = preferences.value
        val cleanUrl = mediaAttachmentUrl.trim()
        val thread = DiscussionThread(
            id = "disc_${UUID.randomUUID().toString().take(8)}",
            mediaId = entry.id,
            mediaTitle = entry.title,
            mediaType = entry.mediaType,
            title = cleanTitle,
            body = cleanBody,
            authorId = currentUserId,
            authorName = prefs.displayName,
            authorHandle = prefs.handle,
            authorAvatar = prefs.avatarDataOrUrl,
            mediaAttachmentType = if (cleanUrl.isNotBlank()) mediaAttachmentType else PostMediaType.NONE,
            mediaAttachmentUrl = cleanUrl,
            hasSpoiler = hasSpoiler,
            upvoteCount = 1,
            upvotedByUser = true,
            replyCount = 0,
            createdAtEpochMs = System.currentTimeMillis(),
            isSeeded = false,
        )
        _upvotedPostIds.value = _upvotedPostIds.value + thread.id
        viewModelScope.launch {
            syncRepository.addDiscussion(thread, prefs.offlineModeEnabled)
            if (!prefs.offlineModeEnabled) {
                syncRepository.publishCommunityPost(thread).onFailure { err ->
                    _statusBanner.value = "Saved locally; community post sync failed: ${err.localizedMessage}"
                    return@launch
                }
            }
            _statusBanner.value = "Post published"
        }
    }

    fun updateDiscussionPost(
        thread: DiscussionThread,
        newTitle: String,
        newBody: String,
        hasSpoiler: Boolean,
        mediaAttachmentType: PostMediaType = thread.mediaAttachmentType,
        mediaAttachmentUrl: String = thread.mediaAttachmentUrl,
    ) {
        val cleanTitle = newTitle.trim()
        val cleanUrl = mediaAttachmentUrl.trim()
        val cleanBody = newBody.trim().ifBlank {
            if (mediaAttachmentType != PostMediaType.NONE) "Shared ${mediaAttachmentType.label.lowercase()} for ${thread.mediaTitle}." else ""
        }
        if (cleanTitle.isBlank() || cleanBody.isBlank()) return
        val updated = thread.copy(
            title = cleanTitle,
            body = cleanBody,
            hasSpoiler = hasSpoiler,
            mediaAttachmentType = if (cleanUrl.isNotBlank()) mediaAttachmentType else PostMediaType.NONE,
            mediaAttachmentUrl = cleanUrl,
        )
        viewModelScope.launch {
            val prefs = preferences.value
            syncRepository.addDiscussion(updated, prefs.offlineModeEnabled)
            if (!prefs.offlineModeEnabled) {
                syncRepository.updateCommunityPost(updated).onFailure { err ->
                    _statusBanner.value = "Updated locally; sync failed: ${err.localizedMessage}"
                    return@launch
                }
            }
            _statusBanner.value = "Post updated"
        }
    }

    fun deleteDiscussionPost(postId: String) {
        viewModelScope.launch {
            val prefs = preferences.value
            syncRepository.deleteDiscussion(postId, prefs.offlineModeEnabled).fold(
                onSuccess = {
                    if (_selectedDiscussionId.value == postId) {
                        _selectedDiscussionId.value = null
                    }
                    _upvotedPostIds.value = _upvotedPostIds.value - postId
                    _statusBanner.value = "Post deleted"
                },
                onFailure = { err ->
                    _statusBanner.value = "Could not delete post: ${err.localizedMessage ?: "try again"}"
                },
            )
        }
    }

    fun toggleDiscussionUpvote(thread: DiscussionThread) {
        val currentlyUp = thread.id in _upvotedPostIds.value || thread.upvotedByUser
        val nextUp = !currentlyUp
        _upvotedPostIds.value = if (nextUp) {
            _upvotedPostIds.value + thread.id
        } else {
            _upvotedPostIds.value - thread.id
        }
        viewModelScope.launch {
            val prefs = preferences.value
            if (!prefs.offlineModeEnabled && !thread.isSeeded) {
                syncRepository.updateCommunityPostUpvote(thread.id, if (nextUp) 1L else -1L)
            } else {
                syncRepository.toggleDiscussionUpvote(thread, prefs.offlineModeEnabled)
            }
        }
    }

    fun addComment(
        mediaId: String,
        discussionId: String?,
        parentCommentId: String?,
        body: String,
        hasSpoiler: Boolean,
        gifUrl: String = "",
    ) {
        val clean = body.trim()
        val cleanGif = gifUrl.trim()
        if (clean.isBlank() && cleanGif.isBlank()) return
        val prefs = preferences.value
        val comment = DiscussionComment(
            id = "cmt_${UUID.randomUUID().toString().take(8)}",
            discussionId = discussionId,
            mediaId = mediaId,
            parentCommentId = parentCommentId,
            authorId = currentUserId,
            authorName = prefs.displayName,
            authorHandle = prefs.handle,
            authorAvatar = prefs.avatarDataOrUrl,
            body = clean,
            gifUrl = cleanGif,
            hasSpoiler = hasSpoiler,
            likeCount = 0,
            likedByUser = false,
            createdAtEpochMs = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            if (discussionId != null && !prefs.offlineModeEnabled) {
                val res = syncRepository.publishCommunityComment(discussionId, comment)
                if (res.isFailure) {
                    syncRepository.addComment(comment, prefs.offlineModeEnabled)
                }
            } else {
                syncRepository.addComment(comment, prefs.offlineModeEnabled)
            }
        }
    }

    fun toggleCommentLike(comment: DiscussionComment) {
        val currentlyLiked = comment.id in _likedCommentIds.value || comment.likedByUser
        val nextLiked = !currentlyLiked
        _likedCommentIds.value = if (nextLiked) {
            _likedCommentIds.value + comment.id
        } else {
            _likedCommentIds.value - comment.id
        }
        viewModelScope.launch {
            val prefs = preferences.value
            val postId = comment.discussionId
            if (!prefs.offlineModeEnabled && postId != null) {
                syncRepository.updateCommunityCommentLike(postId, comment.id, if (nextLiked) 1L else -1L)
            } else {
                syncRepository.toggleCommentLike(comment, prefs.offlineModeEnabled)
            }
        }
    }

    fun deleteComment(comment: DiscussionComment) {
        val postId = comment.discussionId
        val thread = postId?.let { id -> discussions.value.firstOrNull { it.id == id } }
        val isPostOwner = thread?.authorId == currentUserId
        val isCommentAuthor = comment.authorId == currentUserId
        if (!isPostOwner && !isCommentAuthor) {
            _statusBanner.value = "You can only delete your own comments."
            return
        }
        val label = if (comment.parentCommentId != null) "Reply" else "Comment"
        viewModelScope.launch {
            val prefs = preferences.value
            _likedCommentIds.value = _likedCommentIds.value - comment.id

            // Local-only comments (added offline or when cloud publish failed).
            if (syncRepository.deleteLocalComment(comment.id)) {
                _statusBanner.value = "$label deleted"
                return@launch
            }

            if (postId != null && !prefs.offlineModeEnabled) {
                syncRepository.deleteCommunityComment(postId, comment.id).fold(
                    onSuccess = { _statusBanner.value = "$label deleted" },
                    onFailure = { err ->
                        _statusBanner.value = "Could not delete ${label.lowercase()}: ${err.localizedMessage ?: "try again"}"
                    },
                )
            } else {
                _statusBanner.value = "Turn off Offline Mode to delete this ${label.lowercase()}."
            }
        }
    }

    // In-App Updates
    fun checkForUpdates(manual: Boolean = true) {
        appUpdateController.checkForUpdates(showPopup = false, silent = !manual)
    }

    fun startUpdateDownload() {
        appUpdateController.startUpdateDownload()
    }

    fun dismissUpdatePopup() {
        appUpdateController.dismissUpdatePopup()
    }

    fun showUpdatePrompt() {
        appUpdateController.showUpdatePrompt()
    }

    fun setUpdateAppForeground(inForeground: Boolean) {
        appUpdateController.setAppInForeground(inForeground)
    }

    fun installReadyUpdate(context: Context) {
        appUpdateController.installReadyUpdate(context).onFailure { err ->
            _statusBanner.value = err.localizedMessage ?: "Could not install the update."
        }
    }

    override fun onCleared() {
        appUpdateController.dispose()
        super.onCleared()
    }

    // Profile Look & Preferences
    fun updateProfileLook(
        displayName: String,
        handleInput: String,
        bio: String,
        favoriteMedium: String,
        avatarDataOrUrl: String,
        bannerDataOrUrl: String,
        frameStyle: ProfileFrameStyle,
        onResult: (Result<Unit>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val prev = preferences.value
            val cleanName = displayName.trim().take(50).ifBlank { prev.displayName }
            val safeAvatar = if (avatarDataOrUrl.isBlank() || isSafeExternalMediaUrl(avatarDataOrUrl)) avatarDataOrUrl else prev.avatarDataOrUrl
            val safeBanner = if (bannerDataOrUrl.isBlank() || bannerDataOrUrl.startsWith("preset:") || isSafeExternalMediaUrl(bannerDataOrUrl)) bannerDataOrUrl else prev.bannerDataOrUrl
            var finalHandle = prev.handle
            val email = Firebase.auth.currentUser?.email.orEmpty()
            val cleanInput = handleInput.trim()
            val handleUpdateKey = profileHandleUpdateKey(cleanInput, prev.handle)
            if (handleUpdateKey != null) {
                if (!isValidHandleKey(handleUpdateKey)) {
                    val err = IllegalArgumentException("Username must be 2–32 characters using letters, numbers, '.', '_', or '-'.")
                    _statusBanner.value = err.localizedMessage
                    onResult(Result.failure(err))
                    return@launch
                }
                if (!prev.offlineModeEnabled) {
                    val claimRes = syncRepository.claimUsernameHandle(handleUpdateKey, email, prev.handle)
                    if (claimRes.isFailure) {
                        val err = claimRes.exceptionOrNull() ?: IllegalStateException("Could not claim username.")
                        _statusBanner.value = err.localizedMessage ?: "Username is unavailable."
                        onResult(Result.failure(err))
                        return@launch
                    }
                    finalHandle = claimRes.getOrThrow()
                } else {
                    finalHandle = "@$handleUpdateKey"
                }
            }
            val next = prev.copy(
                displayName = cleanName,
                handle = finalHandle,
                bio = bio.trim().take(240),
                favoriteMedium = favoriteMedium,
                avatarDataOrUrl = safeAvatar,
                bannerDataOrUrl = safeBanner,
                profileFrameStyle = frameStyle,
            )
            val saveResult = syncRepository.savePreferences(next)
            if (saveResult.isFailure) {
                val err = saveResult.exceptionOrNull() ?: IllegalStateException("Profile saved locally; cloud sync is pending.")
                _statusBanner.value = "Profile saved on this device; cloud sync is pending: ${err.localizedMessage ?: "offline"}"
                onResult(Result.success(Unit))
                return@launch
            }
            if (!next.offlineModeEnabled) {
                pushCurrentPublicProfile(next)
            }
            _statusBanner.value = if (handleUpdateKey != null && finalHandle != prev.handle) {
                "Profile and username updated"
            } else {
                "Profile look updated"
            }
            onResult(Result.success(Unit))
        }
    }

    fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        val prev = preferences.value
        val next = transform(prev)
        viewModelScope.launch {
            syncRepository.savePreferences(next)
            if (!next.offlineModeEnabled && (
                    prev.displayName != next.displayName ||
                        prev.bio != next.bio ||
                        prev.favoriteMedium != next.favoriteMedium ||
                        prev.avatarDataOrUrl != next.avatarDataOrUrl ||
                        prev.bannerDataOrUrl != next.bannerDataOrUrl ||
                        prev.profileFrameStyle != next.profileFrameStyle
                    )
            ) {
                pushCurrentPublicProfile(next)
            }
            if (prev.offlineModeEnabled != next.offlineModeEnabled) {
                refreshExploreFeed(debounce = false)
                refreshExploreShowcase()
            }
        }
    }

    fun triggerManualSync() {
        if (preferences.value.offlineModeEnabled) {
            _statusBanner.value = "Disable Offline Mode to sync with Firestore."
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            val res = syncRepository.syncPendingNow()
            _isSyncing.value = false
            res.fold(
                onSuccess = { count ->
                    _statusBanner.value = if (count == 0) "Cloud library is up to date" else "Synced $count pending changes"
                },
                onFailure = { e ->
                    Log.w("MonologSync", "Manual sync failed", e)
                    _statusBanner.value = "Sync deferred: ${e.localizedMessage ?: "offline"}"
                },
            )
        }
    }

    // Snapshots & Backups
    fun createSnapshot(label: String) {
        val states = mediaStates.value.values.toList()
        val pls = playlists.value
        val json = portabilityService.exportFullJson(
            preferences.value,
            states,
            pls,
            discussions.value,
            comments.value,
        )
        val snap = LibrarySnapshot(
            id = "snap_${UUID.randomUUID().toString().take(8)}",
            label = label.trim().ifBlank { "Library Snapshot" },
            payloadJson = json,
            itemCount = states.count { it.statusTag != null || it.rating != null },
            playlistCount = pls.size,
            createdAtEpochMs = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            syncRepository.saveSnapshot(snap, preferences.value.offlineModeEnabled)
            _statusBanner.value = "Snapshot saved"
        }
    }

    fun restoreSnapshot(snapshot: LibrarySnapshot) {
        viewModelScope.launch {
            val parsed = portabilityService.parseFullJsonBackup(snapshot.payloadJson)
            syncRepository.restoreBackupData(
                parsed.states,
                parsed.playlists,
                parsed.discussions,
                parsed.comments,
                preferences.value.offlineModeEnabled,
            )
            catalogRepository.hydrateMissingIds(
                parsed.states.map { it.mediaId } + parsed.playlists.flatMap { it.mediaIds },
                preferences.value.offlineModeEnabled,
            )
            _statusBanner.value = "Restored snapshot \"${snapshot.label}\""
        }
    }

    fun deleteSnapshot(snapshotId: String) {
        viewModelScope.launch {
            syncRepository.deleteSnapshot(snapshotId, preferences.value.offlineModeEnabled)
        }
    }

    fun buildFullJsonExport(): String = portabilityService.exportFullJson(
        preferences.value,
        mediaStates.value.values.toList(),
        playlists.value,
        discussions.value,
        comments.value,
    )

    fun buildFullCsvExport(): String = portabilityService.exportCsv(cachedMedia.value, mediaStates.value)

    fun buildAddonExport(platform: AddonPlatform): String =
        portabilityService.exportAddonFormat(platform, cachedMedia.value, mediaStates.value)

    fun previewJsonImport(rawJson: String) {
        portabilityService.previewFullJsonImport(rawJson).fold(
            onSuccess = { _jsonImportPreview.value = it },
            onFailure = { _statusBanner.value = it.localizedMessage ?: "Invalid JSON backup" },
        )
    }

    fun confirmJsonImport() {
        val preview = _jsonImportPreview.value ?: return
        _jsonImportPreview.value = null
        viewModelScope.launch {
            val parsed = portabilityService.parseFullJsonBackup(preview.rawJson)
            syncRepository.restoreBackupData(
                parsed.states,
                parsed.playlists,
                parsed.discussions,
                parsed.comments,
                preferences.value.offlineModeEnabled,
            )
            catalogRepository.hydrateMissingIds(
                parsed.states.map { it.mediaId } + parsed.playlists.flatMap { it.mediaIds },
                preferences.value.offlineModeEnabled,
            )
            _statusBanner.value = "Restored ${parsed.states.size} entries and ${parsed.playlists.size} playlists"
        }
    }

    fun dismissJsonImportPreview() {
        _jsonImportPreview.value = null
    }

    fun previewAddonImport(platform: AddonPlatform, rawInput: String) {
        viewModelScope.launch {
            val initialPreview = portabilityService.previewAddonImport(
                platform,
                rawInput,
                cachedMedia.value,
                mediaStates.value,
            )
            if (initialPreview.candidates.isEmpty()) {
                _statusBanner.value = "No recognizable ${platform.title} entries found."
                return@launch
            }
            // Attempt live API resolution for unmatched titles if online
            if (!preferences.value.offlineModeEnabled && initialPreview.unmatchedCount > 0) {
                val unmatchedTitles = initialPreview.candidates
                    .filter { it.matchedMediaId == null }
                    .map { it.sourceTitle }
                    .distinct()
                    .take(10)
                coroutineScope {
                    unmatchedTitles.map { title ->
                        async { catalogRepository.searchAcrossAllSources(title, offlineMode = false) }
                    }.awaitAll()
                }
                _importPreview.value = portabilityService.previewAddonImport(
                    platform,
                    rawInput,
                    cachedMedia.value,
                    mediaStates.value,
                )
            } else {
                _importPreview.value = initialPreview
            }
        }
    }

    fun lookupAniListPublicList(username: String) {
        if (preferences.value.offlineModeEnabled) {
            _statusBanner.value = "Disable Offline Mode to fetch live AniList profiles."
            return
        }
        viewModelScope.launch {
            _statusBanner.value = "Fetching AniList profile..."
            portabilityService.fetchAniListPublicList(username, cachedMedia.value, mediaStates.value).fold(
                onSuccess = { preview ->
                    _statusBanner.value = null
                    _importPreview.value = preview
                },
                onFailure = { e ->
                    _statusBanner.value = e.localizedMessage ?: "AniList lookup failed."
                },
            )
        }
    }

    fun confirmAddonImport(strategy: DuplicateStrategy) {
        val preview = _importPreview.value ?: return
        _importPreview.value = null
        val updates = portabilityService.resolveImportUpdates(preview, strategy, mediaStates.value)
        viewModelScope.launch {
            val offline = preferences.value.offlineModeEnabled
            updates.forEach { syncRepository.upsertMediaState(it, offline) }
            _statusBanner.value = "Imported ${updates.size} matched titles from ${preview.sourceName}"
        }
    }

    fun dismissAddonImportPreview() {
        _importPreview.value = null
    }

    fun clearLocalCatalogCache() {
        viewModelScope.launch {
            catalogRepository.clearLocalCatalogCache()
            _statusBanner.value = "Local metadata cache cleared"
            refreshExploreFeed(debounce = false)
            refreshExploreShowcase()
        }
    }

    private fun applyClientFilters(
        source: List<MediaEntry>,
        filter: ExploreFilterState,
        states: Map<String, UserMediaState>,
        defaultSort: SortOrder,
        applyQueryFilter: Boolean = true,
    ): List<MediaEntry> {
        val q = filter.query.trim().lowercase()
        val filtered = source.filter { entry ->
            val st = states[entry.id]
            val matchesType = filter.selectedMediaType == null || entry.mediaType == filter.selectedMediaType
            val matchesQuery = !applyQueryFilter || q.isBlank() ||
                entry.title.lowercase().contains(q) ||
                entry.director.lowercase().contains(q) ||
                entry.genres.any { it.lowercase().contains(q) } ||
                entry.synopsis.lowercase().contains(q)
            val matchesPlatform = filter.selectedPlatform == null || entry.platform.equals(filter.selectedPlatform, ignoreCase = true)
            val matchesGenre = filter.selectedGenre == null || entry.genres.any { it.equals(filter.selectedGenre, ignoreCase = true) }
            val matchesLanguage = filter.selectedLanguage == null ||
                entry.originalLanguage.isBlank() ||
                entry.originalLanguage.equals(filter.selectedLanguage, ignoreCase = true)
            val matchesStatus = when (filter.selectedStatus) {
                StatusFilter.ALL -> true
                StatusFilter.WATCHING -> st?.statusTag == StatusTag.WATCHING
                StatusFilter.FINISHED -> st?.statusTag == StatusTag.FINISHED
                StatusFilter.ON_HOLD -> st?.statusTag == StatusTag.ON_HOLD
                StatusFilter.DROPPED -> st?.statusTag == StatusTag.DROPPED
                StatusFilter.PLAN_TO_WATCH -> st?.statusTag == StatusTag.PLAN_TO_WATCH
                StatusFilter.UNTAGGED -> st?.statusTag == null
            }
            val matchesMinRating = filter.minRating == null ||
                ((st?.rating?.toDouble() ?: entry.voteAverage ?: 0.0) >= filter.minRating)
            val matchesYearFrom = filter.yearFrom == null || (entry.releaseYear > 0 && entry.releaseYear >= filter.yearFrom)
            val matchesYearTo = filter.yearTo == null || (entry.releaseYear > 0 && entry.releaseYear <= filter.yearTo)
            matchesType && matchesQuery && matchesPlatform && matchesGenre && matchesLanguage &&
                matchesStatus && matchesMinRating && matchesYearFrom && matchesYearTo
        }

        val effectiveSort = if (filter.sortOrder == SortOrder.DEFAULT) {
            if (q.isNotBlank()) SortOrder.DEFAULT else defaultSort
        } else {
            filter.sortOrder
        }
        return when (effectiveSort) {
            SortOrder.DEFAULT -> filtered
            SortOrder.POPULAR, SortOrder.TRENDING -> filtered.sortedByDescending { it.popularity }
            SortOrder.LATEST -> filtered.sortedByDescending { it.releaseYear }
            SortOrder.HIGHEST_RATED -> filtered.sortedByDescending { states[it.id]?.rating?.toDouble() ?: it.voteAverage ?: 0.0 }
            SortOrder.LOWEST_RATED -> filtered.sortedBy { states[it.id]?.rating?.toDouble() ?: it.voteAverage ?: Double.MAX_VALUE }
            SortOrder.YEAR_NEWEST -> filtered.sortedByDescending { it.releaseYear }
            SortOrder.YEAR_OLDEST -> filtered.sortedBy { if (it.releaseYear > 0) it.releaseYear else Int.MAX_VALUE }
            SortOrder.TITLE_AZ -> filtered.sortedBy { it.title }
        }
    }
}
