package com.singleoriginapps.animatables

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Displays real caller-supplied text with overlapping ordered word fades, without travel or soft focus.
 *
 * Appended words join one paced queue; settled words remain unchanged. Extending a partially
 * received word keeps its opacity and identity. A non-prefix replacement or a new [streamKey]
 * starts a new sequence. [animate] false and app/system motion opt-outs show current text at rest.
 *
 * A single native paragraph supplies shaping, RTL, whitespace, wrapping, and line breaks. It is
 * drawn through the same word-opacity path throughout, avoiding a base/overlay handoff at layout
 * or animation completion. Accessibility exposes one complete current text without a live region
 * announcement per token. The host owns arrival, pause/stop, and pagination of large transcripts.
 */
@Composable
public fun StreamingText(
    text: String,
    modifier: Modifier = Modifier,
    streamKey: Any = Unit,
    animate: Boolean = true,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
) {
    StreamingText(AnnotatedString(text), modifier, streamKey, animate, style)
}

/**
 * Displays real caller-supplied [AnnotatedString] text with overlapping ordered word fades while
 * preserving inline span and paragraph styles.
 *
 * Shares the same queuing, [streamKey], [animate], and reduced-motion behavior as the `String`
 * overload. Interactive link handling belongs to the host. Accessibility exposes the complete
 * latest [AnnotatedString] without live-region announcements per token.
 */
@Composable
public fun StreamingText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    streamKey: Any = Unit,
    animate: Boolean = true,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
) {
    val enabled = rememberMotionEnabled() && animate
    // Match Material Text: an explicit style is authoritative, rather than inheriting
    // unspecified letter spacing/font attributes from the surrounding LocalTextStyle.
    val resolvedStyle = style.copy(color = style.color.takeOrElse { LocalContentColor.current })
    val measurer = rememberTextMeasurer()
    val layoutDirection = LocalLayoutDirection.current
    val sequence = remember(streamKey) { WordSequence() }
    val run = remember(text, streamKey) { sequence.accept(text.text, enabled) }
    val paragraph = remember { StreamingParagraph() }
    LaunchedEffect(sequence, run.generation, enabled) {
        if (!enabled) {
            run.words.forEach {
                it.opacity.snapTo(1f)
                it.settled = true
            }
            return@LaunchedEffect
        }
        // Receiving an appended batch never restarts the fades already in progress. The queue
        // suspends without timers when no new words arrive; it produces no text or progress.
        coroutineScope {
            for (word in run.queue) {
                if (word.settled || word.opacity.value >= 1f) {
                    word.settled = true
                    continue
                }
                launch {
                    word.opacity.animateTo(1f, StreamingMotionTokens.WordFadeSpec)
                    word.settled = true
                }
                val scale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
                if (scale > 0f) delay((StreamingMotionTokens.WordSpacingMillis * scale).toLong())
            }
        }
    }
    Layout(
        content = {},
        modifier = modifier
            .clearAndSetSemantics { this.text = text }
            .drawWithContent {
                val current = paragraph.layout
                if (current == null || current.layoutInput.text != text) return@drawWithContent
                val words = run.words
                if (!enabled || words.isEmpty()) {
                    drawText(current)
                    return@drawWithContent
                }
                // Advance the settled prefix counter monotonically. Already-settled words are
                // coalesced into at most two clipRect draws instead of re-drawing the full
                // paragraph per word on every frame.
                var settledCount = sequence.settledCount.coerceAtMost(words.size)
                while (settledCount < words.size) {
                    val word = words[settledCount]
                    if (word.settled) {
                        settledCount++
                    } else if (word.opacity.value >= 1f) {
                        settledCount++
                    } else {
                        break
                    }
                }
                sequence.settledCount = settledCount
                if (settledCount == words.size) {
                    drawText(current)
                    return@drawWithContent
                }

                val overhang = paragraph.overhangPx
                if (settledCount > 0) {
                    val lastSettled = words[settledCount - 1]
                    val lastLine = current.getLineForOffset(lastSettled.range.last)
                    val nextLine = current.getLineForOffset(words[settledCount].range.first)
                    if (nextLine > lastLine) {
                        clipRect(
                            left = -overhang,
                            top = 0f,
                            right = size.width + overhang,
                            bottom = current.getLineBottom(lastLine),
                        ) {
                            drawText(current)
                        }
                    } else {
                        if (lastLine > 0) {
                            clipRect(
                                left = -overhang,
                                top = 0f,
                                right = size.width + overhang,
                                bottom = current.getLineBottom(lastLine - 1),
                            ) {
                                drawText(current)
                            }
                        }
                        var firstIdxOnLine = settledCount - 1
                        while (firstIdxOnLine > 0 &&
                            current.getLineForOffset(words[firstIdxOnLine - 1].range.last) == lastLine
                        ) {
                            firstIdxOnLine--
                        }
                        val lineSliceStart = maxOf(
                            current.getLineStart(lastLine),
                            words[firstIdxOnLine].range.first,
                        )
                        val lineSliceEnd = lastSettled.range.last + 1
                        paragraph.settledBoundaryClip(current, lineSliceStart, lineSliceEnd)
                            .draw(this, current, alpha = Float.NaN)
                    }
                }

                // Draw only the active fading window (typically <= 8 words). Reading the first
                // unstarted word's opacity subscribes this draw scope to its Animatable so the
                // next frame invalidates as soon as it begins fading.
                var index = settledCount
                while (index < words.size) {
                    val word = words[index]
                    val opacity = if (word.settled) 1f else word.opacity.value.coerceIn(0f, 1f)
                    if (opacity <= 0f) break
                    val clip = paragraph.wordClip(current, word.range.first, word.range.last + 1)
                    clip.draw(this, current, alpha = if (opacity >= 1f) Float.NaN else opacity)
                    index++
                }
            },
    ) { _, constraints ->
        val measured = measurer.measure(
            text = text,
            style = resolvedStyle,
            constraints = constraints,
            layoutDirection = layoutDirection,
        )
        paragraph.update(measured, 1.5.dp.toPx())
        layout(measured.size.width, measured.size.height) {}
    }
}

/** Explicit word sequencing tokens for the reference-inspired streaming treatment. */
private object StreamingMotionTokens {
    const val WordSpacingMillis = 60L
    val WordFadeSpec =
        tween<Float>(durationMillis = 480, easing = CubicBezierEasing(.2f, 0f, .2f, 1f))
}

private val WordPattern = Regex("\\S+")

private class StreamWord(val start: Int, initialOpacity: Float) {
    var range: IntRange = start..start
    val opacity = Animatable(initialOpacity)
    var settled: Boolean = initialOpacity >= 1f
}

private data class WordRun(
    val generation: Int,
    val words: List<StreamWord>,
    val queue: Channel<StreamWord>,
)

private class WordSequence {
    private var previous = ""
    private var generation = 0
    private var wordsByStart = hashMapOf<Int, StreamWord>()
    private var wordList = mutableListOf<StreamWord>()
    private var queue = Channel<StreamWord>(Channel.UNLIMITED)
    private var lastRun = WordRun(0, emptyList(), queue)
    var settledCount = 0

    fun accept(text: String, enabled: Boolean): WordRun {
        if (text == previous && lastRun.generation == generation) {
            return lastRun
        }
        val scanFrom: Int
        if (!text.startsWith(previous)) {
            generation++
            settledCount = 0
            queue.close()
            queue = Channel(Channel.UNLIMITED)
            wordsByStart = hashMapOf()
            wordList = mutableListOf()
            scanFrom = 0
        } else {
            scanFrom = when {
                previous.isEmpty() -> 0
                previous.last().isWhitespace() -> previous.length
                else -> wordList.lastOrNull()?.start ?: 0
            }
        }
        for (match in WordPattern.findAll(text, scanFrom)) {
            val start = match.range.first
            val existing = wordsByStart[start]
            if (existing != null) {
                existing.range = match.range
            } else {
                val created = StreamWord(start, if (enabled) 0f else 1f).apply {
                    range = match.range
                }
                wordsByStart[start] = created
                wordList.add(created)
                queue.trySend(created)
            }
        }
        previous = text
        lastRun = WordRun(generation, wordList.toList(), queue)
        return lastRun
    }
}

private sealed class ClipRegion {
    abstract fun draw(scope: DrawScope, layout: TextLayoutResult, alpha: Float)

    class RectClip(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
    ) : ClipRegion() {
        override fun draw(scope: DrawScope, layout: TextLayoutResult, alpha: Float) {
            scope.clipRect(left, top, right, bottom) {
                drawText(layout, alpha = alpha)
            }
        }
    }

    class PathClip(val path: Path) : ClipRegion() {
        override fun draw(scope: DrawScope, layout: TextLayoutResult, alpha: Float) {
            scope.clipPath(path) {
                drawText(layout, alpha = alpha)
            }
        }
    }
}

private class StreamingParagraph {
    var layout: TextLayoutResult? = null
        private set
    var overhangPx: Float = 0f
        private set

    private val wordClips = hashMapOf<Long, ClipRegion>()
    private var cachedBoundaryKey: Long = -1L
    private var cachedBoundaryClip: ClipRegion? = null

    fun update(measured: TextLayoutResult, overhang: Float) {
        if (layout !== measured || overhangPx != overhang) {
            layout = measured
            overhangPx = overhang
            wordClips.clear()
            cachedBoundaryKey = -1L
            cachedBoundaryClip = null
        }
    }

    fun wordClip(layout: TextLayoutResult, start: Int, end: Int): ClipRegion {
        val key = packRange(start, end)
        return wordClips.getOrPut(key) { buildClipRegion(layout, start, end, overhangPx) }
    }

    fun settledBoundaryClip(layout: TextLayoutResult, start: Int, end: Int): ClipRegion {
        val key = packRange(start, end)
        val cached = cachedBoundaryClip
        if (cached != null && cachedBoundaryKey == key) return cached
        return buildClipRegion(layout, start, end, overhangPx).also {
            cachedBoundaryKey = key
            cachedBoundaryClip = it
        }
    }

    private fun packRange(start: Int, end: Int): Long =
        (start.toLong() shl 32) or (end.toLong() and 0xFFFF_FFFFL)
}

private fun buildClipRegion(
    layout: TextLayoutResult,
    start: Int,
    end: Int,
    overhang: Float,
): ClipRegion {
    val selected = layout.getPathForRange(start, end)
    val singleLine = layout.getLineForOffset(start) == layout.getLineForOffset(end - 1)
    if (singleLine && isSingleBidiDirection(layout, start, end)) {
        val bounds = selected.getBounds()
        return ClipRegion.RectClip(
            left = bounds.left - overhang,
            top = bounds.top,
            right = bounds.right + overhang,
            bottom = bounds.bottom,
        )
    }
    val clip = Path().apply {
        addPath(selected, Offset(-overhang, 0f))
        addPath(selected)
        addPath(selected, Offset(overhang, 0f))
    }
    return ClipRegion.PathClip(clip)
}

private fun isSingleBidiDirection(
    layout: TextLayoutResult,
    start: Int,
    end: Int,
): Boolean {
    val first = layout.getBidiRunDirection(start)
    for (offset in (start + 1) until end) {
        if (layout.getBidiRunDirection(offset) != first) return false
    }
    return true
}
