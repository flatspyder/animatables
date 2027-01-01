package com.singleoriginapps.animatables

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Final and advisory outcomes displayed by [StatusCheck]. */
public enum class CheckStatus { Success, Warning, Error }

/**
 * Brings a circular outcome into focus, then changes its color and redraws the symbol in place.
 *
 * Keep one [StatusCheck] in composition as [status] changes. Only the initial appearance and
 * an explicit [replayKey] change play the traveling entrance. Provide a localized [label] for
 * the current outcome. Accessibility and reduced motion follow the latest status immediately.
 */
@Composable
public fun StatusCheck(
    status: CheckStatus,
    modifier: Modifier = Modifier,
    label: String = when (status) {
        CheckStatus.Success -> "Complete"
        CheckStatus.Warning -> "Warning"
        CheckStatus.Error -> "Error"
    },
    replayKey: Any = Unit,
) {
    val enabled = rememberMotionEnabled()
    val colors = MaterialTheme.colorScheme
    val fill = when (status) {
        CheckStatus.Success -> colors.primaryContainer
        CheckStatus.Warning -> colors.tertiaryContainer
        CheckStatus.Error -> colors.errorContainer
    }
    val ink = when (status) {
        CheckStatus.Success -> colors.onPrimaryContainer
        CheckStatus.Warning -> colors.onTertiaryContainer
        CheckStatus.Error -> colors.onErrorContainer
    }
    OutcomeFeedback(
        complete = true, modifier = modifier, replayKey = replayKey,
        label = label, pendingLabel = label, glyph = status, enabled = enabled,
        fill = fill,
        content = ink,
        successIcon = null,
    ) { _, _ -> }
}
