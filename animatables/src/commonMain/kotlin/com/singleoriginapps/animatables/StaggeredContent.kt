package com.singleoriginapps.animatables

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * Reveals a short column in order. Hidden content leaves composition immediately.
 *
 * Change [replayKey] to repeat the entrance. Use for small, non-interactive groups.
 */
@Composable
public fun StaggeredContent(
    count: Int,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    replayKey: Any = Unit,
    content: @Composable (Int) -> Unit,
) {
    require(count >= 0)
    if (!visible) return
    val enabled = rememberMotionEnabled()
    val spec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    Column(modifier) {
        repeat(count) { index ->
            val amount = remember(enabled, replayKey) { Animatable(if (enabled) 0f else 1f) }
            LaunchedEffect(amount) {
                if (enabled) {
                    kotlinx.coroutines.delay(55L * index)
                    amount.animateTo(1f, spec)
                }
            }
            Box(Modifier.graphicsLayer {
                alpha = amount.value
                translationY = (1f - alpha) * 12.dp.toPx()
            }) { content(index) }
        }
    }
}
