package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.model.MediaEntry
import com.example.data.model.PlaylistCollection

/** Single swappable base URL for public collection links. */
const val SHARE_BASE_URL = "https://github.com/asliAdarsh/MONOLOG"

fun collectionShareUrl(collectionId: String): String =
    "$SHARE_BASE_URL/collections/${Uri.encode(collectionId)}"

fun extractCollectionIdFromDeepLink(link: String?): String? {
    if (link.isNullOrBlank()) return null
    val uri = runCatching { Uri.parse(link) }.getOrNull() ?: return null
    val expectedHost = runCatching { Uri.parse(SHARE_BASE_URL).host }.getOrNull()
    if (uri.host != expectedHost) return null
    val segments = uri.pathSegments
    val collectionIndex = segments.indexOf("collections")
    if (collectionIndex < 0) return null
    return segments.getOrNull(collectionIndex + 1)?.takeIf { it.isNotBlank() }
}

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
    builder.append("Open in MONOLOG: ${collectionShareUrl(collection.id)}")

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, collection.name)
        putExtra(Intent.EXTRA_TEXT, builder.toString().trim())
    }
    runCatching {
        context.startActivity(Intent.createChooser(shareIntent, "Share collection"))
    }
}
