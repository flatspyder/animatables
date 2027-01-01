package com.singleoriginapps.animatables

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Reveals a short column of [count] non-interactive items with independent fade and travel springs.
 *
 * Space starts by [staggerMillis], set [travel] to zero for a fade alone or use [reverse] to
 * start at the bottom. Change [replayKey] to repeat the entrance. Hiding removes content
 * immediately by default. With [animateExit], rows leave in the opposite order and keep
 * their layout space until the last row settles. Keep interactive controls outside this group.
 * Exiting rows leave accessibility semantics immediately. Motion opt-out skips all delays.
 */
@Composable
public fun StaggeredContent(
    count: Int,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    replayKey: Any = Unit,
    staggerMillis: Int = 55,
    travel: Dp = 12.dp,
    reverse: Boolean = false,
    animateExit: Boolean = false,
    content: @Composable (Int) -> Unit,
) {
    require(count >= 0) { "count must be nonnegative" }
    require(staggerMillis >= 0) { "staggerMillis must be nonnegative" }
    require(travel.value.isFinite()) { "travel must be finite" }
    val enabled = rememberMotionEnabled()
    var retained by remember { mutableStateOf(false) }
    if (!visible && (!retained || !animateExit || !enabled)) {
        if (retained) SideEffect { retained = false }
        return
    }

    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val rows = List(count) { remember(replayKey) { RowMotion(if (enabled) 0f else 1f) } }
    LaunchedEffect(rows, visible, enabled, reverse, staggerMillis) {
        if (visible) retained = true
        val backwards = if (visible) reverse else !reverse
        val target = if (visible) 1f else 0f
        coroutineScope {
            rows.forEachIndexed { index, row ->
                if (!enabled) {
                    row.opacity.snapTo(target)
                    row.position.snapTo(target)
                } else if (row.opacity.value != target || row.position.value != target) {
                    launch {
                        // Only stagger rows starting from rest. Reversals should respond at once.
                        if (row.opacity.value == 1f - target && row.position.value == 1f - target) {
                            val order = if (backwards) rows.lastIndex - index else index
                            val scale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
                            delay((staggerMillis.toLong() * order * scale).toLong())
                        }
                        launch { row.opacity.animateTo(target, effects) }
                        row.position.animateTo(target, spatial)
                    }
                }
            }
        }
        if (!visible) retained = false
    }

    Column(if (visible) modifier else modifier.clearAndSetSemantics {}) {
        rows.forEachIndexed { index, row ->
            Box(Modifier.graphicsLayer {
                alpha = if (enabled) row.opacity.value.coerceIn(0f, 1f) else 1f
                translationY = if (enabled) (1f - row.position.value) * travel.toPx() else 0f
            }) { content(index) }
        }
    }
}

private class RowMotion(initial: Float) {
    val opacity = Animatable(initial)
    val position = Animatable(initial)
}

/** Original entry point for callers that pass [content] as the fifth positional argument. */
@Composable
public fun StaggeredContent(
    count: Int,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    replayKey: Any = Unit,
    content: @Composable (Int) -> Unit,
) {
    StaggeredContent(count, modifier, visible, replayKey, staggerMillis = 55, content = content)
}
