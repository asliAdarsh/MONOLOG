package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Comment
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GifBox
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.DiscussionComment
import com.example.data.model.DiscussionSortMode
import com.example.data.model.DiscussionThread
import com.example.data.model.ExploreFilterState
import com.example.data.model.MediaEntry
import com.example.data.model.PostMediaType
import com.example.data.model.UserPreferences
import com.example.data.remote.CloudinaryUploader
import com.example.data.remote.GiphyGif
import com.example.data.remote.isSafeHttpsUrl
import com.example.ui.components.CollapsibleFiltersPanel
import com.example.ui.components.HairlineBadge
import com.example.ui.components.MediaListSkeleton
import com.example.ui.components.rememberSlowLoading
import com.example.ui.components.MonogramAvatar
import com.example.ui.components.headerSwipe
import com.example.ui.components.SpoilerTextBlock
import com.example.ui.components.decodeImageModel
import com.example.ui.theme.LocalMonologColors
import com.example.ui.theme.LocalReduceMotion
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscussionScreen(
    currentUserId: String,
    catalog: List<MediaEntry>,
    mediaById: Map<String, MediaEntry>,
    pickerResults: List<MediaEntry>,
    discussions: List<DiscussionThread>,
    activeThreadComments: List<DiscussionComment>,
    query: String,
    filter: ExploreFilterState,
    sortMode: DiscussionSortMode,
    selectedThreadId: String?,
    prefs: UserPreferences,
    isGiphyConfigured: Boolean,
    giphyResults: List<GiphyGif>,
    isSearchingGiphy: Boolean,
    onQueryChange: (String) -> Unit,
    onUpdateFilter: ((ExploreFilterState) -> ExploreFilterState) -> Unit,
    onResetFilters: () -> Unit,
    onSortChange: (DiscussionSortMode) -> Unit,
    onSelectThread: (String?) -> Unit,
    onSearchTitlesForPicker: (String) -> Unit,
    onCreateDiscussion: (mediaId: String, title: String, body: String, hasSpoiler: Boolean, mediaType: PostMediaType, mediaUrl: String) -> Unit,
    onUpdatePost: (thread: DiscussionThread, newTitle: String, newBody: String, hasSpoiler: Boolean, mediaType: PostMediaType, mediaUrl: String) -> Unit = { _, _, _, _, _, _ -> },
    onDeletePost: (String) -> Unit,
    onToggleUpvote: (DiscussionThread) -> Unit,
    onAddReply: (mediaId: String, discussionId: String, parentId: String?, body: String, hasSpoiler: Boolean, gifUrl: String) -> Unit,
    onToggleCommentLike: (DiscussionComment) -> Unit,
    onDeleteComment: (DiscussionComment) -> Unit,
    onSearchGifs: (String) -> Unit,
    onClearGifs: () -> Unit,
    onOpenMediaDetail: (String) -> Unit,
    onOpenPublicProfile: (String) -> Unit,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onLoadMore: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    var showNewThreadDialog by remember { mutableStateOf(false) }
    var editingPost by remember { mutableStateOf<DiscussionThread?>(null) }
    var pendingDeletePost by remember { mutableStateOf<DiscussionThread?>(null) }
    var playingVideoUrl by remember { mutableStateOf<String?>(null) }
    var discussionHeader by remember { mutableStateOf(0) }
    var filtersExpanded by remember { mutableStateOf(false) }

    val filteredThreads = remember(discussions, query, filter, sortMode, mediaById, discussionHeader, currentUserId) {
        val q = query.trim().lowercase()
        val matching = discussions.filter { thread ->
            if (discussionHeader == 1 && thread.authorId != currentUserId) return@filter false
            val media = mediaById[thread.mediaId]
            val mediaTitle = thread.mediaTitle.ifBlank { media?.title.orEmpty() }
            val matchesType = filter.selectedMediaType == null || thread.mediaType == filter.selectedMediaType
            val matchesGenre = filter.selectedGenre == null ||
                media?.genres?.any { it.equals(filter.selectedGenre, ignoreCase = true) } == true
            val matchesRating = filter.minRating == null || (media?.voteAverage ?: 0.0) >= filter.minRating
            val matchesYear = (filter.yearFrom == null || (media?.releaseYear ?: 0) >= filter.yearFrom) &&
                (filter.yearTo == null || (media?.releaseYear ?: Int.MAX_VALUE) <= filter.yearTo)
            val matchesQuery = q.isBlank() ||
                thread.title.lowercase().contains(q) ||
                thread.body.lowercase().contains(q) ||
                thread.authorName.lowercase().contains(q) ||
                thread.authorHandle.lowercase().contains(q) ||
                mediaTitle.lowercase().contains(q)
            matchesType && matchesGenre && matchesRating && matchesYear && matchesQuery
        }
        when (sortMode) {
            DiscussionSortMode.LATEST -> matching.sortedByDescending { it.createdAtEpochMs }
            DiscussionSortMode.MOST_ACTIVE -> matching.sortedByDescending { it.replyCount }
            DiscussionSortMode.MOST_UPVOTED -> matching.sortedByDescending { it.upvoteCount }
        }
    }
    val showSlowSkeleton = rememberSlowLoading(filteredThreads.isEmpty() && isRefreshing)

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .headerSwipe(
                    index = discussionHeader,
                    count = 2,
                    onIndexChange = { discussionHeader = it },
                )
                .padding(horizontal = 16.dp),
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Text("DISCUSSION", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "${filteredThreads.size} community posts · Pick a film to post",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.mutedText,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Community", "My Posts").forEachIndexed { index, label ->
                    FilterChip(
                        selected = discussionHeader == index,
                        onClick = { discussionHeader = index },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.testTag("discussion_header_${if (index == 0) "community" else "my_posts"}"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search posts, titles, or @users...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discussion_search_input"),
            )

            Spacer(modifier = Modifier.height(8.dp))

            CollapsibleFiltersPanel(
                filter = filter,
                expanded = filtersExpanded,
                onToggleExpanded = { filtersExpanded = !filtersExpanded },
                onUpdateFilter = onUpdateFilter,
                onReset = onResetFilters,
                includeSortOrder = false,
                includeMediaTypeSelector = true,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DiscussionSortMode.entries.forEach { mode ->
                    val selected = sortMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onSortChange(mode) },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (filteredThreads.isEmpty() && showSlowSkeleton) {
                MediaListSkeleton(
                    count = 4,
                    modifier = Modifier.weight(1f),
                )
            } else if (filteredThreads.isEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.hairlineBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("No posts yet", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Tap + to pick a Movie, TV Show, or Anime and start a Reddit-style discussion with images, video, and GIF replies.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mutedText,
                        )
                        OutlinedButton(onClick = { showNewThreadDialog = true }) {
                            Text("Create First Post")
                        }
                    }
                }
            } else {
                val listState = rememberLazyListState()
                LaunchedEffect(listState, filteredThreads.size) {
                    snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
                        .collect { lastVisible ->
                            if (filteredThreads.isNotEmpty() && lastVisible >= filteredThreads.lastIndex - 2) {
                                onLoadMore()
                            }
                        }
                }
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.weight(1f),
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(filteredThreads, key = { it.id }) { thread ->
                            val titleLabel = thread.mediaTitle.ifBlank { mediaById[thread.mediaId]?.title ?: "Selected Title" }
                            RedditPostCard(
                                thread = thread,
                                mediaTitle = titleLabel,
                                isOwner = thread.authorId == currentUserId,
                                blurSpoilers = prefs.blurSpoilers,
                                onOpenThread = { onSelectThread(thread.id) },
                                onOpenMedia = { onOpenMediaDetail(thread.mediaId) },
                                onOpenAuthor = { if (thread.authorId.isNotBlank()) onOpenPublicProfile(thread.authorId) },
                                onUpvote = { onToggleUpvote(thread) },
                                onPlayVideo = { url -> playingVideoUrl = url },
                                onEdit = { editingPost = thread },
                                onDelete = { pendingDeletePost = thread },
                            )
                        }
                        item(key = "discussion_load_more") {
                            TextButton(
                                onClick = onLoadMore,
                                modifier = Modifier.fillMaxWidth().testTag("discussion_load_more"),
                            ) {
                                Text("Load More Posts")
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showNewThreadDialog = true },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .testTag("create_discussion_button"),
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = "New post",
            )
        }
    }

    if (showNewThreadDialog || editingPost != null) {
        val currentEdit = editingPost
        NewRedditPostDialog(
            catalog = catalog,
            pickerResults = pickerResults,
            editingPost = currentEdit,
            onSearchTitles = onSearchTitlesForPicker,
            onDismiss = {
                showNewThreadDialog = false
                editingPost = null
            },
            onPublish = { mediaId, title, body, spoiler, attachmentType, attachmentUrl ->
                if (currentEdit != null) {
                    onUpdatePost(currentEdit, title, body, spoiler, attachmentType, attachmentUrl)
                } else {
                    onCreateDiscussion(mediaId, title, body, spoiler, attachmentType, attachmentUrl)
                }
                showNewThreadDialog = false
                editingPost = null
            },
        )
    }

    pendingDeletePost?.let { post ->
        AlertDialog(
            onDismissRequest = { pendingDeletePost = null },
            title = { Text("Delete post?") },
            text = {
                Text("\"${post.title}\" and its comments will be permanently removed.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeletePost = null
                        onDeletePost(post.id)
                    },
                    modifier = Modifier.testTag("confirm_delete_post_button"),
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeletePost = null },
                    modifier = Modifier.testTag("cancel_delete_post_button"),
                ) {
                    Text("Cancel")
                }
            },
        )
    }

    val activeThread = selectedThreadId?.let { id -> discussions.firstOrNull { it.id == id } }
    if (activeThread != null) {
        DiscussionThreadSheet(
            thread = activeThread,
            currentUserId = currentUserId,
            mediaTitle = activeThread.mediaTitle.ifBlank { mediaById[activeThread.mediaId]?.title ?: "Selected Title" },
            comments = activeThreadComments,
            blurSpoilers = prefs.blurSpoilers,
            isGiphyConfigured = isGiphyConfigured,
            giphyResults = giphyResults,
            isSearchingGiphy = isSearchingGiphy,
            onDismiss = {
                onClearGifs()
                onSelectThread(null)
            },
            onOpenMedia = { onOpenMediaDetail(activeThread.mediaId) },
            onOpenAuthor = { uid -> if (uid.isNotBlank()) onOpenPublicProfile(uid) },
            onUpvote = { onToggleUpvote(activeThread) },
            onPlayVideo = { url -> playingVideoUrl = url },
            onAddReply = { parentId, body, spoiler, gifUrl ->
                onAddReply(activeThread.mediaId, activeThread.id, parentId, body, spoiler, gifUrl)
            },
            onToggleCommentLike = onToggleCommentLike,
            onDeleteComment = onDeleteComment,
            onSearchGifs = onSearchGifs,
            onClearGifs = onClearGifs,
        )
    }

    playingVideoUrl?.let { videoUrl ->
        VideoPlayerDialog(
            videoUrl = videoUrl,
            onDismiss = { playingVideoUrl = null },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RedditPostCard(
    thread: DiscussionThread,
    mediaTitle: String,
    isOwner: Boolean,
    blurSpoilers: Boolean,
    onOpenThread: () -> Unit,
    onOpenMedia: () -> Unit,
    onOpenAuthor: () -> Unit,
    onUpvote: () -> Unit,
    onPlayVideo: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val ext = LocalMonologColors.current
    var showLongPressMenu by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .combinedClickable(
                    onClick = onOpenThread,
                    onLongClick = { showLongPressMenu = true },
                )
                .testTag("discussion_card_${thread.id}"),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.hairlineBorder),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
            // Movie/Show flair chip + spoiler badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onOpenMedia),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HairlineBadge(text = thread.mediaType.label.uppercase(), filled = true)
                    Text(
                        text = mediaTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (thread.hasSpoiler) {
                    HairlineBadge(text = "SPOILER")
                }
            }

            // Author header (clickable to open public profile)
            Row(
                modifier = Modifier
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onOpenAuthor)
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MonogramAvatar(
                        name = thread.authorName,
                        imageUrl = thread.authorAvatar,
                        size = 28.dp,
                    )
                    Text(
                        text = "${thread.authorName} · ${thread.authorHandle.ifBlank { "@monolog" }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isOwner) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.testTag("edit_post_button_${thread.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit post",
                                modifier = Modifier.size(18.dp),
                                tint = ext.mutedText,
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("delete_post_button_${thread.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete post",
                                modifier = Modifier.size(18.dp),
                                tint = ext.mutedText,
                            )
                        }
                    }
                }
            }

            Text(
                text = thread.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            )

            if (thread.body.isNotBlank()) {
                SpoilerTextBlock(
                    text = thread.body,
                    hasSpoiler = thread.hasSpoiler,
                    blurEnabled = blurSpoilers,
                )
            }

            // Attached Image or Video preview
            if (thread.mediaAttachmentType != PostMediaType.NONE && thread.mediaAttachmentUrl.isNotBlank()) {
                PostMediaAttachmentView(
                    type = thread.mediaAttachmentType,
                    url = thread.mediaAttachmentUrl,
                    onPlayVideo = onPlayVideo,
                )
            }

            // Reddit-style footer bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (thread.upvotedByUser) MaterialTheme.colorScheme.primary else ext.elevatedSurface,
                    border = BorderStroke(1.dp, if (thread.upvotedByUser) MaterialTheme.colorScheme.primary else ext.hairlineBorder),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clickable(onClick = onUpvote),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ArrowUpward,
                            contentDescription = "Upvote post",
                            tint = if (thread.upvotedByUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = thread.upvoteCount.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (thread.upvotedByUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ext.elevatedSurface,
                    border = BorderStroke(1.dp, ext.hairlineBorder),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clickable(onClick = onOpenThread),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Comment,
                            contentDescription = "Comments",
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${thread.replyCount} Comments",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
            }
        }

        DropdownMenu(
            expanded = showLongPressMenu,
            onDismissRequest = { showLongPressMenu = false },
            modifier = Modifier.testTag("post_long_press_menu_${thread.id}"),
        ) {
            DropdownMenuItem(
                text = { Text("Open Thread") },
                onClick = {
                    showLongPressMenu = false
                    onOpenThread()
                },
            )
            DropdownMenuItem(
                text = { Text(if (thread.upvotedByUser) "Remove Upvote" else "Upvote Post") },
                onClick = {
                    showLongPressMenu = false
                    onUpvote()
                },
            )
            DropdownMenuItem(
                text = { Text("Open Title") },
                onClick = {
                    showLongPressMenu = false
                    onOpenMedia()
                },
            )
            if (isOwner) {
                DropdownMenuItem(
                    text = { Text("Edit Post") },
                    onClick = {
                        showLongPressMenu = false
                        onEdit()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Delete Post", color = MaterialTheme.colorScheme.error) },
                    onClick = {
                        showLongPressMenu = false
                        onDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun PostMediaAttachmentView(
    type: PostMediaType,
    url: String,
    onPlayVideo: (String) -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalMonologColors.current
    val reduceMotion = LocalReduceMotion.current

    when (type) {
        PostMediaType.IMAGE -> {
            val model = remember(url) { decodeImageModel(url) }
            if (model != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(model)
                        .crossfade(!reduceMotion)
                        .build(),
                    contentDescription = "Attached post image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ext.elevatedSurface),
                )
            }
        }

        PostMediaType.VIDEO -> {
            val isLocal = url.startsWith("content://") || url.startsWith("file://")
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clickable { onPlayVideo(url) },
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF141418),
                border = BorderStroke(1.dp, ext.hairlineBorder),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayCircleOutline,
                            contentDescription = "Play video",
                            tint = Color.White,
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = if (isLocal) "Play Video (On-device preview)" else "Play Attached Video",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                        )
                        Text(
                            text = if (isLocal) "Local file — paste HTTPS URL to share across devices" else url,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        PostMediaType.NONE -> Unit
    }
}

@Composable
private fun NewRedditPostDialog(
    catalog: List<MediaEntry>,
    pickerResults: List<MediaEntry>,
    editingPost: DiscussionThread? = null,
    onSearchTitles: (String) -> Unit,
    onDismiss: () -> Unit,
    onPublish: (mediaId: String, title: String, body: String, hasSpoiler: Boolean, mediaType: PostMediaType, mediaUrl: String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ext = LocalMonologColors.current
    val isEditing = editingPost != null

    var pickerQuery by remember { mutableStateOf("") }
    var selectedMedia by remember(editingPost?.id) {
        mutableStateOf(
            if (editingPost != null) catalog.firstOrNull { it.id == editingPost.mediaId } else null,
        )
    }
    var title by remember(editingPost?.id) { mutableStateOf(editingPost?.title.orEmpty()) }
    var body by remember(editingPost?.id) { mutableStateOf(editingPost?.body.orEmpty()) }
    var hasSpoiler by remember(editingPost?.id) { mutableStateOf(editingPost?.hasSpoiler ?: false) }

    var attachmentType by remember(editingPost?.id) { mutableStateOf(editingPost?.mediaAttachmentType ?: PostMediaType.NONE) }
    var attachmentUrl by remember(editingPost?.id) { mutableStateOf(editingPost?.mediaAttachmentUrl.orEmpty()) }
    var showUrlInput by remember { mutableStateOf(false) }
    var urlDraft by remember { mutableStateOf("") }
    var mediaStatusNote by remember { mutableStateOf<String?>(null) }
    var mediaIsError by remember { mutableStateOf(false) }
    var isCompressing by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            isCompressing = true
            mediaIsError = false
            mediaStatusNote = "Uploading image..."
            scope.launch {
                CloudinaryUploader.uploadImage(
                    context = context,
                    uri = uri,
                    folder = CloudinaryUploader.FOLDER_POSTS,
                    maxDimension = 1280,
                ).fold(
                    onSuccess = { secureUrl ->
                        attachmentType = PostMediaType.IMAGE
                        attachmentUrl = secureUrl
                        mediaIsError = false
                        mediaStatusNote = "Image uploaded to Cloudinary"
                    },
                    onFailure = { err ->
                        mediaIsError = true
                        mediaStatusNote = err.localizedMessage ?: "Could not upload image."
                    },
                )
                isCompressing = false
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            attachmentType = PostMediaType.VIDEO
            attachmentUrl = uri.toString()
            mediaStatusNote = "Video attached for on-device playback. Use an HTTPS URL for cross-device video."
        }
    }

    val displayChoices = remember(pickerQuery, pickerResults, catalog) {
        if (pickerQuery.trim().isNotBlank() && pickerResults.isNotEmpty()) {
            pickerResults.take(8)
        } else {
            val q = pickerQuery.trim().lowercase()
            catalog.filter { q.isBlank() || it.title.lowercase().contains(q) }.take(8)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEditing) "Edit Post" else "Create Post") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (isEditing) "Linked Title" else "1. Select Movie, TV Show, or Anime (Required)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )

                val chosen = selectedMedia
                if (isEditing && editingPost != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ext.elevatedSurface,
                        border = BorderStroke(1.dp, ext.hairlineBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            HairlineBadge(text = editingPost.mediaType.label.uppercase(), filled = true)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = editingPost.mediaTitle.ifBlank { chosen?.title ?: "Selected Title" },
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                } else if (chosen != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ext.elevatedSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                HairlineBadge(text = chosen.mediaType.label.uppercase(), filled = true)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(chosen.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            TextButton(onClick = { selectedMedia = null }) { Text("Change") }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = pickerQuery,
                        onValueChange = { q ->
                            pickerQuery = q
                            if (q.trim().length >= 2) onSearchTitles(q)
                        },
                        label = { Text("Search film, TV show, or anime") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("post_movie_picker_input"),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(displayChoices, key = { it.id }) { item ->
                            FilterChip(
                                selected = false,
                                onClick = { selectedMedia = item },
                                label = {
                                    Text(
                                        "${item.title} (${item.releaseYear.takeIf { it > 0 } ?: item.mediaType.label})",
                                        maxLines = 1,
                                    )
                                },
                            )
                        }
                    }
                }

                HorizontalDivider(color = ext.hairlineBorder)
                Text(
                    text = "2. Write your post",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.mutedText,
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Post headline") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_title_input"),
                )

                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Share thoughts, theory, scene breakdown...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_body_input"),
                )

                // Media Picker Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Image", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 4.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Outlined.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Video", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 4.dp))
                    }
                    OutlinedButton(
                        onClick = { showUrlInput = !showUrlInput },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("URL", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 4.dp))
                    }
                }

                AnimatedVisibility(visible = showUrlInput) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedTextField(
                            value = urlDraft,
                            onValueChange = { urlDraft = it },
                            label = { Text("HTTPS image or video URL") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                if (isSafeHttpsUrl(urlDraft)) {
                                    val clean = urlDraft.trim()
                                    val isVid = clean.endsWith(".mp4", true) || clean.endsWith(".webm", true) || clean.endsWith(".mov", true)
                                    attachmentType = if (isVid) PostMediaType.VIDEO else PostMediaType.IMAGE
                                    attachmentUrl = clean
                                    mediaStatusNote = "HTTPS ${attachmentType.label.lowercase()} URL attached"
                                    showUrlInput = false
                                } else {
                                    mediaStatusNote = "Please enter a valid https:// URL."
                                }
                            },
                        ) { Text("Add") }
                    }
                }

                if (isCompressing) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Uploading image...", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                    }
                }

                mediaStatusNote?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (mediaIsError) MaterialTheme.colorScheme.error else ext.mutedText,
                    )
                }

                if (attachmentType != PostMediaType.NONE && attachmentUrl.isNotBlank()) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        PostMediaAttachmentView(
                            type = attachmentType,
                            url = attachmentUrl,
                            onPlayVideo = {},
                        )
                        IconButton(
                            onClick = {
                                attachmentType = PostMediaType.NONE
                                attachmentUrl = ""
                                mediaStatusNote = null
                            },
                            modifier = Modifier.align(Alignment.TopEnd),
                        ) {
                            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.65f)) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "Remove attachment",
                                    tint = Color.White,
                                    modifier = Modifier.padding(4.dp).size(16.dp),
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Contains spoilers", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = hasSpoiler, onCheckedChange = { hasSpoiler = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val targetMediaId = editingPost?.mediaId ?: selectedMedia?.id ?: return@Button
                    onPublish(targetMediaId, title, body, hasSpoiler, attachmentType, attachmentUrl)
                },
                enabled = (isEditing || selectedMedia != null) &&
                    title.isNotBlank() &&
                    (body.isNotBlank() || attachmentType != PostMediaType.NONE) &&
                    !isCompressing,
                modifier = Modifier.testTag("publish_post_button"),
            ) {
                Text(if (isEditing) "Save Changes" else "Publish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiscussionThreadSheet(
    thread: DiscussionThread,
    currentUserId: String,
    mediaTitle: String,
    comments: List<DiscussionComment>,
    blurSpoilers: Boolean,
    isGiphyConfigured: Boolean,
    giphyResults: List<GiphyGif>,
    isSearchingGiphy: Boolean,
    onDismiss: () -> Unit,
    onOpenMedia: () -> Unit,
    onOpenAuthor: (String) -> Unit,
    onUpvote: () -> Unit,
    onPlayVideo: (String) -> Unit,
    onAddReply: (parentId: String?, body: String, hasSpoiler: Boolean, gifUrl: String) -> Unit,
    onToggleCommentLike: (DiscussionComment) -> Unit,
    onDeleteComment: (DiscussionComment) -> Unit,
    onSearchGifs: (String) -> Unit,
    onClearGifs: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ext = LocalMonologColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    BackHandler(onBack = onDismiss)

    var replyText by remember { mutableStateOf("") }
    var replySpoiler by remember { mutableStateOf(false) }
    var replyingToId by remember { mutableStateOf<String?>(null) }
    var selectedGifUrl by remember { mutableStateOf("") }
    var showGifPicker by remember { mutableStateOf(false) }
    var gifQuery by remember { mutableStateOf("") }
    var gifUrlDraft by remember { mutableStateOf("") }
    var gifNote by remember { mutableStateOf<String?>(null) }
    var isUploadingCommentImage by remember { mutableStateOf(false) }
    var pendingDeleteComment by remember { mutableStateOf<DiscussionComment?>(null) }

    val gifImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            isUploadingCommentImage = true
            gifNote = null
            scope.launch {
                CloudinaryUploader.uploadImage(
                    context = context,
                    uri = uri,
                    folder = CloudinaryUploader.FOLDER_COMMENTS,
                    maxDimension = 720,
                ).fold(
                    onSuccess = { secureUrl ->
                        selectedGifUrl = secureUrl
                        showGifPicker = false
                        gifNote = null
                    },
                    onFailure = { err ->
                        gifNote = err.localizedMessage ?: "Could not upload image."
                    },
                )
                isUploadingCommentImage = false
            }
        }
    }

    LaunchedEffect(showGifPicker) {
        if (showGifPicker && isGiphyConfigured && giphyResults.isEmpty()) {
            onSearchGifs("")
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenMedia),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HairlineBadge(text = thread.mediaType.label.uppercase(), filled = true)
                    Text(
                        text = mediaTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close thread")
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onOpenAuthor(thread.authorId) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MonogramAvatar(name = thread.authorName, imageUrl = thread.authorAvatar, size = 32.dp)
                Column {
                    Text(thread.authorName, style = MaterialTheme.typography.titleSmall)
                    Text(thread.authorHandle.ifBlank { "@monolog" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }

            Text(thread.title, style = MaterialTheme.typography.headlineSmall)
            SpoilerTextBlock(
                text = thread.body,
                hasSpoiler = thread.hasSpoiler,
                blurEnabled = blurSpoilers,
            )

            if (thread.mediaAttachmentType != PostMediaType.NONE && thread.mediaAttachmentUrl.isNotBlank()) {
                PostMediaAttachmentView(
                    type = thread.mediaAttachmentType,
                    url = thread.mediaAttachmentUrl,
                    onPlayVideo = onPlayVideo,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onUpvote) {
                    Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("${thread.upvoteCount} Upvotes", modifier = Modifier.padding(start = 6.dp))
                }
                Text("${comments.size} Comments", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
            }

            HorizontalDivider(color = ext.hairlineBorder)

            Text("COMMENTS (${comments.size})", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)

            // A deleted parent leaves its replies visible as top-level comments.
            val commentIds = comments.map { it.id }.toSet()
            val topLevel = comments.filter { it.parentCommentId == null || it.parentCommentId !in commentIds }
            if (topLevel.isEmpty()) {
                Text("No comments yet. Add a note or GIF below.", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            } else {
                topLevel.forEach { comment ->
                    val replies = comments.filter { it.parentCommentId == comment.id }
                    RedditCommentCard(
                        comment = comment,
                        replies = replies,
                        blurSpoilers = blurSpoilers,
                        currentUserId = currentUserId,
                        postAuthorId = thread.authorId,
                        onOpenAuthor = onOpenAuthor,
                        onLike = onToggleCommentLike,
                        onReplyClick = { replyingToId = comment.id },
                        onRequestDelete = { pendingDeleteComment = it },
                    )
                }
            }

            HorizontalDivider(color = ext.hairlineBorder)

            if (replyingToId != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Replying inline to comment", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                    TextButton(onClick = { replyingToId = null }) { Text("Cancel") }
                }
            }

            if (selectedGifUrl.isNotBlank()) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    val model = remember(selectedGifUrl) { decodeImageModel(selectedGifUrl) }
                    if (model != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(model).build(),
                            contentDescription = "Selected GIF",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .height(120.dp)
                                .aspectRatio(1.4f)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                    }
                    IconButton(
                        onClick = { selectedGifUrl = "" },
                        modifier = Modifier.align(Alignment.TopEnd),
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Remove GIF")
                    }
                }
            }

            OutlinedTextField(
                value = replyText,
                onValueChange = { replyText = it },
                label = { Text(if (replyingToId != null) "Write a reply..." else "Add a comment or attach a GIF...") },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("comment_reply_input"),
            )

            AnimatedVisibility(visible = showGifPicker) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.elevatedSurface,
                    border = BorderStroke(1.dp, ext.hairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Attach GIF or Reaction", style = MaterialTheme.typography.titleSmall)
                            TextButton(
                                enabled = !isUploadingCommentImage,
                                onClick = {
                                    gifImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                            ) {
                                Text(if (isUploadingCommentImage) "Uploading…" else "From Gallery")
                            }
                        }
                        if (isUploadingCommentImage) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text("Uploading image to Cloudinary…", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutlinedTextField(
                                value = gifUrlDraft,
                                onValueChange = { gifUrlDraft = it },
                                label = { Text("Paste GIF URL (https://...)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = {
                                    if (isSafeHttpsUrl(gifUrlDraft)) {
                                        selectedGifUrl = gifUrlDraft.trim()
                                        gifUrlDraft = ""
                                        showGifPicker = false
                                        gifNote = null
                                    } else {
                                        gifNote = "Enter a valid https:// GIF URL."
                                    }
                                },
                            ) { Text("Use") }
                        }

                        if (isGiphyConfigured) {
                            OutlinedTextField(
                                value = gifQuery,
                                onValueChange = { q ->
                                    gifQuery = q
                                    onSearchGifs(q)
                                },
                                label = { Text("Search GIPHY") },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (isSearchingGiphy) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else if (giphyResults.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(giphyResults, key = { it.id }) { gif ->
                                        AsyncImage(
                                            model = ImageRequest.Builder(context).data(gif.previewUrl).build(),
                                            contentDescription = gif.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(92.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    selectedGifUrl = gif.fullUrl
                                                    showGifPicker = false
                                                    onClearGifs()
                                                },
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Paste any HTTPS GIF URL, pick from Gallery, or add GIPHY_API_KEY in .env for live GIF search.",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.mutedText,
                            )
                        }
                        gifNote?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = { showGifPicker = !showGifPicker },
                        modifier = Modifier.testTag("toggle_gif_picker_button"),
                    ) {
                        Icon(
                            Icons.Outlined.GifBox,
                            contentDescription = "Attach GIF",
                            tint = if (showGifPicker || selectedGifUrl.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Switch(checked = replySpoiler, onCheckedChange = { replySpoiler = it })
                    Text("Spoiler", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 4.dp))
                }
                Button(
                    onClick = {
                        if (replyText.isNotBlank() || selectedGifUrl.isNotBlank()) {
                            onAddReply(replyingToId, replyText, replySpoiler, selectedGifUrl)
                            replyText = ""
                            replySpoiler = false
                            replyingToId = null
                            selectedGifUrl = ""
                            showGifPicker = false
                        }
                    },
                    enabled = replyText.isNotBlank() || selectedGifUrl.isNotBlank(),
                    modifier = Modifier.testTag("submit_comment_button"),
                ) {
                    Text("Post")
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }

    pendingDeleteComment?.let { target ->
        val isReply = target.parentCommentId != null
        AlertDialog(
            onDismissRequest = { pendingDeleteComment = null },
            title = { Text(if (isReply) "Delete reply?" else "Delete comment?") },
            text = {
                Text(
                    if (isReply) "This reply will be removed from the post."
                    else "This comment will be removed from the post.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteComment = null
                        onDeleteComment(target)
                    },
                    modifier = Modifier.testTag("confirm_delete_comment_button"),
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteComment = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun RedditCommentCard(
    comment: DiscussionComment,
    replies: List<DiscussionComment>,
    blurSpoilers: Boolean,
    currentUserId: String,
    postAuthorId: String,
    onOpenAuthor: (String) -> Unit,
    onLike: (DiscussionComment) -> Unit,
    onReplyClick: () -> Unit,
    onRequestDelete: (DiscussionComment) -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalMonologColors.current
    val canDeleteComment = currentUserId == postAuthorId || currentUserId == comment.authorId

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = ext.elevatedSurface,
        border = BorderStroke(1.dp, ext.hairlineBorder),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onOpenAuthor(comment.authorId) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MonogramAvatar(name = comment.authorName, imageUrl = comment.authorAvatar, size = 24.dp)
                    Text(comment.authorName, style = MaterialTheme.typography.titleSmall)
                    if (comment.authorHandle.isNotBlank()) {
                        Text(comment.authorHandle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (comment.hasSpoiler) HairlineBadge(text = "SPOILER")
                    if (canDeleteComment) {
                        IconButton(
                            onClick = { onRequestDelete(comment) },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("delete_comment_button_${comment.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete comment",
                                tint = ext.mutedText,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            if (comment.body.isNotBlank()) {
                SpoilerTextBlock(
                    text = comment.body,
                    hasSpoiler = comment.hasSpoiler,
                    blurEnabled = blurSpoilers,
                )
            }

            if (comment.gifUrl.isNotBlank()) {
                val model = remember(comment.gifUrl) { decodeImageModel(comment.gifUrl) }
                if (model != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(model).build(),
                        contentDescription = "Comment GIF",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .heightIn(max = 180.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onLike(comment) }) {
                    Icon(
                        imageVector = if (comment.likedByUser) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Like comment",
                        modifier = Modifier.size(16.dp),
                    )
                    Text("${comment.likeCount}", modifier = Modifier.padding(start = 4.dp))
                }
                TextButton(onClick = onReplyClick) {
                    Icon(Icons.AutoMirrored.Outlined.Reply, contentDescription = "Reply", modifier = Modifier.size(16.dp))
                    Text("Reply", modifier = Modifier.padding(start = 4.dp))
                }
            }

            if (replies.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    replies.forEach { reply ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.hairlineBorder),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                val canDeleteReply = currentUserId == postAuthorId || currentUserId == reply.authorId
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { onOpenAuthor(reply.authorId) },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(reply.authorName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                        if (reply.authorHandle.isNotBlank()) {
                                            Text(reply.authorHandle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    if (canDeleteReply) {
                                        IconButton(
                                            onClick = { onRequestDelete(reply) },
                                            modifier = Modifier
                                                .size(30.dp)
                                                .testTag("delete_reply_button_${reply.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete reply",
                                                tint = ext.mutedText,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                                if (reply.body.isNotBlank()) {
                                    SpoilerTextBlock(
                                        text = reply.body,
                                        hasSpoiler = reply.hasSpoiler,
                                        blurEnabled = blurSpoilers,
                                    )
                                }
                                if (reply.gifUrl.isNotBlank()) {
                                    val replyModel = remember(reply.gifUrl) { decodeImageModel(reply.gifUrl) }
                                    if (replyModel != null) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context).data(replyModel).build(),
                                            contentDescription = "Reply GIF",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth(0.7f)
                                                .heightIn(max = 150.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                        )
                                    }
                                }
                                TextButton(onClick = { onLike(reply) }) {
                                    Icon(
                                        imageVector = if (reply.likedByUser) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Like reply",
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text("${reply.likeCount}", modifier = Modifier.padding(start = 4.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoPlayerDialog(
    videoUrl: String,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Video Preview") },
        text = {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        val controller = MediaController(ctx)
                        controller.setAnchorView(this)
                        setMediaController(controller)
                        setVideoURI(Uri.parse(videoUrl))
                        setOnPreparedListener { mp ->
                            mp.isLooping = true
                            start()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
