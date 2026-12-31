package com.singleoriginapps.animatables

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle

/**
 * Interpolates a finite number while exposing only the target string to accessibility services.
 *
 * The default shows whole numbers. Supply a fast, pure [format] function for fractions. For exact decimal or large integer values use NumberPopIn.
 */
@Composable
public fun AnimatedNumber(
    value: Float,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    format: (Float) -> String = { it.toInt().toString() },
) {
    val current = animateMetricAsState(value)
    val target = format(value)
    Text(format(current.value), modifier.clearAndSetSemantics { contentDescription = target }, style = style)
}

/**
 * Interpolates a finite value using the theme's effects motion. Use the same state for a
 * progress arc and its label. Keep task completion and other business decisions in the host.
 */
@Composable
public fun animateMetricAsState(value: Float): State<Float> {
    require(value.isFinite())
    return if (rememberMotionEnabled()) {
        animateFloatAsState(value, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "Metric")
    } else rememberUpdatedState(value)
}
