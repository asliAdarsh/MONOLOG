package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.ExploreFilterState
import com.example.data.model.MediaEntry
import com.example.data.model.PlaylistCollection
import com.example.data.model.StatusTag
import com.example.data.model.UserMediaState
import com.example.data.model.UserPreferences
import com.example.ui.components.AddToCollectionDialog
import com.example.ui.components.CollapsibleFiltersPanel
import com.example.ui.components.EditorialPoster
import com.example.ui.theme.LocalMonologColors
import com.example.ui.theme.LocalReduceMotion
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SwipeDiscoveryScreen(
    entries: List<MediaEntry>,
    filter: ExploreFilterState,
    playlists: List<PlaylistCollection>,
    mediaStates: Map<String, UserMediaState>,
    prefs: UserPreferences,
    onUpdateFilter: ((ExploreFilterState) -> ExploreFilterState) -> Unit,
    onResetFilters: () -> Unit,
    onStatusChange: (String, StatusTag?) -> Unit,
    onTogglePlaylist: (PlaylistCollection, String) -> Unit,
    onIgnoreForNow: (String) -> Unit,
    onRestoreIgnoredTitle: (String) -> Unit,
    onCreateCollection: (String, Boolean, String) -> Unit,
    onOpenDetail: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    val reduceMotion = LocalReduceMotion.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var filtersExpanded by remember { mutableStateOf(false) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var showCollectionPicker by remember { mutableStateOf(false) }
    val currentEntry = entries.getOrNull(currentIndex)

    BackHandler(onBack = onBack)

    LaunchedEffect(entries.size) {
        if (currentIndex >= entries.size) currentIndex = 0
    }

    fun showUndo(message: String, undo: () -> Unit) {
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                undo()
            }
        }
    }

    fun applyIgnore() {
        val entry = currentEntry ?: return
        onIgnoreForNow(entry.id)
        dragOffset = Offset.Zero
        showUndo(message = "Ignored for now · ${entry.title}") {
            onRestoreIgnoredTitle(entry.id)
        }
    }

    fun applyStatus(status: StatusTag?, label: String) {
        val entry = currentEntry ?: return
        val previous = mediaStates[entry.id]?.statusTag
        onStatusChange(entry.id, status)
        dragOffset = Offset.Zero
        currentIndex += 1
        showUndo(message = "$label · ${entry.title}") {
            onStatusChange(entry.id, previous)
            if (currentIndex > 0) currentIndex -= 1
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("swipe_discovery_back")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to Explore")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("SWIPE DISCOVERY", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Right: Finished · Up: Want to Watch · Left: Ignore · Down: Add to Collection",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText,
                    )
                }
            }

            CollapsibleFiltersPanel(
                filter = filter,
                expanded = filtersExpanded,
                onToggleExpanded = { filtersExpanded = !filtersExpanded },
                onUpdateFilter = onUpdateFilter,
                onReset = onResetFilters,
                includeSortOrder = true,
                includeMediaTypeSelector = true,
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (currentEntry == null) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.hairlineBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("No more titles", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Adjust the filters or reset them to keep swiping.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText,
                        )
                        TextButton(onClick = onResetFilters) { Text("Reset Filters") }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                translationX = dragOffset.x
                                translationY = dragOffset.y
                                rotationZ = (dragOffset.x / 28f).coerceIn(-14f, 14f)
                            }
                            .pointerInput(currentEntry.id, entries.size) {
                                detectDragGestures(
                                    onDragEnd = {
                                        val dx = dragOffset.x
                                        val dy = dragOffset.y
                                        val threshold = 84.dp.toPx()
                                        when {
                                            dx > threshold -> applyStatus(StatusTag.FINISHED, "Finished")
                                            dx < -threshold -> applyIgnore()
                                            dy < -threshold -> applyStatus(StatusTag.PLAN_TO_WATCH, "Want to Watch")
                                            dy > threshold -> {
                                                if (!reduceMotion) dragOffset = Offset.Zero
                                                showCollectionPicker = true
                                            }
                                            else -> dragOffset = Offset.Zero
                                        }
                                    },
                                    onDragCancel = { dragOffset = Offset.Zero },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffset += amount
                                    },
                                )
                            }
                            .testTag("swipe_discovery_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.hairlineBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            EditorialPoster(
                                entry = currentEntry,
                                grayscaleArtwork = prefs.grayscaleArtwork,
                                showEditorialOverlay = false,
                                modifier = Modifier
                                    .width(220.dp)
                                    .height(320.dp),
                            )
                            Text(
                                text = currentEntry.title,
                                style = MaterialTheme.typography.headlineMedium,
                                maxLines = 2,
                            )
                            Text(
                                text = listOfNotNull(
                                    currentEntry.mediaType.label,
                                    currentEntry.releaseYear.takeIf { it > 0 }?.toString(),
                                    currentEntry.genres.take(2).joinToString(", ").takeIf { it.isNotBlank() },
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                            )
                            if (currentEntry.synopsis.isNotBlank()) {
                                Text(
                                    text = currentEntry.synopsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f),
                                    maxLines = 4,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { onOpenDetail(currentEntry.id) }) { Text("View Details") }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        if (showCollectionPicker && currentEntry != null) {
            val entry = currentEntry
            AddToCollectionDialog(
                media = entry,
                playlists = playlists,
                onTogglePlaylist = { pl ->
                    onTogglePlaylist(pl, entry.id)
                    showCollectionPicker = false
                    currentIndex += 1
                    showUndo(message = "Updated ${pl.name}") {
                        onTogglePlaylist(pl, entry.id)
                        if (currentIndex > 0) currentIndex -= 1
                    }
                },
                onCreateCollection = { name, isPublic ->
                    onCreateCollection(name, isPublic, entry.id)
                    showCollectionPicker = false
                    currentIndex += 1
                    showUndo(message = "Created collection \"$name\"") {
                        if (currentIndex > 0) currentIndex -= 1
                    }
                },
                onDismiss = { showCollectionPicker = false },
            )
        }
    }
}
