package com.singleoriginapps.animatables

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp

/**
 * Rolls the numerator and denominator independently around a centered separator.
 *
 * Pass integer counts or a ratio with a nonzero [denominator]. Values are never reduced,
 * clamped or converted to floating point. Supply [format] for localized digits and [label]
 * for a single spoken target such as "9 of 12 tasks". The numeric pair retains its order
 * in RTL layouts. Disabled motion shows both final values immediately.
 */
@Composable
public fun AnimatedFraction(
    numerator: Int,
    denominator: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineMedium,
    separator: String = "/",
    format: (Int) -> String = { it.toString() },
    label: String? = null,
) {
    require(denominator != 0) { "denominator must be nonzero" }
    val first = format(numerator)
    val second = format(denominator)
    Layout(
        modifier = modifier.clearAndSetSemantics { contentDescription = label ?: "$first$separator$second" }
            .clipToBounds(),
        content = {
            NumberPopIn(first, style = style)
            Text(separator, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            NumberPopIn(second, style = style)
        },
    ) { children, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val (left, divider, right) = children.map { it.measure(loose) }
        val gap = 4.dp.roundToPx()
        // Reserve matching space on both sides. At 9 → 10 the unchanged denominator
        // stays still. In a tight parent, use whichever side has room for the longer run.
        val width = constraints.constrainWidth(2 * (maxOf(left.width, right.width) + gap) + divider.width)
        val height = constraints.constrainHeight(maxOf(left.height, divider.height, right.height))
        val available = width - divider.width
        val x = if (available >= left.width + right.width + 2 * gap) {
            (available / 2).coerceIn(left.width + gap, available - right.width - gap)
        } else (available + left.width - right.width) / 2
        layout(width, height) {
            left.place(x - gap - left.width, (height - left.height) / 2)
            divider.place(x, (height - divider.height) / 2)
            right.place(x + divider.width + gap, (height - right.height) / 2)
        }
    }
}
