package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalMonologColors
import com.example.ui.theme.LocalReduceMotion
import kotlinx.coroutines.delay

/**
 * Avoids flashing placeholders for fast responses; returns true only when loading
 * has persisted past [delayMs].
 */
@Composable
fun rememberSlowLoading(isLoading: Boolean, delayMs: Long = 450L): Boolean {
    var slow by remember(isLoading) { mutableStateOf(false) }
    LaunchedEffect(isLoading) {
        if (!isLoading) {
            slow = false
        } else {
            delay(delayMs)
            if (isLoading) slow = true
        }
    }
    return slow
}

@Composable
fun SkeletonBlock(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
) {
    val ext = LocalMonologColors.current
    val reduceMotion = LocalReduceMotion.current
    val alpha = if (reduceMotion) {
        0.65f
    } else {
        val transition = rememberInfiniteTransition(label = "skeleton")
        val animated by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.75f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "skeletonAlpha",
        )
        animated
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(ext.elevatedSurface.copy(alpha = alpha)),
    )
}

@Composable
fun SkeletonPosterCard(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.width(132.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SkeletonBlock(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp),
            shape = RoundedCornerShape(12.dp),
        )
        SkeletonBlock(modifier = Modifier.fillMaxWidth().height(12.dp))
        SkeletonBlock(modifier = Modifier.fillMaxWidth(0.62f).height(10.dp))
    }
}

@Composable
fun ExploreCarouselSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().testTag("explore_skeleton"),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        repeat(3) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SkeletonBlock(modifier = Modifier.width(180.dp).height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(3) { SkeletonPosterCard() }
                }
            }
        }
    }
}

@Composable
fun MediaRowSkeleton(modifier: Modifier = Modifier) {
    val ext = LocalMonologColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, ext.hairlineBorder),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SkeletonBlock(
                modifier = Modifier.size(width = 64.dp, height = 88.dp),
                shape = RoundedCornerShape(8.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.35f).height(12.dp))
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.78f).height(16.dp))
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.55f).height(12.dp))
            }
        }
    }
}

@Composable
fun MediaListSkeleton(
    count: Int = 5,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().testTag("media_list_skeleton"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(count) { MediaRowSkeleton() }
    }
}

@Composable
fun CategoryGridSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().testTag("category_grid_skeleton"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                repeat(2) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SkeletonBlock(
                            modifier = Modifier.fillMaxWidth().height(190.dp),
                            shape = RoundedCornerShape(12.dp),
                        )
                        SkeletonBlock(modifier = Modifier.fillMaxWidth(0.8f).height(13.dp))
                        SkeletonBlock(modifier = Modifier.fillMaxWidth(0.45f).height(10.dp))
                    }
                }
            }
        }
    }
}
