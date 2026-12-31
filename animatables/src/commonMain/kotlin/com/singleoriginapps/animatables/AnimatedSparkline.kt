package com.singleoriginapps.animatables

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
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
 * [MaterialTheme.motionScheme] default effects motion. Enable [showAreaFill] for a soft vertical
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
    var initialized by remember { mutableStateOf(false) }
    var lastReplayKey by remember { mutableStateOf(replayKey) }

    val motionSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    LaunchedEffect(normalized, enabled) {
        if (!initialized) {
            initialized = true
            fromSeries = normalized
            toSeries = normalized
            morph.snapTo(1f)
            return@LaunchedEffect
        }
        if (normalized == toSeries) {
            if (!enabled) morph.snapTo(1f)
            return@LaunchedEffect
        }
        if (!enabled) {
            fromSeries = normalized
            toSeries = normalized
            morph.snapTo(1f)
        } else {
            val currentSnapshot = interpolateSparklineSeries(
                from = fromSeries,
                to = toSeries,
                fraction = morph.value.coerceIn(0f, 1f),
            )
            fromSeries = currentSnapshot
            toSeries = normalized
            morph.snapTo(0f)
            morph.animateTo(1f, motionSpec)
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
                reveal.animateTo(1f, motionSpec)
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
        val morphFraction = if (enabled) morph.value.coerceIn(0f, 1f) else 1f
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
        val revealedSpan = pad + chartWidth * revealFraction + strokePx / 2f
        val clipLeft = if (rtl) (size.width - revealedSpan).coerceAtLeast(0f) else 0f
        val clipRight = if (rtl) size.width else revealedSpan.coerceAtMost(size.width)

        if (points.size == 1) {
            val y = pad + chartHeight * (1f - points[0])
            val startX = if (rtl) size.width - pad else pad
            val endX = if (rtl) pad else size.width - pad
            clipRect(left = clipLeft, top = 0f, right = clipRight, bottom = size.height) {
                drawLine(
                    color = lineColor,
                    start = Offset(startX, y),
                    end = Offset(endX, y),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
            }
            if (showEndDot && dotPx > 0f) {
                val dotFactor = if (!enabled) 1f else ((revealFraction - 0.7f) / 0.3f).coerceIn(0f, 1f)
                if (dotFactor > 0f) {
                    drawCircle(
                        color = lineColor,
                        radius = dotPx * dotFactor,
                        center = Offset(endX, y),
                        alpha = dotFactor,
                    )
                }
            }
            return@Canvas
        }

        val lastIndex = points.lastIndex
        val coords = List(points.size) { index ->
            val t = index.toFloat() / lastIndex
            val x = if (rtl) pad + chartWidth * (1f - t) else pad + chartWidth * t
            val y = pad + chartHeight * (1f - points[index])
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (index in 1 until coords.size) {
                val prev = coords[index - 1]
                val curr = coords[index]
                val midX = (prev.x + curr.x) / 2f
                cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
            }
        }

        clipRect(left = clipLeft, top = 0f, right = clipRight, bottom = size.height) {
            if (showAreaFill && areaFillColor.alpha > 0f) {
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, size.height - pad)
                    lineTo(coords.first().x, size.height - pad)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(areaFillColor, areaFillColor.copy(alpha = 0f)),
                        startY = pad,
                        endY = size.height - pad,
                    ),
                )
            }

            if (strokeWidth > 0.dp) {
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }

        if (showEndDot && dotPx > 0f) {
            val dotFactor = if (!enabled) 1f else ((revealFraction - 0.7f) / 0.3f).coerceIn(0f, 1f)
            if (dotFactor > 0f) {
                drawCircle(
                    color = lineColor,
                    radius = dotPx * dotFactor,
                    center = coords.last(),
                    alpha = dotFactor,
                )
            }
        }
    }
}

internal fun normalizeSparklineValues(values: List<Float>): List<Float> {
    val finite = values.filter { it.isFinite() }
    if (finite.isEmpty()) return emptyList()
    if (finite.size == 1) return listOf(0.5f)
    val minValue = finite.min()
    val maxValue = finite.max()
    val span = maxValue - minValue
    if (span == 0f) return List(finite.size) { 0.5f }
    return finite.map { ((it - minValue) / span).coerceIn(0f, 1f) }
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
    val t = normalizedFraction(fraction)
    if (to.isEmpty()) return emptyList()
    if (from.isEmpty() || t >= 1f) return to
    if (t <= 0f) return from
    val count = maxOf(from.size, to.size)
    val a = resampleSparklineSeries(from, count)
    val b = resampleSparklineSeries(to, count)
    return List(count) { index ->
        (a[index] + (b[index] - a[index]) * t).coerceIn(0f, 1f)
    }
}
