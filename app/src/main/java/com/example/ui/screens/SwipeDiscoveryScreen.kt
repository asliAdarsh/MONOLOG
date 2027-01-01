package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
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
    seenIds: Set<String>,
    tutorialCompleted: Boolean,
    onMarkSwipeSeen: (String, String) -> Unit,
    onUnmarkSwipeSeen: (String) -> Unit,
    onResetSwipeDiscovery: () -> Unit,
    onCompleteSwipeTutorial: () -> Unit,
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
    var pendingCollectionEntry by remember { mutableStateOf<MediaEntry?>(null) }
    var localSeen by remember { mutableStateOf(emptySet<String>()) }
    var localUnseen by remember { mutableStateOf(emptySet<String>()) }
    var tutorialVisible by remember { mutableStateOf(!tutorialCompleted) }
    val deck = entries.filterNot { entry ->
        entry.id in localSeen || (entry.id in seenIds && entry.id !in localUnseen)
    }
    val currentEntry = deck.getOrNull(currentIndex)

    BackHandler(onBack = onBack)

    LaunchedEffect(deck.size, entries) {
        if (deck.isNotEmpty() && currentIndex >= deck.size) currentIndex = deck.size - 1
        if (deck.isEmpty()) currentIndex = 0
    }
    LaunchedEffect(tutorialCompleted) {
        if (tutorialCompleted) tutorialVisible = false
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

    fun restoreIndexFor(entry: MediaEntry) {
        val stillSeen = (seenIds - entry.id) + (localSeen - entry.id)
        val restoredDeck = entries.filterNot { it.id in stillSeen }
        val restoredIndex = restoredDeck.indexOfFirst { it.id == entry.id }
        if (restoredIndex >= 0) currentIndex = restoredIndex
    }

    fun markSeen(entry: MediaEntry, action: String) {
        localSeen = localSeen + entry.id
        localUnseen = localUnseen - entry.id
        onMarkSwipeSeen(entry.id, action)
    }

    fun undoSeen(entry: MediaEntry) {
        localSeen = localSeen - entry.id
        localUnseen = localUnseen + entry.id
        onUnmarkSwipeSeen(entry.id)
        restoreIndexFor(entry)
    }

    fun applyIgnore() {
        val entry = currentEntry ?: return
        dragOffset = Offset.Zero
        onIgnoreForNow(entry.id)
        markSeen(entry, "IGNORED")
        showUndo(message = "Ignored for now · ${entry.title}") {
            onRestoreIgnoredTitle(entry.id)
            undoSeen(entry)
        }
    }

    fun applyStatus(status: StatusTag?, label: String, action: String) {
        val entry = currentEntry ?: return
        val previous = mediaStates[entry.id]?.statusTag
        onStatusChange(entry.id, status)
        dragOffset = Offset.Zero
        markSeen(entry, action)
        showUndo(message = "$label · ${entry.title}") {
            onStatusChange(entry.id, previous)
            undoSeen(entry)
        }
    }

    fun applyCollectionSwipe() {
        val entry = currentEntry ?: return
        pendingCollectionEntry = entry
        dragOffset = Offset.Zero
        markSeen(entry, "COLLECTION")
        showCollectionPicker = true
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
                        Text("You're all caught up", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            if (entries.isNotEmpty()) {
                                "Every title for these filters has been reviewed. Reset filters or clear swipe progress to start over."
                            } else {
                                "Adjust the filters or reset them to keep swiping."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = onResetFilters) { Text("Reset Filters") }
                            if (seenIds.isNotEmpty() || localSeen.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        localSeen = emptySet()
                                        localUnseen = emptySet()
                                        onResetSwipeDiscovery()
                                    },
                                ) { Text("Reset Swipe Progress") }
                            }
                        }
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
                                            dx > threshold -> applyStatus(StatusTag.FINISHED, "Finished", "FINISHED")
                                            dx < -threshold -> applyIgnore()
                                            dy < -threshold -> applyStatus(StatusTag.PLAN_TO_WATCH, "Want to Watch", "PLAN_TO_WATCH")
                                            dy > threshold -> {
                                                if (!reduceMotion) dragOffset = Offset.Zero
                                                applyCollectionSwipe()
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

        if (showCollectionPicker && pendingCollectionEntry != null) {
            val entry = pendingCollectionEntry!!
            AddToCollectionDialog(
                media = entry,
                playlists = playlists,
                onTogglePlaylist = { pl ->
                    onTogglePlaylist(pl, entry.id)
                    showCollectionPicker = false
                    pendingCollectionEntry = null
                    showUndo(message = "Updated ${pl.name}") {
                        onTogglePlaylist(pl, entry.id)
                        undoSeen(entry)
                    }
                },
                onCreateCollection = { name, isPublic ->
                    onCreateCollection(name, isPublic, entry.id)
                    showCollectionPicker = false
                    pendingCollectionEntry = null
                    showUndo(message = "Created collection \"$name\"") {
                        undoSeen(entry)
                    }
                },
                onDismiss = {
                    showCollectionPicker = false
                    pendingCollectionEntry = null
                    showUndo(message = "Not added · ${entry.title}") {
                        undoSeen(entry)
                    }
                },
            )
        }

        if (tutorialVisible) {
            SwipeTutorialOverlay(
                onCompleted = {
                    tutorialVisible = false
                    onCompleteSwipeTutorial()
                },
            )
        }
    }
}

@Composable
private fun SwipeTutorialOverlay(
    onCompleted: () -> Unit,
) {
    val ext = LocalMonologColors.current
    var learned by remember { mutableStateOf(emptySet<String>()) }
    val controls = remember {
        listOf(
            Triple("right", "→", "Right · Finished"),
            Triple("up", "↑", "Up · Want to Watch"),
            Triple("left", "←", "Left · Ignore for now"),
            Triple("down", "↓", "Down · Add to Collection"),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF23C3C42))
            .clickable(onClick = {})
            .testTag("swipe_tutorial_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.hairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Swipe Discovery", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Tap each control once to learn the gestures. You can swipe normally after all four are learned.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                )
                controls.forEach { (id, symbol, label) ->
                    val selected = id in learned
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else ext.elevatedSurface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else ext.hairlineBorder,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = learned + id
                                learned = next
                                if (next.size == 4) onCompleted()
                            }
                            .testTag("swipe_tutorial_$id"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = symbol,
                                style = MaterialTheme.typography.headlineSmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
                                Text(
                                    text = "✓",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }
                    }
                }
                Text(
                    "${learned.size}/4 learned",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.mutedText,
                )
            }
        }
    }
}
