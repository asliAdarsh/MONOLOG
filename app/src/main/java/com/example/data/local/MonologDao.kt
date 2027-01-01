package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MonologDao {

    @Query("SELECT * FROM media_states WHERE userId = :userId")
    fun observeMediaStates(userId: String): Flow<List<MediaStateEntity>>

    @Query("SELECT * FROM media_states WHERE userId = :userId")
    suspend fun getMediaStatesOnce(userId: String): List<MediaStateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMediaState(entity: MediaStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMediaStates(entities: List<MediaStateEntity>)

    @Query("DELETE FROM media_states WHERE userId = :userId")
    suspend fun clearMediaStates(userId: String)

    @Query("SELECT * FROM playlists WHERE userId = :userId ORDER BY updatedAtEpochMs DESC")
    fun observePlaylists(userId: String): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE userId = :userId")
    suspend fun getPlaylistsOnce(userId: String): List<PlaylistEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(entity: PlaylistEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylists(entities: List<PlaylistEntity>)

    @Query("DELETE FROM playlists WHERE userId = :userId AND id = :id")
    suspend fun deletePlaylist(userId: String, id: String)

    @Query("DELETE FROM playlists WHERE userId = :userId")
    suspend fun clearPlaylists(userId: String)

    @Query("SELECT * FROM saved_collections WHERE userId = :userId ORDER BY savedAtEpochMs DESC")
    fun observeSavedCollections(userId: String): Flow<List<SavedCollectionEntity>>

    @Query("SELECT * FROM saved_collections WHERE userId = :userId")
    suspend fun getSavedCollectionsOnce(userId: String): List<SavedCollectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedCollection(entity: SavedCollectionEntity)

    @Query("DELETE FROM saved_collections WHERE userId = :userId AND collectionId = :collectionId")
    suspend fun deleteSavedCollection(userId: String, collectionId: String)

    @Query("DELETE FROM saved_collections WHERE userId = :userId")
    suspend fun clearSavedCollections(userId: String)

    @Query("SELECT * FROM search_history WHERE userId = :userId ORDER BY searchedAtEpochMs DESC LIMIT 100")
    fun observeSearchHistory(userId: String): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSearchHistory(entity: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE userId = :userId AND category = :category AND query = :query")
    suspend fun deleteSearchHistory(userId: String, category: String, query: String)

    @Query("DELETE FROM search_history WHERE userId = :userId AND category = :category")
    suspend fun clearSearchHistory(userId: String, category: String)

    @Query("SELECT * FROM discussions WHERE userId = :userId ORDER BY createdAtEpochMs DESC")
    fun observeDiscussions(userId: String): Flow<List<DiscussionEntity>>

    @Query("SELECT * FROM discussions WHERE userId = :userId")
    suspend fun getDiscussionsOnce(userId: String): List<DiscussionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDiscussion(entity: DiscussionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDiscussions(entities: List<DiscussionEntity>)

    @Query("DELETE FROM discussions WHERE userId = :userId")
    suspend fun clearDiscussions(userId: String)

    @Query("DELETE FROM discussions WHERE userId = :userId AND id = :id")
    suspend fun deleteDiscussion(userId: String, id: String)

    @Query("SELECT * FROM comments WHERE userId = :userId ORDER BY createdAtEpochMs ASC")
    fun observeComments(userId: String): Flow<List<CommentEntity>>

    @Query("SELECT * FROM comments WHERE userId = :userId")
    suspend fun getCommentsOnce(userId: String): List<CommentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertComment(entity: CommentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertComments(entities: List<CommentEntity>)

    @Query("DELETE FROM comments WHERE userId = :userId")
    suspend fun clearComments(userId: String)

    @Query("DELETE FROM comments WHERE userId = :userId AND id = :id")
    suspend fun deleteComment(userId: String, id: String)

    @Query("DELETE FROM comments WHERE userId = :userId AND discussionId = :discussionId")
    suspend fun deleteCommentsForDiscussion(userId: String, discussionId: String)

    @Query("SELECT * FROM snapshots WHERE userId = :userId ORDER BY createdAtEpochMs DESC")
    fun observeSnapshots(userId: String): Flow<List<SnapshotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(entity: SnapshotEntity)

    @Query("DELETE FROM snapshots WHERE userId = :userId AND id = :id")
    suspend fun deleteSnapshot(userId: String, id: String)

    @Query("SELECT * FROM pending_sync WHERE userId = :userId ORDER BY createdAtEpochMs ASC")
    fun observePendingSync(userId: String): Flow<List<PendingSyncEntity>>

    @Query("SELECT * FROM pending_sync WHERE userId = :userId ORDER BY createdAtEpochMs ASC")
    suspend fun getPendingSyncOnce(userId: String): List<PendingSyncEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueSync(item: PendingSyncEntity)

    @Query("DELETE FROM pending_sync WHERE userId = :userId AND `key` = :key")
    suspend fun removePendingSync(userId: String, key: String)

    // Remote Catalog Offline Metadata Cache
    @Query("SELECT * FROM cached_media ORDER BY updatedAtEpochMs DESC")
    fun observeCachedMedia(): Flow<List<CachedMediaEntity>>

    @Query("SELECT * FROM cached_media ORDER BY updatedAtEpochMs DESC")
    suspend fun getCachedMediaOnce(): List<CachedMediaEntity>

    @Query("SELECT * FROM cached_media WHERE mediaId = :mediaId LIMIT 1")
    suspend fun getCachedMediaById(mediaId: String): CachedMediaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedMedia(entities: List<CachedMediaEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedMediaItem(entity: CachedMediaEntity)

    @Query("DELETE FROM cached_media")
    suspend fun clearCachedMedia()

    @Query("SELECT * FROM cached_artists ORDER BY name ASC")
    fun observeCachedArtists(): Flow<List<CachedArtistEntity>>

    @Query("SELECT * FROM cached_artists ORDER BY name ASC")
    suspend fun getCachedArtistsOnce(): List<CachedArtistEntity>

    @Query("SELECT * FROM cached_artists WHERE artistId = :artistId LIMIT 1")
    suspend fun getCachedArtistById(artistId: String): CachedArtistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedArtists(entities: List<CachedArtistEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedArtist(entity: CachedArtistEntity)

    @Query("DELETE FROM cached_artists")
    suspend fun clearCachedArtists()

    @Query("SELECT * FROM dismissed_titles WHERE userId = :userId")
    fun observeDismissedTitles(userId: String): Flow<List<DismissedTitleEntity>>

    @Query("SELECT * FROM swipe_discovery_seen WHERE userId = :userId")
    fun observeSwipeDiscoverySeen(userId: String): Flow<List<SwipeDiscoverySeenEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSwipeDiscoverySeen(entity: SwipeDiscoverySeenEntity)

    @Query("DELETE FROM swipe_discovery_seen WHERE userId = :userId AND mediaId = :mediaId")
    suspend fun deleteSwipeDiscoverySeen(userId: String, mediaId: String)

    @Query("DELETE FROM swipe_discovery_seen WHERE userId = :userId")
    suspend fun clearSwipeDiscoverySeen(userId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDismissedTitle(entity: DismissedTitleEntity)

    @Query("DELETE FROM dismissed_titles WHERE userId = :userId AND mediaId = :mediaId")
    suspend fun deleteDismissedTitle(userId: String, mediaId: String)

    @Query("SELECT * FROM episode_progress WHERE userId = :userId")
    fun observeEpisodeProgress(userId: String): Flow<List<EpisodeProgressEntity>>

    @Query("SELECT * FROM episode_progress WHERE userId = :userId AND mediaId = :mediaId")
    fun observeEpisodeProgressForMedia(userId: String, mediaId: String): Flow<List<EpisodeProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEpisodeProgress(entity: EpisodeProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEpisodeProgressList(entities: List<EpisodeProgressEntity>)

    @Query("DELETE FROM episode_progress WHERE userId = :userId")
    suspend fun clearEpisodeProgress(userId: String)

    @Query("SELECT * FROM cached_community_posts ORDER BY createdAtEpochMs DESC")
    fun observeCachedCommunityPosts(): Flow<List<CachedCommunityPostEntity>>

    @Query("SELECT * FROM cached_community_posts ORDER BY createdAtEpochMs DESC")
    suspend fun getCachedCommunityPostsOnce(): List<CachedCommunityPostEntity>

    @Query("SELECT MAX(fetchedAtEpochMs) FROM cached_community_posts")
    suspend fun getLatestCommunityCacheTimestamp(): Long?

    @Query("SELECT postId FROM cached_community_posts ORDER BY createdAtEpochMs ASC LIMIT 1")
    suspend fun getOldestCommunityPostId(): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedCommunityPosts(entities: List<CachedCommunityPostEntity>)

    @Query("DELETE FROM cached_community_posts")
    suspend fun clearCachedCommunityPosts()

    @Query("SELECT * FROM cached_public_collections ORDER BY updatedAtEpochMs DESC")
    fun observeCachedPublicCollections(): Flow<List<CachedPublicCollectionEntity>>

    @Query("SELECT * FROM cached_public_collections ORDER BY updatedAtEpochMs DESC")
    suspend fun getCachedPublicCollectionsOnce(): List<CachedPublicCollectionEntity>

    @Query("SELECT MAX(fetchedAtEpochMs) FROM cached_public_collections")
    suspend fun getLatestPublicCollectionCacheTimestamp(): Long?

    @Query("SELECT collectionId FROM cached_public_collections ORDER BY updatedAtEpochMs ASC LIMIT 1")
    suspend fun getOldestPublicCollectionId(): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedPublicCollections(entities: List<CachedPublicCollectionEntity>)

    @Query("DELETE FROM cached_public_collections")
    suspend fun clearCachedPublicCollections()
}
