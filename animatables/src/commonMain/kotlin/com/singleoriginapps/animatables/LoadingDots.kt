package com.singleoriginapps.animatables

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Three dots that brighten in sequence while work is pending.
 *
 * Pass a localized [label] for accessibility services, or `null` when placed beside an existing
 * status label; `"Loading"` is an English fallback. Pause the wave with [active] and customize
 * dot tint with [color]. When paused or with motion disabled, all three dots remain visible and
 * still.
 */
@Composable
public fun LoadingDots(
    modifier: Modifier = Modifier,
    active: Boolean = true,
    label: String? = "Loading",
    color: Color = LocalContentColor.current,
) {
    val phase = if (active && rememberMotionEnabled()) {
        rememberInfiniteTransition(label = "Dots").animateFloat(
            0f, 1f, infiniteRepeatable(tween(1050, easing = LinearEasing)), label = "Wave"
        )
    } else null
    Canvas(modifier.size(40.dp, 12.dp).semantics {
        if (label != null) contentDescription = label
    }) {
        val radius = minOf(size.width / 10, size.height / 2)
        repeat(3) { index ->
            val angle = ((phase?.value ?: 0f) - index / 3f) * 2 * kotlin.math.PI
            val alpha = if (phase == null) 1f else 0.65f + 0.35f * kotlin.math.cos(angle).toFloat()
            drawCircle(color, radius, Offset(center.x + (index - 1) * radius * 3, center.y), alpha)
        }
    }
}
