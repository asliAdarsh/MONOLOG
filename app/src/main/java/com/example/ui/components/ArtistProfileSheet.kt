package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.ArtistProfile
import com.example.data.model.MediaEntry
import com.example.data.model.UserMediaState
import com.example.ui.theme.LocalMonologColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistProfileSheet(
    artist: ArtistProfile,
    mediaById: Map<String, MediaEntry>,
    mediaStates: Map<String, UserMediaState>,
    grayscaleArtwork: Boolean,
    onDismiss: () -> Unit,
    onSelectMedia: (String) -> Unit,
) {
    val ext = LocalMonologColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    BackHandler(onBack = onDismiss)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MonogramAvatar(name = artist.name, imageUrl = artist.profileImageUrl, size = 56.dp)
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(artist.name, style = MaterialTheme.typography.headlineMedium)
                    HairlineBadge(text = artist.primaryRole.uppercase())
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close artist profile")
                }
            }

            if (!artist.detailsHydrated) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Text(
                text = artist.biography,
                style = MaterialTheme.typography.bodyLarge,
                color = ext.mutedText,
            )

            HorizontalDivider(color = ext.hairlineBorder)

            Text(
                text = "CROSS-MEDIA FILMOGRAPHY",
                style = MaterialTheme.typography.labelMedium,
                color = ext.mutedText,
            )

            artist.credits.mapNotNull { mediaById[it] }.forEach { entry ->
                val state = mediaStates[entry.id]
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectMedia(entry.id) },
                    shape = RoundedCornerShape(10.dp),
                    color = ext.elevatedSurface,
                    border = BorderStroke(1.dp, ext.hairlineBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        EditorialPoster(
                            entry = entry,
                            grayscaleArtwork = grayscaleArtwork,
                            showEditorialOverlay = false,
                            modifier = Modifier
                                .width(48.dp)
                                .height(64.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(entry.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${entry.mediaType.label} · ${entry.releaseYear} · ${entry.platform}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (state?.statusTag != null) {
                                    StatusBadge(status = state.statusTag)
                                } else {
                                    HairlineBadge(text = "NOT IN LIBRARY")
                                }
                                if (state?.rating != null) {
                                    HairlineBadge(text = "${state.rating}/10")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
