package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.MediaEntry
import com.example.data.model.PlaylistCollection
import com.example.ui.theme.LocalMonologColors

/** Reusable collection picker used by movie menus and quick actions. */
@Composable
fun AddToCollectionDialog(
    media: MediaEntry,
    playlists: List<PlaylistCollection>,
    onTogglePlaylist: (PlaylistCollection) -> Unit,
    onCreateCollection: (name: String, isPublic: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = LocalMonologColors.current
    var showNewCollection by remember { mutableStateOf(playlists.isEmpty()) }
    var newCollectionName by remember { mutableStateOf("") }
    var createAsPublic by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to Collection") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = media.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Choose one or more collections. Changes save as you tap.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                )
                if (playlists.isEmpty()) {
                    Text(
                        text = "No collections yet. Create your first collection below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ext.elevatedSurface,
                        border = BorderStroke(1.dp, ext.hairlineBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 250.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp),
                        ) {
                            items(playlists, key = { it.id }) { pl ->
                                val checked = media.id in pl.mediaIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onTogglePlaylist(pl) }
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                        .testTag("add_to_collection_option_${pl.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { onTogglePlaylist(pl) },
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pl.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = if (pl.isPublic) "Public · ${pl.mediaIds.size} titles" else "Private · ${pl.mediaIds.size} titles",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.mutedText,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                TextButton(
                    onClick = { showNewCollection = !showNewCollection },
                    modifier = Modifier.testTag("add_to_collection_new_toggle"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (showNewCollection) "Hide New Collection" else "Create New Collection")
                }
                if (showNewCollection) {
                    OutlinedTextField(
                        value = newCollectionName,
                        onValueChange = { newCollectionName = it },
                        label = { Text("New collection name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_to_collection_new_name"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Public collection", style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = createAsPublic,
                            onCheckedChange = { createAsPublic = it },
                        )
                    }
                    Button(
                        onClick = {
                            val name = newCollectionName.trim()
                            if (name.isNotBlank()) {
                                onCreateCollection(name, createAsPublic)
                                newCollectionName = ""
                                showNewCollection = false
                            }
                        },
                        enabled = newCollectionName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("add_to_collection_create_button"),
                    ) {
                        Text("Create & Add")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("add_to_collection_done_button"),
            ) {
                Text("Done")
            }
        },
    )
}
