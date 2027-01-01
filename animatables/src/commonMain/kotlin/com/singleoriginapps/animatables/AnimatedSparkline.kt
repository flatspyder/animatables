package com.singleoriginapps.animatables

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Default motion for [AnimatedSparkline] data changes. */
public object SparklineDefaults {
    /** A visible rebound in a compact plot with a sub-pixel settling threshold. */
    public val animationSpec: FiniteAnimationSpec<Float> = spring(
        dampingRatio = .55f,
        stiffness = Spring.StiffnessMediumLow,
        visibilityThreshold = .001f,
    )
}

/**
 * Compact theme-aware Compose [Canvas] sparkline driven by caller-supplied [values].
 *
 * Supply an ordered list of numeric samples; non-finite values (`NaN`, infinities) are omitted.
 * An empty list draws a quiet resting baseline, and a single finite value draws a centered
 * reference line with an optional end-point dot. The component owns no sampling or polling clock.
 *
 * The curve reveals along the reading direction and smoothly morphs between series updates using
 * a spring tuned for compact plots. Vertical space above and below the data lets even the
 * highest and lowest points rebound. Override [animationSpec] for data updates and [revealSpec]
 * for the Material Expressive entrance and replay. Pass a new list when data changes.
 * The end dot tracks the leading edge of the stroke. Enable [showAreaFill] for a soft vertical
 * wash beneath the curve and [showEndDot] to emphasize the latest point. In right-to-left layouts,
 * the series flows right to left unless [mirrorInRtl] is `false`. Change [replayKey] to replay the
 * reveal sweep.
 *
 * Pass a localized [contentDescription] summarizing the trend for accessibility services (or an
 * empty string when adjacent text already carries the full meaning). App- and system-disabled
 * motion renders the complete resting sparkline immediately.
 *
 * @throws IllegalArgumentException if [strokeWidth] or [endDotRadius] is negative.
 */
@Composable
public fun AnimatedSparkline(
    values: List<Float>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    strokeWidth: Dp = 2.dp,
    showAreaFill: Boolean = true,
    areaFillColor: Color = lineColor.copy(alpha = 0.18f),
    showEndDot: Boolean = true,
    endDotRadius: Dp = 3.5.dp,
    mirrorInRtl: Boolean = true,
    replayKey: Any = Unit,
    animationSpec: FiniteAnimationSpec<Float> = SparklineDefaults.animationSpec,
    revealSpec: FiniteAnimationSpec<Float> = MotionScheme.expressive().defaultSpatialSpec(),
) {
    require(strokeWidth.value.isFinite() && strokeWidth >= 0.dp) { "strokeWidth must be nonnegative" }
    require(endDotRadius.value.isFinite() && endDotRadius >= 0.dp) { "endDotRadius must be nonnegative" }

    val enabled = rememberMotionEnabled()
    val normalized = remember(values) { normalizeSparklineValues(values) }
    val target = remember(normalized) { SparklineCurve(normalized) }
    val baselineColor = MaterialTheme.colorScheme.outlineVariant

    val reveal = remember { Animatable(if (enabled) 0f else 1f) }
    val morph = remember { Animatable(1f) }
    var transition by remember { mutableStateOf<SparklineMorph?>(null) }
    var previous by remember { mutableStateOf(target) }
    var lastReplayKey by remember { mutableStateOf(replayKey) }

    val measure = remember { PathMeasure() }
    val curve = remember { Path() }
    val segment = remember { Path() }
    val area = remember { Path() }

    val density = LocalDensity.current
    val strokePx = with(density) { strokeWidth.toPx().coerceAtLeast(.5f) }
    val stroke = remember(strokePx) { Stroke(strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    val gradient = remember(areaFillColor) {
        Brush.verticalGradient(listOf(areaFillColor, areaFillColor.copy(alpha = 0f)))
    }

    LaunchedEffect(target, enabled) {
        if (!enabled || normalized.isEmpty()) {
            transition = null
            previous = target
            morph.snapTo(1f)
        } else if (previous !== target) {
            // The outgoing morph is discarded, so its last buffer becomes the new starting curve.
            val current = transition?.at(morph.value) ?: previous
            transition = SparklineMorph(current, target)
            previous = target
            morph.snapTo(0f)
            morph.animateTo(1f, animationSpec)
            transition = null
        }
    }

    LaunchedEffect(replayKey, enabled) {
        val replayed = replayKey != lastReplayKey
        lastReplayKey = replayKey
        if (!enabled) {
            reveal.snapTo(1f)
        } else {
            if (replayed) {
                reveal.snapTo(0f)
            }
            if (reveal.value < 1f) {
                reveal.animateTo(1f, revealSpec)
            }
        }
    }

    Canvas(
        modifier = modifier
            .size(140.dp, 44.dp)
            .clearAndSetSemantics {
                if (contentDescription.isNotBlank()) {
                    this.contentDescription = contentDescription
                }
            },
    ) {
        val dotPx = if (showEndDot) endDotRadius.toPx() else 0f
        val pad = maxOf(strokePx / 2f, dotPx) + 1f
        val chartWidth = (size.width - pad * 2f).coerceAtLeast(0f)
        val chartHeight = (size.height - pad * 2f).coerceAtLeast(0f)

        val revealFraction = if (enabled) reveal.value.coerceIn(0f, 1f) else 1f
        if (chartWidth <= 0f || chartHeight <= 0f) return@Canvas
        if (normalized.isEmpty()) {
            drawLine(
                color = baselineColor,
                start = Offset(pad, center.y),
                end = Offset(size.width - pad, center.y),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
            return@Canvas
        }

        val rtl = mirrorInRtl && layoutDirection == LayoutDirection.Rtl
        if (revealFraction <= 0.001f) return@Canvas
        val startX = if (rtl) size.width - pad else pad
        val endX = if (rtl) pad else size.width - pad
        val points = if (enabled) transition?.at(morph.value) ?: previous else target
        val end = points.trace(curve, startX, endX - startX, pad, chartHeight)

        // Trim by arc length so the tip stays attached even on steep segments and in RTL.
        val line: Path
        val tip: Offset
        if (revealFraction < 1f) {
            measure.setPath(curve, false)
            val distance = measure.length * revealFraction
            segment.reset()
            if (!measure.getSegment(0f, distance, segment, true)) return@Canvas
            line = segment
            tip = measure.getPosition(distance)
        } else {
            line = curve
            tip = end
        }
        if (normalized.size > 1 && showAreaFill && areaFillColor.alpha > 0f) {
            area.reset()
            area.addPath(line)
            area.lineTo(tip.x, size.height - pad)
            area.lineTo(startX, size.height - pad)
            area.close()
            drawPath(area, gradient)
        }
        if (strokeWidth > 0.dp) {
            drawPath(line, lineColor, style = stroke)
        }
        if (dotPx > 0f) {
            drawCircle(lineColor, dotPx * (revealFraction / .12f).coerceAtMost(1f), tip)
        }
    }
}

// Preserve the original Compose entry point for clients compiled against alpha03.
@Deprecated("Use the overload with motion specs", level = DeprecationLevel.HIDDEN)
@Composable
public fun AnimatedSparkline(
    values: List<Float>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    strokeWidth: Dp = 2.dp,
    showAreaFill: Boolean = true,
    areaFillColor: Color = lineColor.copy(alpha = 0.18f),
    showEndDot: Boolean = true,
    endDotRadius: Dp = 3.5.dp,
    mirrorInRtl: Boolean = true,
    replayKey: Any = Unit,
) {
    AnimatedSparkline(
        values, contentDescription, modifier, lineColor, strokeWidth, showAreaFill, areaFillColor,
        showEndDot, endDotRadius, mirrorInRtl, replayKey, animationSpec = SparklineDefaults.animationSpec,
    )
}

internal fun normalizeSparklineValues(values: List<Float>): List<Float> {
    val finite = values.filter { it.isFinite() }
    if (finite.isEmpty()) return emptyList()
    if (finite.size == 1) return listOf(0.5f)
    val minValue = finite.min()
    val maxValue = finite.max()
    val span = maxValue.toDouble() - minValue
    if (span == 0.0) return List(finite.size) { 0.5f }
    return finite.map { ((it.toDouble() - minValue) / span).toFloat() }
}
