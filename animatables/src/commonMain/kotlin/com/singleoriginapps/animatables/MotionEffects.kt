package com.singleoriginapps.animatables

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.DurationBasedAnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.MotionDurationScale

/** Bounded decorative timing, separate from the theme's spatial and effects springs. */
internal object MotionEffectTokens {
    const val ShimmerSweeps: Int = 2
    private const val ShimmerSweepMillis: Int = 2000
    val ShimmerSweepSpec: DurationBasedAnimationSpec<Float> = tween(
        durationMillis = ShimmerSweepMillis,
        easing = LinearEasing,
    )
}

/** Reference-derived choreography, named separately from the host's general Material scheme. */
internal object ReferenceRevealTokens {
    val Decelerate = CubicBezierEasing(.22f, 1f, .36f, 1f)
    val SuccessBob = CubicBezierEasing(.34f, 1.35f, .64f, 1f)
    val RevealSpec: FiniteAnimationSpec<Float> = tween(500, easing = Decelerate)
    val SuccessBobSpec: FiniteAnimationSpec<Float> = tween(500, easing = SuccessBob)
    val SuccessPathSpec: FiniteAnimationSpec<Float> = tween(500, easing = Decelerate)
    const val LineStaggerMillis = 40L
    const val MaximumLineStaggerMillis = 300L
    const val SuccessPathDelayMillis = 80L
}

/**
 * Read the effect context in composition. Compose tracks changes to snapshot-backed
 * duration scales, including a change to zero during a delay. No per-component collector.
 */
@Composable
internal fun rememberMotionEnabled(): Boolean {
    if (!LocalAnimatablesMotionEnabled.current || !rememberPlatformMotionEnabled()) return false
    val scale = rememberCoroutineScope().coroutineContext[MotionDurationScale]
    return (scale?.scaleFactor ?: 1f) > 0f
}
