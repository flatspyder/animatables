package com.singleoriginapps.animatables

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Compact theme-aware Compose [Canvas] sparkline driven by caller-supplied [values].
 *
 * Supply an ordered list of numeric samples; non-finite values (`NaN`, infinities) are omitted.
 * An empty list draws a quiet resting baseline, and a single finite value draws a centered
 * reference line with an optional end-point dot. The component owns no sampling or polling clock.
 *
 * The curve reveals along the reading direction and smoothly morphs between series updates using
 * the Material Expressive spatial spring. Supply a finite [animationSpec] for updates and,
 * optionally, a separate [revealSpec] for the initial sweep and replay. The end dot tracks
 * the leading edge of the stroke. Enable [showAreaFill] for a soft vertical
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
    animationSpec: FiniteAnimationSpec<Float> = MotionScheme.expressive().defaultSpatialSpec(),
    revealSpec: FiniteAnimationSpec<Float> = animationSpec,
) {
    require(strokeWidth >= 0.dp) { "strokeWidth must be nonnegative" }
    require(endDotRadius >= 0.dp) { "endDotRadius must be nonnegative" }

    val enabled = rememberMotionEnabled()
    val normalized = remember(values) { normalizeSparklineValues(values) }
    val baselineColor = MaterialTheme.colorScheme.outlineVariant

    val reveal = remember { Animatable(if (enabled) 0f else 1f) }
    val morph = remember { Animatable(1f) }
    var fromSeries by remember { mutableStateOf(normalized) }
    var toSeries by remember { mutableStateOf(normalized) }
    var lastReplayKey by remember { mutableStateOf(replayKey) }

    val measure = remember { PathMeasure() }
    val curve = remember { Path() }
    val segment = remember { Path() }
    val area = remember { Path() }

    LaunchedEffect(normalized, enabled) {
        if (!enabled) {
            fromSeries = normalized
            toSeries = normalized
            morph.snapTo(1f)
        } else if (normalized != toSeries) {
            fromSeries = interpolateSparklineSeries(fromSeries, toSeries, morph.value)
            toSeries = normalized
            morph.snapTo(0f)
            morph.animateTo(1f, animationSpec)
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
        val strokePx = strokeWidth.toPx().coerceAtLeast(0.5f)
        val dotPx = if (showEndDot) endDotRadius.toPx() else 0f
        val pad = maxOf(strokePx / 2f, dotPx) + 1f
        val chartWidth = (size.width - pad * 2f).coerceAtLeast(0f)
        val chartHeight = (size.height - pad * 2f).coerceAtLeast(0f)

        val revealFraction = if (enabled) reveal.value.coerceIn(0f, 1f) else 1f
        val morphFraction = if (enabled) morph.value else 1f
        val points = if (enabled) {
            interpolateSparklineSeries(fromSeries, toSeries, morphFraction)
        } else {
            normalized
        }

        if (points.isEmpty()) {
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
        fun y(index: Int) = pad + chartHeight * (1f - points[index])
        if (chartWidth <= 0f || chartHeight <= 0f) return@Canvas
        curve.reset()
        curve.moveTo(startX, y(0))
        if (points.size == 1) {
            curve.lineTo(endX, y(0))
        } else {
            val dx = (endX - startX) / points.lastIndex
            for (index in 1..points.lastIndex) {
                val x = startX + dx * index
                val midX = x - dx * .5f
                curve.cubicTo(midX, y(index - 1), midX, y(index), x, y(index))
            }
        }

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
            tip = Offset(endX, y(points.lastIndex))
        }
        if (points.size > 1 && showAreaFill && areaFillColor.alpha > 0f) {
            area.reset()
            area.addPath(line)
            area.lineTo(tip.x, size.height - pad)
            area.lineTo(startX, size.height - pad)
            area.close()
            drawPath(
                area,
                Brush.verticalGradient(
                    listOf(areaFillColor, areaFillColor.copy(alpha = 0f)),
                    startY = pad, endY = size.height - pad,
                ),
            )
        }
        if (strokeWidth > 0.dp) {
            drawPath(line, lineColor, style = Stroke(strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        if (dotPx > 0f) {
            drawCircle(lineColor, dotPx * (revealFraction / .12f).coerceAtMost(1f), tip)
        }
    }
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

internal fun resampleSparklineSeries(series: List<Float>, count: Int): List<Float> {
    if (count <= 0 || series.isEmpty()) return emptyList()
    if (series.size == count) return series
    if (series.size == 1) return List(count) { series[0] }
    val denominator = (count - 1).coerceAtLeast(1)
    return List(count) { index ->
        val position = index.toFloat() * (series.size - 1) / denominator
        val start = position.toInt().coerceIn(series.indices)
        val end = (start + 1).coerceAtMost(series.lastIndex)
        val fraction = position - start
        (series[start] * (1f - fraction) + series[end] * fraction).coerceIn(0f, 1f)
    }
}

internal fun interpolateSparklineSeries(
    from: List<Float>,
    to: List<Float>,
    fraction: Float,
): List<Float> {
    // A spatial spring can settle past its target. Bound each y coordinate, keeping
    // interior samples responsive without drawing outside the plot.
    val t = if (fraction.isFinite()) fraction.coerceIn(0f, 1.15f) else normalizedFraction(fraction)
    if (to.isEmpty()) return emptyList()
    if (from.isEmpty() || t == 1f || (t > 1f && from.size != to.size)) return to
    if (t <= 0f) return from
    val count = maxOf(from.size, to.size)
    val a = resampleSparklineSeries(from, count)
    val b = resampleSparklineSeries(to, count)
    return List(count) { index ->
        (a[index] + (b[index] - a[index]) * t).coerceIn(0f, 1f)
    }
}
