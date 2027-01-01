package com.singleoriginapps.animatables

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Reveals a short column of [count] items with independent fade and travel springs.
 *
 * Space starts by [staggerMillis] (55 ms in the short overload), set [travel] to zero for
 * a fade alone or use [reverse] to start at the bottom. Change [replayKey] to repeat the
 * entrance. Hidden content leaves composition immediately. Use for non-interactive groups.
 * System duration scale applies to delays and springs. Disabling motion finishes the group
 * immediately and re-enabling it leaves settled rows still.
 */
@Composable
public fun StaggeredContent(
    count: Int,
    staggerMillis: Int,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    replayKey: Any = Unit,
    travel: Dp = 12.dp,
    reverse: Boolean = false,
    content: @Composable (Int) -> Unit,
) {
    require(count >= 0) { "count must be nonnegative" }
    require(staggerMillis >= 0) { "staggerMillis must be nonnegative" }
    require(travel.value.isFinite()) { "travel must be finite" }
    if (!visible) return
    val enabled = rememberMotionEnabled()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    Column(modifier) {
        repeat(count) { index ->
            val opacity = remember(replayKey) { Animatable(if (enabled) 0f else 1f) }
            val position = remember(replayKey) { Animatable(if (enabled) 0f else 1f) }
            val order = if (reverse) count - index - 1 else index
            LaunchedEffect(opacity, enabled, order, staggerMillis) {
                if (!enabled) {
                    opacity.snapTo(1f)
                    position.snapTo(1f)
                } else if (opacity.value != 1f || position.value != 1f) {
                    val scale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
                    if (opacity.value == 0f) delay((staggerMillis.toLong() * order * scale).toLong())
                    launch { opacity.animateTo(1f, effects) }
                    position.animateTo(1f, spatial)
                }
            }
            Box(Modifier.graphicsLayer {
                alpha = if (enabled) opacity.value.coerceIn(0f, 1f) else 1f
                translationY = if (enabled) (1f - position.value) * travel.toPx() else 0f
            }) { content(index) }
        }
    }
}

/** Reveals a short column at 55 ms intervals. Change [replayKey] to repeat the entrance. */
@Composable
public fun StaggeredContent(
    count: Int,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    replayKey: Any = Unit,
    content: @Composable (Int) -> Unit,
) {
    StaggeredContent(count, 55, modifier, visible, replayKey, content = content)
}
