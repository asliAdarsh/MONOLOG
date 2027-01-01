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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.AccentColor
import com.example.data.model.AddonPlatform
import com.example.data.model.ImportPreview
import com.example.data.model.JsonImportPreview
import com.example.data.model.LibrarySnapshot
import com.example.data.model.MediaEntry
import com.example.data.model.MonologThemeMode
import com.example.data.model.SortOrder
import com.example.data.model.StatusTag
import com.example.data.model.UserMediaState
import com.example.data.model.UserPreferences
import com.example.data.model.ViewMode
import com.example.data.remote.AppUpdateUiState
import com.example.data.remote.UpdateDownloadState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DropdownSelector
import com.example.ui.components.EditorialPoster
import com.example.ui.components.HairlineBadge
import com.example.ui.components.UpdateProgressSection
import com.example.ui.theme.LocalMonologColors
import com.example.ui.theme.themeSwatchColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryInsightsContent(
    prefs: UserPreferences,
    statusCounts: Map<StatusTag, Int>,
    reviewsCount: Int,
    discussionsCount: Int,
    commentsCount: Int,
    topRatedPicks: List<Pair<MediaEntry, Int>>,
    onOpenMediaDetail: (String) -> Unit,
) {
    val ext = LocalMonologColors.current
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                                .fillMaxWidth()
                                .height(10.dp)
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
                            .clickable { onOpenMediaDetail(entry.id) },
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceSettingsContent(
    prefs: UserPreferences,
    onUpdatePreferences: ((UserPreferences) -> UserPreferences) -> Unit,
) {
    val ext = LocalMonologColors.current
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("THEME MODE", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MonologThemeMode.entries, key = { it.name }) { mode ->
                ThemeChoiceCard(
                    mode = mode,
                    selected = prefs.themeMode == mode,
                    onClick = { onUpdatePreferences { it.copy(themeMode = mode) } },
                    modifier = Modifier.testTag("theme_${mode.name.lowercase()}"),
                )
            }
        }

        Text("ACCENT COLOR", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AccentColor.entries.forEach { accent ->
                FilterChip(
                    selected = prefs.accentColor == accent,
                    onClick = { onUpdatePreferences { it.copy(accentColor = accent) } },
                    label = { Text(accent.label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("accent_color_${accent.name.lowercase()}"),
                )
            }
        }

        HorizontalDivider(color = ext.hairlineBorder)
        Text("ARTWORK STYLE", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !prefs.grayscaleArtwork,
                onClick = { onUpdatePreferences { it.copy(grayscaleArtwork = false) } },
                label = { Text("Full Color", style = MaterialTheme.typography.labelSmall) },
            )
            FilterChip(
                selected = prefs.grayscaleArtwork,
                onClick = { onUpdatePreferences { it.copy(grayscaleArtwork = true) } },
                label = { Text("Monochrome", style = MaterialTheme.typography.labelSmall) },
            )
        }

        HorizontalDivider(color = ext.hairlineBorder)
        Text("DISPLAY & LAYOUT", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ViewMode.entries.forEach { mode ->
                FilterChip(
                    selected = prefs.viewMode == mode,
                    onClick = { onUpdatePreferences { it.copy(viewMode = mode) } },
                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                )
            }
        }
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

        HorizontalDivider(color = ext.hairlineBorder)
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

        HorizontalDivider(color = ext.hairlineBorder)
        Text("ACCESSIBILITY & PRIVACY", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
        SettingsSwitchItem(
            title = "Reduce Motion",
            subtitle = "Minimize animations and transitions across screens.",
            checked = prefs.reduceMotion,
            onCheckedChange = { c -> onUpdatePreferences { it.copy(reduceMotion = c) } },
            testTag = "toggle_reduce_motion",
        )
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

@Composable
private fun ThemeChoiceCard(
    mode: MonologThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    val swatch = remember(mode) { themeSwatchColors(mode) }
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else ext.hairlineBorder
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) ext.elevatedSurface else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .width(96.dp)
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(swatch.background)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(swatch.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "${mode.label} selected",
                            tint = swatch.background,
                            modifier = Modifier.size(11.dp),
                        )
                    }
                }
            }
            Text(
                text = mode.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun AiMatchPreferencesContent(
    prefs: UserPreferences,
    onUpdatePreferences: ((UserPreferences) -> UserPreferences) -> Unit,
) {
    val ext = LocalMonologColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Match Threshold", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "${prefs.aiMatchThreshold}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.mutedText,
                )
            }
            Text(
                "Only show story-search matches above this confidence score.",
                style = MaterialTheme.typography.labelSmall,
                color = ext.mutedText,
            )
            Slider(
                value = prefs.aiMatchThreshold.toFloat(),
                onValueChange = { v -> onUpdatePreferences { it.copy(aiMatchThreshold = v.toInt()) } },
                valueRange = 0f..100f,
            )
        }
        SettingsSwitchItem(
            title = "Queue Preference",
            subtitle = "Include Plan to Watch titles in AI story results alongside watched and watching entries.",
            checked = prefs.aiIncludePlanToWatch,
            onCheckedChange = { c -> onUpdatePreferences { it.copy(aiIncludePlanToWatch = c) } },
            testTag = "toggle_ai_include_ptw",
        )
    }
}

@Composable
fun CloudSyncContent(
    prefs: UserPreferences,
    pendingSyncCount: Int,
    isSyncing: Boolean,
    onUpdatePreferences: ((UserPreferences) -> UserPreferences) -> Unit,
    onManualSync: () -> Unit,
) {
    val ext = LocalMonologColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                Text("Syncing…")
            } else {
                Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sync Now")
            }
        }
        Text(
            "Turn off offline mode and press Sync Now to reconcile pending changes with Firestore.",
            style = MaterialTheme.typography.labelSmall,
            color = ext.mutedText,
        )
    }
}

@Composable
fun BackupsInlineContent(
    snapshots: List<LibrarySnapshot>,
    onCreateSnapshot: () -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onImportJson: () -> Unit,
    onRestoreSnapshot: (LibrarySnapshot) -> Unit,
    onDeleteSnapshot: (String) -> Unit,
) {
    val ext = LocalMonologColors.current
    var pendingDeleteSnapshot by remember { mutableStateOf<LibrarySnapshot?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = onCreateSnapshot,
            modifier = Modifier.fillMaxWidth().testTag("create_snapshot_button"),
        ) {
            Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Create Local Snapshot")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onExportJson,
                modifier = Modifier.weight(1f).testTag("export_json_button"),
            ) {
                Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Export JSON")
            }
            OutlinedButton(
                onClick = onExportCsv,
                modifier = Modifier.weight(1f).testTag("export_csv_button"),
            ) {
                Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Export CSV")
            }
        }
        OutlinedButton(
            onClick = onImportJson,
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
                            Text(
                                snap.label,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            )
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

fun addonImportExportGuide(platform: AddonPlatform): Pair<String, String> = when (platform) {
    AddonPlatform.LETTERBOXD ->
        "Export: Letterboxd → Settings → Data → Export your data." to
            "Import: extract the ZIP and select ratings.csv, watched.csv, or diary.csv."
    AddonPlatform.MAL ->
        "Export: MyAnimeList → Profile → Export list → XML." to
            "Import: select the MAL XML file; it needs series_title, my_score, my_status, and my_finish_date."
    AddonPlatform.IMDB ->
        "Export: IMDb → Your Ratings → menu → Export; IMDb emails ratings.csv." to
            "Import: select ratings.csv with Title, Year, and Your Rating columns."
    AddonPlatform.ANILIST ->
        "Export: AniList → Settings → Apps → Export my data (JSON)." to
            "Import: paste JSON or use the AniList public username lookup."
}

@Composable
fun ImportServicesInlineContent(
    onSelectAddon: (AddonPlatform) -> Unit,
) {
    val ext = LocalMonologColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Transfer ratings and watchlists with automatic score normalization and duplicate handling.",
            style = MaterialTheme.typography.bodySmall,
            color = ext.mutedText,
        )
        AddonPlatform.entries.forEach { platform ->
            val (exportGuide, importGuide) = remember(platform) { addonImportExportGuide(platform) }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ext.elevatedSurface,
                border = BorderStroke(1.dp, ext.hairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectAddon(platform) }
                            .testTag("addon_card_${platform.name.lowercase()}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(platform.title, style = MaterialTheme.typography.titleSmall)
                            Text(platform.subtitle, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                        }
                        HairlineBadge(text = "OPEN")
                    }
                    Text(exportGuide, style = MaterialTheme.typography.labelSmall)
                    Text(importGuide, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                }
            }
        }
    }
}

@Composable
fun AppUpdatesInlineContent(
    updateState: AppUpdateUiState,
    onCheckForUpdates: () -> Unit,
    onStartDownload: () -> Unit,
    onInstallUpdate: () -> Unit,
) {
    val ext = LocalMonologColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "MONOLOG Updates",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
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
                            "Download and install the new APK directly inside MONOLOG."
                    updateState.hasChecked ->
                        "You are on the latest version" to "MONOLOG ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}) is up to date."
                    else ->
                        "Ready to check" to "Checks the update manifest for the latest MONOLOG release."
                }
                Text(headline, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                Text(detail, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                if (updateState.changelog.isNotBlank() &&
                    (updateState.updateAvailable || updateState.downloadState is UpdateDownloadState.ReadyToInstall)
                ) {
                    Text("RELEASE NOTES", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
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
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("install_update_button"),
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Install Update")
                }
            }
            updateState.downloadState is UpdateDownloadState.Downloading -> {
                Button(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text("Downloading…") }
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
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("start_update_button"),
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
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("check_updates_button"),
                ) {
                    Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Check for Updates")
                }
            }
        }
    }
}

@Composable
fun FaqInlineContent() {
    val faqs = remember {
        listOf(
            "Where is my library stored?" to
                "Your library is stored locally in Room and synced to Firestore when online. Offline Mode keeps everything local.",
            "How does AI Story Search work?" to
                "AI Story Search uses your configured BYOK provider to interpret plot details and match them with your catalog.",
            "How do collection saves work?" to
                "Public collections can be saved locally from Explore, Search, or public profiles and refreshed when you open them.",
            "Why do I need a BYOK API key?" to
                "AI search calls your chosen provider directly. Keys are encrypted on this device and never synced to backups or cloud.",
        )
    }
    var expandedIndex by remember { mutableStateOf<Int?>(null) }
    val ext = LocalMonologColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        faqs.forEachIndexed { index, (question, answer) ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ext.elevatedSurface,
                border = BorderStroke(1.dp, ext.hairlineBorder),
                modifier = Modifier.fillMaxWidth().clickable {
                    expandedIndex = if (expandedIndex == index) null else index
                },
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(question, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                    if (expandedIndex == index) {
                        Text(answer, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    }
                }
            }
        }
    }
}

@Composable
fun ImportGuidesInlineContent() {
    val ext = LocalMonologColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "Always preview an import before confirming. MONOLOG shows total entries found, how many are already in your library, and unmatched titles before saving.",
            style = MaterialTheme.typography.bodySmall,
            color = ext.mutedText,
        )
        AddonPlatform.entries.forEach { platform ->
            val (exportGuide, importGuide) = remember(platform) { addonImportExportGuide(platform) }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ext.elevatedSurface,
                border = BorderStroke(1.dp, ext.hairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(platform.title, style = MaterialTheme.typography.titleSmall)
                    Text(exportGuide, style = MaterialTheme.typography.bodySmall)
                    Text(importGuide, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                }
            }
        }
    }
}

@Composable
fun AiPreferencesUnusedPlaceholder() {
    // Kept intentionally empty to document that AI settings are rendered inline in More.
}
