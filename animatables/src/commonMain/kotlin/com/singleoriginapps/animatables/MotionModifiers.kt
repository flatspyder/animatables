package com.singleoriginapps.animatables

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * Plays a brief horizontal shake when [trigger] changes, for example after a rejected submission.
 *
 * Initial composition is static. Changing [trigger] mid-motion restarts cleanly from rest; when
 * motion is disabled via [AnimatablesMotion] or system animation scale, translation stays zero.
 * Focus and pointer input on the modified element remain uninterrupted.
 */
public fun Modifier.shake(trigger: Any): Modifier = feedbackMotion(trigger, true)

/**
 * Plays a brief scale emphasis pulse when [trigger] changes.
 *
 * Initial composition is static. Changing [trigger] mid-motion restarts cleanly from rest; when
 * motion is disabled via [AnimatablesMotion] or system animation scale, scale stays `1f`.
 * Focus and pointer input on the modified element remain uninterrupted.
 */
public fun Modifier.pulse(trigger: Any): Modifier = feedbackMotion(trigger, false)

private fun Modifier.feedbackMotion(trigger: Any, shake: Boolean): Modifier = composed {
    val enabled = rememberMotionEnabled()
    val amount = remember { Animatable(0f) }
    var last by remember { mutableStateOf(trigger) }
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    LaunchedEffect(trigger, enabled) {
        val changed = last != trigger
        last = trigger
        amount.snapTo(0f)
        if (enabled && changed) {
            if (shake) {
                amount.animateTo(0f, keyframes {
                    durationMillis = 280
                    -1f at 45
                    1f at 110
                    -0.5f at 175
                    0.25f at 235
                })
            } else {
                amount.animateTo(1f, spec)
                amount.animateTo(0f, spec)
            }
        }
    }
    graphicsLayer {
        val value = if (enabled) amount.value else 0f
        if (shake) translationX = value * 6.dp.toPx()
        else {
            scaleX = 1f + value * 0.06f
            scaleY = scaleX
        }
    }
}
