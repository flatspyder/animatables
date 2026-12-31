package com.singleoriginapps.animatables

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow

/**
 * Shows a disclosure button only when the paragraph exceeds [collapsedLines].
 *
 * Keep [expanded] in the host and localize both actions. The button remains reachable during resizing.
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
) {
    require(collapsedLines > 0)
    var overflow by remember(text, collapsedLines) { mutableStateOf(false) }
    val resize = if (rememberMotionEnabled()) Modifier.animateContentSize(
        MaterialTheme.motionScheme.defaultSpatialSpec()
    ) else Modifier
    Column(modifier) {
        Text(text, modifier = resize, maxLines = if (expanded) Int.MAX_VALUE else collapsedLines,
            overflow = TextOverflow.Ellipsis, onTextLayout = {
                overflow = it.hasVisualOverflow || it.lineCount > collapsedLines
            })
        if (overflow) {
            TextButton(onClick = { onExpandedChange(!expanded) }) {
                Text(if (expanded) lessLabel else moreLabel)
            }
        }
    }
}
