package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.DiscussionThread
import com.example.data.model.MediaEntry
import com.example.data.model.PlaylistCollection
import com.example.data.model.PublicReviewItem
import com.example.data.model.PublicUserProfile
import com.example.ui.theme.LocalMonologColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicProfileSheet(
    profile: PublicUserProfile,
    collections: List<PlaylistCollection>,
    reviews: List<PublicReviewItem>,
    posts: List<DiscussionThread>,
    mediaById: Map<String, MediaEntry>,
    grayscaleArtwork: Boolean,
    blurSpoilers: Boolean,
    currentUserId: String,
    savedCollectionIds: Set<String>,
    onDismiss: () -> Unit,
    onOpenCollection: (PlaylistCollection) -> Unit,
    onOpenMedia: (String) -> Unit,
    onOpenPost: (DiscussionThread) -> Unit,
    onToggleSavedCollection: (PlaylistCollection) -> Unit,
) {
    val ext = LocalMonologColors.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    BackHandler(onBack = onDismiss)
    var tabIndex by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            // Banner + Close button + Overlapping Framed Avatar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp),
            ) {
                ProfileBannerImage(
                    bannerDataOrUrl = profile.bannerDataOrUrl,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(136.dp),
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .testTag("close_public_profile"),
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close profile")
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 20.dp),
                ) {
                    MonogramAvatar(
                        name = profile.displayName,
                        imageUrl = profile.avatarDataOrUrl,
                        frameStyle = profile.profileFrameStyle,
                        size = 76.dp,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.displayName, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            profile.handle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    HairlineBadge(text = profile.favoriteMedium.uppercase())
                }

                if (profile.bio.isNotBlank()) {
                    Text(
                        text = profile.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ProfileStatTile(
                        count = collections.size,
                        label = "Collections",
                        modifier = Modifier.weight(1f),
                    )
                    ProfileStatTile(
                        count = reviews.size,
                        label = "Reviews",
                        modifier = Modifier.weight(1f),
                    )
                    ProfileStatTile(
                        count = posts.size,
                        label = "Posts",
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                TabRow(
                    selectedTabIndex = tabIndex,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Tab(
                        selected = tabIndex == 0,
                        onClick = { tabIndex = 0 },
                        text = { Text("Collections (${collections.size})") },
                    )
                    Tab(
                        selected = tabIndex == 1,
                        onClick = { tabIndex = 1 },
                        text = { Text("Reviews (${reviews.size})") },
                    )
                    Tab(
                        selected = tabIndex == 2,
                        onClick = { tabIndex = 2 },
                        text = { Text("Posts (${posts.size})") },
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (tabIndex == 0) {
                    if (collections.isEmpty()) {
                        Text(
                            text = "No public collections published yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mutedText,
                            modifier = Modifier.padding(vertical = 18.dp),
                        )
                    } else {
                        collections.forEach { pl ->
                            val posters = remember(pl.posterUrls, pl.mediaIds, mediaById) {
                                if (pl.posterUrls.isNotEmpty()) pl.posterUrls
                                else pl.mediaIds.mapNotNull { mediaById[it]?.posterUrl?.takeIf(String::isNotBlank) }.take(4)
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenCollection(pl) },
                                shape = RoundedCornerShape(12.dp),
                                color = ext.elevatedSurface,
                                border = BorderStroke(1.dp, ext.hairlineBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    CollectionPosterMosaic(
                                        posterUrls = posters,
                                        grayscaleArtwork = grayscaleArtwork,
                                        modifier = Modifier
                                            .width(64.dp)
                                            .aspectRatio(0.84f),
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(pl.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${pl.mediaIds.size} titles · ${pl.saveCount} saves", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                        if (pl.description.isNotBlank()) {
                                            Text(pl.description, style = MaterialTheme.typography.bodySmall, color = ext.mutedText, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                                                    .testTag("profile_save_collection_${pl.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = if (isSaved) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                                                    contentDescription = if (isSaved) "Remove saved collection" else "Save collection",
                                                    tint = if (isSaved) MaterialTheme.colorScheme.primary else ext.mutedText,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { sharePublicCollection(context, pl, mediaById) },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("profile_share_collection_${pl.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Share,
                                                contentDescription = "Share collection",
                                                tint = ext.mutedText,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (tabIndex == 1) {
                    if (reviews.isEmpty()) {
                        Text(
                            text = "No public reviews yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mutedText,
                            modifier = Modifier.padding(vertical = 18.dp),
                        )
                    } else {
                        reviews.forEach { rev ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenMedia(rev.mediaId) },
                                shape = RoundedCornerShape(12.dp),
                                color = ext.elevatedSurface,
                                border = BorderStroke(1.dp, ext.hairlineBorder),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (rev.mediaPosterUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(context).data(rev.mediaPosterUrl).build(),
                                                contentDescription = rev.mediaTitle,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .width(46.dp)
                                                    .aspectRatio(0.72f)
                                                    .clip(RoundedCornerShape(6.dp)),
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(rev.mediaTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${rev.mediaType.label}${if (rev.releaseYear > 0) " · ${rev.releaseYear}" else ""}", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                        }
                                        rev.rating?.let { score ->
                                            HairlineBadge(text = "★ $score/10", filled = true)
                                        }
                                    }
                                    HorizontalDivider(color = ext.hairlineBorder)
                                    Text(rev.reviewText, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                } else {
                    if (posts.isEmpty()) {
                        Text(
                            text = "No community posts yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mutedText,
                            modifier = Modifier.padding(vertical = 18.dp),
                        )
                    } else {
                        posts.forEach { post ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenPost(post) }
                                    .testTag("profile_post_${post.id}"),
                                shape = RoundedCornerShape(12.dp),
                                color = ext.elevatedSurface,
                                border = BorderStroke(1.dp, ext.hairlineBorder),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        HairlineBadge(text = post.mediaType.label.uppercase(), filled = true)
                                        if (post.hasSpoiler) HairlineBadge(text = "SPOILER")
                                        Text(
                                            text = post.mediaTitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = post.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (post.body.isNotBlank()) {
                                        SpoilerTextBlock(
                                            text = post.body,
                                            hasSpoiler = post.hasSpoiler,
                                            blurEnabled = blurSpoilers,
                                        )
                                    }
                                    Text(
                                        text = "▲ ${post.upvoteCount} · ${post.replyCount} comments",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.mutedText,
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun ProfileStatTile(
    count: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = ext.elevatedSurface,
        border = BorderStroke(1.dp, ext.hairlineBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ext.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicCollectionDetailSheet(
    collection: PlaylistCollection,
    mediaById: Map<String, MediaEntry>,
    grayscaleArtwork: Boolean,
    currentUserId: String,
    isSaved: Boolean,
    onToggleSavedCollection: (PlaylistCollection) -> Unit,
    onDismiss: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenMedia: (String) -> Unit,
) {
    val ext = LocalMonologColors.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    BackHandler(onBack = onDismiss)
    val entries = remember(collection.mediaIds, mediaById) {
        collection.mediaIds.mapNotNull { mediaById[it] }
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HairlineBadge(text = "PUBLIC COLLECTION", filled = true)
                        if (isSaved) HairlineBadge(text = "SAVED")
                        HairlineBadge(text = "${collection.saveCount} SAVES")
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(collection.name, style = MaterialTheme.typography.headlineMedium)
                }
                val canSave = collection.ownerId.isNotBlank() && collection.ownerId != currentUserId
                if (canSave) {
                    IconButton(
                        onClick = { onToggleSavedCollection(collection) },
                        modifier = Modifier.testTag("detail_save_collection"),
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isSaved) "Remove saved collection" else "Save collection",
                            tint = if (isSaved) MaterialTheme.colorScheme.primary else ext.mutedText,
                        )
                    }
                }
                IconButton(
                    onClick = { sharePublicCollection(context, collection, mediaById) },
                    modifier = Modifier.testTag("detail_share_collection"),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share collection", tint = ext.mutedText)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close collection")
                }
            }

            if (collection.description.isNotBlank()) {
                Text(collection.description, style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        if (collection.ownerId.isNotBlank()) onOpenProfile(collection.ownerId)
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MonogramAvatar(name = collection.ownerName.ifBlank { "Archivist" }, size = 28.dp)
                Text(
                    text = "Curated by ${collection.ownerName.ifBlank { "Archivist" }} · ${collection.ownerHandle.ifBlank { "@monolog" }}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            HorizontalDivider(color = ext.hairlineBorder)

            if (entries.isEmpty()) {
                Text(
                    text = "Loading collection titles… (${collection.mediaIds.size} entries)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.mutedText,
                )
            } else {
                entries.forEach { entry ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenMedia(entry.id) },
                        shape = RoundedCornerShape(10.dp),
                        color = ext.elevatedSurface,
                        border = BorderStroke(1.dp, ext.hairlineBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            EditorialPoster(
                                entry = entry,
                                grayscaleArtwork = grayscaleArtwork,
                                modifier = Modifier
                                    .width(50.dp)
                                    .aspectRatio(0.72f),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${entry.mediaType.label}${if (entry.releaseYear > 0) " · ${entry.releaseYear}" else ""}", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                            }
                            entry.voteAverage?.let { avg ->
                                HairlineBadge(text = String.format(java.util.Locale.US, "★ %.1f", avg))
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}
