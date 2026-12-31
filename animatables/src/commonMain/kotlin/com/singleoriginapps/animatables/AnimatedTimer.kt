package com.singleoriginapps.animatables

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle

/**
 * Rolls changed digits in a minutes and seconds display, with hours when needed.
 *
 * Supply nonnegative [seconds] from your own elapsed time or countdown clock.
 */
@Composable
public fun AnimatedTimer(
    seconds: Long,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineMedium,
) {
    NumberPopIn(timerText(seconds), modifier, style = style)
}

internal fun timerText(seconds: Long): String {
    require(seconds >= 0)
    fun pair(n: Long) = n.toString().padStart(2, '0')
    val hours = if (seconds >= 3600) "${seconds / 3600}:" else ""
    return "$hours${pair(seconds / 60 % 60)}:${pair(seconds % 60)}"
}
