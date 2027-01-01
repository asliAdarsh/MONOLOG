package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Cinema Archivist",
    val handle: String = "@monolog",
    val bio: String = "",
    val favoriteMedium: String = "All",
    val theme: String = "DARK",
    val accentColor: String = "MONOCHROME",
    val viewMode: String = "GRID",
    val grayscaleArtwork: Boolean = true,
    val compactDensity: Boolean = false,
    val defaultSort: String = "DEFAULT",
    val reduceMotion: Boolean = false,
    val fontScale: Double = 1.0,
    val blurSpoilers: Boolean = true,
    val hideRatingsOnCards: Boolean = false,
    val aiMatchThreshold: Long = 35L,
    val aiIncludePlanToWatch: Boolean = true,
    val avatarDataOrUrl: String = "",
    val bannerDataOrUrl: String = "",
    val profileFrameStyle: String = "MINIMAL",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "displayName" to displayName.take(50).ifBlank { "Archivist" },
        "handle" to handle.take(32).ifBlank { "@monolog" },
        "bio" to bio.take(240),
        "favoriteMedium" to favoriteMedium.takeIf { it in listOf("All", "Movie", "TV Show", "Anime") }.orEmpty().ifBlank { "All" },
        "theme" to theme,
        "accentColor" to accentColor.takeIf { it in listOf("MONOCHROME", "AMBER", "ROSE", "VIOLET", "EMERALD", "SKY") }.orEmpty().ifBlank { "MONOCHROME" },
        "viewMode" to viewMode,
        "grayscaleArtwork" to grayscaleArtwork,
        "compactDensity" to compactDensity,
        "defaultSort" to defaultSort,
        "reduceMotion" to reduceMotion,
        "fontScale" to fontScale.coerceIn(0.85, 1.4),
        "blurSpoilers" to blurSpoilers,
        "hideRatingsOnCards" to hideRatingsOnCards,
        "aiMatchThreshold" to aiMatchThreshold.coerceIn(0L, 100L),
        "aiIncludePlanToWatch" to aiIncludePlanToWatch,
        "avatarDataOrUrl" to avatarDataOrUrl.take(120_000),
        "bannerDataOrUrl" to bannerDataOrUrl.take(120_000),
        "profileFrameStyle" to profileFrameStyle.takeIf { it in listOf("MINIMAL", "CINEMA", "GLOW", "MONO") }.orEmpty().ifBlank { "MINIMAL" },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "displayName" to displayName.take(50).ifBlank { "Archivist" },
        "handle" to handle.take(32).ifBlank { "@monolog" },
        "bio" to bio.take(240),
        "favoriteMedium" to favoriteMedium.takeIf { it in listOf("All", "Movie", "TV Show", "Anime") }.orEmpty().ifBlank { "All" },
        "theme" to theme,
        "accentColor" to accentColor.takeIf { it in listOf("MONOCHROME", "AMBER", "ROSE", "VIOLET", "EMERALD", "SKY") }.orEmpty().ifBlank { "MONOCHROME" },
        "viewMode" to viewMode,
        "grayscaleArtwork" to grayscaleArtwork,
        "compactDensity" to compactDensity,
        "defaultSort" to defaultSort,
        "reduceMotion" to reduceMotion,
        "fontScale" to fontScale.coerceIn(0.85, 1.4),
        "blurSpoilers" to blurSpoilers,
        "hideRatingsOnCards" to hideRatingsOnCards,
        "aiMatchThreshold" to aiMatchThreshold.coerceIn(0L, 100L),
        "aiIncludePlanToWatch" to aiIncludePlanToWatch,
        "avatarDataOrUrl" to avatarDataOrUrl.take(120_000),
        "bannerDataOrUrl" to bannerDataOrUrl.take(120_000),
        "profileFrameStyle" to profileFrameStyle.takeIf { it in listOf("MINIMAL", "CINEMA", "GLOW", "MONO") }.orEmpty().ifBlank { "MINIMAL" },
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreMediaState(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mediaId: String = "",
    val statusTag: String? = null,
    val rating: Long? = null,
    val reviewText: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestorePlaylist(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val sortMode: String = "CUSTOM",
    val mediaIds: List<String> = emptyList(),
    @get:PropertyName("isPublic")
    @PropertyName("isPublic")
    val isPublic: Boolean = false,
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestoreSnapshot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val payloadJson: String = "{}",
    val itemCount: Long = 0L,
    val playlistCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestorePublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Cinema Archivist",
    val handle: String = "@monolog",
    val bio: String = "",
    val favoriteMedium: String = "All",
    val avatarDataOrUrl: String = "",
    val bannerDataOrUrl: String = "",
    val profileFrameStyle: String = "MINIMAL",
    val publicCollectionCount: Long = 0L,
    val reviewCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestorePublicCollection(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerName: String = "",
    val ownerHandle: String = "",
    val name: String = "",
    val description: String = "",
    val sortMode: String = "CUSTOM",
    val mediaIds: List<String> = emptyList(),
    val posterUrls: List<String> = emptyList(),
    val saveCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestorePublicReview(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatar: String = "",
    val mediaId: String = "",
    val mediaTitle: String = "",
    val mediaType: String = "Movie",
    val mediaPosterUrl: String = "",
    val releaseYear: Long = 0L,
    val rating: Long? = null,
    val reviewText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestoreDiscussion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mediaId: String = "",
    val mediaTitle: String = "",
    val mediaType: String = "Movie",
    val title: String = "",
    val body: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatar: String = "",
    val mediaAttachmentType: String = "NONE",
    val mediaAttachmentUrl: String = "",
    val hasSpoiler: Boolean = false,
    val upvoteCount: Long = 0L,
    val upvotedByUser: Boolean = false,
    val replyCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestoreComment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mediaId: String = "",
    val parentCommentId: String? = null,
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatar: String = "",
    val body: String = "",
    val gifUrl: String = "",
    val hasSpoiler: Boolean = false,
    val likeCount: Long = 0L,
    val likedByUser: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
