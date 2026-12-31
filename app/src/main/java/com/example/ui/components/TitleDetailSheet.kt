package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.ArtistProfile
import com.example.data.model.CreditMember
import com.example.data.model.MediaEntry
import com.example.data.model.PlaylistCollection
import com.example.data.model.PublicReviewItem
import com.example.data.model.StatusTag
import com.example.data.model.TvEpisode
import com.example.data.model.UserMediaState
import com.example.ui.theme.LocalMonologColors
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TitleDetailSheet(
    entry: MediaEntry,
    mediaById: Map<String, MediaEntry>,
    artistById: Map<String, ArtistProfile>,
    state: UserMediaState?,
    playlists: List<PlaylistCollection>,
    communityReviews: List<PublicReviewItem>,
    isOmdbConfigured: Boolean,
    grayscaleArtwork: Boolean,
    episodeProgress: Map<String, Set<String>> = emptyMap(),
    onSetEpisodeWatched: (String, Int, Int, Boolean) -> Unit = { _, _, _, _ -> },
    onSetSeasonProgress: (String, Int, List<TvEpisode>, Int) -> Unit = { _, _, _, _ -> },
    onDismiss: () -> Unit,
    onStatusSelected: (StatusTag?) -> Unit,
    onTogglePlaylist: (PlaylistCollection) -> Unit,
    onCreatePlaylistWithMedia: (String) -> Unit,
    onSaveReview: (Int?, String) -> Unit,
    onDeleteReview: () -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPublicProfile: (String) -> Unit,
    onSelectSimilar: (String) -> Unit,
) {
    val ext = LocalMonologColors.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    BackHandler(onBack = onDismiss)

    var selectedRating by remember(entry.id, state?.rating) { mutableStateOf(state?.rating) }
    var reviewText by remember(entry.id, state?.reviewText) { mutableStateOf(state?.reviewText.orEmpty()) }
    var isEditingReview by remember(entry.id) { mutableStateOf(false) }
    var showAllCast by remember(entry.id) { mutableStateOf(false) }
    var showAllCrew by remember(entry.id) { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var showNewPlaylistRow by remember { mutableStateOf(false) }
    var collectionMenuExpanded by remember { mutableStateOf(false) }
    var showDeleteReviewConfirm by remember { mutableStateOf(false) }
    var pendingRemoveFromCollection by remember { mutableStateOf<PlaylistCollection?>(null) }
    var showAddToCollectionPicker by remember { mutableStateOf(false) }
    var showFullDescription by remember(entry.id) { mutableStateOf(false) }
    var selectedSeasonNumber by remember(entry.id) { mutableStateOf<Int?>(null) }
    var episodeAscending by remember(entry.id) { mutableStateOf(true) }

    val relatedIds = remember(entry.relatedItems) { entry.relatedItems.map { it.id }.toSet() }
    val similarEntries = remember(entry.id, entry.similarIds, mediaById, relatedIds) {
        val explicit = entry.similarIds.mapNotNull { mediaById[it] }.filter { it.id !in relatedIds && it.id != entry.id }
        if (explicit.isNotEmpty()) explicit
        else mediaById.values
            .filter { it.id != entry.id && it.id !in relatedIds && it.genres.intersect(entry.genres.toSet()).isNotEmpty() }
            .take(8)
    }

    val matchingReviews = remember(communityReviews, entry.id) {
        communityReviews.filter { it.mediaId == entry.id }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                        onDismiss()
                        true
                    } else false
                }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(modifier = Modifier.weight(1f)) {
                    EditorialPoster(
                        entry = entry,
                        grayscaleArtwork = grayscaleArtwork,
                        showEditorialOverlay = false,
                        modifier = Modifier
                            .width(104.dp)
                            .aspectRatio(0.72f),
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            HairlineBadge(text = entry.mediaType.label.uppercase(), filled = true)
                            if (entry.platform.isNotBlank()) {
                                HairlineBadge(text = entry.platform)
                            }
                        }
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = "${if (entry.releaseYear > 0) "${entry.releaseYear} · " else ""}${entry.durationLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.mutedText,
                        )
                        if (entry.director.isNotBlank()) {
                            Text(
                                text = "By ${entry.director}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_title_detail"),
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close detail")
                }
            }

            if (!entry.detailsHydrated) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (isSafeYouTubeTrailerUrl(entry.trailerUrl)) {
                Button(
                    onClick = { openYouTubeTrailer(context, entry.trailerUrl) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("watch_trailer_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = if (entry.trailerLabel.isNotBlank()) "Watch Trailer · ${entry.trailerLabel}" else "Watch Trailer on YouTube",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }

            // External Platform Ratings Strip (TMDB/AniList, IMDb, Rotten Tomatoes, Metacritic)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "RATINGS",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.mutedText,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    entry.voteAverage?.let { avg ->
                        ExternalRatingBadge(
                            source = if (entry.mediaType.label == "Anime") "ANILIST" else "TMDB",
                            score = String.format(Locale.US, "%.1f/10", avg),
                        )
                    }
                    ExternalRatingBadge(
                        source = "IMDb",
                        score = entry.imdbRating.ifBlank { "—" },
                    )
                    ExternalRatingBadge(
                        source = "ROTTEN TOMATOES",
                        score = entry.rottenTomatoesScore.ifBlank { "—" },
                    )
                    ExternalRatingBadge(
                        source = "METACRITIC",
                        score = entry.metacriticScore.ifBlank { "—" },
                    )
                }
                if (!isOmdbConfigured && entry.imdbRating.isBlank() && entry.rottenTomatoesScore.isBlank()) {
                    Text(
                        text = "Add OMDB_API_KEY in your .env / Secrets to load live IMDb, Rotten Tomatoes, and Metacritic scores.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText,
                    )
                }
            }

            // Genres
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                entry.genres.forEach { genre ->
                    HairlineBadge(text = genre)
                }
            }

            // Synopsis
            val fullDescription = remember(entry) {
                buildString {
                    if (entry.synopsis.isNotBlank()) append(entry.synopsis)
                    if (entry.director.isNotBlank()) {
                        if (isNotEmpty()) append("\n\n")
                        append("Directed by ${entry.director}.")
                    }
                    if (entry.genres.isNotEmpty()) {
                        if (isNotEmpty()) append("\n\n")
                        append("Genres: ${entry.genres.joinToString(", ")}.")
                    }
                    if (entry.moodTags.isNotEmpty()) {
                        if (isNotEmpty()) append("\n\n")
                        append("Mood: ${entry.moodTags.joinToString(", ")}.")
                    }
                    if (entry.platform.isNotBlank()) {
                        if (isNotEmpty()) append("\n\n")
                        append("Available on ${entry.platform}.")
                    }
                }.ifBlank { "No description is available for this title yet." }
            }
            Text(
                text = fullDescription,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (showFullDescription) Int.MAX_VALUE else 4,
                overflow = TextOverflow.Ellipsis,
            )
            if (fullDescription.length > 180) {
                TextButton(
                    onClick = { showFullDescription = !showFullDescription },
                    modifier = Modifier.testTag("title_description_toggle"),
                ) {
                    Text(if (showFullDescription) "View Less" else "View More")
                }
            }

            if (entry.seasons.isNotEmpty()) {
                val watchedForShow = episodeProgress[entry.id].orEmpty()
                val effectiveSeasonNumber = selectedSeasonNumber
                    ?: entry.seasons.firstOrNull { it.seasonNumber > 0 }?.seasonNumber
                    ?: entry.seasons.first().seasonNumber
                val selectedSeason = entry.seasons.firstOrNull { it.seasonNumber == effectiveSeasonNumber }
                    ?: entry.seasons.first()
                val orderedEpisodes = if (episodeAscending) {
                    selectedSeason.episodes.sortedBy { it.episodeNumber }
                } else {
                    selectedSeason.episodes.sortedByDescending { it.episodeNumber }
                }
                val watchedCount = selectedSeason.episodes.count { ep ->
                    "${selectedSeason.seasonNumber}:${ep.episodeNumber}" in watchedForShow
                }
                var dialValue by remember(selectedSeason.seasonNumber, watchedCount) {
                    mutableFloatStateOf(watchedCount.toFloat())
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tv_episode_tracker"),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "SEASONS & EPISODES",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.mutedText,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        entry.seasons.forEach { season ->
                            val selected = season.seasonNumber == selectedSeason.seasonNumber
                            FilterChip(
                                selected = selected,
                                onClick = { selectedSeasonNumber = season.seasonNumber },
                                label = {
                                    Text(
                                        if (season.seasonNumber == 0) "Specials" else "S${season.seasonNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                modifier = Modifier.testTag("season_chip_${season.seasonNumber}"),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedSeason.name.ifBlank { "Season ${selectedSeason.seasonNumber}" },
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "$watchedCount of ${selectedSeason.episodes.size} watched",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.mutedText,
                            )
                        }
                        TextButton(
                            onClick = { episodeAscending = !episodeAscending },
                            modifier = Modifier.testTag("episode_sort_toggle"),
                        ) {
                            Text(if (episodeAscending) "Ascending" else "Descending")
                        }
                    }
                    if (selectedSeason.overview.isNotBlank()) {
                        Text(
                            text = selectedSeason.overview,
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText,
                        )
                    }
                    if (selectedSeason.episodes.isNotEmpty()) {
                        Text(
                            text = "DIAL WATCHED EPISODES · ${dialValue.roundToInt()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.mutedText,
                        )
                        Slider(
                            value = dialValue,
                            onValueChange = { dialValue = it },
                            valueRange = 0f..selectedSeason.episodes.size.toFloat(),
                            steps = (selectedSeason.episodes.size - 1).coerceAtLeast(0),
                            onValueChangeFinished = {
                                onSetSeasonProgress(
                                    entry.id,
                                    selectedSeason.seasonNumber,
                                    selectedSeason.episodes,
                                    dialValue.roundToInt(),
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("season_episode_dial"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onSetSeasonProgress(
                                        entry.id,
                                        selectedSeason.seasonNumber,
                                        selectedSeason.episodes,
                                        selectedSeason.episodes.size,
                                    )
                                },
                                modifier = Modifier.weight(1f).testTag("mark_season_finished"),
                            ) {
                                Text("Mark Season Finished")
                            }
                            OutlinedButton(
                                onClick = {
                                    onSetSeasonProgress(
                                        entry.id,
                                        selectedSeason.seasonNumber,
                                        selectedSeason.episodes,
                                        0,
                                    )
                                },
                                modifier = Modifier.testTag("clear_season_progress"),
                            ) {
                                Text("Clear")
                            }
                        }
                    }
                    orderedEpisodes.forEach { episode ->
                        val watched = "${selectedSeason.seasonNumber}:${episode.episodeNumber}" in watchedForShow
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetEpisodeWatched(
                                        entry.id,
                                        selectedSeason.seasonNumber,
                                        episode.episodeNumber,
                                        !watched,
                                    )
                                }
                                .testTag("episode_${selectedSeason.seasonNumber}_${episode.episodeNumber}"),
                            shape = RoundedCornerShape(10.dp),
                            color = ext.elevatedSurface,
                            border = BorderStroke(1.dp, ext.hairlineBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Checkbox(
                                    checked = watched,
                                    onCheckedChange = { checked ->
                                        onSetEpisodeWatched(
                                            entry.id,
                                            selectedSeason.seasonNumber,
                                            episode.episodeNumber,
                                            checked,
                                        )
                                    },
                                )
                                Column(
                                    modifier = Modifier.weight(1f).padding(top = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "E${episode.episodeNumber} · ${episode.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    if (episode.overview.isNotBlank()) {
                                        Text(
                                            text = episode.overview,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.mutedText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (episode.airDate.isNotBlank()) {
                                        Text(
                                            text = episode.airDate,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.mutedText.copy(alpha = 0.8f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = ext.hairlineBorder)
            }

            // 1-to-1 Status Tag Switcher
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "STATUS (1-TO-1 EXCLUSIVE)",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.mutedText,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusTag.entries.forEach { tag ->
                        val active = state?.statusTag == tag
                        FilterChip(
                            selected = active,
                            onClick = { onStatusSelected(if (active) null else tag) },
                            label = { Text(tag.label) },
                            leadingIcon = if (active) {
                                { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier.testTag("status_chip_${tag.name}"),
                        )
                    }
                }
            }

            HorizontalDivider(color = ext.hairlineBorder)

            // Collection selector dropdown
            val selectedCollections = playlists.filter { entry.id in it.mediaIds }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "COLLECTIONS",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.mutedText,
                    )
                    TextButton(
                        onClick = { showNewPlaylistRow = !showNewPlaylistRow },
                        modifier = Modifier.testTag("title_new_collection_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("New Collection", modifier = Modifier.padding(start = 4.dp))
                    }
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { collectionMenuExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("title_collection_dropdown"),
                    ) {
                        Text(
                            text = when {
                                selectedCollections.isEmpty() -> "Add to a collection"
                                selectedCollections.size == 1 -> "In ${selectedCollections.first().name}"
                                else -> "In ${selectedCollections.size} collections: ${selectedCollections.joinToString(", ") { it.name }}"
                            },
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Choose collection")
                    }
                    DropdownMenu(
                        expanded = collectionMenuExpanded,
                        onDismissRequest = { collectionMenuExpanded = false },
                    ) {
                        if (playlists.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("No collections yet") },
                                enabled = false,
                                onClick = {},
                            )
                        }
                        playlists.forEach { pl ->
                            val checked = entry.id in pl.mediaIds
                            DropdownMenuItem(
                                leadingIcon = {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = null,
                                    )
                                },
                                text = {
                                    Column {
                                        Text(pl.name, maxLines = 1)
                                        Text(
                                            if (pl.isPublic) "Public · ${pl.mediaIds.size} titles" else "Private · ${pl.mediaIds.size} titles",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.mutedText,
                                        )
                                    }
                                },
                                onClick = {
                                    if (checked) {
                                        pendingRemoveFromCollection = pl
                                    } else {
                                        onTogglePlaylist(pl)
                                    }
                                    collectionMenuExpanded = false
                                },
                                modifier = Modifier.testTag("title_collection_option_${pl.id}"),
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                            text = { Text("New Collection…") },
                            onClick = {
                                collectionMenuExpanded = false
                                showNewPlaylistRow = true
                            },
                        )
                    }
                }

                if (showNewPlaylistRow) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = newPlaylistName,
                            onValueChange = { newPlaylistName = it },
                            label = { Text("Collection name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                if (newPlaylistName.isNotBlank()) {
                                    onCreatePlaylistWithMedia(newPlaylistName)
                                    newPlaylistName = ""
                                    showNewPlaylistRow = false
                                }
                            },
                        ) { Text("Create") }
                    }
                }
            }

            HorizontalDivider(color = ext.hairlineBorder)

            // Personal Rating & Review (Read-only card/placeholder by default with Edit / Write Review button)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "YOUR RATING & REVIEW",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.mutedText,
                    )
                    if (!isEditingReview) {
                        val hasExisting = state?.rating != null || !state?.reviewText.isNullOrBlank()
                        OutlinedButton(
                            onClick = {
                                selectedRating = state?.rating
                                reviewText = state?.reviewText.orEmpty()
                                isEditingReview = true
                            },
                            modifier = Modifier.testTag("edit_review_button"),
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (hasExisting) "Edit" else "Write Review",
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                }

                if (!isEditingReview) {
                    val savedRating = state?.rating
                    val savedText = state?.reviewText.orEmpty()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ext.elevatedSurface,
                        border = BorderStroke(1.dp, ext.hairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedRating = state?.rating
                                reviewText = state?.reviewText.orEmpty()
                                isEditingReview = true
                            }
                            .testTag("review_placeholder_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (savedRating != null || savedText.isNotBlank()) {
                                if (savedRating != null) {
                                    HairlineBadge(text = "★ $savedRating / 10", filled = true)
                                }
                                Text(
                                    text = savedText.ifBlank { "Rated $savedRating/10 — tap Edit to add written thoughts." },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            } else {
                                Text(
                                    text = "No review yet",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Tap Write Review to rate this title and share your thoughts in Explore → Reviews.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText,
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        (1..10).forEach { score ->
                            val chosen = selectedRating == score
                            FilterChip(
                                selected = chosen,
                                onClick = { selectedRating = if (chosen) null else score },
                                label = { Text("$score") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier.testTag("rating_score_$score"),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = reviewText,
                        onValueChange = { reviewText = it },
                        label = { Text("Write a review (published to Explore → Reviews)") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("review_editor_input"),
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = {
                                onSaveReview(selectedRating, reviewText)
                                isEditingReview = false
                            },
                            modifier = Modifier.testTag("save_review_button"),
                        ) {
                            Text("Save")
                        }
                        OutlinedButton(
                            onClick = {
                                selectedRating = state?.rating
                                reviewText = state?.reviewText.orEmpty()
                                isEditingReview = false
                            },
                            modifier = Modifier.testTag("cancel_review_button"),
                        ) {
                            Text("Cancel")
                        }
                        if (state?.rating != null || !state?.reviewText.isNullOrBlank()) {
                            TextButton(
                                onClick = { showDeleteReviewConfirm = true },
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Delete", modifier = Modifier.padding(start = 4.dp))
                            }
                        }
                    }
                }
            }

            // Community Reviews for this title
            HorizontalDivider(color = ext.hairlineBorder)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "COMMUNITY REVIEWS (${matchingReviews.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.mutedText,
                )
                if (matchingReviews.isEmpty()) {
                    Text(
                        text = "No community reviews yet. Save your review above to be the first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                } else {
                    matchingReviews.forEach { rev ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = ext.elevatedSurface,
                            border = BorderStroke(1.dp, ext.hairlineBorder),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable {
                                                if (rev.userId.isNotBlank()) onOpenPublicProfile(rev.userId)
                                            }
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        MonogramAvatar(name = rev.authorName, imageUrl = rev.authorAvatar, size = 28.dp)
                                        Column {
                                            Text(rev.authorName, style = MaterialTheme.typography.titleSmall)
                                            Text(rev.authorHandle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    rev.rating?.let { score ->
                                        HairlineBadge(text = "★ $score/10", filled = true)
                                    }
                                }
                                Text(
                                    text = rev.reviewText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            // Full Grouped Cast & Crew Lists
            val resolvedCast = remember(entry.id, entry.castMembers, entry.castIds, artistById) {
                if (entry.castMembers.isNotEmpty()) {
                    entry.castMembers
                } else {
                    entry.castIds.mapNotNull { artistById[it] }
                        .filterNot { it.primaryRole.contains("director", ignoreCase = true) || it.primaryRole.contains("creator", ignoreCase = true) }
                        .map { CreditMember(it.id, it.name, it.primaryRole, "Cast", it.profileImageUrl, isCrew = false) }
                }
            }
            val resolvedCrew = remember(entry.id, entry.crewMembers, entry.castIds, artistById) {
                if (entry.crewMembers.isNotEmpty()) {
                    entry.crewMembers
                } else {
                    entry.castIds.mapNotNull { artistById[it] }
                        .filter { it.primaryRole.contains("director", ignoreCase = true) || it.primaryRole.contains("creator", ignoreCase = true) }
                        .map { CreditMember(it.id, it.name, it.primaryRole, "Crew", it.profileImageUrl, isCrew = true) }
                }
            }

            if (resolvedCast.isNotEmpty() || resolvedCrew.isNotEmpty()) {
                HorizontalDivider(color = ext.hairlineBorder)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (resolvedCast.isNotEmpty()) {
                        val visibleCast = if (showAllCast) resolvedCast else resolvedCast.take(8)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("CAST (${resolvedCast.size})", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                            if (resolvedCast.size > 8) {
                                TextButton(onClick = { showAllCast = !showAllCast }) {
                                    Text(if (showAllCast) "Show Less" else "Show All")
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            visibleCast.forEachIndexed { idx, member ->
                                CreditMemberRow(
                                    member = member,
                                    onClick = { if (member.artistId.isNotBlank()) onOpenArtist(member.artistId) },
                                    modifier = Modifier.testTag("cast_member_${idx}_${member.artistId}"),
                                )
                            }
                        }
                    }

                    if (resolvedCrew.isNotEmpty()) {
                        val visibleCrew = if (showAllCrew) resolvedCrew else resolvedCrew.take(8)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("CREW (${resolvedCrew.size})", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                            if (resolvedCrew.size > 8) {
                                TextButton(onClick = { showAllCrew = !showAllCrew }) {
                                    Text(if (showAllCrew) "Show Less" else "Show All")
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            visibleCrew.forEachIndexed { idx, member ->
                                CreditMemberRow(
                                    member = member,
                                    onClick = { if (member.artistId.isNotBlank()) onOpenArtist(member.artistId) },
                                    modifier = Modifier.testTag("crew_member_${idx}_${member.artistId}"),
                                )
                            }
                        }
                    }
                }
            }

            // Related Films / Seasons / Franchise (Distinct from Similar Titles)
            if (entry.relatedItems.isNotEmpty()) {
                HorizontalDivider(color = ext.hairlineBorder)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "RELATED FILMS & SEASONS",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.mutedText,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(entry.relatedItems, key = { it.id }) { rel ->
                            Surface(
                                modifier = Modifier
                                    .width(136.dp)
                                    .then(
                                        if (rel.isNavigable) Modifier.clickable { onSelectSimilar(rel.id) }
                                        else Modifier,
                                    )
                                    .testTag("related_item_${rel.id}"),
                                shape = RoundedCornerShape(10.dp),
                                color = ext.elevatedSurface,
                                border = BorderStroke(1.dp, ext.hairlineBorder),
                            ) {
                                Column {
                                    if (rel.posterUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(rel.posterUrl)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = rel.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(0.72f),
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        HairlineBadge(text = rel.relationType.uppercase())
                                        Text(
                                            text = rel.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (rel.subtitle.isNotBlank()) {
                                            Text(
                                                text = rel.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ext.mutedText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Similar Titles Carousel
            if (similarEntries.isNotEmpty()) {
                HorizontalDivider(color = ext.hairlineBorder)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "SIMILAR FILMS & SHOWS",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.mutedText,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(similarEntries, key = { it.id }) { sim ->
                            Surface(
                                modifier = Modifier
                                    .width(128.dp)
                                    .clickable { onSelectSimilar(sim.id) },
                                shape = RoundedCornerShape(10.dp),
                                color = ext.elevatedSurface,
                                border = BorderStroke(1.dp, ext.hairlineBorder),
                            ) {
                                Column {
                                    EditorialPoster(
                                        entry = sim,
                                        grayscaleArtwork = grayscaleArtwork,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(0.75f),
                                    )
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = sim.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = listOfNotNull(sim.mediaType.label, sim.releaseYear.takeIf { it > 0 }?.toString()).joinToString(" · "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.mutedText,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
        FloatingActionButton(
            onClick = { showAddToCollectionPicker = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("title_add_to_collection_fab"),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Add to collection")
        }
        }
    }

    if (showAddToCollectionPicker) {
        AddToCollectionDialog(
            media = entry,
            playlists = playlists,
            onTogglePlaylist = onTogglePlaylist,
            onCreateCollection = { name, _ -> onCreatePlaylistWithMedia(name) },
            onDismiss = { showAddToCollectionPicker = false },
        )
    }

    if (showDeleteReviewConfirm) {
        ConfirmDeleteDialog(
            title = "Delete your review?",
            message = "Your rating and written review for \"${entry.title}\" will be removed.",
            confirmLabel = "Delete Review",
            onConfirm = {
                showDeleteReviewConfirm = false
                selectedRating = null
                reviewText = ""
                isEditingReview = false
                onDeleteReview()
            },
            onDismiss = { showDeleteReviewConfirm = false },
        )
    }

    pendingRemoveFromCollection?.let { playlist ->
        ConfirmDeleteDialog(
            title = "Remove from collection?",
            message = "\"${entry.title}\" will be removed from \"${playlist.name}\".",
            confirmLabel = "Remove",
            onConfirm = {
                pendingRemoveFromCollection = null
                onTogglePlaylist(playlist)
            },
            onDismiss = { pendingRemoveFromCollection = null },
        )
    }
}

@Composable
private fun CreditMemberRow(
    member: CreditMember,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (member.artistId.isNotBlank()) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(10.dp),
        color = ext.elevatedSurface,
        border = BorderStroke(1.dp, ext.hairlineBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MonogramAvatar(name = member.name, imageUrl = member.profileImageUrl, size = 38.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = member.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (member.role.isNotBlank()) {
                    Text(
                        text = member.role,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (member.artistId.isNotBlank()) {
                HairlineBadge(text = if (member.isCrew) "CREW" else "CAST")
            }
        }
    }
}

@Composable
private fun ExternalRatingBadge(
    source: String,
    score: String,
) {
    val ext = LocalMonologColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ext.elevatedSurface,
        border = BorderStroke(1.dp, ext.hairlineBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = source,
                style = MaterialTheme.typography.labelSmall,
                color = ext.mutedText,
                maxLines = 1,
            )
            Text(
                text = score,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}
