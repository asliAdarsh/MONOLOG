package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.MonologDatabase
import com.example.data.model.MonologThemeMode
import com.example.data.model.PublicUserProfile
import com.example.data.model.ViewMode
import com.example.data.remote.AiSearchRepository
import com.example.data.remote.ByokKeyVault
import com.example.data.remote.CatalogRepository
import com.example.data.remote.EXTRA_OPEN_UPDATE_PROMPT
import com.example.data.remote.MonologAppUpdateController
import com.example.data.remote.MonologSyncRepository
import com.example.data.remote.PortabilityService
import com.example.data.remote.UpdateDownloadState
import com.example.data.remote.authStateFlow
import com.example.data.remote.configureAppCheck
import com.example.data.remote.requiresEmailVerification
import com.example.data.remote.signOut
import com.example.ui.components.AddToCollectionDialog
import com.example.ui.components.ArtistProfileSheet
import com.example.ui.components.AuthScreen
import com.example.ui.components.HairlineBadge
import com.example.ui.components.PublicCollectionDetailSheet
import com.example.ui.components.PublicProfileSheet
import com.example.ui.components.TitleDetailSheet
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.components.VerifyEmailScreen
import com.example.ui.components.extractCollectionIdFromDeepLink
import com.example.ui.screens.AiSearchScreen
import com.example.ui.screens.DiscussionScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FoldersScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.theme.LocalMonologColors
import com.example.ui.theme.MonologTheme
import com.example.ui.viewmodel.MainTab
import com.example.ui.viewmodel.MonologViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val updatePromptSignal = MutableStateFlow(0)
    private val sharedCollectionId = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        handleUpdateIntent(intent)
        handleDeepLinkIntent(intent)
        enableEdgeToEdge()

        setContent {
            val authUser by Firebase.auth.authStateFlow()
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
            val promptSignal by updatePromptSignal.collectAsStateWithLifecycle()
            val pendingSharedCollectionId by sharedCollectionId.collectAsStateWithLifecycle()
            var verifiedUid by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(authUser) {
                if (authUser == null) verifiedUid = null
            }

            val user = authUser
            val requiresVerification = user != null &&
                verifiedUid != user.uid &&
                requiresEmailVerification(
                    providerIds = user.providerData.map { it.providerId },
                    isEmailVerified = user.isEmailVerified,
                )
            if (user == null) {
                MonologTheme(themeMode = MonologThemeMode.DARK) {
                    AuthScreen(onAuthSuccess = {})
                }
            } else if (requiresVerification) {
                MonologTheme(themeMode = MonologThemeMode.DARK) {
                    VerifyEmailScreen(
                        user = user,
                        onVerified = { verifiedUid = user.uid },
                    )
                }
            } else {
                key(user.uid) {
                    val appContext = LocalContext.current.applicationContext
                    val viewModel: MonologViewModel = viewModel(
                        key = user.uid,
                        factory = viewModelFactory {
                            initializer {
                                val db = MonologDatabase.getInstance(appContext)
                                val syncRepo = MonologSyncRepository(appContext, user.uid)
                                val catalogRepo = CatalogRepository(db.monologDao())
                                val byokKeyVault = ByokKeyVault(appContext)
                                MonologViewModel(
                                    syncRepository = syncRepo,
                                    catalogRepository = catalogRepo,
                                    aiRepository = AiSearchRepository(),
                                    portabilityService = PortabilityService(),
                                    currentUserId = user.uid,
                                    byokKeyVault = byokKeyVault,
                                    appUpdateController = MonologAppUpdateController(appContext),
                                )
                            }
                        },
                    )
                    MonologAppShell(
                        viewModel = viewModel,
                        updatePromptSignal = promptSignal,
                        onUpdatePromptHandled = { updatePromptSignal.value = 0 },
                        sharedCollectionId = pendingSharedCollectionId,
                        onSharedCollectionHandled = { sharedCollectionId.value = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleUpdateIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val id = extractCollectionIdFromDeepLink(intent?.dataString) ?: return
        sharedCollectionId.value = id
    }

    private fun handleUpdateIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_UPDATE_PROMPT, false) == true) {
            intent.removeExtra(EXTRA_OPEN_UPDATE_PROMPT)
            updatePromptSignal.value += 1
        }
    }
}

private data class NavTabItem(
    val tab: MainTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val NAV_TABS = listOf(
    NavTabItem(MainTab.EXPLORE, Icons.Filled.Explore, Icons.Outlined.Explore, "nav_explore"),
    NavTabItem(MainTab.FOLDERS, Icons.Filled.Folder, Icons.Outlined.Folder, "nav_folders"),
    NavTabItem(MainTab.AI_SEARCH, Icons.Filled.Search, Icons.Outlined.Search, "nav_ai_search"),
    NavTabItem(MainTab.DISCUSSION, Icons.Filled.Forum, Icons.Outlined.Forum, "nav_discussion"),
    NavTabItem(MainTab.MORE, Icons.Filled.Tune, Icons.Outlined.Tune, "nav_more"),
)

@Composable
private fun MonologAppShell(
    viewModel: MonologViewModel,
    updatePromptSignal: Int,
    onUpdatePromptHandled: () -> Unit,
    sharedCollectionId: String?,
    onSharedCollectionHandled: () -> Unit,
) {
    LaunchedEffect(updatePromptSignal) {
        if (updatePromptSignal > 0) {
            viewModel.showUpdatePrompt()
            onUpdatePromptHandled()
        }
    }
    LaunchedEffect(sharedCollectionId) {
        if (!sharedCollectionId.isNullOrBlank()) {
            viewModel.openPublicCollectionById(sharedCollectionId)
            onSharedCollectionHandled()
        }
    }
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val cachedMedia by viewModel.cachedMedia.collectAsStateWithLifecycle()
    val mediaById by viewModel.mediaById.collectAsStateWithLifecycle()
    val cachedArtists by viewModel.cachedArtists.collectAsStateWithLifecycle()
    val artistById by viewModel.artistById.collectAsStateWithLifecycle()
    val mediaStates by viewModel.mediaStates.collectAsStateWithLifecycle()
    val episodeProgress by viewModel.episodeProgress.collectAsStateWithLifecycle()
    val upNextShows by viewModel.upNextShows.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val savedCollections by viewModel.savedCollections.collectAsStateWithLifecycle()
    val savedCollectionIds = remember(savedCollections) { savedCollections.map { it.id }.toSet() }
    val discussions by viewModel.discussions.collectAsStateWithLifecycle()
    val comments by viewModel.comments.collectAsStateWithLifecycle()
    val snapshots by viewModel.snapshots.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(
        initialPage = selectedTab.ordinal,
        pageCount = { MainTab.entries.size },
    )
    LaunchedEffect(selectedTab) {
        val targetPage = selectedTab.ordinal
        if (pagerState.currentPage != targetPage) {
            if (prefs.reduceMotion) {
                pagerState.scrollToPage(targetPage)
            } else {
                pagerState.animateScrollToPage(targetPage)
            }
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { settledPage ->
            val settledTab = MainTab.entries.getOrNull(settledPage) ?: return@collect
            if (settledTab != viewModel.selectedTab.value) {
                viewModel.selectTab(settledTab)
            }
        }
    }
    val exploreSectionTab by viewModel.exploreSectionTab.collectAsStateWithLifecycle()
    val showBannerCarousel by viewModel.showBannerCarousel.collectAsStateWithLifecycle()
    val reviewsSearchQuery by viewModel.reviewsSearchQuery.collectAsStateWithLifecycle()
    val exploreFilter by viewModel.exploreFilter.collectAsStateWithLifecycle()
    val filteredCatalog by viewModel.filteredCatalog.collectAsStateWithLifecycle()
    val isExploreLoading by viewModel.isExploreLoading.collectAsStateWithLifecycle()
    val isExploreLoadingMore by viewModel.isExploreLoadingMore.collectAsStateWithLifecycle()
    val canLoadMoreExplore by viewModel.canLoadMoreExplore.collectAsStateWithLifecycle()
    val exploreNotice by viewModel.exploreNotice.collectAsStateWithLifecycle()
    val exploreNetworkError by viewModel.exploreNetworkError.collectAsStateWithLifecycle()
    val exploreShowcase by viewModel.exploreShowcase.collectAsStateWithLifecycle()
    val exploreForYou by viewModel.exploreForYou.collectAsStateWithLifecycle()
    val exploreCategoryPage by viewModel.exploreCategoryPage.collectAsStateWithLifecycle()
    val swipeSeenIds by viewModel.swipeDiscoverySeenIds.collectAsStateWithLifecycle()
    val swipeTutorialCompleted by viewModel.swipeTutorialCompleted.collectAsStateWithLifecycle()
    val collectionPickerResults by viewModel.collectionPickerResults.collectAsStateWithLifecycle()
    val aiFilter by viewModel.aiFilter.collectAsStateWithLifecycle()
    val aiQuery by viewModel.aiQuery.collectAsStateWithLifecycle()
    val aiSearchState by viewModel.aiSearchState.collectAsStateWithLifecycle()
    val searchHubMode by viewModel.searchHubMode.collectAsStateWithLifecycle()
    val searchCategoryTab by viewModel.searchCategoryTab.collectAsStateWithLifecycle()
    val searchMediaType by viewModel.searchMediaType.collectAsStateWithLifecycle()
    val searchFilter by viewModel.searchFilter.collectAsStateWithLifecycle()
    val searchHistoryByCategory by viewModel.searchHistoryByCategory.collectAsStateWithLifecycle()
    val unifiedSearchQuery by viewModel.unifiedSearchQuery.collectAsStateWithLifecycle()
    val unifiedFilmResults by viewModel.unifiedFilmResults.collectAsStateWithLifecycle()
    val unifiedPeopleResults by viewModel.unifiedPeopleResults.collectAsStateWithLifecycle()
    val isUnifiedSearching by viewModel.isUnifiedSearching.collectAsStateWithLifecycle()
    val configuredByokProviders by viewModel.configuredByokProviders.collectAsStateWithLifecycle()
    val availableByokModels by viewModel.availableByokModels.collectAsStateWithLifecycle()
    val isFetchingByokModels by viewModel.isFetchingByokModels.collectAsStateWithLifecycle()
    val byokModelsStatus by viewModel.byokModelsStatus.collectAsStateWithLifecycle()
    val byokTestStatus by viewModel.byokTestStatus.collectAsStateWithLifecycle()
    val isTestingByok by viewModel.isTestingByok.collectAsStateWithLifecycle()
    var openByokSignal by remember { mutableIntStateOf(0) }
    var addToCollectionMediaId by remember { mutableStateOf<String?>(null) }
    val activeAiProviderLabel = remember(prefs.byokProvider, prefs.openCodePlan, prefs.byokModel, configuredByokProviders) {
        viewModel.activeAiProviderLabel(prefs)
    }

    val publicProfiles by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val publicCollections by viewModel.publicCollections.collectAsStateWithLifecycle()
    val publicCollectionsRefreshing by viewModel.publicCollectionsRefreshing.collectAsStateWithLifecycle()
    val publicCollectionsLoadingMore by viewModel.publicCollectionsLoadingMore.collectAsStateWithLifecycle()
    val canLoadMorePublicCollections by viewModel.canLoadMorePublicCollections.collectAsStateWithLifecycle()
    val communityPostsRefreshing by viewModel.communityPostsRefreshing.collectAsStateWithLifecycle()
    val communityPostsLoadingMore by viewModel.communityPostsLoadingMore.collectAsStateWithLifecycle()
    val canLoadMoreCommunityPosts by viewModel.canLoadMoreCommunityPosts.collectAsStateWithLifecycle()
    val publicReviews by viewModel.publicReviews.collectAsStateWithLifecycle()
    val publicSaveCounts = remember(publicCollections) {
        publicCollections.associate { it.id to it.saveCount }
    }
    val playlistsWithSaves = remember(playlists, publicSaveCounts) {
        playlists.map { pl -> publicSaveCounts[pl.id]?.let { pl.copy(saveCount = it) } ?: pl }
    }
    val savedCollectionsWithSaves = remember(savedCollections, publicSaveCounts) {
        savedCollections.map { pl -> publicSaveCounts[pl.id]?.let { pl.copy(saveCount = it) } ?: pl }
    }

    val discussionQuery by viewModel.discussionQuery.collectAsStateWithLifecycle()
    val discussionMediaType by viewModel.discussionMediaType.collectAsStateWithLifecycle()
    val discussionFilter by viewModel.discussionFilter.collectAsStateWithLifecycle()
    val discussionSort by viewModel.discussionSort.collectAsStateWithLifecycle()
    val selectedDiscussionId by viewModel.selectedDiscussionId.collectAsStateWithLifecycle()
    val activeDiscussionComments by viewModel.activeDiscussionComments.collectAsStateWithLifecycle()
    val discussionPickerResults by viewModel.discussionPickerResults.collectAsStateWithLifecycle()
    val giphySearchResults by viewModel.giphySearchResults.collectAsStateWithLifecycle()
    val isSearchingGiphy by viewModel.isSearchingGiphy.collectAsStateWithLifecycle()

    val selectedMediaId by viewModel.selectedMediaId.collectAsStateWithLifecycle()
    val selectedArtistId by viewModel.selectedArtistId.collectAsStateWithLifecycle()
    val selectedPublicProfileId by viewModel.selectedPublicProfileId.collectAsStateWithLifecycle()
    val selectedPublicCollection by viewModel.selectedPublicCollection.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val importPreview by viewModel.importPreview.collectAsStateWithLifecycle()
    val jsonImportPreview by viewModel.jsonImportPreview.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { }

    val requestUpdateDownload: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        viewModel.startUpdateDownload()
    }
    val installReadyUpdate: () -> Unit = { viewModel.installReadyUpdate(context) }

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.setUpdateAppForeground(true)
                Lifecycle.Event.ON_STOP -> viewModel.setUpdateAppForeground(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        viewModel.setUpdateAppForeground(true)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.dismissBanner()
    }

    val readyApkFile = (appUpdateState.downloadState as? UpdateDownloadState.ReadyToInstall)?.apkFile
    LaunchedEffect(readyApkFile, appUpdateState.showPopup) {
        if (readyApkFile != null && !appUpdateState.showPopup) {
            val res = snackbarHostState.showSnackbar(
                message = "MONOLOG update downloaded.",
                actionLabel = "Install",
                duration = SnackbarDuration.Long,
            )
            if (res == SnackbarResult.ActionPerformed) {
                viewModel.installReadyUpdate(context)
            }
        }
    }

    MonologTheme(
        themeMode = prefs.themeMode,
        accentColor = prefs.accentColor,
        fontScale = prefs.fontScale,
        reduceMotion = prefs.reduceMotion,
    ) {
        val ext = LocalMonologColors.current

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                        ) {
                            NAV_TABS.forEach { item ->
                                val selected = selectedTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.tab.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = ext.mutedText,
                                        unselectedTextColor = ext.mutedText,
                                    ),
                                    modifier = Modifier.testTag(item.testTag),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            header = {
                                Spacer(modifier = Modifier.height(10.dp))
                                HairlineBadge(text = "MONOLOG", filled = true)
                            },
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            Spacer(modifier = Modifier.height(12.dp))
                            NAV_TABS.forEach { item ->
                                val selected = selectedTab == item.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.tab.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = ext.mutedText,
                                        unselectedTextColor = ext.mutedText,
                                    ),
                                    modifier = Modifier.testTag(item.testTag),
                                )
                            }
                        }
                        VerticalDivider(color = ext.hairlineBorder)
                    }

                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = false,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .testTag("main_pager"),
                        key = { page -> MainTab.entries[page] },
                    ) { page ->
                        val pageTab = MainTab.entries[page]
                        when (pageTab) {
                            MainTab.EXPLORE -> ExploreScreen(
                                entries = filteredCatalog,
                                filter = exploreFilter,
                                mediaStates = mediaStates,
                                playlists = playlists,
                                prefs = prefs,
                                isLoading = isExploreLoading,
                                isLoadingMore = isExploreLoadingMore,
                                canLoadMore = canLoadMoreExplore,
                                noticeMessage = exploreNotice,
                                networkError = exploreNetworkError,
                                sectionTab = exploreSectionTab,
                                showBannerCarousel = showBannerCarousel,
                                showcaseSections = exploreShowcase,
                                forYouEntries = exploreForYou,
                                upNextItems = upNextShows,
                                onMarkUpNextEpisodeWatched = viewModel::markUpNextEpisodeWatched,
                                categoryPageState = exploreCategoryPage,
                                publicCollections = publicCollections,
                                publicCollectionsRefreshing = publicCollectionsRefreshing,
                                publicCollectionsLoadingMore = publicCollectionsLoadingMore,
                                canLoadMorePublicCollections = canLoadMorePublicCollections,
                                onRefreshPublicCollections = viewModel::refreshPublicCollections,
                                onLoadMorePublicCollections = viewModel::loadMorePublicCollections,
                                publicReviews = publicReviews,
                                reviewsSearchQuery = reviewsSearchQuery,
                                mediaById = mediaById,
                                currentUserId = viewModel.currentUserId,
                                savedCollectionIds = savedCollectionIds,
                                onToggleSavedCollection = viewModel::toggleSavedCollection,
                                onSelectSectionTab = viewModel::selectExploreSectionTab,
                                onToggleBannerCarousel = viewModel::toggleBannerCarousel,
                                onReviewsSearchQueryChange = viewModel::setReviewsSearchQuery,
                                onOpenPublicProfile = { viewModel.openPublicProfile(it) },
                                onOpenPublicCollection = { viewModel.openPublicCollection(it) },
                                onOpenShowcaseCategory = viewModel::openExploreCategory,
                                onRetryShowcaseCategory = {
                                    exploreCategoryPage.category?.let(viewModel::openExploreCategory)
                                },
                                onLoadMoreShowcaseCategory = viewModel::loadMoreExploreCategory,
                                onCloseShowcaseCategory = viewModel::closeExploreCategory,
                                onUpdateFilter = viewModel::updateExploreFilter,
                                onResetFilters = viewModel::resetExploreFilters,
                                onLoadMore = viewModel::loadNextExplorePage,
                                onRefresh = { viewModel.refreshExploreFeed(debounce = false) },
                                onGoOfflineMode = viewModel::switchToOfflineMode,
                                onToggleViewMode = {
                                    viewModel.updatePreferences { p ->
                                        p.copy(viewMode = if (p.viewMode == ViewMode.GRID) ViewMode.ROWS else ViewMode.GRID)
                                    }
                                },
                                onOpenDetail = { viewModel.openMediaDetail(it) },
                                onOpenAddToCollection = { addToCollectionMediaId = it.id },
                                onIgnoreForNow = viewModel::ignoreTitleForNow,
                                onRestoreIgnoredTitle = viewModel::restoreIgnoredTitle,
                                swipeSeenIds = swipeSeenIds,
                                swipeTutorialCompleted = swipeTutorialCompleted,
                                onMarkSwipeSeen = viewModel::markSwipeSeen,
                                onUnmarkSwipeSeen = viewModel::unmarkSwipeSeen,
                                onResetSwipeDiscovery = viewModel::resetSwipeDiscoveryProgress,
                                onCompleteSwipeTutorial = viewModel::completeSwipeTutorial,
                                onCreateCollectionWithMedia = { name, isPublic, mediaId ->
                                    viewModel.createPlaylist(name, mediaId, isPublic, "")
                                },
                                onStatusChange = viewModel::setMediaStatus,
                                onTogglePlaylist = viewModel::toggleMediaInPlaylist,
                            )

                            MainTab.FOLDERS -> FoldersScreen(
                                catalog = cachedMedia,
                                artists = cachedArtists,
                                mediaStates = mediaStates,
                                playlists = playlistsWithSaves,
                                savedCollections = savedCollectionsWithSaves,
                                prefs = prefs,
                                onCreatePlaylist = { name, isPublic, desc ->
                                    viewModel.createPlaylist(name, null, isPublic, desc)
                                },
                                onUpdatePlaylistDetails = viewModel::updatePlaylistDetails,
                                onTogglePlaylistVisibility = viewModel::togglePlaylistVisibility,
                                onDeletePlaylist = viewModel::deletePlaylist,
                                onUpdatePlaylistSort = viewModel::updatePlaylistSortMode,
                                onReorderPlaylistMedia = viewModel::reorderPlaylistMedia,
                                onAddPlaylistTitles = viewModel::addMediaIdsToPlaylist,
                                collectionPickerResults = collectionPickerResults,
                                onSearchCollectionPicker = viewModel::searchTitlesForCollectionPicker,
                                onTogglePlaylistMedia = viewModel::toggleMediaInPlaylist,
                                onStatusChange = viewModel::setMediaStatus,
                                onOpenDetail = { viewModel.openMediaDetail(it) },
                                onOpenAddToCollection = { addToCollectionMediaId = it.id },
                                onOpenArtist = { viewModel.openArtistProfile(it) },
                                onToggleSavedCollection = viewModel::toggleSavedCollection,
                                onOpenPublicCollection = { viewModel.openPublicCollection(it) },
                            )

                            MainTab.AI_SEARCH -> AiSearchScreen(
                                hubMode = searchHubMode,
                                categoryTab = searchCategoryTab,
                                unifiedQuery = unifiedSearchQuery,
                                unifiedFilmResults = unifiedFilmResults,
                                unifiedPeopleResults = unifiedPeopleResults,
                                isUnifiedSearching = isUnifiedSearching,
                                searchHistory = searchHistoryByCategory[searchCategoryTab].orEmpty(),
                                searchFilter = searchFilter,
                                savedCollectionIds = savedCollectionIds,
                                currentUserId = viewModel.currentUserId,
                                catalog = cachedMedia,
                                mediaById = mediaById,
                                playlists = playlists,
                                publicCollections = publicCollections,
                                publicReviews = publicReviews,
                                publicProfiles = publicProfiles,
                                query = aiQuery,
                                filter = aiFilter,
                                uiState = aiSearchState,
                                mediaStates = mediaStates,
                                prefs = prefs,
                                activeAiProviderLabel = activeAiProviderLabel,
                                onSelectHubMode = viewModel::setSearchHubMode,
                                onSelectCategoryTab = viewModel::setSearchCategoryTab,
                                onUnifiedQueryChange = viewModel::setUnifiedSearchQuery,
                                onRunUnifiedSearch = { q -> viewModel.runUnifiedSearch(q, debounce = false) },
                                onSelectSearchHistory = { q -> viewModel.runUnifiedSearch(q, debounce = false) },
                                onRemoveSearchHistory = { q -> viewModel.removeSearchHistory(searchCategoryTab, q) },
                                onClearSearchHistory = { viewModel.clearSearchHistory(searchCategoryTab) },
                                onUpdateSearchFilter = viewModel::updateSearchFilter,
                                onResetSearchFilters = viewModel::resetSearchFilters,
                                onToggleSavedCollection = viewModel::toggleSavedCollection,
                                onQueryChange = viewModel::setAiQuery,
                                onRunSearch = viewModel::runAiStorySearch,
                                onUpdateFilter = viewModel::updateAiFilter,
                                onResetFilters = viewModel::resetAiFilters,
                                onOpenDetail = { viewModel.openMediaDetail(it) },
                                onOpenAddToCollection = { addToCollectionMediaId = it.id },
                                onStatusChange = viewModel::setMediaStatus,
                                onTogglePlaylist = viewModel::toggleMediaInPlaylist,
                                onOpenArtist = { viewModel.openArtistProfile(it) },
                                onOpenPublicProfile = { viewModel.openPublicProfile(it) },
                                onOpenPublicCollection = { viewModel.openPublicCollection(it) },
                                onOpenAiSettings = {
                                    openByokSignal++
                                    viewModel.selectTab(MainTab.MORE)
                                },
                            )

                            MainTab.DISCUSSION -> DiscussionScreen(
                                currentUserId = viewModel.currentUserId,
                                catalog = cachedMedia,
                                mediaById = mediaById,
                                pickerResults = discussionPickerResults,
                                discussions = discussions,
                                activeThreadComments = activeDiscussionComments,
                                query = discussionQuery,
                                filter = discussionFilter,
                                sortMode = discussionSort,
                                selectedThreadId = selectedDiscussionId,
                                prefs = prefs,
                                isGiphyConfigured = viewModel.isGiphyConfigured,
                                giphyResults = giphySearchResults,
                                isSearchingGiphy = isSearchingGiphy,
                                onQueryChange = viewModel::setDiscussionQuery,
                                onUpdateFilter = viewModel::updateDiscussionFilter,
                                onResetFilters = viewModel::resetDiscussionFilters,
                                onSortChange = viewModel::setDiscussionSort,
                                onSelectThread = viewModel::openDiscussionThread,
                                onSearchTitlesForPicker = viewModel::searchTitlesForDiscussionPicker,
                                onCreateDiscussion = viewModel::createDiscussion,
                                onUpdatePost = viewModel::updateDiscussionPost,
                                onDeletePost = viewModel::deleteDiscussionPost,
                                onToggleUpvote = viewModel::toggleDiscussionUpvote,
                                onAddReply = viewModel::addComment,
                                onToggleCommentLike = viewModel::toggleCommentLike,
                                onDeleteComment = viewModel::deleteComment,
                                onSearchGifs = viewModel::searchGifs,
                                onClearGifs = viewModel::clearGiphyResults,
                                onOpenMediaDetail = { viewModel.openMediaDetail(it) },
                                onOpenPublicProfile = { viewModel.openPublicProfile(it) },
                                isRefreshing = communityPostsRefreshing,
                                onRefresh = viewModel::refreshCommunityPosts,
                                onLoadMore = viewModel::loadMoreCommunityPosts,
                            )

                            MainTab.MORE -> MoreScreen(
                                prefs = prefs,
                                catalog = cachedMedia,
                                mediaStates = mediaStates,
                                playlists = playlists,
                                discussions = discussions,
                                comments = comments,
                                snapshots = snapshots,
                                pendingSyncCount = pendingSyncCount,
                                isSyncing = isSyncing,
                                importPreview = importPreview,
                                jsonImportPreview = jsonImportPreview,
                                onUpdatePreferences = viewModel::updatePreferences,
                                onManualSync = viewModel::triggerManualSync,
                                onCreateSnapshot = viewModel::createSnapshot,
                                onRestoreSnapshot = viewModel::restoreSnapshot,
                                onDeleteSnapshot = viewModel::deleteSnapshot,
                                onBuildFullJson = viewModel::buildFullJsonExport,
                                onBuildFullCsv = viewModel::buildFullCsvExport,
                                onBuildAddonExport = viewModel::buildAddonExport,
                                onPreviewJsonImport = viewModel::previewJsonImport,
                                onConfirmJsonImport = viewModel::confirmJsonImport,
                                onDismissJsonImport = viewModel::dismissJsonImportPreview,
                                onPreviewAddonImport = viewModel::previewAddonImport,
                                onLookupAniListUsername = viewModel::lookupAniListPublicList,
                                onConfirmAddonImport = viewModel::confirmAddonImport,
                                onDismissAddonImport = viewModel::dismissAddonImportPreview,
                                onClearLocalCache = viewModel::clearLocalCatalogCache,
                                onSignOut = {
                                    signOut(credentialManager = credentialManager, scope = scope)
                                },
                                onOpenMediaDetail = { viewModel.openMediaDetail(it) },
                                onUpdateProfileLook = viewModel::updateProfileLook,
                                onOpenMyPublicProfile = { viewModel.openPublicProfile(viewModel.currentUserId) },
                                configuredByokProviders = configuredByokProviders,
                                availableByokModels = availableByokModels,
                                isFetchingByokModels = isFetchingByokModels,
                                byokModelsStatus = byokModelsStatus,
                                activeAiProviderLabel = activeAiProviderLabel,
                                byokTestStatus = byokTestStatus,
                                isTestingByok = isTestingByok,
                                onFetchByokModels = viewModel::fetchByokModels,
                                onClearByokModelsState = viewModel::clearByokModelsState,
                                onSaveByokConfig = viewModel::saveByokConfig,
                                onDeleteByokKey = viewModel::deleteByokKey,
                                onTestByokConnection = viewModel::testByokConnection,
                                onClearByokTestStatus = viewModel::clearByokTestStatus,
                                openByokSignal = openByokSignal,
                                appUpdateState = appUpdateState,
                                onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                                onStartDownload = requestUpdateDownload,
                                onInstallUpdate = installReadyUpdate,
                            )
                        }
                    }
                }
            }

            if (appUpdateState.showPopup) {
                UpdateAvailableDialog(
                    state = appUpdateState,
                    onUpdateNow = requestUpdateDownload,
                    onInstallNow = installReadyUpdate,
                    onLater = { viewModel.dismissUpdatePopup() },
                )
            }

            // Global Title Detail Modal Bottom Sheet
            val activeMedia = selectedMediaId?.let { id ->
                mediaById[id] ?: unifiedFilmResults.firstOrNull { it.id == id }
            }
            if (activeMedia != null) {
                TitleDetailSheet(
                    entry = activeMedia,
                    mediaById = mediaById,
                    artistById = artistById,
                    state = mediaStates[activeMedia.id],
                    playlists = playlists,
                    communityReviews = publicReviews,
                    isOmdbConfigured = viewModel.isOmdbConfigured,
                    grayscaleArtwork = prefs.grayscaleArtwork,
                    episodeProgress = episodeProgress,
                    onSetEpisodeWatched = viewModel::setEpisodeWatched,
                    onSetSeasonProgress = viewModel::setSeasonProgress,
                    onDismiss = { viewModel.openMediaDetail(null) },
                    onStatusSelected = { status -> viewModel.setMediaStatus(activeMedia.id, status) },
                    onTogglePlaylist = { pl -> viewModel.toggleMediaInPlaylist(pl, activeMedia.id) },
                    onCreatePlaylistWithMedia = { name -> viewModel.createPlaylist(name, activeMedia.id) },
                    onSaveReview = { rating, review -> viewModel.setMediaRatingAndReview(activeMedia.id, rating, review) },
                    onDeleteReview = { viewModel.deleteMediaReview(activeMedia.id) },
                    onOpenArtist = { artistId ->
                        viewModel.openArtistProfile(artistId)
                    },
                    onOpenPublicProfile = { uid ->
                        viewModel.openMediaDetail(null)
                        viewModel.openPublicProfile(uid)
                    },
                    onSelectSimilar = { nextId -> viewModel.openMediaDetail(nextId) },
                )
            }

            // Global Artist Profile Modal Bottom Sheet
            val activeArtist = selectedArtistId?.let { id ->
                artistById[id] ?: unifiedPeopleResults.firstOrNull { it.id == id }
            }
            if (activeArtist != null) {
                ArtistProfileSheet(
                    artist = activeArtist,
                    mediaById = mediaById,
                    mediaStates = mediaStates,
                    grayscaleArtwork = prefs.grayscaleArtwork,
                    onDismiss = { viewModel.openArtistProfile(null) },
                    onSelectMedia = { mediaId ->
                        viewModel.openArtistProfile(null)
                        viewModel.openMediaDetail(mediaId)
                    },
                )
            }

            // Global Public User Profile Modal Bottom Sheet
            val activePublicProfileId = selectedPublicProfileId
            if (activePublicProfileId != null) {
                val resolvedProfile = remember(activePublicProfileId, publicProfiles, prefs, playlists, mediaStates) {
                    publicProfiles.firstOrNull { it.userId == activePublicProfileId }
                        ?: if (activePublicProfileId == viewModel.currentUserId) {
                            PublicUserProfile(
                                userId = viewModel.currentUserId,
                                displayName = prefs.displayName,
                                handle = prefs.handle,
                                bio = prefs.bio,
                                favoriteMedium = prefs.favoriteMedium,
                                avatarDataOrUrl = prefs.avatarDataOrUrl,
                                bannerDataOrUrl = prefs.bannerDataOrUrl,
                                profileFrameStyle = prefs.profileFrameStyle,
                                publicCollectionCount = playlists.count { it.isPublic },
                                reviewCount = mediaStates.values.count { it.reviewText.isNotBlank() },
                            )
                        } else {
                            PublicUserProfile(
                                userId = activePublicProfileId,
                                displayName = "Archivist",
                                handle = "@monolog",
                            )
                        }
                }
                val profileCollections = remember(publicCollections, playlists, activePublicProfileId) {
                    val remote = publicCollections.filter { it.ownerId == activePublicProfileId }
                    if (activePublicProfileId == viewModel.currentUserId && remote.isEmpty()) {
                        playlists.filter { it.isPublic }
                    } else {
                        remote
                    }
                }
                val profileReviews = remember(publicReviews, activePublicProfileId) {
                    publicReviews.filter { it.userId == activePublicProfileId }
                }
                val profilePosts = remember(discussions, activePublicProfileId) {
                    discussions.filter { it.authorId == activePublicProfileId }
                }
                PublicProfileSheet(
                    profile = resolvedProfile,
                    collections = profileCollections,
                    reviews = profileReviews,
                    posts = profilePosts,
                    mediaById = mediaById,
                    grayscaleArtwork = prefs.grayscaleArtwork,
                    blurSpoilers = prefs.blurSpoilers,
                    currentUserId = viewModel.currentUserId,
                    savedCollectionIds = savedCollectionIds,
                    onDismiss = { viewModel.openPublicProfile(null) },
                    onOpenCollection = { col ->
                        viewModel.openPublicProfile(null)
                        viewModel.openPublicCollection(col)
                    },
                    onOpenMedia = { mediaId ->
                        viewModel.openPublicProfile(null)
                        viewModel.openMediaDetail(mediaId)
                    },
                    onOpenPost = { post ->
                        viewModel.openPostFromProfile(post.id)
                    },
                    onToggleSavedCollection = viewModel::toggleSavedCollection,
                )
            }

            // Global Public Collection Detail Modal Bottom Sheet
            val activeCollection = selectedPublicCollection
            if (activeCollection != null) {
                PublicCollectionDetailSheet(
                    collection = activeCollection,
                    mediaById = mediaById,
                    grayscaleArtwork = prefs.grayscaleArtwork,
                    currentUserId = viewModel.currentUserId,
                    isSaved = activeCollection.id in savedCollectionIds,
                    onToggleSavedCollection = viewModel::toggleSavedCollection,
                    onDismiss = { viewModel.openPublicCollection(null) },
                    onOpenProfile = { uid ->
                        viewModel.openPublicCollection(null)
                        viewModel.openPublicProfile(uid)
                    },
                    onOpenMedia = { mediaId ->
                        viewModel.openPublicCollection(null)
                        viewModel.openMediaDetail(mediaId)
                    },
                )
            }

            val addToCollectionMedia = addToCollectionMediaId?.let { id ->
                mediaById[id] ?: cachedMedia.firstOrNull { it.id == id }
            }
            if (addToCollectionMedia != null) {
                AddToCollectionDialog(
                    media = addToCollectionMedia,
                    playlists = playlistsWithSaves,
                    onTogglePlaylist = { pl ->
                        viewModel.toggleMediaInPlaylist(pl, addToCollectionMedia.id)
                    },
                    onCreateCollection = { name, isPublic ->
                        viewModel.createPlaylist(name, addToCollectionMedia.id, isPublic, "")
                    },
                    onDismiss = { addToCollectionMediaId = null },
                )
            }
        }
    }
}
