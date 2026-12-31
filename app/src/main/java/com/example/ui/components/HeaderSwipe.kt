package com.example.ui.components

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

/**
 * Horizontal swipe helper for within-tab header/sub-tab navigation.
 * Nested horizontally scrollable content consumes its own gestures first.
 */
fun Modifier.headerSwipe(
    index: Int,
    count: Int,
    enabled: Boolean = true,
    onIndexChange: (Int) -> Unit,
): Modifier {
    if (!enabled || count <= 1) return this
    return pointerInput(index, count, enabled) {
        var totalDrag = 0f
        detectHorizontalDragGestures(
            onDragStart = { totalDrag = 0f },
            onDragCancel = { totalDrag = 0f },
            onDragEnd = {
                val threshold = 72.dp.toPx()
                if (totalDrag <= -threshold && index < count - 1) {
                    onIndexChange(index + 1)
                } else if (totalDrag >= threshold && index > 0) {
                    onIndexChange(index - 1)
                }
                totalDrag = 0f
            },
            onHorizontalDrag = { change, dragAmount ->
                change.consume()
                totalDrag += dragAmount
            },
        )
    }
}
