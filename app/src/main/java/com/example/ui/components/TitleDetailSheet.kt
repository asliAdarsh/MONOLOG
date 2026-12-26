package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ArtistProfile
import com.example.data.model.MediaEntry
import com.example.data.model.PlaylistCollection
import com.example.data.model.PublicReviewItem
import com.example.data.model.StatusTag
import com.example.data.model.UserMediaState
import com.example.ui.theme.LocalMonologColors
import java.util.Locale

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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    BackHandler(onBack = onDismiss)

    var selectedRating by remember(entry.id, state?.rating) { mutableStateOf(state?.rating) }
    var reviewText by remember(entry.id, state?.reviewText) { mutableStateOf(state?.reviewText.orEmpty()) }
    var newPlaylistName by remember { mutableStateOf("") }
    var showNewPlaylistRow by remember { mutableStateOf(false) }

    val similarEntries = remember(entry.id, entry.similarIds, mediaById) {
        val explicit = entry.similarIds.mapNotNull { mediaById[it] }
        if (explicit.isNotEmpty()) explicit
        else mediaById.values
            .filter { it.id != entry.id && it.genres.intersect(entry.genres.toSet()).isNotEmpty() }
            .take(5)
    }

    val matchingReviews = remember(communityReviews, entry.id) {
        communityReviews.filter { it.mediaId == entry.id }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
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
            Text(
                text = entry.synopsis,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            HorizontalDivider(color = ext.hairlineBorder)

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

            // Collections Checklist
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
                    TextButton(onClick = { showNewPlaylistRow = !showNewPlaylistRow }) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("New Collection", modifier = Modifier.padding(start = 4.dp))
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

                if (playlists.isEmpty()) {
                    Text(
                        text = "No collections yet. Create one above to organize titles.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                } else {
                    playlists.forEach { pl ->
                        val checked = entry.id in pl.mediaIds
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onTogglePlaylist(pl) },
                            shape = RoundedCornerShape(8.dp),
                            color = ext.elevatedSurface,
                            border = BorderStroke(1.dp, ext.hairlineBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { onTogglePlaylist(pl) },
                                )
                                Text(
                                    text = pl.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = if (pl.isPublic) "Public · ${pl.mediaIds.size}" else "${pl.mediaIds.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.mutedText,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = ext.hairlineBorder)

            // Personal Rating & Review Editor (Only Reviews on film pages — no Comments!)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "YOUR RATING & REVIEW",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.mutedText,
                )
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
                        onClick = { onSaveReview(selectedRating, reviewText) },
                        modifier = Modifier.testTag("save_review_button"),
                    ) {
                        Text("Save Review")
                    }
                    if (state?.rating != null || !state?.reviewText.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                selectedRating = null
                                reviewText = ""
                                onDeleteReview()
                            },
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Delete", modifier = Modifier.padding(start = 4.dp))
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

            // Clickable Cast & Crew Strip
            val castProfiles = remember(entry.id, entry.castIds, artistById) {
                entry.castIds.mapNotNull { artistById[it] }
            }
            if (castProfiles.isNotEmpty()) {
                HorizontalDivider(color = ext.hairlineBorder)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "CAST & CREW",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.mutedText,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(castProfiles, key = { it.id }) { artist ->
                            Surface(
                                modifier = Modifier
                                    .clickable { onOpenArtist(artist.id) }
                                    .testTag("artist_chip_${artist.id}"),
                                shape = RoundedCornerShape(10.dp),
                                color = ext.elevatedSurface,
                                border = BorderStroke(1.dp, ext.hairlineBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    MonogramAvatar(name = artist.name, imageUrl = artist.profileImageUrl, size = 36.dp)
                                    Column {
                                        Text(artist.name, style = MaterialTheme.typography.titleSmall)
                                        Text(artist.primaryRole, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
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
                        text = "SIMILAR TITLES",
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
                                    Text(
                                        text = "${sim.mediaType.label} · ${sim.releaseYear}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.mutedText,
                                        modifier = Modifier.padding(8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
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
