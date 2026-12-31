package com.singleoriginapps.animatables

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Composable
internal fun skeletonPhase(active: Boolean): State<Float> {
    if (!active || !rememberMotionEnabled()) return remember { mutableStateOf(0f) }
    return rememberInfiniteTransition(label = "Loading").animateFloat(
        0f, 1f, infiniteRepeatable(tween(850), RepeatMode.Reverse), label = "Pulse"
    )
}

/**
 * A rounded placeholder that pulses gently while loading.
 *
 * Supply the final content dimensions with [modifier]. A parent [SkeletonGroup] shares its
 * pulse across children. Place localized loading semantics on the surrounding container. With
 * [active] set to `false` or motion disabled, the shape remains visible at a fixed opacity.
 */
@Composable
public fun Skeleton(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.small,
    active: Boolean = true,
) {
    val phase = if (active) LocalSkeletonPhase.current ?: skeletonPhase(true) else null
    val color = MaterialTheme.colorScheme.onSurface
    Box(modifier.size(120.dp, 16.dp).clip(shape).drawBehind {
        drawRect(color, alpha = 0.12f + 0.09f * (phase?.value ?: 0f))
    })
}
