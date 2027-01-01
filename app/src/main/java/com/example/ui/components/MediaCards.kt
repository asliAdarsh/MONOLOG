package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MediaEntry
import com.example.data.model.PlaylistCollection
import com.example.data.model.StatusTag
import com.example.data.model.UserMediaState
import com.example.ui.theme.LocalMonologColors

private val ALLOWED_YOUTUBE_HOSTS = setOf(
    "youtube.com",
    "www.youtube.com",
    "m.youtube.com",
    "youtu.be",
)

fun isSafeYouTubeTrailerUrl(rawUrl: String): Boolean {
    val trimmed = rawUrl.trim()
    if (!trimmed.startsWith("https://", ignoreCase = true)) return false
    return runCatching {
        val uri = Uri.parse(trimmed)
        val host = uri.host?.lowercase().orEmpty()
        host in ALLOWED_YOUTUBE_HOSTS
    }.getOrDefault(false)
}

fun openYouTubeTrailer(context: Context, rawUrl: String): Boolean {
    if (!isSafeYouTubeTrailerUrl(rawUrl)) {
        Toast.makeText(context, "Trailer link unavailable.", Toast.LENGTH_SHORT).show()
        return false
    }
    return runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl.trim())).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        context.startActivity(intent)
        true
    }.getOrElse {
        Toast.makeText(context, "No app found to open trailer.", Toast.LENGTH_SHORT).show()
        false
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaGridCard(
    entry: MediaEntry,
    state: UserMediaState?,
    playlists: List<PlaylistCollection>,
    grayscaleArtwork: Boolean,
    compactDensity: Boolean,
    hideRatings: Boolean,
    onClick: () -> Unit,
    onStatusChange: (StatusTag?) -> Unit,
    onTogglePlaylist: (PlaylistCollection) -> Unit,
    modifier: Modifier = Modifier,
    onLongPressOverride: (() -> Unit)? = null,
    onOpenAddToCollection: ((MediaEntry) -> Unit)? = null,
    onIgnoreForNow: ((String) -> Unit)? = null,
) {
    val ext = LocalMonologColors.current
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }
    val innerPadding = if (compactDensity) 8.dp else 10.dp

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = { if (onLongPressOverride != null) onLongPressOverride() else menuExpanded = true },
            )
            .testTag("media_card_${entry.id}"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.hairlineBorder),
    ) {
        Column {
            Box {
                EditorialPoster(
                    entry = entry,
                    grayscaleArtwork = grayscaleArtwork,
                    showEditorialOverlay = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(if (compactDensity) 0.76f else 0.68f),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HairlineBadge(text = entry.mediaType.label.uppercase())
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("quick_action_${entry.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = "Quick actions for ${entry.title}",
                                tint = androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        QuickActionDropdown(
                            expanded = menuExpanded,
                            onDismiss = { menuExpanded = false },
                            currentStatus = state?.statusTag,
                            trailerUrl = entry.trailerUrl,
                            onOpenDetails = onClick,
                            onWatchTrailer = { openYouTubeTrailer(context, entry.trailerUrl) },
                            onStatusChange = onStatusChange,
                            onOpenAddToCollection = onOpenAddToCollection?.let { callback -> { callback(entry) } },
                            onIgnoreForNow = onIgnoreForNow?.let { callback -> { callback(entry.id) } },
                        )
                    }
                }
            }

            // Strictly uniform metadata height so every card in a grid row matches evenly
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(innerPadding),
                verticalArrangement = Arrangement.spacedBy(if (compactDensity) 4.dp else 5.dp),
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val metaLine = listOfNotNull(
                        entry.releaseYear.takeIf { it > 0 }?.toString(),
                        entry.platform.ifBlank { entry.genres.firstOrNull() ?: entry.mediaType.label },
                    ).joinToString(" · ")
                    Text(
                        text = metaLine.ifBlank { entry.mediaType.label },
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    val scoreBadge = when {
                        !hideRatings && state?.rating != null -> "${state.rating}/10"
                        entry.voteAverage != null -> String.format(java.util.Locale.US, "%.1f", entry.voteAverage)
                        else -> ""
                    }
                    if (scoreBadge.isNotBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = scoreBadge,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Text(
                    text = entry.director.ifBlank { entry.genres.take(2).joinToString(" · ").ifBlank { " " } },
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                    minLines = 1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    val statusTag = state?.statusTag
                    if (statusTag != null) {
                        StatusBadge(status = statusTag)
                    } else {
                        Text(
                            text = "HOLD FOR MENU",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.mutedText.copy(alpha = 0.55f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaRowItem(
    entry: MediaEntry,
    state: UserMediaState?,
    playlists: List<PlaylistCollection>,
    grayscaleArtwork: Boolean,
    compactDensity: Boolean,
    hideRatings: Boolean,
    onClick: () -> Unit,
    onStatusChange: (StatusTag?) -> Unit,
    onTogglePlaylist: (PlaylistCollection) -> Unit,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null,
    onLongPressOverride: (() -> Unit)? = null,
    onOpenAddToCollection: ((MediaEntry) -> Unit)? = null,
    onIgnoreForNow: ((String) -> Unit)? = null,
) {
    val ext = LocalMonologColors.current
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = { if (onLongPressOverride != null) onLongPressOverride() else menuExpanded = true },
            )
            .testTag("media_row_${entry.id}"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.hairlineBorder),
    ) {
        Row(
            modifier = Modifier.padding(if (compactDensity) 8.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EditorialPoster(
                entry = entry,
                grayscaleArtwork = grayscaleArtwork,
                showEditorialOverlay = false,
                modifier = Modifier.size(
                    width = if (compactDensity) 52.dp else 64.dp,
                    height = if (compactDensity) 70.dp else 88.dp,
                ),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HairlineBadge(text = entry.mediaType.label.uppercase())
                    if (entry.platform.isNotBlank()) {
                        HairlineBadge(text = entry.platform)
                    }
                    if (!hideRatings && state?.rating != null) {
                        HairlineBadge(text = "${state.rating}/10", filled = true)
                    }
                }
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val rowMeta = listOfNotNull(
                    entry.releaseYear.takeIf { it > 0 }?.toString(),
                    entry.director.takeIf { it.isNotBlank() },
                    entry.durationLabel.takeIf { it.isNotBlank() },
                ).joinToString(" · ")
                Text(
                    text = rowMeta,
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (state?.statusTag != null) {
                    StatusBadge(status = state.statusTag)
                }
            }

            if (trailingContent != null) {
                trailingContent()
            } else {
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "Quick actions for ${entry.title}",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    QuickActionDropdown(
                        expanded = menuExpanded,
                        onDismiss = { menuExpanded = false },
                        currentStatus = state?.statusTag,
                        trailerUrl = entry.trailerUrl,
                        onOpenDetails = onClick,
                        onWatchTrailer = { openYouTubeTrailer(context, entry.trailerUrl) },
                        onStatusChange = onStatusChange,
                        onOpenAddToCollection = onOpenAddToCollection?.let { callback -> { callback(entry) } },
                        onIgnoreForNow = onIgnoreForNow?.let { callback -> { callback(entry.id) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionDropdown(
    expanded: Boolean,
    onDismiss: () -> Unit,
    currentStatus: StatusTag?,
    trailerUrl: String,
    onOpenDetails: () -> Unit,
    onWatchTrailer: () -> Unit,
    onStatusChange: (StatusTag?) -> Unit,
    onOpenAddToCollection: (() -> Unit)?,
    onIgnoreForNow: (() -> Unit)? = null,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
    ) {
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Outlined.OpenInNew, contentDescription = null) },
            text = { Text("Open Details") },
            onClick = {
                onDismiss()
                onOpenDetails()
            },
        )
        if (isSafeYouTubeTrailerUrl(trailerUrl)) {
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Outlined.PlayArrow, contentDescription = null) },
                text = { Text("Watch Trailer") },
                onClick = {
                    onDismiss()
                    onWatchTrailer()
                },
            )
        }
        HorizontalDivider()
        StatusTag.entries.forEach { tag ->
            val selected = currentStatus == tag
            DropdownMenuItem(
                text = {
                    Text(if (selected) "✓ ${tag.label}" else tag.label)
                },
                onClick = {
                    onStatusChange(if (selected) null else tag)
                    onDismiss()
                },
            )
        }
        if (currentStatus != null) {
            DropdownMenuItem(
                text = { Text("Clear Status") },
                onClick = {
                    onStatusChange(null)
                    onDismiss()
                },
            )
        }
        if (onIgnoreForNow != null) {
            HorizontalDivider()
            DropdownMenuItem(
                leadingIcon = {
                    Icon(Icons.Outlined.VisibilityOff, contentDescription = null)
                },
                text = {
                    Text("Ignore for now")
                },
                onClick = {
                    onDismiss()
                    onIgnoreForNow()
                },
            )
        }
        if (onOpenAddToCollection != null) {
            HorizontalDivider()
            DropdownMenuItem(
                leadingIcon = {
                    Icon(Icons.Outlined.PlaylistAdd, contentDescription = null)
                },
                text = {
                    Text("Add to Collection…")
                },
                onClick = {
                    onDismiss()
                    onOpenAddToCollection()
                },
            )
        }
    }
}
