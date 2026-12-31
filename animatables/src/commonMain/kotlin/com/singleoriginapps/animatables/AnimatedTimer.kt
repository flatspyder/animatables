package com.singleoriginapps.animatables

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle

/**
 * Rolls changed digits in a minutes-and-seconds display (`MM:SS`, or `H:MM:SS` at one hour and
 * above) using [NumberPopIn].
 *
 * Supply nonnegative [seconds] from your own elapsed-time or countdown clock; this component
 * never starts a timer. For locale-specific spoken duration descriptions, apply custom semantics
 * via [modifier].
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
    require(seconds >= 0) { "seconds must be nonnegative" }
    fun pair(n: Long) = n.toString().padStart(2, '0')
    val hours = if (seconds >= 3600) "${seconds / 3600}:" else ""
    return "$hours${pair(seconds / 60 % 60)}:${pair(seconds % 60)}"
}
