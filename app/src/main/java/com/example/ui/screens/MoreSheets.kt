package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.AddonPlatform
import com.example.data.remote.AppUpdateUiState
import com.example.data.remote.UpdateDownloadState
import com.example.data.model.LibrarySnapshot
import com.example.data.model.MediaEntry
import com.example.data.model.SortOrder
import com.example.data.model.StatusTag
import com.example.data.model.UserPreferences
import com.example.data.model.ViewMode
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DropdownSelector
import com.example.ui.components.EditorialPoster
import com.example.ui.components.HairlineBadge
import com.example.ui.components.UpdateProgressSection
import com.example.ui.theme.LocalMonologColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LibraryInsightsSheet(
    prefs: UserPreferences,
    statusCounts: Map<StatusTag, Int>,
    reviewsCount: Int,
    discussionsCount: Int,
    commentsCount: Int,
    topRatedPicks: List<Pair<MediaEntry, Int>>,
    onOpenMediaDetail: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = LocalMonologColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Library Insights", style = MaterialTheme.typography.headlineSmall)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MoreStatTile("Reviews", reviewsCount.toString(), Modifier.weight(1f))
                MoreStatTile("Threads", discussionsCount.toString(), Modifier.weight(1f))
                MoreStatTile("Replies", commentsCount.toString(), Modifier.weight(1f))
            }

            val totalStatus = statusCounts.values.sum().coerceAtLeast(1)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("STATUS BREAKDOWN", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(ext.elevatedSurface),
                ) {
                    StatusTag.entries.forEachIndexed { idx, tag ->
                        val count = statusCounts[tag] ?: 0
                        if (count > 0) {
                            val alpha = (1.0f - idx * 0.16f).coerceAtLeast(0.22f)
                            Box(
                                modifier = Modifier
                                    .weight(count.toFloat() / totalStatus.toFloat())
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha)),
                            )
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    StatusTag.entries.forEach { tag ->
                        Text(
                            text = "${tag.label}: ${statusCounts[tag] ?: 0}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.mutedText,
                        )
                    }
                }
            }

            if (topRatedPicks.isNotEmpty()) {
                HorizontalDivider(color = ext.hairlineBorder)
                Text("TOP RATED PICKS", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(topRatedPicks, key = { it.first.id }) { (entry, rating) ->
                        Column(
                            modifier = Modifier
                                .width(92.dp)
                                .clickable {
                                    onDismiss()
                                    onOpenMediaDetail(entry.id)
                                },
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            EditorialPoster(
                                entry = entry,
                                grayscaleArtwork = prefs.grayscaleArtwork,
                                showEditorialOverlay = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(126.dp),
                            )
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$rating/10",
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisplayPreferencesSheet(
    prefs: UserPreferences,
    onUpdatePreferences: ((UserPreferences) -> UserPreferences) -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = LocalMonologColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Display & Layout", style = MaterialTheme.typography.headlineSmall)

            Text("Catalog View Mode", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ViewMode.entries.forEach { mode ->
                    val selected = prefs.viewMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdatePreferences { it.copy(viewMode = mode) } },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }

            SettingsSwitchItem(
                title = "Grayscale Artwork",
                subtitle = "Desaturate posters into crisp editorial monochrome.",
                checked = prefs.grayscaleArtwork,
                onCheckedChange = { c -> onUpdatePreferences { it.copy(grayscaleArtwork = c) } },
                testTag = "toggle_grayscale_sheet",
            )

            SettingsSwitchItem(
                title = "Compact Density",
                subtitle = "Tighter vertical rhythm in rows and lists.",
                checked = prefs.compactDensity,
                onCheckedChange = { c -> onUpdatePreferences { it.copy(compactDensity = c) } },
                testTag = "toggle_compact_density",
            )

            DropdownSelector(
                label = "Default Sort Order",
                currentValue = prefs.defaultSort.label,
                options = SortOrder.entries,
                optionLabel = { it.label },
                onSelect = { sort -> onUpdatePreferences { it.copy(defaultSort = sort) } },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccessibilityPrivacySheet(
    prefs: UserPreferences,
    onUpdatePreferences: ((UserPreferences) -> UserPreferences) -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = LocalMonologColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Accessibility & Privacy", style = MaterialTheme.typography.headlineSmall)

            SettingsSwitchItem(
                title = "Reduce Motion",
                subtitle = "Minimize animations and transitions across sheets.",
                checked = prefs.reduceMotion,
                onCheckedChange = { c -> onUpdatePreferences { it.copy(reduceMotion = c) } },
                testTag = "toggle_reduce_motion",
            )

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Font Scale", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "${String.format(Locale.US, "%.2f", prefs.fontScale)}x",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.mutedText,
                    )
                }
                Slider(
                    value = prefs.fontScale,
                    onValueChange = { v -> onUpdatePreferences { it.copy(fontScale = v) } },
                    valueRange = 0.85f..1.35f,
                    steps = 9,
                )
            }

            SettingsSwitchItem(
                title = "Blur Spoiler Comments",
                subtitle = "Require tap-to-reveal on spoiler-tagged discussions and replies.",
                checked = prefs.blurSpoilers,
                onCheckedChange = { c -> onUpdatePreferences { it.copy(blurSpoilers = c) } },
                testTag = "toggle_blur_spoilers",
            )

            SettingsSwitchItem(
                title = "Hide Personal Ratings on Cards",
                subtitle = "Conceal your scores in Explore grids and playlist rows.",
                checked = prefs.hideRatingsOnCards,
                onCheckedChange = { c -> onUpdatePreferences { it.copy(hideRatingsOnCards = c) } },
                testTag = "toggle_hide_ratings",
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiPreferencesSheet(
    prefs: UserPreferences,
    onUpdatePreferences: ((UserPreferences) -> UserPreferences) -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = LocalMonologColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("AI & Story Search", style = MaterialTheme.typography.headlineSmall)

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Minimum Match Threshold", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "${prefs.aiMatchThreshold}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.mutedText,
                    )
                }
                Slider(
                    value = prefs.aiMatchThreshold.toFloat(),
                    onValueChange = { v -> onUpdatePreferences { it.copy(aiMatchThreshold = v.roundToInt()) } },
                    valueRange = 0f..100f,
                )
            }

            SettingsSwitchItem(
                title = "Include 'Plan to Watch' in AI Results",
                subtitle = "Surface queued titles alongside finished and watching entries.",
                checked = prefs.aiIncludePlanToWatch,
                onCheckedChange = { c -> onUpdatePreferences { it.copy(aiIncludePlanToWatch = c) } },
                testTag = "toggle_ai_include_ptw",
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncAndCacheSheet(
    prefs: UserPreferences,
    pendingSyncCount: Int,
    isSyncing: Boolean,
    onUpdatePreferences: ((UserPreferences) -> UserPreferences) -> Unit,
    onManualSync: () -> Unit,
    onRequestClearCache: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Cloud Sync & Cache", style = MaterialTheme.typography.headlineSmall)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (prefs.offlineModeEnabled) Icons.Outlined.CloudOff else Icons.Outlined.CloudDone,
                        contentDescription = "Sync status",
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (prefs.offlineModeEnabled) "Offline (Local Room Cache)" else "Online (Firestore Cloud Sync)",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
                HairlineBadge(text = "$pendingSyncCount PENDING")
            }

            SettingsSwitchItem(
                title = "Offline Mode",
                subtitle = "Keep all edits strictly local until re-enabled.",
                checked = prefs.offlineModeEnabled,
                onCheckedChange = { c -> onUpdatePreferences { it.copy(offlineModeEnabled = c) } },
                testTag = "toggle_offline_mode",
            )

            Button(
                onClick = onManualSync,
                enabled = !isSyncing,
                modifier = Modifier.fillMaxWidth().testTag("sync_now_button"),
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Syncing...")
                } else {
                    Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sync Now")
                }
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onRequestClearCache()
                },
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().testTag("clear_cache_button_sheet"),
            ) {
                Text("Clear Local Catalog Cache")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupsSheet(
    snapshots: List<LibrarySnapshot>,
    onCreateSnapshot: () -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onImportJson: () -> Unit,
    onRestoreSnapshot: (LibrarySnapshot) -> Unit,
    onDeleteSnapshot: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = LocalMonologColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pendingDeleteSnapshot by remember { mutableStateOf<LibrarySnapshot?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Backups & Snapshots", style = MaterialTheme.typography.headlineSmall)

            Button(
                onClick = {
                    onDismiss()
                    onCreateSnapshot()
                },
                modifier = Modifier.fillMaxWidth().testTag("create_snapshot_button"),
            ) {
                Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Create Local Snapshot")
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onExportJson()
                    },
                    modifier = Modifier.weight(1f).testTag("export_json_button"),
                ) {
                    Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Export JSON")
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onExportCsv()
                    },
                    modifier = Modifier.weight(1f).testTag("export_csv_button"),
                ) {
                    Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Export CSV")
                }
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onImportJson()
                },
                modifier = Modifier.fillMaxWidth().testTag("import_json_button"),
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Import JSON Backup")
            }

            if (snapshots.isNotEmpty()) {
                HorizontalDivider(color = ext.hairlineBorder)
                Text("SAVED SNAPSHOTS", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                val fmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.US) }
                snapshots.forEach { snap ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ext.elevatedSurface,
                        border = BorderStroke(1.dp, ext.hairlineBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(snap.label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(
                                    text = "${fmt.format(Date(snap.createdAtEpochMs))} · ${snap.itemCount} titles · ${snap.playlistCount} lists",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.mutedText,
                                )
                            }
                            IconButton(onClick = { onRestoreSnapshot(snap) }) {
                                Icon(Icons.Outlined.Restore, contentDescription = "Restore ${snap.label}")
                            }
                            IconButton(onClick = { pendingDeleteSnapshot = snap }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ${snap.label}")
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteSnapshot?.let { snapshot ->
        ConfirmDeleteDialog(
            title = "Delete snapshot?",
            message = "\"${snapshot.label}\" and its saved backup data will be permanently removed.",
            confirmLabel = "Delete Snapshot",
            onConfirm = {
                pendingDeleteSnapshot = null
                onDeleteSnapshot(snapshot.id)
            },
            onDismiss = { pendingDeleteSnapshot = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddonsHubSheet(
    onSelectAddon: (AddonPlatform) -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = LocalMonologColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Import & Export Services", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Transfer ratings and watchlists with automatic score normalization and duplicate handling.",
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText,
            )
            AddonPlatform.entries.forEach { platform ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ext.elevatedSurface,
                    border = BorderStroke(1.dp, ext.hairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable {
                            onDismiss()
                            onSelectAddon(platform)
                        }
                        .testTag("addon_card_${platform.name.lowercase()}"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(platform.title, style = MaterialTheme.typography.titleSmall)
                            Text(platform.subtitle, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                        }
                        HairlineBadge(text = "OPEN")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppUpdatesSheet(
    updateState: AppUpdateUiState,
    onCheckForUpdates: () -> Unit,
    onStartDownload: () -> Unit,
    onInstallUpdate: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = LocalMonologColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("App Updates", style = MaterialTheme.typography.headlineSmall)
                HairlineBadge(
                    text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    filled = true,
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ext.elevatedSurface,
                border = BorderStroke(1.dp, ext.hairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val (headline, detail) = when {
                        updateState.isChecking ->
                            "Checking for updates..." to "Querying the MONOLOG update manifest."
                        updateState.downloadState is UpdateDownloadState.Downloading ->
                            "Downloading update..." to "Downloading MONOLOG ${updateState.latestVersionName.ifBlank { "update" }} directly inside the app."
                        updateState.downloadState is UpdateDownloadState.ReadyToInstall ->
                            "Update downloaded" to "MONOLOG ${updateState.latestVersionName.ifBlank { "update" }} is ready to install."
                        updateState.downloadState is UpdateDownloadState.Error ->
                            "Update check failed" to "Retry the update check or download below."
                        updateState.updateAvailable ->
                            "Update available · ${updateState.latestVersionName} (Build ${updateState.latestVersionCode})" to
                                "Download the APK directly inside MONOLOG and install it without leaving the app."
                        updateState.hasChecked ->
                            "You are on the latest version" to "MONOLOG ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}) is up to date."
                        else ->
                            "Ready to check" to "Checks the update manifest for the latest MONOLOG release."
                    }

                    Text(
                        text = headline,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )

                    if (updateState.changelog.isNotBlank() &&
                        (updateState.updateAvailable || updateState.downloadState is UpdateDownloadState.ReadyToInstall)
                    ) {
                        Text(
                            text = "RELEASE NOTES",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.mutedText,
                        )
                        Text(
                            text = updateState.changelog,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    UpdateProgressSection(downloadState = updateState.downloadState)
                }
            }

            when {
                updateState.downloadState is UpdateDownloadState.ReadyToInstall -> {
                    Button(
                        onClick = onInstallUpdate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("install_update_button"),
                    ) {
                        Icon(Icons.Outlined.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Install Update")
                    }
                }
                updateState.downloadState is UpdateDownloadState.Downloading -> {
                    Button(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text("Downloading…")
                    }
                }
                updateState.isChecking -> {
                    Button(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Checking...")
                    }
                }
                updateState.updateAvailable -> {
                    val failed = updateState.downloadState is UpdateDownloadState.Error
                    Button(
                        onClick = onStartDownload,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("start_update_button"),
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (failed) "Retry Download" else "Download Update")
                    }
                }
                else -> {
                    Button(
                        onClick = onCheckForUpdates,
                        enabled = !updateState.isChecking,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("check_updates_button"),
                    ) {
                        Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Check for Updates")
                    }
                }
            }

            if (updateState.updateAvailable &&
                updateState.downloadState !is UpdateDownloadState.Downloading &&
                updateState.downloadState !is UpdateDownloadState.ReadyToInstall
            ) {
                OutlinedButton(
                    onClick = onCheckForUpdates,
                    enabled = !updateState.isChecking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("check_updates_button"),
                ) {
                    Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Check for Updates Again")
                }
            }
        }
    }
}

@Composable
fun MoreStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = ext.elevatedSurface,
        border = BorderStroke(1.dp, ext.hairlineBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(label, style = MaterialTheme.typography.labelSmall, color = ext.mutedText, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportGuidesSheet(
    onDismiss: () -> Unit,
) {
    val ext = LocalMonologColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val guides = listOf(
        Triple(
            "Letterboxd",
            "Export: Letterboxd → Settings → Data → Export your data.",
            "Import: extract the ZIP and select ratings.csv, watched.csv, or diary.csv in MONOLOG's Import & Export Services. MONOLOG matches titles by name and year and keeps your duplicate strategy choice.",
        ),
        Triple(
            "MyAnimeList",
            "Export: MyAnimeList → Profile → Export list → XML.",
            "Import: open the MAL XML file in MONOLOG's Import & Export Services. The file must contain <myanimelist><anime> entries with series_title, my_score, my_status, and my_finish_date.",
        ),
        Triple(
            "IMDb",
            "Export: IMDb → Your Ratings → menu → Export. IMDb sends the export by email.",
            "Import: download ratings.csv from the email and select it for IMDb in MONOLOG. The CSV should include Title/Const, Year, and Your Rating columns; watchlist rows are matched when present.",
        ),
        Triple(
            "AniList",
            "Export: AniList → Settings → Apps → Export my data (JSON), or use a public username.",
            "Import: paste JSON or use the AniList public username lookup in Import & Export Services. Public lists must be visible on AniList.",
        ),
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Import & Export Guides", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Always preview an import before confirming. MONOLOG shows total entries found, how many are already in your library, and unmatched titles before anything is saved.",
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText,
            )
            guides.forEach { (platform, exportStep, importStep) ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = ext.elevatedSurface,
                    border = BorderStroke(1.dp, ext.hairlineBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(platform, style = MaterialTheme.typography.titleMedium)
                        Text(exportStep, style = MaterialTheme.typography.bodySmall)
                        Text(importStep, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    }
                }
            }
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().testTag("close_import_guides"),
            ) {
                Text("Close")
            }
        }
    }
}

@Composable
fun SettingsSwitchItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val ext = LocalMonologColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
