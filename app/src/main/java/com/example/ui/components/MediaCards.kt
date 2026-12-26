package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.PlaylistAdd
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MediaEntry
import com.example.data.model.PlaylistCollection
import com.example.data.model.StatusTag
import com.example.data.model.UserMediaState
import com.example.ui.theme.LocalMonologColors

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
) {
    val ext = LocalMonologColors.current
    var menuExpanded by remember { mutableStateOf(false) }
    val innerPadding = if (compactDensity) 8.dp else 12.dp

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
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
                        .aspectRatio(if (compactDensity) 0.78f else 0.68f),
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
                            playlists = playlists,
                            mediaId = entry.id,
                            onStatusChange = onStatusChange,
                            onTogglePlaylist = onTogglePlaylist,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(innerPadding),
                verticalArrangement = Arrangement.spacedBy(if (compactDensity) 4.dp else 6.dp),
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val metaLine = listOfNotNull(
                        entry.releaseYear.takeIf { it > 0 }?.toString(),
                        entry.platform.ifBlank { entry.genres.firstOrNull() ?: entry.mediaType.label },
                    ).joinToString(" · ")
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    val scoreBadge = when {
                        !hideRatings && state?.rating != null -> "${state.rating}/10"
                        entry.voteAverage != null -> String.format(java.util.Locale.US, "%.1f", entry.voteAverage)
                        else -> null
                    }
                    if (scoreBadge != null) {
                        Text(
                            text = scoreBadge,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                if (entry.director.isNotBlank()) {
                    Text(
                        text = entry.director,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (state?.statusTag != null) {
                    StatusBadge(status = state.statusTag)
                }
            }
        }
    }
}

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
) {
    val ext = LocalMonologColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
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
                        playlists = playlists,
                        mediaId = entry.id,
                        onStatusChange = onStatusChange,
                        onTogglePlaylist = onTogglePlaylist,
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
    playlists: List<PlaylistCollection>,
    mediaId: String,
    onStatusChange: (StatusTag?) -> Unit,
    onTogglePlaylist: (PlaylistCollection) -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
    ) {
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
        if (playlists.isNotEmpty()) {
            HorizontalDivider()
            playlists.forEach { pl ->
                val inPlaylist = mediaId in pl.mediaIds
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(Icons.Outlined.PlaylistAdd, contentDescription = null)
                    },
                    text = {
                        Text(if (inPlaylist) "✓ In ${pl.name}" else "Add to ${pl.name}")
                    },
                    onClick = {
                        onTogglePlaylist(pl)
                        onDismiss()
                    },
                )
            }
        }
    }
}
