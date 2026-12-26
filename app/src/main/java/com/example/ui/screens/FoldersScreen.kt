package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ArtistProfile
import com.example.data.model.MediaEntry
import com.example.data.model.MonologTaxonomies
import com.example.data.model.PlaylistCollection
import com.example.data.model.PlaylistSortMode
import com.example.data.model.StatusTag
import com.example.data.model.UserMediaState
import com.example.data.model.UserPreferences
import com.example.ui.components.CollectionPosterMosaic
import com.example.ui.components.DropdownSelector
import com.example.ui.components.HairlineBadge
import com.example.ui.components.MediaGridCard
import com.example.ui.components.MediaRowItem
import com.example.ui.components.MonogramAvatar
import com.example.ui.theme.LocalMonologColors

private sealed interface ActiveCollectionView {
    data object Root : ActiveCollectionView
    data class Playlist(val playlistId: String) : ActiveCollectionView
    data class Status(val tag: StatusTag) : ActiveCollectionView
    data class Taxonomy(val label: String, val isPlatform: Boolean) : ActiveCollectionView
}

@Composable
fun FoldersScreen(
    catalog: List<MediaEntry>,
    artists: List<ArtistProfile>,
    mediaStates: Map<String, UserMediaState>,
    playlists: List<PlaylistCollection>,
    prefs: UserPreferences,
    onCreatePlaylist: (name: String, isPublic: Boolean, description: String) -> Unit,
    onUpdatePlaylistDetails: (PlaylistCollection, String, String, Boolean) -> Unit,
    onTogglePlaylistVisibility: (PlaylistCollection, Boolean) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onUpdatePlaylistSort: (PlaylistCollection, PlaylistSortMode) -> Unit,
    onMovePlaylistItem: (PlaylistCollection, Int, Int) -> Unit,
    onTogglePlaylistMedia: (PlaylistCollection, String) -> Unit,
    onStatusChange: (String, StatusTag?) -> Unit,
    onOpenDetail: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    val mediaById = remember(catalog) { catalog.associateBy { it.id } }
    var sectionTab by remember { mutableIntStateOf(0) }
    var activeView by remember { mutableStateOf<ActiveCollectionView>(ActiveCollectionView.Root) }
    var showEmptyTaxonomies by remember { mutableStateOf(false) }
    var isGridMode by remember { mutableStateOf(true) }

    var showCreateDialog by remember { mutableStateOf(false) }
    var createName by remember { mutableStateOf("") }
    var createDescription by remember { mutableStateOf("") }
    var createIsPublic by remember { mutableStateOf(false) }

    var editingPlaylist by remember { mutableStateOf<PlaylistCollection?>(null) }
    var editName by remember { mutableStateOf("") }
    var editDescription by remember { mutableStateOf("") }
    var editIsPublic by remember { mutableStateOf(false) }

    if (activeView != ActiveCollectionView.Root) {
        BackHandler { activeView = ActiveCollectionView.Root }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            when (val view = activeView) {
                ActiveCollectionView.Root -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("COLLECTION", style = MaterialTheme.typography.headlineLarge)
                            Text(
                                "${playlists.size} curated · ${playlists.count { it.isPublic }} public",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.mutedText,
                            )
                        }
                        IconButton(
                            onClick = { isGridMode = !isGridMode },
                            modifier = Modifier.testTag("collection_view_mode_toggle"),
                        ) {
                            Icon(
                                imageVector = if (isGridMode) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                                contentDescription = if (isGridMode) "Switch to list view" else "Switch to grid view",
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val tabs = listOf("Collections", "Status", "Genres & Platforms", "Directors & Actors")
                    ScrollableTabRow(
                        selectedTabIndex = sectionTab,
                        edgePadding = 0.dp,
                        containerColor = MaterialTheme.colorScheme.background,
                        contentColor = MaterialTheme.colorScheme.onBackground,
                    ) {
                        tabs.forEachIndexed { idx, title ->
                            Tab(
                                selected = sectionTab == idx,
                                onClick = { sectionTab = idx },
                                text = { Text(title) },
                                modifier = Modifier.testTag("folders_tab_$idx"),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    when (sectionTab) {
                        0 -> {
                            if (playlists.isEmpty()) {
                                EmptyCollectionCard(
                                    title = "No collections yet",
                                    subtitle = "Mix Movies, TV Shows, and Anime into private lists or publish them to Explore.",
                                    buttonLabel = "Create First Collection",
                                    onAction = { showCreateDialog = true },
                                )
                            } else if (isGridMode) {
                                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                                    val columns = if (maxWidth >= 600.dp) 3 else 2
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(columns),
                                        contentPadding = PaddingValues(bottom = 88.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        items(playlists, key = { it.id }) { pl ->
                                            val posters = remember(pl.mediaIds, mediaById) {
                                                pl.mediaIds.mapNotNull { mediaById[it]?.posterUrl?.takeIf(String::isNotBlank) }.take(4)
                                            }
                                            CollectionGridCard(
                                                playlist = pl,
                                                posterUrls = posters,
                                                grayscaleArtwork = prefs.grayscaleArtwork,
                                                onOpen = { activeView = ActiveCollectionView.Playlist(pl.id) },
                                                onEdit = {
                                                    editingPlaylist = pl
                                                    editName = pl.name
                                                    editDescription = pl.description
                                                    editIsPublic = pl.isPublic
                                                },
                                                onTogglePublic = { onTogglePlaylistVisibility(pl, !pl.isPublic) },
                                                onDelete = { onDeletePlaylist(pl.id) },
                                            )
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(bottom = 88.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    items(playlists, key = { it.id }) { pl ->
                                        val posters = remember(pl.mediaIds, mediaById) {
                                            pl.mediaIds.mapNotNull { mediaById[it]?.posterUrl?.takeIf(String::isNotBlank) }.take(4)
                                        }
                                        CollectionListCard(
                                            playlist = pl,
                                            posterUrls = posters,
                                            grayscaleArtwork = prefs.grayscaleArtwork,
                                            onOpen = { activeView = ActiveCollectionView.Playlist(pl.id) },
                                            onEdit = {
                                                editingPlaylist = pl
                                                editName = pl.name
                                                editDescription = pl.description
                                                editIsPublic = pl.isPublic
                                            },
                                            onTogglePublic = { onTogglePlaylistVisibility(pl, !pl.isPublic) },
                                            onDelete = { onDeletePlaylist(pl.id) },
                                        )
                                    }
                                }
                            }
                        }

                        1 -> {
                            if (isGridMode) {
                                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                                    val columns = if (maxWidth >= 600.dp) 3 else 2
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(columns),
                                        contentPadding = PaddingValues(bottom = 24.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        items(StatusTag.entries, key = { it.name }) { tag ->
                                            val count = mediaStates.values.count { it.statusTag == tag }
                                            CollectionIndexGridCard(
                                                title = tag.label,
                                                subtitle = "$count tracked titles",
                                                badge = tag.shortCode,
                                                onClick = { activeView = ActiveCollectionView.Status(tag) },
                                            )
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(bottom = 24.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    items(StatusTag.entries, key = { it.name }) { tag ->
                                        val count = mediaStates.values.count { it.statusTag == tag }
                                        CollectionIndexRow(
                                            title = tag.label,
                                            subtitle = "$count tracked titles",
                                            badge = tag.shortCode,
                                            onClick = { activeView = ActiveCollectionView.Status(tag) },
                                        )
                                    }
                                }
                            }
                        }

                        2 -> {
                            val allPlatforms = MonologTaxonomies.STREAMING_PLATFORMS.map { p ->
                                Triple(p, true, catalog.count { it.platform == p })
                            }
                            val allGenres = (MonologTaxonomies.MOVIE_GENRES + MonologTaxonomies.ANIME_GENRES)
                                .distinct()
                                .sorted()
                                .map { g ->
                                    Triple(g, false, catalog.count { entry -> entry.genres.any { it.equals(g, true) } })
                                }
                            val combined = (allPlatforms + allGenres).filter { showEmptyTaxonomies || it.third > 0 }

                            if (isGridMode) {
                                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                                    val columns = if (maxWidth >= 600.dp) 3 else 2
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(columns),
                                        contentPadding = PaddingValues(bottom = 24.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        item(span = { GridItemSpan(maxLineSpan) }) {
                                            Surface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(10.dp),
                                                color = ext.elevatedSurface,
                                                border = BorderStroke(1.dp, ext.hairlineBorder),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Text("Show empty taxonomy groups", style = MaterialTheme.typography.bodyMedium)
                                                    Switch(
                                                        checked = showEmptyTaxonomies,
                                                        onCheckedChange = { showEmptyTaxonomies = it },
                                                        modifier = Modifier.testTag("toggle_empty_taxonomies"),
                                                    )
                                                }
                                            }
                                        }
                                        items(combined, key = { "${it.second}_${it.first}" }) { (label, isPlat, count) ->
                                            CollectionIndexGridCard(
                                                title = label,
                                                subtitle = "$count titles",
                                                badge = if (isPlat) "PLATFORM" else "GENRE",
                                                onClick = { activeView = ActiveCollectionView.Taxonomy(label, isPlat) },
                                            )
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(bottom = 24.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    item {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(10.dp),
                                            color = ext.elevatedSurface,
                                            border = BorderStroke(1.dp, ext.hairlineBorder),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text("Show empty taxonomy groups", style = MaterialTheme.typography.bodyMedium)
                                                Switch(
                                                    checked = showEmptyTaxonomies,
                                                    onCheckedChange = { showEmptyTaxonomies = it },
                                                    modifier = Modifier.testTag("toggle_empty_taxonomies"),
                                                )
                                            }
                                        }
                                    }
                                    items(combined, key = { "${it.second}_${it.first}" }) { (label, isPlat, count) ->
                                        CollectionIndexRow(
                                            title = label,
                                            subtitle = "$count titles",
                                            badge = if (isPlat) "PLATFORM" else "GENRE",
                                            onClick = { activeView = ActiveCollectionView.Taxonomy(label, isPlat) },
                                        )
                                    }
                                }
                            }
                        }

                        3 -> {
                            if (isGridMode) {
                                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                                    val columns = if (maxWidth >= 600.dp) 3 else 2
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(columns),
                                        contentPadding = PaddingValues(bottom = 24.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        items(artists, key = { it.id }) { artist ->
                                            val inLibraryCount = artist.credits.count { mediaStates[it]?.statusTag != null }
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onOpenArtist(artist.id) },
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, ext.hairlineBorder),
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(14.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    MonogramAvatar(name = artist.name, imageUrl = artist.profileImageUrl, size = 56.dp)
                                                    Text(
                                                        text = artist.name,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = "${artist.primaryRole} · ${artist.credits.size} titles",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = ext.mutedText,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    HairlineBadge(text = if (inLibraryCount > 0) "$inLibraryCount TRACKED" else "PROFILE")
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(bottom = 24.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    items(artists, key = { it.id }) { artist ->
                                        val inLibraryCount = artist.credits.count { mediaStates[it]?.statusTag != null }
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onOpenArtist(artist.id) },
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, ext.hairlineBorder),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                MonogramAvatar(name = artist.name, imageUrl = artist.profileImageUrl, size = 44.dp)
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(artist.name, style = MaterialTheme.typography.titleMedium)
                                                    Text(
                                                        "${artist.primaryRole} · ${artist.credits.size} titles ($inLibraryCount tracked)",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = ext.mutedText,
                                                    )
                                                }
                                                HairlineBadge(text = "PROFILE")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                is ActiveCollectionView.Playlist -> {
                    val playlist = playlists.firstOrNull { it.id == view.playlistId }
                    if (playlist == null) {
                        activeView = ActiveCollectionView.Root
                    } else {
                        val rawEntries = playlist.mediaIds.mapNotNull { mediaById[it] }
                        val orderedEntries = remember(playlist, rawEntries, mediaStates) {
                            when (playlist.sortMode) {
                                PlaylistSortMode.CUSTOM -> rawEntries
                                PlaylistSortMode.MEDIA_TYPE -> rawEntries.sortedBy { it.mediaType.label }
                                PlaylistSortMode.GENRE_PLATFORM -> rawEntries.sortedBy { "${it.platform}_${it.genres.firstOrNull().orEmpty()}" }
                                PlaylistSortMode.CREATOR -> rawEntries.sortedBy { it.director }
                                PlaylistSortMode.YEAR -> rawEntries.sortedByDescending { it.releaseYear }
                                PlaylistSortMode.RATING -> rawEntries.sortedByDescending { mediaStates[it.id]?.rating ?: 0 }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = { activeView = ActiveCollectionView.Root }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to collection")
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(playlist.name, style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        "${orderedEntries.size} items",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.mutedText,
                                    )
                                    HairlineBadge(
                                        text = if (playlist.isPublic) "PUBLIC" else "PRIVATE",
                                        filled = playlist.isPublic,
                                    )
                                }
                            }
                            IconButton(onClick = { isGridMode = !isGridMode }) {
                                Icon(
                                    imageVector = if (isGridMode) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                                    contentDescription = "Toggle grid or list",
                                )
                            }
                        }

                        if (playlist.description.isNotBlank()) {
                            Text(
                                text = playlist.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DropdownSelector(
                                label = "Sort Collection",
                                currentValue = playlist.sortMode.label,
                                options = PlaylistSortMode.entries,
                                optionLabel = { it.label },
                                onSelect = { mode -> onUpdatePlaylistSort(playlist, mode) },
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                onClick = { onTogglePlaylistVisibility(playlist, !playlist.isPublic) },
                                modifier = Modifier.testTag("toggle_collection_public_detail"),
                            ) {
                                Icon(
                                    imageVector = if (playlist.isPublic) Icons.Outlined.Public else Icons.Outlined.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (playlist.isPublic) "Public" else "Private",
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (orderedEntries.isEmpty()) {
                            EmptyCollectionCard(
                                title = "Collection is empty",
                                subtitle = "Open any title in Explore and add it to this collection.",
                                buttonLabel = "Back to Collection",
                                onAction = { activeView = ActiveCollectionView.Root },
                            )
                        } else if (isGridMode) {
                            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                                val columns = if (maxWidth >= 600.dp) 3 else 2
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(columns),
                                    contentPadding = PaddingValues(bottom = 24.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(orderedEntries, key = { it.id }) { entry ->
                                        MediaGridCard(
                                            entry = entry,
                                            state = mediaStates[entry.id],
                                            playlists = playlists,
                                            grayscaleArtwork = prefs.grayscaleArtwork,
                                            compactDensity = prefs.compactDensity,
                                            hideRatings = prefs.hideRatingsOnCards,
                                            onClick = { onOpenDetail(entry.id) },
                                            onStatusChange = { tag -> onStatusChange(entry.id, tag) },
                                            onTogglePlaylist = { pl -> onTogglePlaylistMedia(pl, entry.id) },
                                        )
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                itemsIndexed(orderedEntries, key = { _, e -> e.id }) { idx, entry ->
                                    MediaRowItem(
                                        entry = entry,
                                        state = mediaStates[entry.id],
                                        playlists = playlists,
                                        grayscaleArtwork = prefs.grayscaleArtwork,
                                        compactDensity = prefs.compactDensity,
                                        hideRatings = prefs.hideRatingsOnCards,
                                        onClick = { onOpenDetail(entry.id) },
                                        onStatusChange = { tag -> onStatusChange(entry.id, tag) },
                                        onTogglePlaylist = { pl -> onTogglePlaylistMedia(pl, entry.id) },
                                        trailingContent = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (playlist.sortMode == PlaylistSortMode.CUSTOM) {
                                                    IconButton(
                                                        onClick = { onMovePlaylistItem(playlist, idx, idx - 1) },
                                                        enabled = idx > 0,
                                                    ) {
                                                        Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                                    }
                                                    IconButton(
                                                        onClick = { onMovePlaylistItem(playlist, idx, idx + 1) },
                                                        enabled = idx < orderedEntries.lastIndex,
                                                    ) {
                                                        Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                                IconButton(onClick = { onTogglePlaylistMedia(playlist, entry.id) }) {
                                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove from collection", modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                is ActiveCollectionView.Status -> {
                    val items = catalog.filter { mediaStates[it.id]?.statusTag == view.tag }
                    CollectionDetailEntries(
                        title = view.tag.label,
                        subtitle = "${items.size} titles",
                        entries = items,
                        isGridMode = isGridMode,
                        mediaStates = mediaStates,
                        playlists = playlists,
                        prefs = prefs,
                        onToggleGrid = { isGridMode = !isGridMode },
                        onBack = { activeView = ActiveCollectionView.Root },
                        onOpenDetail = onOpenDetail,
                        onStatusChange = onStatusChange,
                        onTogglePlaylist = onTogglePlaylistMedia,
                        modifier = Modifier.weight(1f),
                    )
                }

                is ActiveCollectionView.Taxonomy -> {
                    val items = catalog.filter { entry ->
                        if (view.isPlatform) entry.platform == view.label
                        else entry.genres.any { it.equals(view.label, ignoreCase = true) }
                    }
                    CollectionDetailEntries(
                        title = view.label,
                        subtitle = "${items.size} titles",
                        entries = items,
                        isGridMode = isGridMode,
                        mediaStates = mediaStates,
                        playlists = playlists,
                        prefs = prefs,
                        onToggleGrid = { isGridMode = !isGridMode },
                        onBack = { activeView = ActiveCollectionView.Root },
                        onOpenDetail = onOpenDetail,
                        onStatusChange = onStatusChange,
                        onTogglePlaylist = onTogglePlaylistMedia,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (activeView == ActiveCollectionView.Root && sectionTab == 0) {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp)
                    .testTag("create_playlist_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Create collection",
                )
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Collection") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = createName,
                        onValueChange = { createName = it },
                        label = { Text("Collection Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = createDescription,
                        onValueChange = { createDescription = it },
                        label = { Text("Description (optional)") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Publish Publicly", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Share this collection in Explore & on your profile.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                            )
                        }
                        Switch(
                            checked = createIsPublic,
                            onCheckedChange = { createIsPublic = it },
                            modifier = Modifier.testTag("create_collection_public_switch"),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (createName.isNotBlank()) {
                            onCreatePlaylist(createName, createIsPublic, createDescription)
                            createName = ""
                            createDescription = ""
                            createIsPublic = false
                            showCreateDialog = false
                        }
                    },
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            },
        )
    }

    editingPlaylist?.let { target ->
        AlertDialog(
            onDismissRequest = { editingPlaylist = null },
            title = { Text("Edit Collection") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Collection Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = editDescription,
                        onValueChange = { editDescription = it },
                        label = { Text("Description") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Public Visibility", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Anyone signed in can browse this collection.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                            )
                        }
                        Switch(
                            checked = editIsPublic,
                            onCheckedChange = { editIsPublic = it },
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editName.isNotBlank()) {
                            onUpdatePlaylistDetails(target, editName, editDescription, editIsPublic)
                            editingPlaylist = null
                        }
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingPlaylist = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun CollectionGridCard(
    playlist: PlaylistCollection,
    posterUrls: List<String>,
    grayscaleArtwork: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onTogglePublic: () -> Unit,
    onDelete: () -> Unit,
) {
    val ext = LocalMonologColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("playlist_card_${playlist.id}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.hairlineBorder),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.95f),
            ) {
                CollectionPosterMosaic(
                    posterUrls = posterUrls,
                    grayscaleArtwork = grayscaleArtwork,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                    HairlineBadge(
                        text = if (playlist.isPublic) "PUBLIC" else "PRIVATE",
                        filled = playlist.isPublic,
                    )
                }
            }
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${playlist.mediaIds.size} titles · ${playlist.sortMode.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.mutedText,
                    maxLines = 1,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onTogglePublic) {
                        Icon(
                            imageVector = if (playlist.isPublic) Icons.Outlined.Public else Icons.Outlined.Lock,
                            contentDescription = if (playlist.isPublic) "Make private" else "Make public",
                            modifier = Modifier.size(18.dp),
                            tint = if (playlist.isPublic) MaterialTheme.colorScheme.primary else ext.mutedText,
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit ${playlist.name}", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ${playlist.name}", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionListCard(
    playlist: PlaylistCollection,
    posterUrls: List<String>,
    grayscaleArtwork: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onTogglePublic: () -> Unit,
    onDelete: () -> Unit,
) {
    val ext = LocalMonologColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("playlist_card_${playlist.id}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.hairlineBorder),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CollectionPosterMosaic(
                posterUrls = posterUrls,
                grayscaleArtwork = grayscaleArtwork,
                modifier = Modifier
                    .width(68.dp)
                    .aspectRatio(0.84f),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HairlineBadge(
                        text = if (playlist.isPublic) "PUBLIC" else "PRIVATE",
                        filled = playlist.isPublic,
                    )
                }
                Text(playlist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${playlist.mediaIds.size} titles · Sort: ${playlist.sortMode.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.mutedText,
                )
            }
            IconButton(onClick = onTogglePublic) {
                Icon(
                    imageVector = if (playlist.isPublic) Icons.Outlined.Public else Icons.Outlined.Lock,
                    contentDescription = if (playlist.isPublic) "Make private" else "Make public",
                    modifier = Modifier.size(18.dp),
                    tint = if (playlist.isPublic) MaterialTheme.colorScheme.primary else ext.mutedText,
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Outlined.Edit, contentDescription = "Edit ${playlist.name}", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ${playlist.name}", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun CollectionIndexRow(
    title: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit,
) {
    val ext = LocalMonologColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.hairlineBorder),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            }
            HairlineBadge(text = badge)
        }
    }
}

@Composable
private fun CollectionIndexGridCard(
    title: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit,
) {
    val ext = LocalMonologColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.hairlineBorder),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HairlineBadge(text = badge, filled = badge.length <= 2)
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                minLines = 1,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CollectionDetailEntries(
    title: String,
    subtitle: String,
    entries: List<MediaEntry>,
    isGridMode: Boolean,
    mediaStates: Map<String, UserMediaState>,
    playlists: List<PlaylistCollection>,
    prefs: UserPreferences,
    onToggleGrid: () -> Unit,
    onBack: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onStatusChange: (String, StatusTag?) -> Unit,
    onTogglePlaylist: (PlaylistCollection, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to collection")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.headlineMedium)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
            }
            IconButton(onClick = onToggleGrid) {
                Icon(
                    imageVector = if (isGridMode) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                    contentDescription = "Toggle grid or list",
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (entries.isEmpty()) {
            EmptyCollectionCard(
                title = "No titles in $title",
                subtitle = "Tag titles in Explore to populate this collection group.",
                buttonLabel = "Back to Collection",
                onAction = onBack,
            )
        } else if (isGridMode) {
            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                val columns = if (maxWidth >= 600.dp) 3 else 2
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(entries, key = { it.id }) { entry ->
                        MediaGridCard(
                            entry = entry,
                            state = mediaStates[entry.id],
                            playlists = playlists,
                            grayscaleArtwork = prefs.grayscaleArtwork,
                            compactDensity = prefs.compactDensity,
                            hideRatings = prefs.hideRatingsOnCards,
                            onClick = { onOpenDetail(entry.id) },
                            onStatusChange = { tag -> onStatusChange(entry.id, tag) },
                            onTogglePlaylist = { pl -> onTogglePlaylist(pl, entry.id) },
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(entries, key = { it.id }) { entry ->
                    MediaRowItem(
                        entry = entry,
                        state = mediaStates[entry.id],
                        playlists = playlists,
                        grayscaleArtwork = prefs.grayscaleArtwork,
                        compactDensity = prefs.compactDensity,
                        hideRatings = prefs.hideRatingsOnCards,
                        onClick = { onOpenDetail(entry.id) },
                        onStatusChange = { tag -> onStatusChange(entry.id, tag) },
                        onTogglePlaylist = { pl -> onTogglePlaylist(pl, entry.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyCollectionCard(
    title: String,
    subtitle: String,
    buttonLabel: String,
    onAction: () -> Unit,
) {
    val ext = LocalMonologColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.hairlineBorder),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
            OutlinedButton(onClick = onAction) { Text(buttonLabel) }
        }
    }
}
