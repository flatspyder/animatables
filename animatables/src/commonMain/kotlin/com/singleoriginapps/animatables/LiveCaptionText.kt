package com.singleoriginapps.animatables

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp

/**
 * Highlights the spoken range in a caption without shifting neighboring words.
 *
 * Map player timestamps to an inclusive UTF-16 [spokenRange] in [caption].
 * The spoken words use the theme’s primary fill and on-primary ink.
 * Null and stale ranges show plain text. Screen readers receive the entire caption.
 */
@Composable
public fun LiveCaptionText(
    caption: String,
    spokenRange: IntRange?,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleLarge,
) {
    val colors = MaterialTheme.colorScheme
    val layout = remember(caption) { mutableStateOf<TextLayoutResult?>(null) }
    val range = validSpokenRange(caption, spokenRange)
    val annotated = buildAnnotatedString {
        append(caption)
        if (range != null) addStyle(SpanStyle(color = colors.onPrimary), range.first, range.last + 1)
    }
    val inset = 3.dp
    // Reserve the outer inset once. Drawing on the native paragraph preserves shaping and wrapping.
    Text(
        annotated,
        modifier.clearAndSetSemantics { text = AnnotatedString(caption) }
            .padding(inset).drawBehind {
                val result = layout.value ?: return@drawBehind
                if (range == null) return@drawBehind
                val radius = CornerRadius(5.dp.toPx())
                for (line in result.getLineForOffset(range.first)..result.getLineForOffset(range.last)) {
                    val start = maxOf(range.first, result.getLineStart(line))
                    val end = minOf(range.last + 1, result.getLineEnd(line, visibleEnd = true))
                    if (end <= start) continue
                    val bounds = result.getPathForRange(start, end).getBounds()
                    if (!bounds.isEmpty) {
                        val padded = bounds.inflate(inset.toPx())
                        drawRoundRect(colors.primary, padded.topLeft, padded.size, radius)
                    }
                }
            },
        onTextLayout = { layout.value = it },
        style = style,
    )
}

internal fun validSpokenRange(caption: String, spokenRange: IntRange?): IntRange? =
    spokenRange?.takeIf { !it.isEmpty() && it.first >= 0 && it.last < caption.length }
