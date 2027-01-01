package com.singleoriginapps.animatables

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle

/**
 * Interpolates a finite [value] while exposing only the target string to accessibility services.
 *
 * The default [format] renders whole integers (`toInt().toString()`). Supply a fast, pure,
 * locale-aware [format] function for localized decimals, grouping separators, currency, or units.
 * For exact decimal place-value rolling or large integers, use [NumberPopIn]. Shares timing with
 * [animateMetricAsState].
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
    val display by remember(current, format) { derivedStateOf { format(current.value) } }
    Text(display, modifier.clearAndSetSemantics { contentDescription = target }, style = style)
}

/**
 * Interpolates a finite [value] using the theme's default effects motion.
 *
 * Share one state across coordinated visuals such as a progress ring and its percentage label.
 * Snaps immediately to [value] when motion is disabled. Keep task completion and other business
 * decisions in the host.
 */
@Composable
public fun animateMetricAsState(value: Float): State<Float> {
    require(value.isFinite()) { "value must be finite" }
    return if (rememberMotionEnabled()) {
        animateFloatAsState(value, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "Metric")
    } else rememberUpdatedState(value)
}
