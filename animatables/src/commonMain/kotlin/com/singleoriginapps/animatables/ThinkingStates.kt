package com.singleoriginapps.animatables

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * A truthful activity label combining a finite glyph highlight with the text-state handoff.
 *
 * The host owns [text] and must change it only when the actual operation changes state. No
 * synthetic messages, progress or hidden reasoning are generated. [active] controls the finite
 * shimmer; [replayKey] explicitly replays both effects. Once sweeps finish, the current label
 * remains still and legible. System/app motion opt-out leaves an ordinary status label.
 */
@Composable
public fun ThinkingStates(
    text: String,
    modifier: Modifier = Modifier,
    active: Boolean = true,
    replayKey: Any = Unit,
) {
    ThinkingStates(text, fromStart = false, modifier = modifier, active = active, replayKey = replayKey)
}

/**
 * Places a thinking label next to a leading indicator. Set [fromStart] to keep both labels
 * attached to the start edge and bring the next one outward from that edge, including in RTL.
 */
@Composable
public fun ThinkingStates(
    text: String,
    fromStart: Boolean,
    modifier: Modifier = Modifier,
    active: Boolean = true,
    replayKey: Any = Unit,
) {
    val alignment = when {
        !fromStart -> TextAlign.Center
        LocalLayoutDirection.current == LayoutDirection.Rtl -> TextAlign.Right
        else -> TextAlign.Left
    }
    TextSwapContent(
        text, modifier, replayKey, travelDp = 8.dp,
        incomingDelayMillis = if (fromStart) 110 else 50,
        fromStart = fromStart,
    ) { label ->
        ShimmerText(
            text = label,
            active = active && label == text,
            replayKey = replayKey,
            continuous = false,
            style = LocalTextStyle.current.copy(textAlign = alignment),
        )
    }
}
