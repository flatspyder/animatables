package com.singleoriginapps.animatables

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope

internal enum class OutcomeGlyph { Check, Cross }

/**
 * Brings a failure mark into focus and draws its two strokes in sequence.
 *
 * Shares the entrance and replay behavior of [SuccessCheck]. Pass a localized [label] and
 * provide recovery steps beside the mark; `"Error"` is an English fallback. Change [replayKey]
 * for a new failure.
 */
@Composable
public fun ErrorMark(
    modifier: Modifier = Modifier,
    label: String = "Error",
    replayKey: Any = Unit,
) {
    OutcomeFeedback(
        complete = true, modifier = modifier, replayKey = replayKey,
        label = label, pendingLabel = label, glyph = OutcomeGlyph.Cross,
        fill = MaterialTheme.colorScheme.errorContainer,
        content = MaterialTheme.colorScheme.onErrorContainer,
        successIcon = null,
    ) { _, _ -> }
}

internal fun DrawScope.drawErrorMark(fill: Color, ink: Color, progress: Float) {
    drawCircle(fill)
    val arm = size.minDimension * .19f
    val width = size.minDimension * CompletionMark.StrokeFraction
    // The common reveal decelerates early. Delay the second stroke until the first crosses center.
    fun stroke(direction: Float, amount: Float) {
        if (amount <= 0f) return
        val delta = Offset(direction * arm, arm)
        drawLine(ink, center - delta, center + delta * (2f * amount.coerceAtMost(1f) - 1f),
            strokeWidth = width, cap = StrokeCap.Round)
    }
    stroke(1f, progress / .78f)
    stroke(-1f, (progress - .62f) / .38f)
}
