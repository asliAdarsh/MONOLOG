package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AddonPlatform
import com.example.data.model.DuplicateStrategy
import com.example.data.model.ImportPreview
import com.example.data.model.JsonImportPreview
import com.example.ui.components.HairlineBadge
import com.example.ui.theme.LocalMonologColors

@Composable
fun CreateSnapshotDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var label by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Library Snapshot", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Save a timestamped local point-in-time backup of all media states, reviews, collections, and discussions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalMonologColors.current.mutedText,
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Snapshot Name") },
                    placeholder = { Text("e.g. Pre-Autumn Watchlist") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("snapshot_name_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(label.ifBlank { "Library Snapshot" })
                    onDismiss()
                },
                modifier = Modifier.testTag("confirm_snapshot_button"),
            ) { Text("Save Snapshot") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun ExportPreviewDialog(
    title: String,
    payload: String,
    onSaveToFile: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = LocalMonologColors.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ext.elevatedSurface,
                    border = BorderStroke(1.dp, ext.hairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 260.dp),
                ) {
                    Text(
                        text = payload.take(4000) + if (payload.length > 4000) "\n… (${payload.length} chars total)" else "",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(10.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(payload))
                            copied = true
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (copied) "Copied" else "Copy")
                    }
                    Button(
                        onClick = onSaveToFile,
                        modifier = Modifier.weight(1f).testTag("export_save_file_button"),
                    ) {
                        Text("Save File")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}

@Composable
fun JsonImportDialog(
    onPickJsonFile: () -> Unit,
    onPreviewPastedJson: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var rawJson by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import JSON Backup", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onPickJsonFile()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("pick_json_file_button"),
                ) {
                    Text("Choose .json Backup File")
                }
                Text(
                    text = "Or paste raw MONOLOG JSON below to inspect before restoring:",
                    style = MaterialTheme.typography.labelMedium,
                    color = LocalMonologColors.current.mutedText,
                )
                OutlinedTextField(
                    value = rawJson,
                    onValueChange = { rawJson = it },
                    label = { Text("Paste JSON payload") },
                    minLines = 4,
                    maxLines = 7,
                    modifier = Modifier.fillMaxWidth().testTag("paste_json_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (rawJson.isNotBlank()) {
                        onDismiss()
                        onPreviewPastedJson(rawJson)
                    }
                },
                enabled = rawJson.isNotBlank(),
                modifier = Modifier.testTag("preview_json_import_button"),
            ) {
                Text("Preview Restore")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun JsonImportConfirmDialog(
    preview: JsonImportPreview,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = LocalMonologColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirm Backup Restore", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Exported: ${preview.exportedAtLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.mutedText,
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ext.elevatedSurface,
                    border = BorderStroke(1.dp, ext.hairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("• ${preview.mediaStateCount} tracked title states & reviews", style = MaterialTheme.typography.bodySmall)
                        Text("• ${preview.playlistCount} custom collections", style = MaterialTheme.typography.bodySmall)
                        Text("• ${preview.discussionCount} discussion threads", style = MaterialTheme.typography.bodySmall)
                        Text("• ${preview.commentCount} replies & notes", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text(
                    text = "Restoring replaces your current library entries with this backup.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_json_restore_button"),
            ) {
                Text("Restore Library")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun AddonWorkspaceDialog(
    platform: AddonPlatform,
    exportPayload: String,
    onSaveExportFile: () -> Unit,
    onPickImportFile: () -> Unit,
    onPreviewImportText: (String) -> Unit,
    onLookupAniListUsername: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = LocalMonologColors.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var rawImportText by remember(platform) { mutableStateOf("") }
    var aniListUsername by remember(platform) { mutableStateOf("") }
    var copied by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(platform.title, style = MaterialTheme.typography.headlineSmall)
                Text(platform.subtitle, style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = platform.formatHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                )

                Text("EXPORT", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(exportPayload))
                            copied = true
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (copied) "Copied" else "Copy Export")
                    }
                    Button(
                        onClick = onSaveExportFile,
                        modifier = Modifier.weight(1f).testTag("addon_export_${platform.name}"),
                    ) {
                        Text("Save File")
                    }
                }

                HorizontalDivider(color = ext.hairlineBorder)

                Text("IMPORT", style = MaterialTheme.typography.labelMedium)

                if (platform == AddonPlatform.ANILIST) {
                    OutlinedTextField(
                        value = aniListUsername,
                        onValueChange = { aniListUsername = it },
                        label = { Text("AniList Public Username") },
                        placeholder = { Text("e.g. demo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("anilist_username_input"),
                    )
                    Button(
                        onClick = {
                            onDismiss()
                            onLookupAniListUsername(aniListUsername)
                        },
                        enabled = aniListUsername.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("anilist_lookup_button"),
                    ) {
                        Text("Fetch Live AniList Profile")
                    }
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onPickImportFile()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("addon_pick_file_${platform.name}"),
                ) {
                    Text("Import from File")
                }

                OutlinedTextField(
                    value = rawImportText,
                    onValueChange = { rawImportText = it },
                    label = { Text("Or paste ${platform.title} export data") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("addon_paste_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onPreviewImportText(rawImportText)
                },
                enabled = rawImportText.isNotBlank(),
                modifier = Modifier.testTag("addon_preview_import_button"),
            ) {
                Text("Preview Match")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun AddonImportPreviewDialog(
    preview: ImportPreview,
    onConfirm: (DuplicateStrategy) -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = LocalMonologColors.current
    var strategy by remember { mutableStateOf(DuplicateStrategy.SKIP_EXISTING) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("${preview.sourceName} Import Preview", style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HairlineBadge(text = "${preview.totalFound} FOUND", filled = true)
                    HairlineBadge(text = "${preview.alreadyInLibraryCount} IN LIBRARY")
                    HairlineBadge(text = "${preview.unmatchedCount} UNMATCHED")
                }
                Text(
                    "Review this summary before importing. Nothing is written to your library until you confirm.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                )

                Text("DUPLICATE STRATEGY", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                DuplicateStrategy.entries.forEach { option ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (strategy == option) ext.elevatedSurface else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.hairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { strategy = option },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = strategy == option,
                                onClick = { strategy = option },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(option.label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(option.description, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                            }
                        }
                    }
                }

                HorizontalDivider(color = ext.hairlineBorder)
                Text("MATCHED PREVIEW", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)

                preview.candidates.take(12).forEach { cand ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cand.matchedTitle ?: cand.sourceTitle,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            val detail = buildString {
                                append(if (cand.matchedMediaId != null) "Matched" else "Unmatched")
                                cand.mappedStatus?.let { append(" · ${it.label}") }
                                cand.rawRatingLabel?.let { append(" · $it") }
                            }
                            Text(detail, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                        }
                        if (cand.hasConflictWithExisting) {
                            HairlineBadge(text = "CONFLICT")
                        }
                    }
                }
                if (preview.candidates.size > 12) {
                    Text(
                        text = "+ ${preview.candidates.size - 12} more entries",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(strategy) },
                enabled = preview.matchedCount > 0,
                modifier = Modifier.testTag("confirm_addon_import_button"),
            ) {
                Text("Import (${preview.matchedCount})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun ClearCacheConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clear Local Catalog Cache?", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Text(
                text = "This removes locally cached TMDB, AniList, and Jikan metadata on this device. Your library statuses, ratings, collections, and discussions stay intact.",
                style = MaterialTheme.typography.bodySmall,
                color = LocalMonologColors.current.mutedText,
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.testTag("confirm_clear_cache_button"),
            ) {
                Text("Clear Cache")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
