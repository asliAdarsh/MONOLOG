package com.example.ui.components

import android.content.Context
import android.content.Intent
import com.example.data.model.MediaEntry
import com.example.data.model.PlaylistCollection

/** Shares a public collection as formatted text through the Android share sheet. */
fun sharePublicCollection(
    context: Context,
    collection: PlaylistCollection,
    mediaById: Map<String, MediaEntry>,
) {
    val builder = StringBuilder()
    builder.appendLine("\"${collection.name}\" — a MONOLOG collection")
    val curator = listOf(collection.ownerName.trim(), collection.ownerHandle.trim())
        .filter { it.isNotBlank() }
        .distinct()
        .joinToString(" ")
    if (curator.isNotBlank()) {
        builder.appendLine("Curated by $curator")
    }
    if (collection.description.isNotBlank()) {
        builder.appendLine(collection.description.trim())
    }
    val mediaTitles = collection.mediaIds.mapNotNull { id ->
        mediaById[id]?.title?.takeIf { it.isNotBlank() }
    }.distinct()
    builder.appendLine()
    builder.appendLine("${collection.mediaIds.size} titles · ${collection.saveCount} saves:")
    if (mediaTitles.isNotEmpty()) {
        mediaTitles.take(12).forEach { title -> builder.appendLine("• $title") }
        if (mediaTitles.size > 12) builder.appendLine("+ ${mediaTitles.size - 12} more")
    } else {
        builder.appendLine("Movies, TV Shows, and Anime curated on MONOLOG.")
    }
    builder.appendLine()
    builder.append("Open MONOLOG to explore this public collection.")

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, collection.name)
        putExtra(Intent.EXTRA_TEXT, builder.toString().trim())
    }
    runCatching {
        context.startActivity(Intent.createChooser(shareIntent, "Share collection"))
    }
}
