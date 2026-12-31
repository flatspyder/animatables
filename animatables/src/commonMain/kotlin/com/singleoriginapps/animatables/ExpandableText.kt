package com.singleoriginapps.animatables

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow

/**
 * Shows a disclosure button only when the paragraph exceeds [collapsedLines].
 *
 * Hoist [expanded] in the host and pass localized [moreLabel] and [lessLabel] strings; the
 * defaults (`"Read more"` and `"Show less"`) are English fallbacks. Customize body typography
 * and color with [style] and [color]. The disclosure button remains interactive while resizing
 * and snaps immediately when motion is disabled.
 */
@Composable
public fun ExpandableText(
    text: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    collapsedLines: Int = 2,
    moreLabel: String = "Read more",
    lessLabel: String = "Show less",
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
) {
    require(collapsedLines > 0) { "collapsedLines must be positive" }
    var overflow by remember(text, collapsedLines) { mutableStateOf(false) }
    val resize = if (rememberMotionEnabled()) Modifier.animateContentSize(
        MaterialTheme.motionScheme.defaultSpatialSpec()
    ) else Modifier
    Column(modifier) {
        Text(
            text = text,
            modifier = resize,
            color = color,
            style = style,
            maxLines = if (expanded) Int.MAX_VALUE else collapsedLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = {
                overflow = it.hasVisualOverflow || it.lineCount > collapsedLines
            },
        )
        if (overflow) {
            TextButton(onClick = { onExpandedChange(!expanded) }) {
                Text(if (expanded) lessLabel else moreLabel)
            }
        }
    }
}
