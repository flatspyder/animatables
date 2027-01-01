package com.singleoriginapps.animatables

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Fades the reading end of the last visible line only when text overflows its bounds.
 *
 * Give the text a bounded width. The mask follows the final paragraph's direction and works
 * over any background. The full string remains available to accessibility services. Use
 * [ExpandableText] when readers need a disclosure action to see the rest.
 */
@Composable
public fun FadeOverflowText(
    text: String,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    fadeWidth: Dp = 32.dp,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
) {
    require(maxLines > 0) { "maxLines must be positive" }
    require(fadeWidth.value.isFinite() && fadeWidth >= 0.dp) { "fadeWidth must be finite and nonnegative" }
    val overflow = remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text,
        modifier.graphicsLayer {
            compositingStrategy = if (overflow.value == null || fadeWidth == 0.dp) {
                CompositingStrategy.Auto
            } else CompositingStrategy.Offscreen
        }.drawWithCache {
            val result = overflow.value
            if (result == null || size.isEmpty()) return@drawWithCache onDrawWithContent { drawContent() }
            val line = result.getLineForVerticalPosition(size.height - 1f)
            val rtl = result.getParagraphDirection(result.getLineStart(line)) == ResolvedTextDirection.Rtl
            val left = result.getLineLeft(line).coerceIn(0f, size.width)
            val right = result.getLineRight(line).coerceIn(left, size.width)
            val width = minOf(fadeWidth.toPx(), (right - left) * .5f)
            if (width <= 0f) return@drawWithCache onDrawWithContent { drawContent() }
            val top = result.getLineTop(line)
            val x = if (rtl) left else right - width
            val colors = listOf(Color.Black, Color.Transparent)
            val mask = Brush.horizontalGradient(if (rtl) colors.reversed() else colors, x, x + width)
            onDrawWithContent {
                drawContent()
                drawRect(mask, Offset(x, top), Size(width, size.height - top), blendMode = BlendMode.DstIn)
            }
        },
        color = color,
        style = if (style.textDirection == TextDirection.Unspecified) {
            style.copy(textDirection = TextDirection.Content)
        } else style,
        maxLines = maxLines,
        overflow = TextOverflow.Clip,
        onTextLayout = { overflow.value = it.takeIf { it.hasVisualOverflow } },
    )
}
