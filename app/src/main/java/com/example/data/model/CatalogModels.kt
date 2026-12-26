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
    val byokProvider: ByokProvider = ByokProvider.BUILT_IN,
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
)

data class JsonImportPreview(
    val rawJson: String,
    val mediaStateCount: Int,
    val playlistCount: Int,
    val discussionCount: Int,
    val commentCount: Int,
    val exportedAtLabel: String,
)
