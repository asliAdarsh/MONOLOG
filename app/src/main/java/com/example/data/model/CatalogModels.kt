package com.example.data.model

data class MediaEntry(
    val id: String,
    val title: String,
    val mediaType: MediaType,
    val platform: String,
    val releaseYear: Int,
    val durationLabel: String,
    val genres: List<String>,
    val director: String,
    val castIds: List<String>,
    val synopsis: String,
    val moodTags: List<String>,
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val editorialSubtitle: String = "",
    val similarIds: List<String> = emptyList(),
    val voteAverage: Double? = null,
    val detailsHydrated: Boolean = false,
    val imdbId: String = "",
    val originalLanguage: String = "",
    val popularity: Double = 0.0,
    val imdbRating: String = "",
    val rottenTomatoesScore: String = "",
    val metacriticScore: String = "",
    val externalRatingsHydrated: Boolean = false,
    val trailerUrl: String = "",
    val trailerLabel: String = "",
    val relatedItems: List<RelatedMediaItem> = emptyList(),
    val castMembers: List<CreditMember> = emptyList(),
    val crewMembers: List<CreditMember> = emptyList(),
    val seasons: List<TvSeason> = emptyList(),
)

data class TvEpisode(
    val id: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val overview: String = "",
    val airDate: String = "",
    val stillUrl: String = "",
)

data class TvSeason(
    val seasonNumber: Int,
    val name: String,
    val overview: String = "",
    val airDate: String = "",
    val episodes: List<TvEpisode> = emptyList(),
)

data class UpNextItem(
    val show: MediaEntry,
    val seasonNumber: Int,
    val episode: TvEpisode,
)

data class RelatedMediaItem(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val mediaType: MediaType = MediaType.MOVIE,
    val posterUrl: String = "",
    val releaseYear: Int = 0,
    val relationType: String = "Related",
    val isNavigable: Boolean = true,
)

data class CreditMember(
    val artistId: String,
    val name: String,
    val role: String = "",
    val department: String = "",
    val profileImageUrl: String = "",
    val isCrew: Boolean = false,
)

data class ArtistProfile(
    val id: String,
    val name: String,
    val primaryRole: String,
    val biography: String,
    val credits: List<String>,
    val profileImageUrl: String = "",
    val detailsHydrated: Boolean = false,
)

data class UserMediaState(
    val mediaId: String,
    val statusTag: StatusTag? = null,
    val rating: Int? = null,
    val reviewText: String = "",
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

data class PlaylistCollection(
    val id: String,
    val name: String,
    val sortMode: PlaylistSortMode = PlaylistSortMode.CUSTOM,
    val mediaIds: List<String> = emptyList(),
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val isPublic: Boolean = false,
    val description: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerHandle: String = "",
    val posterUrls: List<String> = emptyList(),
    val saveCount: Int = 0,
)

data class DiscussionThread(
    val id: String,
    val mediaId: String,
    val mediaType: MediaType,
    val title: String,
    val body: String,
    val authorName: String,
    val hasSpoiler: Boolean = false,
    val upvoteCount: Int = 0,
    val upvotedByUser: Boolean = false,
    val replyCount: Int = 0,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val isSeeded: Boolean = false,
    val mediaTitle: String = "",
    val authorId: String = "",
    val authorHandle: String = "",
    val authorAvatar: String = "",
    val mediaAttachmentType: PostMediaType = PostMediaType.NONE,
    val mediaAttachmentUrl: String = "",
)

data class DiscussionComment(
    val id: String,
    val discussionId: String?,
    val mediaId: String,
    val parentCommentId: String? = null,
    val authorName: String,
    val body: String,
    val hasSpoiler: Boolean = false,
    val likeCount: Int = 0,
    val likedByUser: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val authorId: String = "",
    val authorHandle: String = "",
    val authorAvatar: String = "",
    val gifUrl: String = "",
)

data class PublicUserProfile(
    val userId: String,
    val displayName: String,
    val handle: String,
    val bio: String = "",
    val favoriteMedium: String = "All",
    val avatarDataOrUrl: String = "",
    val bannerDataOrUrl: String = "",
    val profileFrameStyle: ProfileFrameStyle = ProfileFrameStyle.MINIMAL,
    val publicCollectionCount: Int = 0,
    val reviewCount: Int = 0,
)

data class PublicReviewItem(
    val id: String,
    val userId: String,
    val authorName: String,
    val authorHandle: String,
    val authorAvatar: String = "",
    val mediaId: String,
    val mediaTitle: String,
    val mediaType: MediaType = MediaType.MOVIE,
    val mediaPosterUrl: String = "",
    val releaseYear: Int = 0,
    val rating: Int? = null,
    val reviewText: String = "",
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

data class LibrarySnapshot(
    val id: String,
    val label: String,
    val payloadJson: String,
    val itemCount: Int,
    val playlistCount: Int,
    val createdAtEpochMs: Long,
)

data class UserPreferences(
    val displayName: String = "Cinema Archivist",
    val handle: String = "@monolog",
    val bio: String = "Personal archive of slow cinema, prestige television, and speculative anime.",
    val favoriteMedium: String = "All",
    val avatarDataOrUrl: String = "",
    val bannerDataOrUrl: String = "",
    val profileFrameStyle: ProfileFrameStyle = ProfileFrameStyle.MINIMAL,
    val themeMode: MonologThemeMode = MonologThemeMode.DARK,
    val accentColor: AccentColor = AccentColor.MONOCHROME,
    val viewMode: ViewMode = ViewMode.GRID,
    val grayscaleArtwork: Boolean = false,
    val compactDensity: Boolean = false,
    val defaultSort: SortOrder = SortOrder.DEFAULT,
    val reduceMotion: Boolean = false,
    val fontScale: Float = 1.0f,
    val blurSpoilers: Boolean = true,
    val hideRatingsOnCards: Boolean = false,
    val aiMatchThreshold: Int = 35,
    val aiIncludePlanToWatch: Boolean = true,
    val offlineModeEnabled: Boolean = false,
    val byokProvider: ByokProvider = ByokProvider.OPENAI,
    val openCodePlan: OpenCodePlan = OpenCodePlan.ZEN,
    val byokModel: String = "",
    val byokCustomBaseUrl: String = "",
)

data class ExploreFilterState(
    val selectedMediaType: MediaType? = null,
    val query: String = "",
    val selectedPlatform: String? = null,
    val selectedGenre: String? = null,
    val selectedLanguage: String? = null,
    val selectedStatus: StatusFilter = StatusFilter.ALL,
    val minRating: Int? = null,
    val yearFrom: Int? = null,
    val yearTo: Int? = null,
    val sortOrder: SortOrder = SortOrder.DEFAULT,
) {
    val activeFilterCount: Int
        get() = listOfNotNull(
            selectedPlatform,
            selectedGenre,
            selectedLanguage,
            selectedStatus.takeIf { it != StatusFilter.ALL },
            minRating,
            yearFrom,
            yearTo,
        ).size
}

data class ExploreShowcaseCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val filter: ExploreFilterState,
)

data class ExploreCarouselSection(
    val category: ExploreShowcaseCategory,
    val entries: List<MediaEntry> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

data class ExploreCategoryPageState(
    val category: ExploreShowcaseCategory? = null,
    val entries: List<MediaEntry> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val canLoadMore: Boolean = false,
    val errorMessage: String? = null,
    val networkError: Boolean = false,
)

fun forYouExploreShowcaseCategories(): List<ExploreShowcaseCategory> = listOf(
    ExploreShowcaseCategory(
        id = "for_you_movies",
        title = "For You · Movies",
        subtitle = "Picked locally from your movie taste",
        filter = ExploreFilterState(selectedMediaType = MediaType.MOVIE, sortOrder = SortOrder.POPULAR),
    ),
    ExploreShowcaseCategory(
        id = "for_you_tv",
        title = "For You · TV Shows",
        subtitle = "Series matched to your television taste",
        filter = ExploreFilterState(selectedMediaType = MediaType.TV_SHOW, sortOrder = SortOrder.POPULAR),
    ),
    ExploreShowcaseCategory(
        id = "for_you_anime",
        title = "For You · Anime",
        subtitle = "Anime matched to your animation taste",
        filter = ExploreFilterState(selectedMediaType = MediaType.ANIME, sortOrder = SortOrder.POPULAR),
    ),
)

fun defaultExploreShowcaseCategories(): List<ExploreShowcaseCategory> = listOf(
    ExploreShowcaseCategory(
        id = "trending_movies",
        title = "Trending Movies",
        subtitle = "What audiences are watching now",
        filter = ExploreFilterState(selectedMediaType = MediaType.MOVIE, sortOrder = SortOrder.POPULAR),
    ),
    ExploreShowcaseCategory(
        id = "trending_tv",
        title = "Trending TV Shows",
        subtitle = "Watercooler television this week",
        filter = ExploreFilterState(selectedMediaType = MediaType.TV_SHOW, sortOrder = SortOrder.POPULAR),
    ),
    ExploreShowcaseCategory(
        id = "trending_anime",
        title = "Trending Anime",
        subtitle = "Sakuga, shonen, and seasonal standouts",
        filter = ExploreFilterState(selectedMediaType = MediaType.ANIME, sortOrder = SortOrder.POPULAR),
    ),
    ExploreShowcaseCategory(
        id = "top_rated_movies",
        title = "Top Rated Movies",
        subtitle = "High-scoring cinema essentials",
        filter = ExploreFilterState(
            selectedMediaType = MediaType.MOVIE,
            sortOrder = SortOrder.HIGHEST_RATED,
            minRating = 7,
        ),
    ),
    ExploreShowcaseCategory(
        id = "top_rated_tv",
        title = "Top Rated TV Shows",
        subtitle = "Acclaimed episodic storytelling",
        filter = ExploreFilterState(
            selectedMediaType = MediaType.TV_SHOW,
            sortOrder = SortOrder.HIGHEST_RATED,
            minRating = 7,
        ),
    ),
    ExploreShowcaseCategory(
        id = "top_rated_anime",
        title = "Top Rated Anime",
        subtitle = "Highest-rated anime on MONOLOG",
        filter = ExploreFilterState(
            selectedMediaType = MediaType.ANIME,
            sortOrder = SortOrder.HIGHEST_RATED,
            minRating = 7,
        ),
    ),
    ExploreShowcaseCategory(
        id = "genre_crime",
        title = "Crime & Heists",
        subtitle = "Detectives, syndicates, and conspiracies",
        filter = ExploreFilterState(
            selectedMediaType = MediaType.MOVIE,
            selectedGenre = "Crime",
            sortOrder = SortOrder.POPULAR,
        ),
    ),
    ExploreShowcaseCategory(
        id = "genre_psych_thriller",
        title = "Psychological Thrillers",
        subtitle = "Unreliable minds and slow-burn dread",
        filter = ExploreFilterState(
            selectedMediaType = MediaType.MOVIE,
            selectedGenre = "Thriller",
            sortOrder = SortOrder.POPULAR,
        ),
    ),
    ExploreShowcaseCategory(
        id = "genre_mystery",
        title = "Mystery & Whodunits",
        subtitle = "Clues, alibis, and twisting reveals",
        filter = ExploreFilterState(
            selectedMediaType = MediaType.MOVIE,
            selectedGenre = "Mystery",
            sortOrder = SortOrder.POPULAR,
        ),
    ),
    ExploreShowcaseCategory(
        id = "genre_scifi",
        title = "Sci-Fi Worlds",
        subtitle = "Futures, frontiers, and speculative fiction",
        filter = ExploreFilterState(
            selectedMediaType = MediaType.MOVIE,
            selectedGenre = "Sci-Fi",
            sortOrder = SortOrder.POPULAR,
        ),
    ),
    ExploreShowcaseCategory(
        id = "genre_drama",
        title = "Drama",
        subtitle = "Character studies and emotional weight",
        filter = ExploreFilterState(
            selectedMediaType = MediaType.MOVIE,
            selectedGenre = "Drama",
            sortOrder = SortOrder.POPULAR,
        ),
    ),
    ExploreShowcaseCategory(
        id = "genre_action",
        title = "Action & Adventure",
        subtitle = "High-stakes set pieces and journeys",
        filter = ExploreFilterState(
            selectedMediaType = MediaType.MOVIE,
            selectedGenre = "Action",
            sortOrder = SortOrder.POPULAR,
        ),
    ),
)

/** Builds a local-only "For You" feed from library and collection signals. */
fun buildUpNextItems(
    catalog: List<MediaEntry>,
    states: Map<String, UserMediaState>,
    episodeProgress: Map<String, Set<String>>,
    limit: Int = 6,
): List<UpNextItem> {
    return catalog.asSequence()
        .filter { it.mediaType == MediaType.TV_SHOW && it.seasons.isNotEmpty() }
        .filter { states[it.id]?.statusTag != StatusTag.FINISHED }
        .mapNotNull { show ->
            val watched = episodeProgress[show.id].orEmpty()
            if (watched.isEmpty()) return@mapNotNull null
            val orderedSeasons = show.seasons.sortedBy { it.seasonNumber }
            for (season in orderedSeasons) {
                val orderedEpisodes = season.episodes.sortedBy { it.episodeNumber }
                val next = orderedEpisodes.firstOrNull { ep ->
                    "${season.seasonNumber}:${ep.episodeNumber}" !in watched
                }
                if (next != null) {
                    return@mapNotNull UpNextItem(show, season.seasonNumber, next)
                }
            }
            null
        }
        .take(limit)
        .toList()
}

fun buildForYouRecommendations(
    candidates: List<MediaEntry>,
    libraryIds: Set<String>,
    states: Map<String, UserMediaState>,
    limit: Int = 12,
): List<MediaEntry> {
    val excludedStatuses = setOf(StatusTag.FINISHED, StatusTag.PLAN_TO_WATCH)
    val available = candidates
        .distinctBy { it.id }
        .filter { entry ->
            entry.id !in libraryIds && states[entry.id]?.statusTag !in excludedStatuses
        }
    val libraryEntries = candidates.filter { it.id in libraryIds }
    if (libraryEntries.isEmpty()) {
        return available.sortedByDescending { it.popularity }.take(limit)
    }
    val genreWeights = libraryEntries.flatMap { it.genres }.groupingBy { it.lowercase() }.eachCount()
    val typeWeights = libraryEntries.groupingBy { it.mediaType }.eachCount()
    val directors = libraryEntries.map { it.director.lowercase() }.filter { it.isNotBlank() }.toSet()
    val artists = libraryEntries.flatMap { it.castIds }.toSet()
    return available
        .map { entry ->
            val genreScore = entry.genres.sumOf { (genreWeights[it.lowercase()] ?: 0) * 3 }
            val typeScore = (typeWeights[entry.mediaType] ?: 0) * 2
            val directorScore = if (entry.director.isNotBlank() && entry.director.lowercase() in directors) 4 else 0
            val castScore = entry.castIds.count { it in artists }
            entry to (genreScore + typeScore + directorScore + castScore + entry.popularity / 100.0)
        }
        .sortedWith(compareByDescending<Pair<MediaEntry, Double>> { it.second }.thenByDescending { it.first.voteAverage ?: 0.0 })
        .map { it.first }
        .take(limit)
}

fun filterExploreShowcaseEntries(
    source: List<MediaEntry>,
    filter: ExploreFilterState,
): List<MediaEntry> {
    val genre = filter.selectedGenre
    val minRating = filter.minRating
    val matched = source.filter { entry ->
        (filter.selectedMediaType == null || entry.mediaType == filter.selectedMediaType) &&
            (genre == null || entry.genres.any { it.equals(genre, ignoreCase = true) }) &&
            (minRating == null || (entry.voteAverage ?: 0.0) >= minRating)
    }
    return when (filter.sortOrder) {
        SortOrder.POPULAR, SortOrder.TRENDING -> matched.sortedByDescending { it.popularity }
        SortOrder.HIGHEST_RATED -> matched.sortedByDescending { it.voteAverage ?: 0.0 }
        SortOrder.LATEST, SortOrder.YEAR_NEWEST -> matched.sortedByDescending { it.releaseYear }
        SortOrder.YEAR_OLDEST -> matched.sortedBy { it.releaseYear }
        SortOrder.LOWEST_RATED -> matched.sortedBy { it.voteAverage ?: Double.MAX_VALUE }
        SortOrder.TITLE_AZ -> matched.sortedBy { it.title }
        else -> matched
    }
}

enum class StatusFilter(val label: String) {
    ALL("All"),
    WATCHING("Watching"),
    FINISHED("Finished"),
    ON_HOLD("On Hold"),
    DROPPED("Dropped"),
    PLAN_TO_WATCH("Plan to Watch"),
    UNTAGGED("Untagged")
}

data class AiMatchResult(
    val entry: MediaEntry,
    val relevancePercent: Int,
    val explanation: String,
    val fromOfflineFallback: Boolean,
)

data class ImportCandidate(
    val sourceTitle: String,
    val sourceYear: Int?,
    val matchedMediaId: String?,
    val matchedTitle: String?,
    val mappedStatus: StatusTag?,
    val mappedRating: Int?,
    val rawRatingLabel: String?,
    val hasConflictWithExisting: Boolean,
)

data class ImportPreview(
    val sourceName: String,
    val candidates: List<ImportCandidate>,
    val matchedCount: Int,
    val unmatchedCount: Int,
    val conflictCount: Int,
) {
    val totalFound: Int get() = matchedCount + unmatchedCount
    val alreadyInLibraryCount: Int get() = conflictCount
}

data class JsonImportPreview(
    val rawJson: String,
    val mediaStateCount: Int,
    val playlistCount: Int,
    val discussionCount: Int,
    val commentCount: Int,
    val exportedAtLabel: String,
)
