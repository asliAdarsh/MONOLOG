package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.AppUpdateUiState
import com.example.data.remote.UpdateDownloadState
import com.example.ui.theme.LocalMonologColors
import com.example.ui.theme.LocalReduceMotion
import java.util.Locale

/**
 * Shared progress/readiness/error block used by both the startup update popup and
 * More -> Account -> App Updates.
 */
@Composable
fun UpdateProgressSection(
    downloadState: UpdateDownloadState,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    val reduceMotion = LocalReduceMotion.current

    when (downloadState) {
        UpdateDownloadState.Idle -> Unit

        is UpdateDownloadState.Downloading -> {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("update_progress_section"),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Downloading update",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.mutedText,
                    )
                    Text(
                        text = if (downloadState.totalMb > 0.0) {
                            String.format(Locale.US, "%d%%", downloadState.progress)
                        } else {
                            String.format(Locale.US, "%.1f MB", downloadState.downloadedMb)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                val fraction = if (downloadState.totalMb > 0.0) {
                    downloadState.progress.coerceIn(0, 100) / 100f
                } else {
                    0f
                }
                if (downloadState.totalMb > 0.0 || reduceMotion) {
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Text(
                    text = if (downloadState.totalMb > 0.0) {
                        String.format(
                            Locale.US,
                            "%.1f MB of %.1f MB",
                            downloadState.downloadedMb,
                            downloadState.totalMb,
                        )
                    } else {
                        String.format(Locale.US, "%.1f MB downloaded", downloadState.downloadedMb)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.mutedText,
                )
            }
        }

        is UpdateDownloadState.ReadyToInstall -> {
            val sizeMb = downloadState.apkFile.length() / (1024.0 * 1024.0)
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("update_progress_section"),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Download complete",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = String.format(Locale.US, "%.1f MB · Ready to install", sizeMb),
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.mutedText,
                )
            }
        }

        is UpdateDownloadState.Error -> {
            Text(
                text = downloadState.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = modifier.testTag("update_error_message"),
            )
        }
    }
}

/** Startup update prompt with direct in-app download and install controls. */
@Composable
fun UpdateAvailableDialog(
    state: AppUpdateUiState,
    onUpdateNow: () -> Unit,
    onInstallNow: () -> Unit,
    onLater: () -> Unit,
) {
    val ext = LocalMonologColors.current
    val download = state.downloadState
    val title = when (download) {
        is UpdateDownloadState.ReadyToInstall -> "Update ready"
        is UpdateDownloadState.Downloading -> "Downloading update"
        is UpdateDownloadState.Error -> "Update download failed"
        else -> "Update available"
    }

    AlertDialog(
        onDismissRequest = onLater,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(text = title, style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (state.latestVersionName.isNotBlank()) {
                        "MONOLOG ${state.latestVersionName} (build ${state.latestVersionCode})"
                    } else {
                        "A newer MONOLOG build is available."
                    },
                    style = MaterialTheme.typography.titleSmall,
                )
                if (state.changelog.isNotBlank()) {
                    Text(
                        text = state.changelog,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                }
                UpdateProgressSection(downloadState = download)
                if (download is UpdateDownloadState.Idle) {
                    Text(
                        text = "Download the APK directly inside MONOLOG and install it without leaving the app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                }
            }
        },
        confirmButton = {
            when (download) {
                is UpdateDownloadState.ReadyToInstall -> Button(
                    onClick = onInstallNow,
                    modifier = Modifier.testTag("update_popup_install_button"),
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Outlined.SystemUpdate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Install Now")
                }

                is UpdateDownloadState.Downloading -> Button(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.testTag("update_popup_downloading_button"),
                ) {
                    Text("Downloading…")
                }

                else -> Button(
                    onClick = onUpdateNow,
                    modifier = Modifier.testTag("update_popup_update_now_button"),
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (download is UpdateDownloadState.Error) "Retry Download" else "Update Now")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onLater,
                modifier = Modifier.testTag("update_popup_later_button"),
            ) {
                Text("Later")
            }
        },
    )
}
