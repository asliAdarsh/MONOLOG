package com.example.ui.components

import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.MediaEntry
import com.example.data.model.ProfileFrameStyle
import com.example.ui.theme.LocalMonologColors
import com.example.ui.theme.LocalReduceMotion

fun decodeImageModel(raw: String): Any? {
    val clean = raw.trim()
    if (clean.isBlank()) return null
    return if (clean.startsWith("data:image/", ignoreCase = true) && clean.contains(",")) {
        runCatching {
            val base64Part = clean.substringAfter(",")
            Base64.decode(base64Part, Base64.DEFAULT)
        }.getOrNull()
    } else {
        clean
    }
}

@Composable
fun EditorialPoster(
    entry: MediaEntry,
    grayscaleArtwork: Boolean,
    modifier: Modifier = Modifier,
    showEditorialOverlay: Boolean = false,
) {
    val ext = LocalMonologColors.current
    val reduceMotion = LocalReduceMotion.current
    val context = LocalContext.current
    val grayscaleFilter = remember(grayscaleArtwork) {
        if (grayscaleArtwork) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ext.elevatedSurface)
            .border(1.dp, ext.hairlineBorder, RoundedCornerShape(10.dp)),
    ) {
        if (entry.posterUrl.isNotBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(entry.posterUrl)
                    .crossfade(!reduceMotion)
                    .build(),
                contentDescription = "${entry.title} original poster",
                contentScale = ContentScale.Crop,
                colorFilter = grayscaleFilter,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Movie,
                    contentDescription = null,
                    tint = ext.mutedText,
                    modifier = Modifier.size(28.dp),
                )
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        if (showEditorialOverlay && entry.posterUrl.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.25f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.78f),
                            ),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (entry.editorialSubtitle.isNotBlank()) {
                    Text(
                        text = entry.editorialSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun MonogramAvatar(
    name: String,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier,
    imageUrl: String = "",
    frameStyle: ProfileFrameStyle = ProfileFrameStyle.MINIMAL,
) {
    val ext = LocalMonologColors.current
    val reduceMotion = LocalReduceMotion.current
    val context = LocalContext.current
    val decodedModel = remember(imageUrl) { decodeImageModel(imageUrl) }
    val initials = remember(name) {
        name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "M" }
    }
    val outerBorder = when (frameStyle) {
        ProfileFrameStyle.MINIMAL -> BorderStroke(1.dp, ext.hairlineBorder)
        ProfileFrameStyle.CINEMA -> BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))
        ProfileFrameStyle.GLOW -> BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
        ProfileFrameStyle.MONO -> BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface)
    }
    val innerPadding = when (frameStyle) {
        ProfileFrameStyle.CINEMA -> 3.dp
        ProfileFrameStyle.GLOW -> 2.dp
        else -> 0.dp
    }

    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = if (frameStyle == ProfileFrameStyle.CINEMA) MaterialTheme.colorScheme.background else ext.elevatedSurface,
        border = outerBorder,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clip(CircleShape)
                .background(ext.elevatedSurface),
        ) {
            if (decodedModel != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(decodedModel)
                        .crossfade(!reduceMotion)
                        .build(),
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                )
            } else {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
fun ProfileBannerImage(
    bannerDataOrUrl: String,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    val reduceMotion = LocalReduceMotion.current
    val context = LocalContext.current
    val decodedModel = remember(bannerDataOrUrl) { decodeImageModel(bannerDataOrUrl) }
    val presetGradient = remember(bannerDataOrUrl) {
        when (bannerDataOrUrl) {
            "preset:noir" -> listOf(Color(0xFF141418), Color(0xFF2B2B34), Color(0xFF0A0A0C))
            "preset:crimson" -> listOf(Color(0xFF2D0D14), Color(0xFF6B1E28), Color(0xFF12070A))
            "preset:slate" -> listOf(Color(0xFF10202C), Color(0xFF28475C), Color(0xFF091118))
            "preset:olive" -> listOf(Color(0xFF1A2419), Color(0xFF3E4F38), Color(0xFF0B100B))
            else -> null
        }
    }

    Box(modifier = modifier.background(ext.elevatedSurface)) {
        when {
            presetGradient != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(presetGradient)),
                )
            }
            decodedModel != null -> {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(decodedModel)
                        .crossfade(!reduceMotion)
                        .build(),
                    contentDescription = "Profile banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                Image(
                    painter = painterResource(id = R.drawable.img_cinema_banner),
                    contentDescription = "Editorial cinema banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.12f),
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        ),
                    ),
                ),
        )
    }
}

@Composable
fun CollectionPosterMosaic(
    posterUrls: List<String>,
    grayscaleArtwork: Boolean,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    val reduceMotion = LocalReduceMotion.current
    val context = LocalContext.current
    val cleanUrls = remember(posterUrls) { posterUrls.filter { it.isNotBlank() }.distinct().take(4) }
    val grayscaleFilter = remember(grayscaleArtwork) {
        if (grayscaleArtwork) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ext.elevatedSurface)
            .border(1.dp, ext.hairlineBorder, RoundedCornerShape(10.dp)),
    ) {
        when {
            cleanUrls.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Movie,
                        contentDescription = null,
                        tint = ext.mutedText,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            cleanUrls.size < 4 -> {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(cleanUrls.first())
                        .crossfade(!reduceMotion)
                        .build(),
                    contentDescription = "Collection cover",
                    contentScale = ContentScale.Crop,
                    colorFilter = grayscaleFilter,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        cleanUrls.take(2).forEach { url ->
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(url)
                                    .crossfade(!reduceMotion)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                colorFilter = grayscaleFilter,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        cleanUrls.drop(2).take(2).forEach { url ->
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(url)
                                    .crossfade(!reduceMotion)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                colorFilter = grayscaleFilter,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HairlineBadge(
    text: String,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
) {
    val ext = LocalMonologColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = if (filled) MaterialTheme.colorScheme.primary else ext.elevatedSurface,
        border = BorderStroke(1.dp, if (filled) MaterialTheme.colorScheme.primary else ext.hairlineBorder),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (filled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun StatusBadge(
    status: com.example.data.model.StatusTag,
    modifier: Modifier = Modifier,
) {
    HairlineBadge(
        text = status.label.uppercase(),
        filled = status == com.example.data.model.StatusTag.WATCHING || status == com.example.data.model.StatusTag.FINISHED,
        modifier = modifier,
    )
}

@Composable
fun SpoilerTextBlock(
    text: String,
    hasSpoiler: Boolean,
    blurEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    var revealed by remember(text, hasSpoiler, blurEnabled) {
        mutableStateOf(!(hasSpoiler && blurEnabled))
    }

    if (!hasSpoiler || !blurEnabled) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = modifier,
        )
    } else {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clickable { revealed = !revealed },
            shape = RoundedCornerShape(8.dp),
            color = ext.elevatedSurface,
            border = BorderStroke(1.dp, ext.hairlineBorder),
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (revealed) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                        contentDescription = if (revealed) "Hide spoiler" else "Reveal spoiler",
                        modifier = Modifier.size(16.dp),
                        tint = ext.mutedText,
                    )
                    Text(
                        text = if (revealed) "SPOILER REVEALED (TAP TO HIDE)" else "SPOILER BLURRED — TAP TO REVEAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText,
                    )
                }
                Text(
                    text = if (revealed) text else "████████ ████ ███████ ██ ████ █████████ ██████.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.alpha(if (revealed) 1f else 0.35f),
                )
            }
        }
    }
}
