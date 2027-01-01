package com.singleoriginapps.animatables

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke

/** Final and advisory outcomes displayed by [StatusCheck]. */
public enum class CheckStatus { Success, Warning, Error }

/**
 * Brings a circular outcome into focus, then changes its color and redraws the symbol in place.
 *
 * Keep one check mounted. Pass `null` for a pending outline, then choose [CheckStatus.Success],
 * [CheckStatus.Warning] or [CheckStatus.Error]. The circle rises into focus on entry and
 * blurs away when cleared. Switching outcomes keeps the circle in place. Change [replayKey]
 * to repeat the entrance deliberately. Supply a localized [label] for each state.
 */
@Composable
public fun StatusCheck(
    status: CheckStatus?,
    modifier: Modifier = Modifier,
    label: String = when (status) {
        null -> "Pending"
        CheckStatus.Success -> "Complete"
        CheckStatus.Warning -> "Warning"
        CheckStatus.Error -> "Error"
    },
    replayKey: Any = Unit,
) {
    StatusIndicator(status, modifier, label, replayKey)
}

@Composable
internal fun StatusIndicator(
    status: CheckStatus?,
    modifier: Modifier,
    label: String,
    replayKey: Any = Unit,
    successIcon: (@Composable () -> Unit)? = null,
    pending: @Composable BoxScope.(fraction: () -> Float) -> Unit = { fraction ->
        val outline = MaterialTheme.colorScheme.outline
        Canvas(Modifier.matchParentSize()) {
            val width = size.minDimension * CompletionMark.StrokeFraction
            drawCircle(outline, (size.minDimension - width) / 2f, alpha = 1f - fraction(), style = Stroke(width))
        }
    },
) {
    // Preserve the actual outgoing mark and its colors until the circle has faded.
    var last by remember { mutableStateOf(status ?: CheckStatus.Success) }
    if (status != null && status != last) SideEffect { last = status }
    val symbol = status ?: last
    val colors = MaterialTheme.colorScheme
    val (fill, ink) = when (symbol) {
        CheckStatus.Success -> colors.primaryContainer to colors.onPrimaryContainer
        CheckStatus.Warning -> colors.tertiaryContainer to colors.onTertiaryContainer
        CheckStatus.Error -> colors.errorContainer to colors.onErrorContainer
    }
    OutcomeFeedback(
        complete = status != null, modifier = modifier, replayKey = replayKey,
        label = label, pendingLabel = label, glyph = symbol,
        fill = fill, content = ink, successIcon = successIcon,
    ) { fraction, show ->
        if (show || status == null) pending(fraction)
    }
}
