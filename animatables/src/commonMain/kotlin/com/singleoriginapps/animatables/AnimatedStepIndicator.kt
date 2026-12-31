package com.singleoriginapps.animatables

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Tracks a zero-based [current] step in a short horizontal sequence of [count] steps.
 *
 * Pass a localized [label] describing the current position (for example `"Step 2 of 5"`).
 * Segment fill uses the theme's critically damped fast effects spec rather than a spatial spring
 * so overshoot never bleeds fill into the next unreached step, and snaps immediately when motion
 * is disabled. Order mirrors automatically in right-to-left layouts.
 */
@Composable
public fun AnimatedStepIndicator(
    current: Int,
    count: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    require(count > 0) { "count must be positive" }
    require(current in 0 until count) { "current ($current) must be in 0 until $count" }
    val colors = MaterialTheme.colorScheme
    val position = if (rememberMotionEnabled()) {
        animateFloatAsState(current.toFloat(), MaterialTheme.motionScheme.fastEffectsSpec(), label = "step")
    } else rememberUpdatedState(current.toFloat())
    Canvas(modifier.size((count * 36).dp, 10.dp).semantics { contentDescription = label }) {
        val pitch = size.width / count
        fun x(index: Float): Float {
            val offset = (index + 0.5f) * pitch
            return if (layoutDirection == LayoutDirection.Rtl) size.width - offset else offset
        }
        repeat(count) { index ->
            val width = pitch * 0.85f
            val start = x(index.toFloat()) - width / 2
            val fraction = (position.value + 1 - index).coerceIn(0f, 1f)
            val left = if (layoutDirection == LayoutDirection.Rtl) start + width * (1 - fraction) else start
            drawRect(colors.surfaceVariant, Offset(start, 0f), Size(width, size.height))
            drawRect(colors.primary, Offset(left, 0f), Size(width * fraction, size.height))
        }
    }
}
