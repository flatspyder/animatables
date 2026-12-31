package com.singleoriginapps.animatables

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/** Direction represented by an [AnimatedDelta] indicator. */
public enum class DeltaDirection {
    /** Positive or upward change. */
    Positive,

    /** Negative or downward change. */
    Negative,

    /** Flat or unchanged comparison. */
    Neutral,
}

/**
 * Compact directional delta indicator combining a Material Symbols directional glyph, formatted
 * [text], and semantic theme colors so direction never relies on color alone.
 *
 * Pass caller-formatted [text] (such as `"4.2%"` or `"$12.40"`), an optional localized [prefix]
 * (such as `"+"` or `"−"`), and a [direction]. Fast theme effects animate container and ink color
 * changes, while standard fast spatial motion transitions the directional icon and value without
 * bouncy overshoot.
 *
 * Supply a localized [contentDescription] (for example, `"Up 4.2 percent"` or `"Unchanged"`); when
 * `null`, accessibility reads the combined displayed text without announcing transient frames.
 * Set [showContainer] to `false` for inline usage without a pill background. App- and
 * system-disabled motion renders the resting direction, color, and text immediately.
 */
@Composable
public fun AnimatedDelta(
    text: String,
    direction: DeltaDirection,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    prefix: String? = null,
    style: TextStyle = MaterialTheme.typography.labelLarge,
    positiveContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    positiveContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    negativeContainerColor: Color = MaterialTheme.colorScheme.errorContainer,
    negativeContentColor: Color = MaterialTheme.colorScheme.onErrorContainer,
    neutralContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    neutralContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    showContainer: Boolean = true,
) {
    val enabled = rememberMotionEnabled()
    val displayText = formatDeltaDisplayText(prefix, text)
    val accessibleLabel = contentDescription ?: displayText

    val targetContainerColor = when (direction) {
        DeltaDirection.Positive -> positiveContainerColor
        DeltaDirection.Negative -> negativeContainerColor
        DeltaDirection.Neutral -> neutralContainerColor
    }
    val targetContentColor = when (direction) {
        DeltaDirection.Positive -> positiveContentColor
        DeltaDirection.Negative -> negativeContentColor
        DeltaDirection.Neutral -> neutralContentColor
    }

    val colorSpec = if (enabled) MaterialTheme.motionScheme.fastEffectsSpec<Color>() else snap()
    val containerColor = animateColorAsState(targetContainerColor, colorSpec, label = "DeltaContainer")
    val contentColor by animateColorAsState(targetContentColor, colorSpec, label = "DeltaContent")

    val effectsSpec = if (enabled) MaterialTheme.motionScheme.fastEffectsSpec<Float>() else snap()
    val spatialFloatSpec = if (enabled) MotionScheme.standard().fastSpatialSpec<Float>() else snap()
    val spatialOffsetSpec = if (enabled) MotionScheme.standard().fastSpatialSpec<IntOffset>() else snap()
    val spatialSizeSpec = if (enabled) MotionScheme.standard().fastSpatialSpec<IntSize>() else snap()

    val targetRotation = when (direction) {
        DeltaDirection.Positive -> 90f
        DeltaDirection.Negative -> -90f
        DeltaDirection.Neutral -> 0f
    }
    val arrowRotation = if (enabled) {
        animateFloatAsState(targetRotation, spatialFloatSpec, label = "DeltaArrowRotation")
    } else {
        rememberUpdatedState(targetRotation)
    }
    val arrowAlpha = if (enabled) {
        animateFloatAsState(
            if (direction == DeltaDirection.Neutral) 0f else 1f,
            effectsSpec,
            label = "DeltaArrowAlpha",
        )
    } else {
        rememberUpdatedState(if (direction == DeltaDirection.Neutral) 0f else 1f)
    }
    val neutralAlpha = if (enabled) {
        animateFloatAsState(
            if (direction == DeltaDirection.Neutral) 1f else 0f,
            effectsSpec,
            label = "DeltaNeutralAlpha",
        )
    } else {
        rememberUpdatedState(if (direction == DeltaDirection.Neutral) 1f else 0f)
    }

    val nudge = remember { Animatable(0f) }
    var settledOnce by remember { mutableStateOf(false) }
    LaunchedEffect(direction, displayText, enabled) {
        if (!settledOnce) {
            settledOnce = true
            nudge.snapTo(0f)
            return@LaunchedEffect
        }
        if (!enabled || direction == DeltaDirection.Neutral) {
            nudge.snapTo(0f)
        } else {
            val offset = if (direction == DeltaDirection.Positive) 1f else -1f
            nudge.snapTo(offset)
            nudge.animateTo(0f, spatialFloatSpec)
        }
    }

    val tabularStyle = remember(style) {
        style.copy(
            fontFeatureSettings = listOfNotNull(
                style.fontFeatureSettings?.takeIf { it.isNotBlank() },
                "tnum",
            ).joinToString(", "),
        )
    }

    val containerModifier = if (showContainer) {
        Modifier
            .drawBehind {
                val radius = size.height / 2f
                drawRoundRect(
                    color = if (enabled) containerColor.value else targetContainerColor,
                    cornerRadius = CornerRadius(radius, radius),
                )
            }
            .padding(horizontal = 10.dp, vertical = 4.dp)
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .clearAndSetSemantics { this.contentDescription = accessibleLabel }
            .then(containerModifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier.size(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = DeltaSymbols.ArrowLeft,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer {
                        val alphaValue = if (enabled) {
                            arrowAlpha.value.coerceIn(0f, 1f)
                        } else {
                            if (direction == DeltaDirection.Neutral) 0f else 1f
                        }
                        alpha = alphaValue
                        rotationZ = if (enabled) arrowRotation.value else targetRotation
                        translationY = if (enabled) nudge.value * 2.5.dp.toPx() else 0f
                    },
            )
            Icon(
                imageVector = DeltaSymbols.NeutralBar,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer {
                        alpha = if (enabled) {
                            neutralAlpha.value.coerceIn(0f, 1f)
                        } else {
                            if (direction == DeltaDirection.Neutral) 1f else 0f
                        }
                    },
            )
        }

        AnimatedContent(
            targetState = DeltaTextState(displayText, direction),
            contentKey = { it.text },
            contentAlignment = Alignment.CenterStart,
            transitionSpec = {
                val slideSign = when (targetState.direction) {
                    DeltaDirection.Positive -> 1
                    DeltaDirection.Negative -> -1
                    DeltaDirection.Neutral -> 0
                }
                val enter = fadeIn(effectsSpec) + slideInVertically(spatialOffsetSpec) { height ->
                    if (enabled) (height * 0.45f).toInt() * slideSign else 0
                }
                val exit = fadeOut(effectsSpec) + slideOutVertically(spatialOffsetSpec) { height ->
                    if (enabled) -(height * 0.45f).toInt() * slideSign else 0
                }
                (enter togetherWith exit).using(
                    SizeTransform(clip = true) { _, _ -> spatialSizeSpec },
                )
            },
            label = "DeltaValue",
        ) { state ->
            Text(
                text = state.text,
                color = contentColor,
                style = tabularStyle,
                maxLines = 1,
            )
        }
    }
}

internal fun formatDeltaDisplayText(prefix: String?, text: String): String =
    if (prefix.isNullOrEmpty()) text else "$prefix$text"

private data class DeltaTextState(
    val text: String,
    val direction: DeltaDirection,
)

// Material Symbols Rounded (400 weight, 24px optical size), Apache-2.0.
// Source revision: 10ecc14790612ca8fd164e3f4ffe9c16fc50d5b7. See THIRD_PARTY_NOTICES.md.
private object DeltaSymbols {
    private const val ArrowBackPath =
        "m313-440 196 196q12 12 11.5 28T508-188q-12 11-28 11.5T452-188L188-452q-6-6-8.5-13t-2.5-15q0-8 2.5-15t8.5-13l264-264q11-11 27.5-11t28.5 11q12 12 12 28.5T508-715L313-520h447q17 0 28.5 11.5T800-480q0 17-11.5 28.5T760-440H313Z"
    private const val RemovePath =
        "M240-440q-17 0-28.5-11.5T200-480q0-17 11.5-28.5T240-520h480q17 0 28.5 11.5T760-480q0 17-11.5 28.5T720-440H240Z"

    val ArrowLeft: ImageVector by lazy { symbol("DeltaArrow", ArrowBackPath) }
    val NeutralBar: ImageVector by lazy { symbol("DeltaNeutral", RemovePath) }

    private fun symbol(name: String, path: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 960f, 960f).apply {
            addGroup(translationY = 960f)
            addPath(addPathNodes(path), fill = SolidColor(Color.Black))
            clearGroup()
        }.build()
}
