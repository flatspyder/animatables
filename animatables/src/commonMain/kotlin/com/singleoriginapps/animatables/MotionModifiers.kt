package com.singleoriginapps.animatables

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shakes horizontally on each change of [trigger]. Initial composition stays still.
 * Repeated events start at the current displacement. Focus and input stay with the host.
 */
public fun Modifier.shake(trigger: Any): Modifier = shake(trigger, 6.dp)

/** Plays [shake] with a custom peak displacement in each direction. */
public fun Modifier.shake(trigger: Any, amplitude: Dp): Modifier = composed {
    require(amplitude.value.isFinite() && amplitude >= 0.dp) { "amplitude must be finite and nonnegative" }
    val offset = rememberFeedback(trigger) {
        animateTo(0f, keyframes {
            durationMillis = 320
            value at 0 using FastOutSlowInEasing
            -1f at 48 using FastOutSlowInEasing
            .76f at 120 using FastOutSlowInEasing
            -.44f at 190 using FastOutSlowInEasing
            .19f at 256 using FastOutSlowInEasing
        })
    }
    graphicsLayer { translationX = offset.value * amplitude.toPx() }
}

/** Plays one scale pulse per [trigger] change. Initial composition and reduced motion stay still. */
public fun Modifier.pulse(trigger: Any): Modifier = composed {
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val pulse = rememberFeedback(trigger) {
        animateTo(1f, spec)
        animateTo(0f, spec)
    }
    graphicsLayer {
        scaleX = 1f + pulse.value * .06f
        scaleY = scaleX
    }
}

/**
 * Tracks presses from the same [interactionSource] passed to the host button or clickable.
 * Release and cancellation spring back to full size. Adds no pointer handler or semantics.
 */
public fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = .96f,
): Modifier = composed {
    require(pressedScale > 0f && pressedScale <= 1f) { "pressedScale must be in (0, 1]" }
    if (!rememberMotionEnabled()) return@composed Modifier
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = animateFloatAsState(
        if (pressed) pressedScale else 1f,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "Press",
    )
    graphicsLayer {
        scaleX = scale.value
        scaleY = scaleX
    }
}

/**
 * Briefly highlights the background each time [value] changes, skipping initial composition.
 * Apply before padding and after any opaque background. The default is a soft primary tint.
 */
public fun Modifier.highlightOnChange(
    value: Any?,
    color: Color = Color.Unspecified,
): Modifier = composed {
    val tint = color.takeOrElse { MaterialTheme.colorScheme.primary.copy(alpha = .16f) }
    val attack = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val highlight = rememberFeedback(value) {
        animateTo(1f, attack)
        animateTo(0f, tween(560))
    }
    drawBehind {
        val strength = highlight.value.coerceIn(0f, 1f)
        if (strength > 0f) drawRoundRect(tint, cornerRadius = CornerRadius(8.dp.toPx()), alpha = strength)
    }
}

/**
 * Gently grows and recedes while [active]. Supply a pause control for prolonged activity.
 * One cycle lasts two [halfCycleMillis] intervals. Reduced motion keeps the original size.
 */
public fun Modifier.breathe(
    active: Boolean = true,
    peakScale: Float = 1.035f,
    halfCycleMillis: Int = 1400,
): Modifier = composed {
    require(peakScale.isFinite() && peakScale >= 1f) { "peakScale must be finite and at least one" }
    require(halfCycleMillis > 0) { "halfCycleMillis must be positive" }
    if (!rememberMotionEnabled()) return@composed Modifier
    val amount = remember { Animatable(0f) }
    val settle = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    LaunchedEffect(active, halfCycleMillis) {
        if (active) {
            // A restart during release must still reach the original baseline on each cycle.
            amount.animateTo(1f, tween(halfCycleMillis))
            amount.animateTo(0f, infiniteRepeatable(tween(halfCycleMillis), RepeatMode.Reverse))
        } else {
            amount.animateTo(0f, settle)
        }
    }
    graphicsLayer {
        scaleX = 1f + (peakScale - 1f) * amount.value
        scaleY = scaleX
    }
}

@Composable
private fun rememberFeedback(
    trigger: Any?,
    play: suspend Animatable<Float, AnimationVector1D>.() -> Unit,
): State<Float> {
    val enabled = rememberMotionEnabled()
    val amount = remember(enabled) { Animatable(0f) }
    var last by remember { mutableStateOf(trigger) }
    LaunchedEffect(trigger, enabled) {
        val changed = last != trigger
        last = trigger
        if (enabled && changed) amount.play()
    }
    return amount.asState()
}
