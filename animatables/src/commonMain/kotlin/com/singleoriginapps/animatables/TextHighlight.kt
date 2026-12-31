package com.singleoriginapps.animatables

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Sweeps a theme-aware marker highlight behind target [ranges] in [text] without shifting words.
 *
 * Supply inclusive UTF-16 [ranges] inside [text], or use the substring overload for query matching.
 * Empty and out-of-bounds ranges are ignored, and overlapping or adjacent ranges merge cleanly so
 * marker ink never doubles up. Set [highlighted] to `false` to retract the marker, or change
 * [replayKey] to sweep again.
 *
 * Native paragraph layout preserves wrapping, font scaling, and bidi/RTL shaping. Each highlighted
 * segment sweeps along its reading direction using the host's [MaterialTheme.motionScheme] effects
 * motion, while covered characters adopt [highlightedContentColor] for contrast. App- and
 * system-disabled motion renders the complete resting highlight immediately. Accessibility exposes
 * [contentDescription] when supplied, or the complete [text], without announcing transient frames.
 */
@Composable
public fun TextHighlight(
    text: String,
    ranges: List<IntRange>,
    modifier: Modifier = Modifier,
    highlighted: Boolean = true,
    replayKey: Any = Unit,
    style: TextStyle = MaterialTheme.typography.titleLarge,
    highlightColor: Color = MaterialTheme.colorScheme.tertiaryContainer,
    highlightedContentColor: Color = MaterialTheme.colorScheme.onTertiaryContainer,
    contentDescription: String? = null,
) {
    val enabled = rememberMotionEnabled()
    val normalizedRanges = remember(text, ranges) { normalizeHighlightRanges(text.length, ranges) }
    val layout = remember(text) { mutableStateOf<TextLayoutResult?>(null) }
    val sweep = remember {
        Animatable(if (!enabled && highlighted && normalizedRanges.isNotEmpty()) 1f else 0f)
    }
    var previousRanges by remember { mutableStateOf(normalizedRanges) }
    var previousReplayKey by remember { mutableStateOf(replayKey) }
    val revealSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val retractSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    LaunchedEffect(normalizedRanges, highlighted, replayKey, enabled) {
        val target = if (highlighted && normalizedRanges.isNotEmpty()) 1f else 0f
        val rangesChanged = normalizedRanges != previousRanges
        val replayed = replayKey != previousReplayKey
        previousRanges = normalizedRanges
        previousReplayKey = replayKey
        if (!enabled) {
            sweep.snapTo(target)
        } else if (target > 0f) {
            if (rangesChanged || replayed) {
                sweep.snapTo(0f)
            }
            sweep.animateTo(1f, revealSpec)
        } else {
            sweep.animateTo(0f, retractSpec)
        }
    }

    val horizontalInset = 3.dp
    val verticalInset = 2.dp
    val cornerRadius = 5.dp

    Text(
        text = text,
        modifier = modifier
            .clearAndSetSemantics {
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                } else {
                    this.text = AnnotatedString(text)
                }
            }
            .padding(horizontal = horizontalInset, vertical = verticalInset)
            .drawWithContent {
                val result = layout.value
                val progress = if (!enabled) {
                    if (highlighted && normalizedRanges.isNotEmpty()) 1f else 0f
                } else {
                    sweep.value.coerceIn(0f, 1f)
                }
                if (result == null || normalizedRanges.isEmpty() || progress <= 0.001f) {
                    drawContent()
                    return@drawWithContent
                }

                val hInsetPx = horizontalInset.toPx()
                val vInsetPx = verticalInset.toPx()
                val radiusPx = cornerRadius.toPx()
                val radius = CornerRadius(radiusPx, radiusPx)
                val segments = buildList {
                    for (range in normalizedRanges) {
                        val firstLine = result.getLineForOffset(range.first)
                        val lastLine = result.getLineForOffset(range.last)
                        for (line in firstLine..lastLine) {
                            val start = maxOf(range.first, result.getLineStart(line))
                            val end = minOf(range.last + 1, result.getLineEnd(line, visibleEnd = true))
                            if (end <= start) continue
                            val bounds = result.getPathForRange(start, end).getBounds()
                            if (bounds.isEmpty) continue
                            val padded = Rect(
                                left = bounds.left - hInsetPx,
                                top = bounds.top - vInsetPx,
                                right = bounds.right + hInsetPx,
                                bottom = bounds.bottom + vInsetPx,
                            )
                            val rtl = result.getBidiRunDirection(start) == ResolvedTextDirection.Rtl ||
                                (result.getParagraphDirection(start) == ResolvedTextDirection.Rtl &&
                                    layoutDirection == LayoutDirection.Rtl)
                            add(HighlightSegment(padded, rtl))
                        }
                    }
                }

                val totalWidth = segments.fold(0f) { acc, segment -> acc + segment.rect.width }
                if (totalWidth <= 0f) {
                    drawContent()
                    return@drawWithContent
                }

                val revealBudget = totalWidth * progress
                var consumed = 0f
                val markerPath = Path()
                for (segment in segments) {
                    val width = (revealBudget - consumed).coerceIn(0f, segment.rect.width)
                    consumed += segment.rect.width
                    if (width <= 0f) continue
                    val left = if (segment.rtl) segment.rect.right - width else segment.rect.left
                    val topLeft = Offset(left, segment.rect.top)
                    val rectSize = Size(width, segment.rect.height)
                    drawRoundRect(
                        color = highlightColor,
                        topLeft = topLeft,
                        size = rectSize,
                        cornerRadius = radius,
                    )
                    markerPath.addRoundRect(
                        RoundRect(
                            left = left,
                            top = segment.rect.top,
                            right = left + width,
                            bottom = segment.rect.bottom,
                            cornerRadius = radius,
                        ),
                    )
                }

                drawContent()

                if (highlightedContentColor != Color.Unspecified) {
                    clipPath(markerPath) {
                        drawText(result, color = highlightedContentColor)
                    }
                }
            },
        onTextLayout = { layout.value = it },
        style = style,
    )
}

/**
 * Highlights all non-overlapping occurrences of [highlight] in [text] using [findHighlightRanges].
 *
 * An empty [highlight] displays plain text with no marker. Pass [ignoreCase] as `false` for
 * case-sensitive matching. See the range-based [TextHighlight] overload for motion and
 * accessibility behavior.
 */
@Composable
public fun TextHighlight(
    text: String,
    highlight: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = true,
    ignoreCase: Boolean = true,
    replayKey: Any = Unit,
    style: TextStyle = MaterialTheme.typography.titleLarge,
    highlightColor: Color = MaterialTheme.colorScheme.tertiaryContainer,
    highlightedContentColor: Color = MaterialTheme.colorScheme.onTertiaryContainer,
    contentDescription: String? = null,
) {
    val ranges = remember(text, highlight, ignoreCase) {
        findHighlightRanges(text, highlight, ignoreCase = ignoreCase)
    }
    TextHighlight(
        text = text,
        ranges = ranges,
        modifier = modifier,
        highlighted = highlighted,
        replayKey = replayKey,
        style = style,
        highlightColor = highlightColor,
        highlightedContentColor = highlightedContentColor,
        contentDescription = contentDescription,
    )
}

/**
 * Finds all non-overlapping inclusive UTF-16 ranges of [query] within [text].
 *
 * Returns an empty list when [query] is empty or does not appear in [text].
 */
public fun findHighlightRanges(
    text: String,
    query: String,
    ignoreCase: Boolean = true,
): List<IntRange> {
    if (text.isEmpty() || query.isEmpty()) return emptyList()
    val matches = mutableListOf<IntRange>()
    var startIndex = 0
    while (startIndex <= text.length - query.length) {
        val index = text.indexOf(query, startIndex = startIndex, ignoreCase = ignoreCase)
        if (index < 0) break
        val endInclusive = index + query.length - 1
        matches += index..endInclusive
        startIndex = endInclusive + 1
    }
    return matches
}

internal fun normalizeHighlightRanges(textLength: Int, ranges: List<IntRange>): List<IntRange> {
    if (textLength <= 0 || ranges.isEmpty()) return emptyList()
    val clamped = ranges.mapNotNull { range ->
        if (range.isEmpty() || range.last < 0 || range.first >= textLength) {
            null
        } else {
            range.first.coerceAtLeast(0)..range.last.coerceAtMost(textLength - 1)
        }
    }.sortedBy { it.first }
    if (clamped.isEmpty()) return emptyList()
    val merged = mutableListOf(clamped.first())
    for (index in 1 until clamped.size) {
        val next = clamped[index]
        val previous = merged.last()
        if (next.first <= previous.last + 1) {
            merged[merged.lastIndex] = previous.first..maxOf(previous.last, next.last)
        } else {
            merged += next
        }
    }
    return merged
}

private data class HighlightSegment(
    val rect: Rect,
    val rtl: Boolean,
)
