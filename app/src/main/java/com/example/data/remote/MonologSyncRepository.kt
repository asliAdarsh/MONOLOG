package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.CommentEntity
import com.example.data.local.DiscussionEntity
import com.example.data.local.MediaStateEntity
import com.example.data.local.toCachedCollectionEntity
import com.example.data.local.toCachedPostEntity
import com.example.data.local.toDomain
import com.example.data.local.MonologDao
import com.example.data.local.DismissedTitleEntity
import com.example.data.local.EpisodeProgressEntity
import com.example.data.local.MonologDatabase
import com.example.data.local.PendingSyncEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PreferencesStore
import com.example.data.local.SavedCollectionEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.SnapshotEntity
import com.example.data.local.SwipeDiscoverySeenEntity
import com.example.data.model.AccentColor
import com.example.data.model.DiscussionComment
import com.example.data.model.DiscussionThread
import com.example.data.model.FirestoreComment
import com.example.data.model.FirestoreDiscussion
import com.example.data.model.FirestoreMediaState
import com.example.data.model.FirestorePlaylist
import com.example.data.model.FirestoreSnapshot
import com.example.data.model.FirestoreUserProfile
import com.example.data.model.LibrarySnapshot
import com.example.data.model.MediaEntry
import com.example.data.model.MediaType
import com.example.data.model.MonologThemeMode
import com.example.data.model.PlaylistCollection
import com.example.data.model.PlaylistSortMode
import com.example.data.model.PostMediaType
import com.example.data.model.ProfileFrameStyle
import com.example.data.model.PublicReviewItem
import com.example.data.model.PublicUserProfile
import com.example.data.model.FirestorePublicCollection
import com.example.data.model.FirestorePublicProfile
import com.example.data.model.FirestorePublicReview
import com.example.data.model.SortOrder
import com.example.data.model.StatusTag
import com.example.data.model.UserMediaState
import com.example.data.model.UserPreferences
import com.example.data.model.ViewMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

private const val SAVED_LIST_SEP = "\u001F"

class MonologSyncRepository(
    private val db: FirebaseFirestore,
    private val dao: MonologDao,
    private val prefsStore: PreferencesStore,
    private val currentUserId: String,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private var lastCommunityPostDoc: DocumentSnapshot? = null
    private var lastPublicCollectionDoc: DocumentSnapshot? = null
    constructor(context: Context, currentUserId: String) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
        dao = MonologDatabase.getInstance(context.applicationContext).monologDao(),
        prefsStore = PreferencesStore(context.applicationContext),
        currentUserId = currentUserId,
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == currentUserId) { "Authenticated user mismatch; refusing cross-user access." }
        return uid
    }

    fun observeEpisodeProgress(): Flow<Map<String, Set<String>>> =
        dao.observeEpisodeProgress(currentUserId).map { list ->
            list.asSequence()
                .filter { it.watched }
                .groupBy { it.mediaId }
                .mapValues { (_, rows) -> rows.map { "${it.seasonNumber}:${it.episodeNumber}" }.toSet() }
        }

    suspend fun setEpisodeWatched(
        mediaId: String,
        seasonNumber: Int,
        episodeNumber: Int,
        watched: Boolean,
    ) {
        dao.upsertEpisodeProgress(
            EpisodeProgressEntity(
                userId = currentUserId,
                mediaId = mediaId,
                seasonNumber = seasonNumber,
                episodeNumber = episodeNumber,
                watched = watched,
                updatedAtEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun setSeasonEpisodeProgress(
        mediaId: String,
        seasonNumber: Int,
        episodeNumbers: List<Int>,
        watchedCount: Int,
        updatedAtEpochMs: Long = System.currentTimeMillis(),
    ) {
        val count = watchedCount.coerceIn(0, episodeNumbers.size)
        val rows = episodeNumbers.mapIndexed { index, epNum ->
            EpisodeProgressEntity(
                userId = currentUserId,
                mediaId = mediaId,
                seasonNumber = seasonNumber,
                episodeNumber = epNum,
                watched = index < count,
                updatedAtEpochMs = updatedAtEpochMs,
            )
        }
        if (rows.isNotEmpty()) dao.upsertEpisodeProgressList(rows)
    }

    fun observeDismissedTitles(): Flow<Set<String>> =
        dao.observeDismissedTitles(currentUserId).map { rows -> rows.map { it.mediaId }.toSet() }

    fun observeSwipeDiscoverySeen(): Flow<Set<String>> =
        dao.observeSwipeDiscoverySeen(currentUserId).map { rows -> rows.map { it.mediaId }.toSet() }

    suspend fun markSwipeDiscoverySeen(mediaId: String, action: String) {
        dao.upsertSwipeDiscoverySeen(
            SwipeDiscoverySeenEntity(
                userId = currentUserId,
                mediaId = mediaId,
                action = action,
                seenAtEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun unmarkSwipeDiscoverySeen(mediaId: String) {
        dao.deleteSwipeDiscoverySeen(currentUserId, mediaId)
    }

    suspend fun clearSwipeDiscoverySeen() {
        dao.clearSwipeDiscoverySeen(currentUserId)
    }

    fun observeSwipeTutorialCompleted(): Flow<Boolean> =
        prefsStore.observeSwipeTutorialCompleted(currentUserId)

    suspend fun setSwipeTutorialCompleted(completed: Boolean) {
        prefsStore.setSwipeTutorialCompleted(currentUserId, completed)
    }

    suspend fun dismissTitleForNow(mediaId: String) {
        dao.upsertDismissedTitle(
            DismissedTitleEntity(
                userId = currentUserId,
                mediaId = mediaId,
                dismissedAtEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun restoreDismissedTitle(mediaId: String) {
        dao.deleteDismissedTitle(currentUserId, mediaId)
    }

    fun observeMediaStates(): Flow<List<UserMediaState>> =
        dao.observeMediaStates(currentUserId).map { list ->
            list.map { e ->
                UserMediaState(
                    mediaId = e.mediaId,
                    statusTag = StatusTag.fromLabel(e.statusTag),
                    rating = e.rating,
                    reviewText = e.reviewText,
                    updatedAtEpochMs = e.updatedAtEpochMs,
                )
            }
        }

    fun observePlaylists(): Flow<List<PlaylistCollection>> =
        dao.observePlaylists(currentUserId).map { list ->
            list.map { e ->
                PlaylistCollection(
                    id = e.id,
                    name = e.name,
                    sortMode = PlaylistSortMode.fromName(e.sortMode),
                    mediaIds = e.mediaIdsSerialized.split(",").filter { it.isNotBlank() },
                    updatedAtEpochMs = e.updatedAtEpochMs,
                    isPublic = e.isPublic,
                    description = e.description,
                    ownerId = currentUserId,
                )
            }
        }

    fun observeSavedCollections(): Flow<List<PlaylistCollection>> =
        dao.observeSavedCollections(currentUserId).map { list ->
            list.map { e ->
                PlaylistCollection(
                    id = e.collectionId,
                    name = e.name,
                    sortMode = PlaylistSortMode.fromName(e.sortMode),
                    mediaIds = e.mediaIdsSerialized.split(SAVED_LIST_SEP).filter { it.isNotBlank() },
                    updatedAtEpochMs = e.updatedAtEpochMs,
                    isPublic = true,
                    description = e.description,
                    ownerId = e.ownerId,
                    ownerName = e.ownerName,
                    ownerHandle = e.ownerHandle,
                    posterUrls = e.posterUrlsSerialized.split(SAVED_LIST_SEP).filter { it.isNotBlank() },
                    saveCount = e.saveCount.coerceAtLeast(0),
                )
            }
        }

    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>> =
        dao.observeSearchHistory(currentUserId)

    suspend fun recordSearchHistory(category: String, query: String): Result<Unit> = runCatching {
        val cleanQuery = query.trim().take(120)
        if (cleanQuery.isBlank()) return@runCatching
        dao.upsertSearchHistory(
            SearchHistoryEntity(
                userId = currentUserId,
                category = category,
                query = cleanQuery,
                searchedAtEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun removeSearchHistory(category: String, query: String): Result<Unit> = runCatching {
        dao.deleteSearchHistory(currentUserId, category, query)
    }

    suspend fun clearSearchHistory(category: String): Result<Unit> = runCatching {
        dao.clearSearchHistory(currentUserId, category)
    }

    fun observeDiscussions(): Flow<List<DiscussionThread>> =
        dao.observeDiscussions(currentUserId).map { list ->
            list.map { e ->
                DiscussionThread(
                    id = e.id,
                    mediaId = e.mediaId,
                    mediaType = MediaType.fromLabel(e.mediaType),
                    title = e.title,
                    body = e.body,
                    authorName = e.authorName,
                    hasSpoiler = e.hasSpoiler,
                    upvoteCount = e.upvoteCount,
                    upvotedByUser = e.upvotedByUser,
                    replyCount = e.replyCount,
                    createdAtEpochMs = e.createdAtEpochMs,
                    isSeeded = e.isSeeded,
                    mediaTitle = e.mediaTitle,
                    authorId = e.authorId.ifBlank { currentUserId },
                    authorHandle = e.authorHandle,
                    authorAvatar = e.authorAvatar,
                    mediaAttachmentType = PostMediaType.fromName(e.mediaAttachmentType),
                    mediaAttachmentUrl = e.mediaAttachmentUrl,
                )
            }
        }

    fun observeComments(): Flow<List<DiscussionComment>> =
        dao.observeComments(currentUserId).map { list ->
            list.map { e ->
                DiscussionComment(
                    id = e.id,
                    discussionId = e.discussionId,
                    mediaId = e.mediaId,
                    parentCommentId = e.parentCommentId,
                    authorName = e.authorName,
                    body = e.body,
                    hasSpoiler = e.hasSpoiler,
                    likeCount = e.likeCount,
                    likedByUser = e.likedByUser,
                    createdAtEpochMs = e.createdAtEpochMs,
                    authorId = e.authorId.ifBlank { currentUserId },
                    authorHandle = e.authorHandle,
                    authorAvatar = e.authorAvatar,
                    gifUrl = e.gifUrl,
                )
            }
        }

    fun observeSnapshots(): Flow<List<LibrarySnapshot>> =
        dao.observeSnapshots(currentUserId).map { list ->
            list.map { e ->
                LibrarySnapshot(
                    id = e.id,
                    label = e.label,
                    payloadJson = e.payloadJson,
                    itemCount = e.itemCount,
                    playlistCount = e.playlistCount,
                    createdAtEpochMs = e.createdAtEpochMs,
                )
            }
        }

    fun observePendingSyncCount(): Flow<Int> =
        dao.observePendingSync(currentUserId).map { it.size }

    fun observePreferences(): Flow<UserPreferences> =
        prefsStore.observePreferences(currentUserId)

    fun observeRemoteMediaStates(): Flow<Result<List<FirestoreMediaState>>> =
        db.collection("users").document(currentUserId).collection("mediaStates")
            .snapshots()
            .map { snap ->
                Result.success(
                    snap.toObjects(
                        FirestoreMediaState::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ),
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exception = firestoreError ?: (error as? Exception)
                if (exception != null && auth.currentUser?.uid == currentUserId) {
                    handleFirestoreError(exception, OperationType.LIST, "users/$currentUserId/mediaStates")
                }
                emit(Result.failure(firestoreError ?: error))
            }

    fun observeRemotePlaylists(): Flow<Result<List<FirestorePlaylist>>> =
        db.collection("users").document(currentUserId).collection("playlists")
            .snapshots()
            .map { snap ->
                val items = snap.documents.map { doc ->
                    val parsed = doc.toObject(
                        FirestorePlaylist::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ) ?: FirestorePlaylist(id = doc.id)
                    val resolvedPublic = doc.getBoolean("isPublic")
                        ?: doc.getBoolean("public")
                        ?: parsed.isPublic
                    parsed.copy(
                        id = parsed.id.ifBlank { doc.id },
                        isPublic = resolvedPublic,
                    )
                }
                Result.success(items)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exception = firestoreError ?: (error as? Exception)
                if (exception != null && auth.currentUser?.uid == currentUserId) {
                    handleFirestoreError(exception, OperationType.LIST, "users/$currentUserId/playlists")
                }
                emit(Result.failure(firestoreError ?: error))
            }

    suspend fun applyRemoteMediaStates(remote: List<FirestoreMediaState>) {
        if (remote.isEmpty()) return
        val legacyIgnoredIds = remote.filter {
            it.statusTag.equals("Ignored", ignoreCase = true) || it.statusTag.equals("IGNORED", ignoreCase = true)
        }.map { it.mediaId }.filter { it.isNotBlank() }.toSet()
        legacyIgnoredIds.forEach { mediaId ->
            runCatching {
                db.collection("users").document(currentUserId)
                    .collection("mediaStates").document(mediaId).delete().await()
            }
        }
        val usableRemote = remote.filterNot { it.mediaId in legacyIgnoredIds }
        val localPending = dao.getPendingSyncOnce(currentUserId)
            .filter { it.entityType == "mediaState" }
            .map { it.entityId }
            .toSet()

        val entities = usableRemote.filter { it.mediaId.isNotBlank() && it.mediaId !in localPending }
            .map { r ->
                MediaStateEntity(
                    mediaId = r.mediaId,
                    userId = currentUserId,
                    statusTag = r.statusTag,
                    rating = r.rating?.toInt(),
                    reviewText = r.reviewText.orEmpty(),
                    updatedAtEpochMs = r.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                )
            }
        if (entities.isNotEmpty()) {
            dao.upsertMediaStates(entities)
        }
    }

    suspend fun applyRemotePlaylists(remote: List<FirestorePlaylist>) {
        if (remote.isEmpty()) return
        val localPending = dao.getPendingSyncOnce(currentUserId)
            .filter { it.entityType == "playlist" }
            .map { it.entityId }
            .toSet()

        val entities = remote.filter { it.id.isNotBlank() && it.id !in localPending }
            .map { r ->
                PlaylistEntity(
                    id = r.id,
                    userId = currentUserId,
                    name = r.name,
                    sortMode = r.sortMode,
                    mediaIdsSerialized = r.mediaIds.joinToString(","),
                    updatedAtEpochMs = r.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                    isPublic = r.isPublic,
                    description = r.description,
                )
            }
        if (entities.isNotEmpty()) {
            dao.upsertPlaylists(entities)
        }
    }

    suspend fun ensureSeeded() {
        val currentPrefs = prefsStore.observePreferences(currentUserId).first()
        val authEmail = auth.currentUser?.email.orEmpty()
        val alreadySeeded = prefsStore.isSeededFlow(currentUserId).first()
        if (alreadySeeded) {
            if (!currentPrefs.offlineModeEnabled && authEmail.isNotBlank() && currentPrefs.handle.isNotBlank()) {
                ensureUsernameRegistered(currentPrefs.handle, authEmail)
            }
            return
        }

        val remoteDoc = runCatching {
            db.collection("users").document(currentUserId).get().await()
        }.getOrNull()

        if (remoteDoc != null && remoteDoc.exists()) {
            val remoteProfile = runCatching {
                remoteDoc.toObject(FirestoreUserProfile::class.java)
            }.getOrNull()
            if (remoteProfile != null) {
                val restoredPrefs = currentPrefs.copy(
                    displayName = remoteProfile.displayName.takeIf { it.isNotBlank() } ?: currentPrefs.displayName,
                    handle = remoteProfile.handle.takeIf { it.isNotBlank() } ?: currentPrefs.handle,
                    bio = remoteProfile.bio,
                    favoriteMedium = remoteProfile.favoriteMedium.ifBlank { currentPrefs.favoriteMedium },
                    avatarDataOrUrl = remoteProfile.avatarDataOrUrl,
                    bannerDataOrUrl = remoteProfile.bannerDataOrUrl,
                    profileFrameStyle = ProfileFrameStyle.fromName(remoteProfile.profileFrameStyle),
                    themeMode = MonologThemeMode.fromName(remoteProfile.theme),
                    accentColor = AccentColor.fromName(remoteProfile.accentColor),
                    viewMode = ViewMode.fromName(remoteProfile.viewMode),
                    grayscaleArtwork = remoteProfile.grayscaleArtwork,
                    compactDensity = remoteProfile.compactDensity,
                    defaultSort = SortOrder.fromName(remoteProfile.defaultSort),
                    reduceMotion = remoteProfile.reduceMotion,
                    fontScale = remoteProfile.fontScale.toFloat().coerceIn(0.85f, 1.4f),
                    blurSpoilers = remoteProfile.blurSpoilers,
                    hideRatingsOnCards = remoteProfile.hideRatingsOnCards,
                    aiMatchThreshold = remoteProfile.aiMatchThreshold.toInt().coerceIn(0, 100),
                    aiIncludePlanToWatch = remoteProfile.aiIncludePlanToWatch,
                )
                prefsStore.updatePreferences(currentUserId, restoredPrefs)
                prefsStore.markSeeded(currentUserId, true)
                if (!restoredPrefs.offlineModeEnabled) {
                    if (authEmail.isNotBlank() && restoredPrefs.handle.isNotBlank()) {
                        ensureUsernameRegistered(restoredPrefs.handle, authEmail)
                    }
                    pushPublicProfile(restoredPrefs, 0, 0)
                }
                return
            }
        }

        val pendingUsername = PendingUsernameStore.consume(auth.currentUser?.email)
        val defaultName = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: pendingUsername
            ?: "Cinema Archivist").take(50)
        val defaultHandle = if (!pendingUsername.isNullOrBlank()) {
            "@${normalizeHandleKey(pendingUsername).ifBlank { "monolog" }}"
        } else {
            formatHandleFromDisplayName(defaultName)
        }
        val seededPrefs = currentPrefs.copy(
            displayName = defaultName,
            handle = defaultHandle,
        )
        prefsStore.updatePreferences(currentUserId, seededPrefs)
        prefsStore.markSeeded(currentUserId, true)
        if (!seededPrefs.offlineModeEnabled) {
            if (authEmail.isNotBlank() && seededPrefs.handle.isNotBlank()) {
                ensureUsernameRegistered(seededPrefs.handle, authEmail)
            }
            pushProfileToFirestore(seededPrefs)
            pushPublicProfile(seededPrefs, 0, 0)
        }
    }

    suspend fun savePreferences(prefs: UserPreferences): Result<Unit> {
        prefsStore.updatePreferences(currentUserId, prefs)
        enqueue("profile", currentUserId, "UPSERT")
        return if (!prefs.offlineModeEnabled) {
            pushProfileToFirestore(prefs)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun upsertMediaState(state: UserMediaState, offlineMode: Boolean): Result<Unit> {
        val entity = MediaStateEntity(
            mediaId = state.mediaId,
            userId = currentUserId,
            statusTag = state.statusTag?.label,
            rating = state.rating?.coerceIn(1, 10),
            reviewText = state.reviewText.take(2000),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertMediaState(entity)
        enqueue("mediaState", state.mediaId, "UPSERT")
        return if (!offlineMode) {
            pushMediaStateToFirestore(entity)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun upsertPlaylist(playlist: PlaylistCollection, offlineMode: Boolean): Result<Unit> {
        val cleanName = playlist.name.trim().take(80).ifBlank { "Untitled Collection" }
        val entity = PlaylistEntity(
            id = playlist.id,
            userId = currentUserId,
            name = cleanName,
            sortMode = playlist.sortMode.name,
            mediaIdsSerialized = playlist.mediaIds.distinct().take(500).joinToString(","),
            updatedAtEpochMs = System.currentTimeMillis(),
            isPublic = playlist.isPublic,
            description = playlist.description.trim().take(300),
        )
        dao.upsertPlaylist(entity)
        enqueue("playlist", entity.id, "UPSERT")
        return if (!offlineMode) {
            pushPlaylistToFirestore(entity)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun deletePlaylist(playlistId: String, offlineMode: Boolean): Result<Unit> {
        dao.deletePlaylist(currentUserId, playlistId)
        enqueue("playlist", playlistId, "DELETE")
        return if (!offlineMode) {
            deletePublicCollection(playlistId)
            deletePlaylistFromFirestore(playlistId)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun savePublicCollection(collection: PlaylistCollection): Result<Unit> = runCatching {
        val now = System.currentTimeMillis()
        dao.upsertSavedCollection(
            SavedCollectionEntity(
                collectionId = collection.id,
                userId = currentUserId,
                name = collection.name.trim().take(80).ifBlank { "Untitled Collection" },
                description = collection.description.trim().take(300),
                sortMode = collection.sortMode.name,
                mediaIdsSerialized = collection.mediaIds.distinct().take(500).joinToString(SAVED_LIST_SEP),
                posterUrlsSerialized = collection.posterUrls.filter { isSafeHttpsUrl(it) }.distinct().take(4)
                    .joinToString(SAVED_LIST_SEP),
                ownerId = collection.ownerId,
                ownerName = collection.ownerName.ifBlank { "Archivist" }.take(50),
                ownerHandle = collection.ownerHandle.ifBlank { "@monolog" }.take(32),
                savedAtEpochMs = now,
                updatedAtEpochMs = collection.updatedAtEpochMs,
                saveCount = collection.saveCount.coerceAtLeast(0),
            ),
        )
    }

    suspend fun updatePublicCollectionSaveCount(
        collectionId: String,
        increment: Boolean,
    ): Result<Int> {
        val docId = sanitizeDocId(collectionId)
        val path = "publicCollections/$docId"
        return try {
            requireUserId()
            val docRef = db.collection("publicCollections").document(docId)
            val nextCount = db.runTransaction { tx ->
                val snapshot = tx.get(docRef)
                if (!snapshot.exists()) return@runTransaction null
                val current = snapshot.getLong("saveCount") ?: 0L
                val next = (current + if (increment) 1L else -1L).coerceAtLeast(0L)
                tx.update(docRef, "saveCount", next)
                next
            }.await()
            if (nextCount == null) {
                Result.failure(IllegalStateException("This public collection is no longer available."))
            } else {
                Result.success(nextCount.toInt())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedCollection(collectionId: String): Result<Unit> = runCatching {
        dao.deleteSavedCollection(currentUserId, collectionId)
    }

    suspend fun addDiscussion(thread: DiscussionThread, offlineMode: Boolean): Result<Unit> {
        val entity = DiscussionEntity(
            id = thread.id,
            userId = currentUserId,
            mediaId = thread.mediaId,
            mediaType = thread.mediaType.label,
            title = thread.title.trim().take(140),
            body = thread.body.trim().take(4000),
            authorName = thread.authorName.trim().take(50).ifBlank { "Archivist" },
            hasSpoiler = thread.hasSpoiler,
            upvoteCount = thread.upvoteCount.coerceAtLeast(0),
            upvotedByUser = thread.upvotedByUser,
            replyCount = thread.replyCount.coerceAtLeast(0),
            createdAtEpochMs = thread.createdAtEpochMs,
            isSeeded = thread.isSeeded,
            mediaTitle = thread.mediaTitle.take(180),
            authorId = thread.authorId.ifBlank { currentUserId },
            authorHandle = thread.authorHandle.take(32),
            authorAvatar = thread.authorAvatar.take(120_000),
            mediaAttachmentType = thread.mediaAttachmentType.name,
            mediaAttachmentUrl = thread.mediaAttachmentUrl.take(120_000),
        )
        dao.upsertDiscussion(entity)
        enqueue("discussion", entity.id, "UPSERT")
        return if (!offlineMode) {
            pushDiscussionToFirestore(entity)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun deleteDiscussion(postId: String, offlineMode: Boolean): Result<Unit> {
        dao.deleteDiscussion(currentUserId, postId)
        dao.deleteCommentsForDiscussion(currentUserId, postId)

        if (!offlineMode) {
            val remoteResult = deleteCommunityPost(postId)
            deleteDiscussionFromFirestore(postId)
            if (remoteResult.isSuccess) {
                dao.removePendingSync(currentUserId, "discussion:$postId")
            } else {
                enqueue("discussion", postId, "DELETE")
            }
            return remoteResult
        }

        enqueue("discussion", postId, "DELETE")
        return Result.success(Unit)
    }

    suspend fun toggleDiscussionUpvote(thread: DiscussionThread, offlineMode: Boolean): Result<Unit> {
        val nextUpvoted = !thread.upvotedByUser
        val nextCount = if (nextUpvoted) thread.upvoteCount + 1 else (thread.upvoteCount - 1).coerceAtLeast(0)
        return addDiscussion(thread.copy(upvotedByUser = nextUpvoted, upvoteCount = nextCount), offlineMode)
    }

    suspend fun addComment(comment: DiscussionComment, offlineMode: Boolean): Result<Unit> {
        val entity = CommentEntity(
            id = comment.id,
            userId = currentUserId,
            discussionId = comment.discussionId,
            mediaId = comment.mediaId,
            parentCommentId = comment.parentCommentId,
            authorName = comment.authorName.trim().take(50).ifBlank { "Archivist" },
            body = comment.body.trim().take(2000),
            hasSpoiler = comment.hasSpoiler,
            likeCount = comment.likeCount.coerceAtLeast(0),
            likedByUser = comment.likedByUser,
            createdAtEpochMs = comment.createdAtEpochMs,
            authorId = comment.authorId.ifBlank { currentUserId },
            authorHandle = comment.authorHandle.take(32),
            authorAvatar = comment.authorAvatar.take(120_000),
            gifUrl = comment.gifUrl.take(120_000),
        )
        dao.upsertComment(entity)

        if (comment.discussionId != null) {
            val allDiscussions = dao.getDiscussionsOnce(currentUserId)
            val parent = allDiscussions.firstOrNull { it.id == comment.discussionId }
            if (parent != null) {
                val updated = parent.copy(replyCount = parent.replyCount + 1)
                dao.upsertDiscussion(updated)
                enqueue("discussion", updated.id, "UPSERT")
                if (!offlineMode) {
                    pushDiscussionToFirestore(updated)
                }
            }
        }

        val syncType = if (comment.discussionId != null) "discussionComment" else "titleComment"
        enqueue(syncType, "${comment.discussionId ?: "title"}|${entity.id}", "UPSERT")
        return if (!offlineMode) {
            pushCommentToFirestore(entity)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun toggleCommentLike(comment: DiscussionComment, offlineMode: Boolean): Result<Unit> {
        val nextLiked = !comment.likedByUser
        val nextCount = if (nextLiked) comment.likeCount + 1 else (comment.likeCount - 1).coerceAtLeast(0)
        val entity = CommentEntity(
            id = comment.id,
            userId = currentUserId,
            discussionId = comment.discussionId,
            mediaId = comment.mediaId,
            parentCommentId = comment.parentCommentId,
            authorName = comment.authorName,
            body = comment.body,
            hasSpoiler = comment.hasSpoiler,
            likeCount = nextCount,
            likedByUser = nextLiked,
            createdAtEpochMs = comment.createdAtEpochMs,
            authorId = comment.authorId.ifBlank { currentUserId },
            authorHandle = comment.authorHandle,
            authorAvatar = comment.authorAvatar,
            gifUrl = comment.gifUrl,
        )
        dao.upsertComment(entity)
        val syncType = if (comment.discussionId != null) "discussionComment" else "titleComment"
        enqueue(syncType, "${comment.discussionId ?: "title"}|${entity.id}", "UPSERT")
        return if (!offlineMode) {
            pushCommentToFirestore(entity)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun deleteLocalComment(commentId: String): Boolean {
        val existing = dao.getCommentsOnce(currentUserId).firstOrNull { it.id == commentId } ?: return false
        dao.deleteComment(currentUserId, commentId)

        val discussionId = existing.discussionId
        if (discussionId != null) {
            val parent = dao.getDiscussionsOnce(currentUserId).firstOrNull { it.id == discussionId }
            if (parent != null) {
                val updated = parent.copy(replyCount = (parent.replyCount - 1).coerceAtLeast(0))
                dao.upsertDiscussion(updated)
                enqueue("discussion", updated.id, "UPSERT")
            }
        }

        val syncType = if (discussionId != null) "discussionComment" else "titleComment"
        dao.removePendingSync(currentUserId, "$syncType:${discussionId ?: "title"}|$commentId")
        return true
    }

    suspend fun saveSnapshot(snapshot: LibrarySnapshot, offlineMode: Boolean): Result<Unit> {
        val entity = SnapshotEntity(
            id = snapshot.id,
            userId = currentUserId,
            label = snapshot.label.take(100),
            payloadJson = snapshot.payloadJson.take(500000),
            itemCount = snapshot.itemCount,
            playlistCount = snapshot.playlistCount,
            createdAtEpochMs = snapshot.createdAtEpochMs,
        )
        dao.upsertSnapshot(entity)
        enqueue("snapshot", entity.id, "UPSERT")
        return if (!offlineMode) {
            pushSnapshotToFirestore(entity)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun deleteSnapshot(snapshotId: String, offlineMode: Boolean): Result<Unit> {
        dao.deleteSnapshot(currentUserId, snapshotId)
        enqueue("snapshot", snapshotId, "DELETE")
        return if (!offlineMode) {
            deleteSnapshotFromFirestore(snapshotId)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun restoreBackupData(
        states: List<UserMediaState>,
        playlists: List<PlaylistCollection>,
        discussions: List<DiscussionThread>,
        comments: List<DiscussionComment>,
        offlineMode: Boolean,
    ): Result<Unit> {
        val now = System.currentTimeMillis()
        dao.clearMediaStates(currentUserId)
        dao.clearPlaylists(currentUserId)
        dao.clearDiscussions(currentUserId)
        dao.clearComments(currentUserId)

        val stateEntities = states.map {
            MediaStateEntity(it.mediaId, currentUserId, it.statusTag?.label, it.rating, it.reviewText, now)
        }
        val playlistEntities = playlists.map {
            PlaylistEntity(
                it.id, currentUserId, it.name, it.sortMode.name, it.mediaIds.joinToString(","), now,
                isPublic = it.isPublic, description = it.description,
            )
        }
        val discEntities = discussions.map {
            DiscussionEntity(
                it.id, currentUserId, it.mediaId, it.mediaType.label, it.title, it.body,
                it.authorName, it.hasSpoiler, it.upvoteCount, it.upvotedByUser, it.replyCount, it.createdAtEpochMs, it.isSeeded,
                mediaTitle = it.mediaTitle,
                authorId = it.authorId.ifBlank { currentUserId },
                authorHandle = it.authorHandle,
                authorAvatar = it.authorAvatar,
                mediaAttachmentType = it.mediaAttachmentType.name,
                mediaAttachmentUrl = it.mediaAttachmentUrl,
            )
        }
        val commentEntities = comments.map {
            CommentEntity(
                it.id, currentUserId, it.discussionId, it.mediaId, it.parentCommentId,
                it.authorName, it.body, it.hasSpoiler, it.likeCount, it.likedByUser, it.createdAtEpochMs,
                authorId = it.authorId.ifBlank { currentUserId },
                authorHandle = it.authorHandle,
                authorAvatar = it.authorAvatar,
                gifUrl = it.gifUrl,
            )
        }

        dao.upsertMediaStates(stateEntities)
        dao.upsertPlaylists(playlistEntities)
        dao.upsertDiscussions(discEntities)
        dao.upsertComments(commentEntities)

        stateEntities.forEach { enqueue("mediaState", it.mediaId, "UPSERT") }
        playlistEntities.forEach { enqueue("playlist", it.id, "UPSERT") }
        return if (!offlineMode) syncPendingNow().map { } else Result.success(Unit)
    }

    suspend fun syncPendingNow(): Result<Int> {
        val pending = dao.getPendingSyncOnce(currentUserId)
        if (pending.isEmpty()) return Result.success(0)

        var synced = 0
        for (item in pending) {
            val res: Result<Unit> = when (item.entityType) {
                "profile" -> {
                    val prefs = prefsStore.observePreferences(currentUserId).first()
                    pushProfileToFirestore(prefs)
                }
                "mediaState" -> {
                    val entity = dao.getMediaStatesOnce(currentUserId).firstOrNull { it.mediaId == item.entityId }
                    if (entity != null) pushMediaStateToFirestore(entity) else Result.success(Unit)
                }
                "playlist" -> {
                    if (item.operation == "DELETE") {
                        deletePlaylistFromFirestore(item.entityId)
                    } else {
                        val entity = dao.getPlaylistsOnce(currentUserId).firstOrNull { it.id == item.entityId }
                        if (entity != null) pushPlaylistToFirestore(entity) else Result.success(Unit)
                    }
                }
                "discussion" -> {
                    if (item.operation == "DELETE") {
                        deleteCommunityPost(item.entityId).also { res ->
                            if (res.isSuccess) deleteDiscussionFromFirestore(item.entityId)
                        }
                    } else {
                        val entity = dao.getDiscussionsOnce(currentUserId).firstOrNull { it.id == item.entityId }
                        if (entity != null) pushDiscussionToFirestore(entity) else Result.success(Unit)
                    }
                }
                "discussionComment", "titleComment" -> {
                    val commentId = item.entityId.substringAfter("|")
                    val entity = dao.getCommentsOnce(currentUserId).firstOrNull { it.id == commentId }
                    if (entity != null) pushCommentToFirestore(entity) else Result.success(Unit)
                }
                "snapshot" -> {
                    if (item.operation == "DELETE") {
                        deleteSnapshotFromFirestore(item.entityId)
                    } else {
                        Result.success(Unit)
                    }
                }
                else -> Result.success(Unit)
            }
            if (res.isSuccess) {
                dao.removePendingSync(currentUserId, item.key)
                synced++
            } else {
                return Result.failure(res.exceptionOrNull() ?: IllegalStateException("Sync failed"))
            }
        }
        return Result.success(synced)
    }

    private suspend fun enqueue(entityType: String, entityId: String, operation: String) {
        dao.enqueueSync(
            PendingSyncEntity(
                key = "$entityType:$entityId",
                userId = currentUserId,
                entityType = entityType,
                entityId = entityId,
                operation = operation,
                createdAtEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    private suspend fun pushProfileToFirestore(prefs: UserPreferences): Result<Unit> {
        val path = "users/$currentUserId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            val dto = FirestoreUserProfile(
                userId = uid,
                displayName = prefs.displayName,
                handle = prefs.handle,
                bio = prefs.bio,
                favoriteMedium = prefs.favoriteMedium,
                theme = prefs.themeMode.name,
                accentColor = prefs.accentColor.name,
                viewMode = prefs.viewMode.name,
                grayscaleArtwork = prefs.grayscaleArtwork,
                compactDensity = prefs.compactDensity,
                defaultSort = prefs.defaultSort.name,
                reduceMotion = prefs.reduceMotion,
                fontScale = prefs.fontScale.toDouble(),
                blurSpoilers = prefs.blurSpoilers,
                hideRatingsOnCards = prefs.hideRatingsOnCards,
                aiMatchThreshold = prefs.aiMatchThreshold.toLong(),
                aiIncludePlanToWatch = prefs.aiIncludePlanToWatch,
                avatarDataOrUrl = prefs.avatarDataOrUrl,
                bannerDataOrUrl = prefs.bannerDataOrUrl,
                profileFrameStyle = prefs.profileFrameStyle.name,
            )
            if (docRef.get().await().exists()) {
                docRef.update(dto.toUpdateMap()).await()
            } else {
                docRef.set(dto.toCreateMap(uid)).await()
            }
            dao.removePendingSync(uid, "profile:$uid")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun pushMediaStateToFirestore(entity: MediaStateEntity): Result<Unit> {
        val path = "users/$currentUserId/mediaStates/${entity.mediaId}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("mediaStates").document(entity.mediaId)
            val exists = docRef.get().await().exists()
            if (exists) {
                val updateMap = mapOf<String, Any>(
                    "statusTag" to (entity.statusTag ?: FieldValue.delete()),
                    "rating" to (entity.rating?.toLong() ?: FieldValue.delete()),
                    "reviewText" to entity.reviewText.take(2000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updateMap).await()
            } else {
                val createMap = mapOf(
                    "userId" to uid,
                    "mediaId" to entity.mediaId,
                    "statusTag" to entity.statusTag,
                    "rating" to entity.rating?.toLong(),
                    "reviewText" to entity.reviewText.take(2000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(createMap).await()
            }
            dao.removePendingSync(uid, "mediaState:${entity.mediaId}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun pushPlaylistToFirestore(entity: PlaylistEntity): Result<Unit> {
        val path = "users/$currentUserId/playlists/${entity.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("playlists").document(entity.id)
            val mediaIds = entity.mediaIdsSerialized.split(",").filter { it.isNotBlank() }.take(500)
            if (docRef.get().await().exists()) {
                docRef.update(
                    mapOf(
                        "name" to entity.name.take(80),
                        "sortMode" to entity.sortMode,
                        "mediaIds" to mediaIds,
                        "isPublic" to entity.isPublic,
                        "description" to entity.description.take(300),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to entity.name.take(80),
                        "sortMode" to entity.sortMode,
                        "mediaIds" to mediaIds,
                        "isPublic" to entity.isPublic,
                        "description" to entity.description.take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            dao.removePendingSync(uid, "playlist:${entity.id}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun deletePlaylistFromFirestore(playlistId: String): Result<Unit> {
        val path = "users/$currentUserId/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid)
                .collection("playlists").document(playlistId)
                .delete().await()
            dao.removePendingSync(uid, "playlist:$playlistId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteDiscussionFromFirestore(discussionId: String): Result<Unit> {
        val cleanId = sanitizeDocId(discussionId)
        val path = "users/$currentUserId/discussions/$cleanId"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid)
                .collection("discussions").document(cleanId)
                .delete().await()
            dao.removePendingSync(uid, "discussion:$cleanId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun pushDiscussionToFirestore(entity: DiscussionEntity): Result<Unit> {
        val path = "users/$currentUserId/discussions/${entity.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("discussions").document(entity.id)
            val safeMediaUrl = sanitizeMediaForFirestore(entity.mediaAttachmentUrl)
            val safeAvatar = sanitizeMediaForFirestore(entity.authorAvatar)
            if (docRef.get().await().exists()) {
                docRef.update(
                    mapOf(
                        "title" to entity.title.take(140),
                        "body" to entity.body.take(4000).ifBlank { " " },
                        "mediaTitle" to entity.mediaTitle.take(180),
                        "authorHandle" to entity.authorHandle.take(32),
                        "authorAvatar" to safeAvatar,
                        "mediaAttachmentType" to entity.mediaAttachmentType,
                        "mediaAttachmentUrl" to safeMediaUrl,
                        "hasSpoiler" to entity.hasSpoiler,
                        "upvoteCount" to entity.upvoteCount.toLong(),
                        "upvotedByUser" to entity.upvotedByUser,
                        "replyCount" to entity.replyCount.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "mediaId" to entity.mediaId,
                        "mediaTitle" to entity.mediaTitle.take(180),
                        "mediaType" to entity.mediaType,
                        "title" to entity.title.take(140),
                        "body" to entity.body.take(4000).ifBlank { " " },
                        "authorName" to entity.authorName.take(50),
                        "authorHandle" to entity.authorHandle.take(32),
                        "authorAvatar" to safeAvatar,
                        "mediaAttachmentType" to entity.mediaAttachmentType,
                        "mediaAttachmentUrl" to safeMediaUrl,
                        "hasSpoiler" to entity.hasSpoiler,
                        "upvoteCount" to entity.upvoteCount.toLong(),
                        "upvotedByUser" to entity.upvotedByUser,
                        "replyCount" to entity.replyCount.toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            dao.removePendingSync(uid, "discussion:${entity.id}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun pushCommentToFirestore(entity: CommentEntity): Result<Unit> {
        val discId = entity.discussionId
        val docRef = if (discId != null) {
            db.collection("users").document(currentUserId)
                .collection("discussions").document(discId)
                .collection("comments").document(entity.id)
        } else {
            db.collection("users").document(currentUserId)
                .collection("titleComments").document(entity.id)
        }
        val syncType = if (discId != null) "discussionComment" else "titleComment"
        return try {
            val uid = requireUserId()
            val safeGif = sanitizeMediaForFirestore(entity.gifUrl)
            val safeAvatar = sanitizeMediaForFirestore(entity.authorAvatar)
            if (docRef.get().await().exists()) {
                docRef.update(
                    mapOf(
                        "body" to entity.body.take(2000),
                        "gifUrl" to safeGif,
                        "authorHandle" to entity.authorHandle.take(32),
                        "authorAvatar" to safeAvatar,
                        "hasSpoiler" to entity.hasSpoiler,
                        "likeCount" to entity.likeCount.toLong(),
                        "likedByUser" to entity.likedByUser,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                val createMap = mapOf(
                    "userId" to uid,
                    "mediaId" to entity.mediaId,
                    "parentCommentId" to entity.parentCommentId,
                    "authorName" to entity.authorName.take(50),
                    "authorHandle" to entity.authorHandle.take(32),
                    "authorAvatar" to safeAvatar,
                    "body" to entity.body.take(2000),
                    "gifUrl" to safeGif,
                    "hasSpoiler" to entity.hasSpoiler,
                    "likeCount" to entity.likeCount.toLong(),
                    "likedByUser" to entity.likedByUser,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(createMap).await()
            }
            dao.removePendingSync(uid, "$syncType:${discId ?: "title"}|${entity.id}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    private suspend fun pushSnapshotToFirestore(entity: SnapshotEntity): Result<Unit> {
        val path = "users/$currentUserId/snapshots/${entity.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("snapshots").document(entity.id)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "label" to entity.label.take(100),
                    "payloadJson" to entity.payloadJson.take(500000),
                    "itemCount" to entity.itemCount.toLong(),
                    "playlistCount" to entity.playlistCount.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            dao.removePendingSync(uid, "snapshot:${entity.id}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteSnapshotFromFirestore(snapshotId: String): Result<Unit> {
        val path = "users/$currentUserId/snapshots/$snapshotId"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid)
                .collection("snapshots").document(snapshotId)
                .delete().await()
            dao.removePendingSync(uid, "snapshot:$snapshotId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Shared Community Feeds & Public Profiles ---

    private fun sanitizeMediaForFirestore(raw: String): String {
        val trimmed = raw.trim()
        return if (isSafeExternalMediaUrl(trimmed)) trimmed.take(125_000) else ""
    }

    private fun sanitizeBannerForFirestore(raw: String): String {
        val trimmed = raw.trim()
        val allowedPresets = setOf("preset:noir", "preset:crimson", "preset:slate", "preset:olive")
        return when {
            trimmed in allowedPresets -> trimmed
            isSafeExternalMediaUrl(trimmed) -> trimmed.take(125_000)
            else -> ""
        }
    }

    private fun sanitizeDocId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(128).ifBlank { UUID.randomUUID().toString() }

    suspend fun claimUsernameHandle(
        newHandleRaw: String,
        email: String,
        previousHandleRaw: String? = null,
    ): Result<String> {
        val newKey = normalizeHandleKey(newHandleRaw)
        if (!isValidHandleKey(newKey)) {
            return Result.failure(IllegalArgumentException("Username must be 2–32 characters using letters, numbers, '.', '_', or '-'."))
        }
        val prevKey = previousHandleRaw?.let { normalizeHandleKey(it) }?.takeIf { it.isNotBlank() && it != newKey }
        return try {
            val uid = requireUserId()
            val cleanEmail = email.trim().lowercase()
            if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
                return Result.failure(IllegalArgumentException("Valid account email is required to register a username."))
            }
            val newRef = db.collection("usernames").document(newKey)
            db.runTransaction { tx ->
                // Firestore transactions require all reads before any writes.
                val existing = tx.get(newRef)
                if (existing.exists() && existing.getString("userId") != uid) {
                    throw IllegalStateException("@$newKey is already taken.")
                }
                val prevSnapshot = if (prevKey != null && isValidHandleKey(prevKey)) {
                    tx.get(db.collection("usernames").document(prevKey))
                } else {
                    null
                }
                tx.set(
                    newRef,
                    mapOf(
                        "userId" to uid,
                        "handle" to newKey,
                        "email" to cleanEmail,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                if (prevSnapshot != null && prevSnapshot.exists() && prevSnapshot.getString("userId") == uid) {
                    tx.delete(db.collection("usernames").document(prevKey!!))
                }
            }.await()
            Result.success("@$newKey")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "usernames/$newKey")
            Result.failure(e)
        }
    }

    suspend fun ensureUsernameRegistered(handleRaw: String, email: String): Result<Unit> {
        val handleKey = normalizeHandleKey(handleRaw)
        if (!isValidHandleKey(handleKey)) return Result.success(Unit)
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) return Result.success(Unit)
        return try {
            val uid = requireUserId()
            val docRef = db.collection("usernames").document(handleKey)
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) {
                    tx.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "handle" to handleKey,
                            "email" to cleanEmail,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                } else if (snap.getString("userId") == uid && snap.getString("email") != cleanEmail) {
                    tx.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "handle" to handleKey,
                            "email" to cleanEmail,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("MonologSync", "Could not backfill username @$handleKey: ${e.message}")
            Result.failure(e)
        }
    }

    fun observePublicProfiles(): Flow<List<PublicUserProfile>> =
        db.collection("publicProfiles")
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    FirestorePublicProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).map { r ->
                    PublicUserProfile(
                        userId = r.userId.ifBlank { r.id },
                        displayName = r.displayName,
                        handle = r.handle,
                        bio = r.bio,
                        favoriteMedium = r.favoriteMedium,
                        avatarDataOrUrl = r.avatarDataOrUrl,
                        bannerDataOrUrl = r.bannerDataOrUrl,
                        profileFrameStyle = ProfileFrameStyle.fromName(r.profileFrameStyle),
                        publicCollectionCount = r.publicCollectionCount.toInt().coerceAtLeast(0),
                        reviewCount = r.reviewCount.toInt().coerceAtLeast(0),
                    )
                }
            }
            .catch { error ->
                if (error is CancellationException && error !is FirebaseFirestoreException) throw error
                Log.w("MonologSync", "publicProfiles listen failed: ${error.message}")
                emit(emptyList())
            }

    suspend fun pushPublicProfile(
        prefs: UserPreferences,
        publicCollectionCount: Int,
        reviewCount: Int,
    ): Result<Unit> {
        val path = "publicProfiles/$currentUserId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("publicProfiles").document(uid)
            val safeAvatar = sanitizeMediaForFirestore(prefs.avatarDataOrUrl)
            val safeBanner = sanitizeBannerForFirestore(prefs.bannerDataOrUrl)
            val baseMap = mapOf<String, Any>(
                "userId" to uid,
                "displayName" to prefs.displayName.trim().take(50).ifBlank { "Archivist" },
                "handle" to prefs.handle.trim().take(32).ifBlank { "@monolog" },
                "bio" to prefs.bio.trim().take(240),
                "favoriteMedium" to prefs.favoriteMedium.takeIf { it in listOf("All", "Movie", "TV Show", "Anime") }.orEmpty().ifBlank { "All" },
                "avatarDataOrUrl" to safeAvatar,
                "bannerDataOrUrl" to safeBanner,
                "profileFrameStyle" to prefs.profileFrameStyle.name,
                "publicCollectionCount" to publicCollectionCount.coerceAtLeast(0).toLong(),
                "reviewCount" to reviewCount.coerceAtLeast(0).toLong(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (docRef.get().await().exists()) {
                docRef.update(baseMap).await()
            } else {
                docRef.set(baseMap + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observePublicCollections(): Flow<List<PlaylistCollection>> =
        dao.observeCachedPublicCollections().map { list ->
            list.mapNotNull { it.toDomain() }
        }

    suspend fun loadPublicCollectionsPage(
        forceRefresh: Boolean = false,
        loadMore: Boolean = false,
    ): Result<Int> = runCatching {
        val now = System.currentTimeMillis()
        val latest = dao.getLatestPublicCollectionCacheTimestamp() ?: 0L
        if (!loadMore && !forceRefresh && latest > 0L && now - latest <= FEED_CACHE_TTL_MS) {
            return@runCatching dao.getCachedPublicCollectionsOnce().size
        }
        val collection = db.collection("publicCollections")
        val baseQuery = collection.orderBy("updatedAt", Query.Direction.DESCENDING)
        val query = if (loadMore) {
            val cursor = lastPublicCollectionDoc ?: dao.getOldestPublicCollectionId()?.let { id ->
                collection.document(id).get().await().takeIf { it.exists() }
            }
            if (cursor != null) baseQuery.startAfter(cursor).limit(PUBLIC_COLLECTIONS_PAGE_SIZE.toLong())
            else baseQuery.limit(PUBLIC_COLLECTIONS_PAGE_SIZE.toLong())
        } else {
            lastPublicCollectionDoc = null
            baseQuery.limit(PUBLIC_COLLECTIONS_PAGE_SIZE.toLong())
        }
        val snap = query.get().await()
        lastPublicCollectionDoc = snap.documents.lastOrNull()
        val collections = snap.documents.mapNotNull { doc ->
            val r = doc.toObject(
                FirestorePublicCollection::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ) ?: return@mapNotNull null
            r.copy(id = doc.id).toDomainPublicCollection()
        }
        if (!loadMore) dao.clearCachedPublicCollections()
        dao.upsertCachedPublicCollections(collections.map { it.toCachedCollectionEntity(now) })
        collections.size
    }

    private fun FirestorePublicCollection.toDomainPublicCollection(): PlaylistCollection =
        PlaylistCollection(
            id = id,
            name = name,
            sortMode = PlaylistSortMode.fromName(sortMode),
            mediaIds = mediaIds,
            updatedAtEpochMs = updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
            isPublic = true,
            description = description,
            ownerId = userId,
            ownerName = ownerName.ifBlank { "Archivist" },
            ownerHandle = ownerHandle.ifBlank { "@monolog" },
            posterUrls = posterUrls.filter { isSafeHttpsUrl(it) }.take(4),
            saveCount = saveCount.coerceAtLeast(0L).toInt(),
        )

    suspend fun fetchPublicCollection(collectionId: String): Result<PlaylistCollection?> = runCatching {
        val docId = collectionId.trim()
        if (docId.isBlank()) return@runCatching null
        val doc = db.collection("publicCollections").document(docId).get().await()
        if (!doc.exists()) return@runCatching null
        val r = doc.toObject(
            FirestorePublicCollection::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        ) ?: return@runCatching null
        PlaylistCollection(
            id = docId,
            name = r.name,
            sortMode = PlaylistSortMode.fromName(r.sortMode),
            mediaIds = r.mediaIds,
            updatedAtEpochMs = r.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
            isPublic = true,
            description = r.description,
            ownerId = r.userId,
            ownerName = r.ownerName.ifBlank { "Archivist" },
            ownerHandle = r.ownerHandle.ifBlank { "@monolog" },
            posterUrls = r.posterUrls.filter { isSafeHttpsUrl(it) }.take(4),
            saveCount = r.saveCount.coerceAtLeast(0L).toInt(),
        )
    }

    suspend fun pushPublicCollection(
        playlist: PlaylistCollection,
        prefs: UserPreferences,
        posterUrls: List<String>,
    ): Result<Unit> {
        val docId = sanitizeDocId(playlist.id)
        val path = "publicCollections/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("publicCollections").document(docId)
            val safePosters = posterUrls.filter { isSafeHttpsUrl(it) }.distinct().take(4)
            val baseMap = mapOf<String, Any>(
                "userId" to uid,
                "ownerName" to prefs.displayName.trim().take(50).ifBlank { "Archivist" },
                "ownerHandle" to prefs.handle.trim().take(32).ifBlank { "@monolog" },
                "name" to playlist.name.trim().take(80).ifBlank { "Untitled Collection" },
                "description" to playlist.description.trim().take(300),
                "sortMode" to playlist.sortMode.name,
                "mediaIds" to playlist.mediaIds.distinct().take(500),
                "posterUrls" to safePosters,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (docRef.get().await().exists()) {
                // Owner edits never overwrite the community save counter.
                docRef.update(baseMap).await()
            } else {
                docRef.set(
                    baseMap + mapOf(
                        "saveCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePublicCollection(collectionId: String): Result<Unit> {
        val docId = sanitizeDocId(collectionId)
        val path = "publicCollections/$docId"
        return try {
            requireUserId()
            db.collection("publicCollections").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observePublicReviews(): Flow<List<PublicReviewItem>> =
        db.collection("publicReviews")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(120)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    FirestorePublicReview::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).map { r ->
                    PublicReviewItem(
                        id = r.id,
                        userId = r.userId,
                        authorName = r.authorName.ifBlank { "Archivist" },
                        authorHandle = r.authorHandle.ifBlank { "@monolog" },
                        authorAvatar = r.authorAvatar,
                        mediaId = r.mediaId,
                        mediaTitle = r.mediaTitle,
                        mediaType = MediaType.fromLabel(r.mediaType),
                        mediaPosterUrl = r.mediaPosterUrl,
                        releaseYear = r.releaseYear.toInt(),
                        rating = r.rating?.toInt(),
                        reviewText = r.reviewText,
                        updatedAtEpochMs = r.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                    )
                }
            }
            .catch { error ->
                if (error is CancellationException && error !is FirebaseFirestoreException) throw error
                Log.w("MonologSync", "publicReviews listen failed: ${error.message}")
                emit(emptyList())
            }

    suspend fun pushPublicReview(
        entry: MediaEntry,
        state: UserMediaState,
        prefs: UserPreferences,
    ): Result<Unit> {
        val reviewText = state.reviewText.trim().take(2000)
        if (reviewText.isBlank()) return deletePublicReview(entry.id)
        val docId = sanitizeDocId("${currentUserId}_${entry.id}")
        val path = "publicReviews/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("publicReviews").document(docId)
            val safePoster = if (isSafeHttpsUrl(entry.posterUrl)) entry.posterUrl.take(1024) else ""
            val safeAvatar = sanitizeMediaForFirestore(prefs.avatarDataOrUrl)
            val baseMap = mutableMapOf<String, Any>(
                "userId" to uid,
                "authorName" to prefs.displayName.trim().take(50).ifBlank { "Archivist" },
                "authorHandle" to prefs.handle.trim().take(32).ifBlank { "@monolog" },
                "authorAvatar" to safeAvatar,
                "mediaId" to entry.id.take(128),
                "mediaTitle" to entry.title.trim().take(180).ifBlank { "Untitled" },
                "mediaType" to entry.mediaType.label,
                "mediaPosterUrl" to safePoster,
                "releaseYear" to entry.releaseYear.coerceIn(0, 2100).toLong(),
                "reviewText" to reviewText,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            state.rating?.coerceIn(1, 10)?.let { baseMap["rating"] = it.toLong() }
            if (docRef.get().await().exists()) {
                if (state.rating == null) {
                    baseMap["rating"] = FieldValue.delete()
                }
                docRef.update(baseMap).await()
            } else {
                baseMap["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePublicReview(mediaId: String): Result<Unit> {
        val docId = sanitizeDocId("${currentUserId}_${mediaId}")
        val path = "publicReviews/$docId"
        return try {
            requireUserId()
            val docRef = db.collection("publicReviews").document(docId)
            if (docRef.get().await().exists()) {
                docRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeCommunityPosts(): Flow<List<DiscussionThread>> =
        dao.observeCachedCommunityPosts().map { list ->
            list.mapNotNull { it.toDomain() }
        }

    suspend fun loadCommunityPostsPage(
        forceRefresh: Boolean = false,
        loadMore: Boolean = false,
    ): Result<Int> = runCatching {
        val now = System.currentTimeMillis()
        val latest = dao.getLatestCommunityCacheTimestamp() ?: 0L
        if (!loadMore && !forceRefresh && latest > 0L && now - latest <= FEED_CACHE_TTL_MS) {
            return@runCatching dao.getCachedCommunityPostsOnce().size
        }
        val collection = db.collection("communityPosts")
        val baseQuery = collection.orderBy("createdAt", Query.Direction.DESCENDING)
        val query = if (loadMore) {
            val cursor = lastCommunityPostDoc ?: dao.getOldestCommunityPostId()?.let { id ->
                collection.document(id).get().await().takeIf { it.exists() }
            }
            if (cursor != null) baseQuery.startAfter(cursor).limit(COMMUNITY_POSTS_PAGE_SIZE.toLong())
            else baseQuery.limit(COMMUNITY_POSTS_PAGE_SIZE.toLong())
        } else {
            lastCommunityPostDoc = null
            baseQuery.limit(COMMUNITY_POSTS_PAGE_SIZE.toLong())
        }
        val snap = query.get().await()
        lastCommunityPostDoc = snap.documents.lastOrNull()
        val threads = snap.documents.mapNotNull { doc ->
            val r = doc.toObject(
                FirestoreDiscussion::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ) ?: return@mapNotNull null
            DiscussionThread(
                id = doc.id.ifBlank { r.id },
                mediaId = r.mediaId,
                mediaTitle = r.mediaTitle,
                mediaType = MediaType.fromLabel(r.mediaType),
                title = r.title,
                body = r.body,
                authorId = r.userId,
                authorName = r.authorName.ifBlank { "Archivist" },
                authorHandle = r.authorHandle.ifBlank { "@monolog" },
                authorAvatar = r.authorAvatar,
                mediaAttachmentType = PostMediaType.fromName(r.mediaAttachmentType),
                mediaAttachmentUrl = r.mediaAttachmentUrl,
                hasSpoiler = r.hasSpoiler,
                upvoteCount = r.upvoteCount.toInt().coerceAtLeast(0),
                upvotedByUser = false,
                replyCount = r.replyCount.toInt().coerceAtLeast(0),
                createdAtEpochMs = r.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                isSeeded = false,
            )
        }
        if (!loadMore) dao.clearCachedCommunityPosts()
        dao.upsertCachedCommunityPosts(threads.map { it.toCachedPostEntity(now) })
        threads.size
    }

    fun observeCommunityComments(postId: String): Flow<List<DiscussionComment>> {
        if (postId.isBlank()) return flowOf(emptyList())
        return db.collection("communityPosts").document(postId)
            .collection("comments")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limit(200)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    FirestoreComment::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).map { r ->
                    DiscussionComment(
                        id = r.id,
                        discussionId = postId,
                        mediaId = r.mediaId,
                        parentCommentId = r.parentCommentId,
                        authorId = r.userId,
                        authorName = r.authorName.ifBlank { "Archivist" },
                        authorHandle = r.authorHandle.ifBlank { "@monolog" },
                        authorAvatar = r.authorAvatar,
                        body = r.body,
                        gifUrl = r.gifUrl,
                        hasSpoiler = r.hasSpoiler,
                        likeCount = r.likeCount.toInt().coerceAtLeast(0),
                        likedByUser = false,
                        createdAtEpochMs = r.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                    )
                }
            }
            .catch { error ->
                if (error is CancellationException && error !is FirebaseFirestoreException) throw error
                Log.w("MonologSync", "communityComments listen failed: ${error.message}")
                emit(emptyList())
            }
    }

    suspend fun publishCommunityPost(thread: DiscussionThread): Result<Unit> {
        val docId = sanitizeDocId(thread.id)
        val path = "communityPosts/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("communityPosts").document(docId)
            val safeMediaUrl = sanitizeMediaForFirestore(thread.mediaAttachmentUrl)
            val safeMediaType = if (safeMediaUrl.isBlank() && thread.mediaAttachmentType == PostMediaType.IMAGE) {
                PostMediaType.NONE.name
            } else {
                thread.mediaAttachmentType.name
            }
            val safeAvatar = sanitizeMediaForFirestore(thread.authorAvatar)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "mediaId" to thread.mediaId.take(128),
                    "mediaTitle" to thread.mediaTitle.take(180),
                    "mediaType" to thread.mediaType.label,
                    "title" to thread.title.trim().take(140).ifBlank { "Untitled Post" },
                    "body" to thread.body.trim().take(4000).ifBlank { " " },
                    "authorName" to thread.authorName.trim().take(50).ifBlank { "Archivist" },
                    "authorHandle" to thread.authorHandle.trim().take(32).ifBlank { "@monolog" },
                    "authorAvatar" to safeAvatar,
                    "mediaAttachmentType" to safeMediaType,
                    "mediaAttachmentUrl" to safeMediaUrl,
                    "hasSpoiler" to thread.hasSpoiler,
                    "upvoteCount" to 1L,
                    "upvotedByUser" to false,
                    "replyCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCommunityPost(thread: DiscussionThread): Result<Unit> {
        val docId = sanitizeDocId(thread.id)
        val path = "communityPosts/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("communityPosts").document(docId)
            val safeMediaUrl = sanitizeMediaForFirestore(thread.mediaAttachmentUrl)
            val safeMediaType = if (safeMediaUrl.isBlank() && thread.mediaAttachmentType == PostMediaType.IMAGE) {
                PostMediaType.NONE.name
            } else {
                thread.mediaAttachmentType.name
            }
            val safeAvatar = sanitizeMediaForFirestore(thread.authorAvatar)
            docRef.update(
                mapOf(
                    "userId" to uid,
                    "mediaId" to thread.mediaId.take(128),
                    "mediaTitle" to thread.mediaTitle.take(180),
                    "mediaType" to thread.mediaType.label,
                    "title" to thread.title.trim().take(140).ifBlank { "Untitled Post" },
                    "body" to thread.body.trim().take(4000).ifBlank { " " },
                    "authorName" to thread.authorName.trim().take(50).ifBlank { "Archivist" },
                    "authorHandle" to thread.authorHandle.trim().take(32).ifBlank { "@monolog" },
                    "authorAvatar" to safeAvatar,
                    "mediaAttachmentType" to safeMediaType,
                    "mediaAttachmentUrl" to safeMediaUrl,
                    "hasSpoiler" to thread.hasSpoiler,
                    "upvoteCount" to thread.upvoteCount.coerceAtLeast(0).toLong(),
                    "upvotedByUser" to false,
                    "replyCount" to thread.replyCount.coerceAtLeast(0).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityPost(postId: String): Result<Unit> {
        val docId = sanitizeDocId(postId)
        return try {
            requireUserId()
            val docRef = db.collection("communityPosts").document(docId)
            // Missing docs can happen for offline-only posts; treat as already deleted.
            if (docRef.get().await().exists()) {
                docRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "communityPosts/$docId")
            Result.failure(e)
        }
    }

    suspend fun updateCommunityPostUpvote(postId: String, delta: Long): Result<Unit> {
        val docId = sanitizeDocId(postId)
        val postRef = db.collection("communityPosts").document(docId)
        return try {
            requireUserId()
            val clampedDelta = delta.coerceIn(-1L, 1L)
            db.runTransaction { tx ->
                val snap = tx.get(postRef)
                if (!snap.exists()) return@runTransaction
                val currentVotes = snap.getLong("upvoteCount") ?: 0L
                val currentReplies = snap.getLong("replyCount") ?: 0L
                val nextVotes = (currentVotes + clampedDelta).coerceAtLeast(0L)
                tx.update(
                    postRef,
                    mapOf(
                        "upvoteCount" to nextVotes,
                        "replyCount" to currentReplies,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "communityPosts/$docId")
            Result.failure(e)
        }
    }

    suspend fun publishCommunityComment(postId: String, comment: DiscussionComment): Result<Unit> {
        val cleanPostId = sanitizeDocId(postId)
        val cleanCommentId = sanitizeDocId(comment.id)
        val postRef = db.collection("communityPosts").document(cleanPostId)
        val commentRef = postRef.collection("comments").document(cleanCommentId)
        return try {
            val uid = requireUserId()
            val safeGif = sanitizeMediaForFirestore(comment.gifUrl)
            val safeAvatar = sanitizeMediaForFirestore(comment.authorAvatar)
            val cleanBody = comment.body.trim().take(2000)
            if (cleanBody.isBlank() && safeGif.length < 8) {
                return Result.failure(IllegalArgumentException("Write a comment or attach a GIF."))
            }
            val map = mutableMapOf<String, Any>(
                "userId" to uid,
                "mediaId" to comment.mediaId.take(128),
                "authorName" to comment.authorName.trim().take(50).ifBlank { "Archivist" },
                "authorHandle" to comment.authorHandle.trim().take(32).ifBlank { "@monolog" },
                "authorAvatar" to safeAvatar,
                "body" to cleanBody,
                "gifUrl" to safeGif,
                "hasSpoiler" to comment.hasSpoiler,
                "likeCount" to 0L,
                "likedByUser" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            comment.parentCommentId?.takeIf { it.isNotBlank() }?.let {
                map["parentCommentId"] = it.take(128)
            }
            commentRef.set(map).await()
            runCatching {
                db.runTransaction { tx ->
                    val snap = tx.get(postRef)
                    if (!snap.exists()) return@runTransaction
                    val currentVotes = snap.getLong("upvoteCount") ?: 0L
                    val currentReplies = snap.getLong("replyCount") ?: 0L
                    tx.update(
                        postRef,
                        mapOf(
                            "upvoteCount" to currentVotes,
                            "replyCount" to (currentReplies + 1L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, commentRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateCommunityCommentLike(postId: String, commentId: String, delta: Long): Result<Unit> {
        val cleanPostId = sanitizeDocId(postId)
        val cleanCommentId = sanitizeDocId(commentId)
        val commentRef = db.collection("communityPosts").document(cleanPostId)
            .collection("comments").document(cleanCommentId)
        return try {
            requireUserId()
            val clampedDelta = delta.coerceIn(-1L, 1L)
            db.runTransaction { tx ->
                val snap = tx.get(commentRef)
                if (!snap.exists()) return@runTransaction
                val currentLikes = snap.getLong("likeCount") ?: 0L
                val nextLikes = (currentLikes + clampedDelta).coerceAtLeast(0L)
                tx.update(
                    commentRef,
                    mapOf(
                        "likeCount" to nextLikes,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, commentRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityComment(postId: String, commentId: String): Result<Unit> {
        val cleanPostId = sanitizeDocId(postId)
        val cleanCommentId = sanitizeDocId(commentId)
        val postRef = db.collection("communityPosts").document(cleanPostId)
        val commentRef = postRef.collection("comments").document(cleanCommentId)
        return try {
            requireUserId()
            commentRef.delete().await()
            runCatching {
                db.runTransaction { tx ->
                    val snap = tx.get(postRef)
                    if (!snap.exists()) return@runTransaction
                    val currentReplies = snap.getLong("replyCount") ?: 0L
                    tx.update(
                        postRef,
                        mapOf(
                            "replyCount" to (currentReplies - 1L).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, commentRef.path)
            Result.failure(e)
        }
    }
}

private const val FEED_CACHE_TTL_MS = 7 * 60 * 1000L
private const val COMMUNITY_POSTS_PAGE_SIZE = 15
private const val PUBLIC_COLLECTIONS_PAGE_SIZE = 20
