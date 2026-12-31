package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.PostMediaType

@Entity(tableName = "media_states")
data class MediaStateEntity(
    @PrimaryKey val mediaId: String,
    val userId: String,
    val statusTag: String?,
    val rating: Int?,
    val reviewText: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "search_history", primaryKeys = ["userId", "category", "query"])
data class SearchHistoryEntity(
    val userId: String,
    val category: String,
    val query: String,
    val searchedAtEpochMs: Long,
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val sortMode: String,
    val mediaIdsSerialized: String,
    val updatedAtEpochMs: Long,
    val isPublic: Boolean = false,
    val description: String = "",
)

@Entity(tableName = "saved_collections", primaryKeys = ["userId", "collectionId"])
data class SavedCollectionEntity(
    val collectionId: String,
    val userId: String,
    val name: String,
    val description: String,
    val sortMode: String,
    val mediaIdsSerialized: String,
    val posterUrlsSerialized: String,
    val ownerId: String,
    val ownerName: String,
    val ownerHandle: String,
    val savedAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val saveCount: Int = 0,
)

@Entity(tableName = "discussions")
data class DiscussionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val mediaId: String,
    val mediaType: String,
    val title: String,
    val body: String,
    val authorName: String,
    val hasSpoiler: Boolean,
    val upvoteCount: Int,
    val upvotedByUser: Boolean,
    val replyCount: Int,
    val createdAtEpochMs: Long,
    val isSeeded: Boolean,
    val mediaTitle: String = "",
    val authorId: String = "",
    val authorHandle: String = "",
    val authorAvatar: String = "",
    val mediaAttachmentType: String = "NONE",
    val mediaAttachmentUrl: String = "",
)

@Entity(tableName = "comments")
data class CommentEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val discussionId: String?,
    val mediaId: String,
    val parentCommentId: String?,
    val authorName: String,
    val body: String,
    val hasSpoiler: Boolean,
    val likeCount: Int,
    val likedByUser: Boolean,
    val createdAtEpochMs: Long,
    val authorId: String = "",
    val authorHandle: String = "",
    val authorAvatar: String = "",
    val gifUrl: String = "",
)

@Entity(tableName = "snapshots")
data class SnapshotEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val label: String,
    val payloadJson: String,
    val itemCount: Int,
    val playlistCount: Int,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "pending_sync")
data class PendingSyncEntity(
    @PrimaryKey val key: String,
    val userId: String,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "episode_progress", primaryKeys = ["userId", "mediaId", "seasonNumber", "episodeNumber"])
data class EpisodeProgressEntity(
    val userId: String,
    val mediaId: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val watched: Boolean,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "cached_media")
data class CachedMediaEntity(
    @PrimaryKey val mediaId: String,
    val title: String,
    val mediaType: String,
    val platform: String,
    val releaseYear: Int,
    val durationLabel: String,
    val genresSerialized: String,
    val director: String,
    val castIdsSerialized: String,
    val synopsis: String,
    val moodTagsSerialized: String,
    val posterUrl: String,
    val backdropUrl: String,
    val editorialSubtitle: String,
    val similarIdsSerialized: String,
    val voteAverage: Double?,
    val detailsHydrated: Boolean,
    val updatedAtEpochMs: Long,
    val imdbId: String = "",
    val originalLanguage: String = "",
    val popularity: Double = 0.0,
    val imdbRating: String = "",
    val rottenTomatoesScore: String = "",
    val metacriticScore: String = "",
    val externalRatingsHydrated: Boolean = false,
    val trailerUrl: String = "",
    val trailerLabel: String = "",
    val relatedItemsJson: String = "",
    val castMembersJson: String = "",
    val crewMembersJson: String = "",
    val seasonsJson: String = "",
)

@Entity(tableName = "cached_artists")
data class CachedArtistEntity(
    @PrimaryKey val artistId: String,
    val name: String,
    val primaryRole: String,
    val biography: String,
    val creditsSerialized: String,
    val profileImageUrl: String,
    val detailsHydrated: Boolean,
    val updatedAtEpochMs: Long,
)

private const val LIST_SEP = "\u001F"

fun CachedMediaEntity.toDomain(): com.example.data.model.MediaEntry =
    com.example.data.model.MediaEntry(
        id = mediaId,
        title = title,
        mediaType = com.example.data.model.MediaType.fromLabel(mediaType),
        platform = platform,
        releaseYear = releaseYear,
        durationLabel = durationLabel,
        genres = genresSerialized.split(LIST_SEP).filter { it.isNotBlank() },
        director = director,
        castIds = castIdsSerialized.split(LIST_SEP).filter { it.isNotBlank() },
        synopsis = synopsis,
        moodTags = moodTagsSerialized.split(LIST_SEP).filter { it.isNotBlank() },
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        editorialSubtitle = editorialSubtitle,
        similarIds = similarIdsSerialized.split(LIST_SEP).filter { it.isNotBlank() },
        voteAverage = voteAverage,
        detailsHydrated = detailsHydrated,
        imdbId = imdbId,
        originalLanguage = originalLanguage,
        popularity = popularity,
        imdbRating = imdbRating,
        rottenTomatoesScore = rottenTomatoesScore,
        metacriticScore = metacriticScore,
        externalRatingsHydrated = externalRatingsHydrated,
        trailerUrl = trailerUrl,
        trailerLabel = trailerLabel,
        relatedItems = decodeRelatedItems(relatedItemsJson),
        castMembers = decodeCreditMembers(castMembersJson, isCrewDefault = false),
        crewMembers = decodeCreditMembers(crewMembersJson, isCrewDefault = true),
        seasons = decodeTvSeasons(seasonsJson),
    )

fun com.example.data.model.MediaEntry.toCachedEntity(): CachedMediaEntity =
    CachedMediaEntity(
        mediaId = id,
        title = title,
        mediaType = mediaType.label,
        platform = platform,
        releaseYear = releaseYear,
        durationLabel = durationLabel,
        genresSerialized = genres.joinToString(LIST_SEP),
        director = director,
        castIdsSerialized = castIds.joinToString(LIST_SEP),
        synopsis = synopsis,
        moodTagsSerialized = moodTags.joinToString(LIST_SEP),
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        editorialSubtitle = editorialSubtitle,
        similarIdsSerialized = similarIds.joinToString(LIST_SEP),
        voteAverage = voteAverage,
        detailsHydrated = detailsHydrated,
        updatedAtEpochMs = System.currentTimeMillis(),
        imdbId = imdbId,
        originalLanguage = originalLanguage,
        popularity = popularity,
        imdbRating = imdbRating,
        rottenTomatoesScore = rottenTomatoesScore,
        metacriticScore = metacriticScore,
        externalRatingsHydrated = externalRatingsHydrated,
        trailerUrl = trailerUrl,
        trailerLabel = trailerLabel,
        relatedItemsJson = encodeRelatedItems(relatedItems),
        castMembersJson = encodeCreditMembers(castMembers),
        crewMembersJson = encodeCreditMembers(crewMembers),
        seasonsJson = encodeTvSeasons(seasons),
    )

private fun encodeRelatedItems(items: List<com.example.data.model.RelatedMediaItem>): String {
    if (items.isEmpty()) return ""
    return runCatching {
        val array = org.json.JSONArray()
        items.forEach { item ->
            array.put(
                org.json.JSONObject()
                    .put("id", item.id)
                    .put("title", item.title)
                    .put("subtitle", item.subtitle)
                    .put("mediaType", item.mediaType.name)
                    .put("posterUrl", item.posterUrl)
                    .put("releaseYear", item.releaseYear)
                    .put("relationType", item.relationType)
                    .put("isNavigable", item.isNavigable),
            )
        }
        array.toString()
    }.getOrDefault("")
}

private fun decodeRelatedItems(raw: String): List<com.example.data.model.RelatedMediaItem> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
        val array = org.json.JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                add(
                    com.example.data.model.RelatedMediaItem(
                        id = obj.optString("id"),
                        title = obj.optString("title"),
                        subtitle = obj.optString("subtitle"),
                        mediaType = com.example.data.model.MediaType.fromLabel(obj.optString("mediaType")),
                        posterUrl = obj.optString("posterUrl"),
                        releaseYear = obj.optInt("releaseYear", 0),
                        relationType = obj.optString("relationType", "Related"),
                        isNavigable = obj.optBoolean("isNavigable", true),
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())
}

private fun encodeTvSeasons(seasons: List<com.example.data.model.TvSeason>): String {
    if (seasons.isEmpty()) return ""
    return runCatching {
        val array = org.json.JSONArray()
        seasons.forEach { season ->
            val episodes = org.json.JSONArray()
            season.episodes.forEach { ep ->
                episodes.put(
                    org.json.JSONObject()
                        .put("id", ep.id)
                        .put("seasonNumber", ep.seasonNumber)
                        .put("episodeNumber", ep.episodeNumber)
                        .put("title", ep.title)
                        .put("overview", ep.overview)
                        .put("airDate", ep.airDate)
                        .put("stillUrl", ep.stillUrl),
                )
            }
            array.put(
                org.json.JSONObject()
                    .put("seasonNumber", season.seasonNumber)
                    .put("name", season.name)
                    .put("overview", season.overview)
                    .put("airDate", season.airDate)
                    .put("episodes", episodes),
            )
        }
        array.toString()
    }.getOrDefault("")
}

private fun decodeTvSeasons(raw: String): List<com.example.data.model.TvSeason> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
        val array = org.json.JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val s = array.optJSONObject(i) ?: continue
                val epsArray = s.optJSONArray("episodes") ?: org.json.JSONArray()
                val episodes = buildList {
                    for (j in 0 until epsArray.length()) {
                        val e = epsArray.optJSONObject(j) ?: continue
                        add(
                            com.example.data.model.TvEpisode(
                                id = e.optString("id"),
                                seasonNumber = e.optInt("seasonNumber", s.optInt("seasonNumber", 0)),
                                episodeNumber = e.optInt("episodeNumber", 0),
                                title = e.optString("title"),
                                overview = e.optString("overview"),
                                airDate = e.optString("airDate"),
                                stillUrl = e.optString("stillUrl"),
                            ),
                        )
                    }
                }
                add(
                    com.example.data.model.TvSeason(
                        seasonNumber = s.optInt("seasonNumber", 0),
                        name = s.optString("name"),
                        overview = s.optString("overview"),
                        airDate = s.optString("airDate"),
                        episodes = episodes,
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())
}

private fun encodeCreditMembers(items: List<com.example.data.model.CreditMember>): String {
    if (items.isEmpty()) return ""
    return runCatching {
        val array = org.json.JSONArray()
        items.forEach { item ->
            array.put(
                org.json.JSONObject()
                    .put("artistId", item.artistId)
                    .put("name", item.name)
                    .put("role", item.role)
                    .put("department", item.department)
                    .put("profileImageUrl", item.profileImageUrl)
                    .put("isCrew", item.isCrew),
            )
        }
        array.toString()
    }.getOrDefault("")
}

private fun decodeCreditMembers(raw: String, isCrewDefault: Boolean): List<com.example.data.model.CreditMember> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
        val array = org.json.JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val name = obj.optString("name")
                if (name.isBlank()) continue
                add(
                    com.example.data.model.CreditMember(
                        artistId = obj.optString("artistId"),
                        name = name,
                        role = obj.optString("role"),
                        department = obj.optString("department"),
                        profileImageUrl = obj.optString("profileImageUrl"),
                        isCrew = obj.optBoolean("isCrew", isCrewDefault),
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())
}

fun CachedArtistEntity.toDomain(): com.example.data.model.ArtistProfile =
    com.example.data.model.ArtistProfile(
        id = artistId,
        name = name,
        primaryRole = primaryRole,
        biography = biography,
        credits = creditsSerialized.split(LIST_SEP).filter { it.isNotBlank() },
        profileImageUrl = profileImageUrl,
        detailsHydrated = detailsHydrated,
    )

fun com.example.data.model.ArtistProfile.toCachedEntity(): CachedArtistEntity =
    CachedArtistEntity(
        artistId = id,
        name = name,
        primaryRole = primaryRole,
        biography = biography,
        creditsSerialized = credits.joinToString(LIST_SEP),
        profileImageUrl = profileImageUrl,
        detailsHydrated = detailsHydrated,
        updatedAtEpochMs = System.currentTimeMillis(),
    )

fun DiscussionEntity.toDomain(): com.example.data.model.DiscussionThread =
    com.example.data.model.DiscussionThread(
        id = id,
        mediaId = mediaId,
        mediaType = com.example.data.model.MediaType.fromLabel(mediaType),
        title = title,
        body = body,
        authorName = authorName,
        hasSpoiler = hasSpoiler,
        upvoteCount = upvoteCount,
        upvotedByUser = upvotedByUser,
        replyCount = replyCount,
        createdAtEpochMs = createdAtEpochMs,
        isSeeded = isSeeded,
        mediaTitle = mediaTitle,
        authorId = authorId.ifBlank { userId },
        authorHandle = authorHandle,
        authorAvatar = authorAvatar,
        mediaAttachmentType = PostMediaType.fromName(mediaAttachmentType),
        mediaAttachmentUrl = mediaAttachmentUrl,
    )
