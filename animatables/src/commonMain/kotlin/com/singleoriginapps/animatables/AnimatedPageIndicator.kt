package com.singleoriginapps.animatables

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Tracks a zero-based current page in a short horizontal sequence.
 *
 * Pass a localized [label] describing the current position. Order follows layout direction.
 */
@Composable
public fun AnimatedPageIndicator(
    current: Int,
    count: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    require(current in 0 until count)
    val colors = MaterialTheme.colorScheme
    val position = if (rememberMotionEnabled()) {
        animateFloatAsState(current.toFloat(), MaterialTheme.motionScheme.fastEffectsSpec(), label = "page")
    } else rememberUpdatedState(current.toFloat())
    Canvas(modifier.size((count * 16).dp, 10.dp).semantics { contentDescription = label }) {
        val pitch = size.width / count
        val radius = minOf(pitch / 3, size.height / 2)
        fun x(index: Float): Float {
            val offset = (index + 0.5f) * pitch
            return if (layoutDirection == LayoutDirection.Rtl) size.width - offset else offset
        }
        repeat(count) { index ->
            drawCircle(colors.outlineVariant, radius * 0.75f, Offset(x(index.toFloat()), center.y))
        }
        drawCircle(colors.primary, radius, Offset(x(position.value.coerceIn(0f, count - 1f)), center.y))
    }
}
