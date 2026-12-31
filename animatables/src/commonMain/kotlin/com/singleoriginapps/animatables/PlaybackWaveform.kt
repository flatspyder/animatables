package com.singleoriginapps.animatables

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * A seekable Material slider with a waveform track and a highlighted played region.
 *
 * Supply normalized [peaks] in playback order (clamped to `0..1`; `NaN` becomes `0`) and a
 * normalized [progress] fraction. Update host state from [onSeek]; the caller owns playback,
 * buffering, and media access. Pass a localized [label] for accessibility services; `"Playback
 * position"` is an English fallback. Set [enabled] to `false` to disable seeking and dim the
 * track. Track order and playhead position mirror automatically in right-to-left layouts.
 */
@Composable
public fun PlaybackWaveform(
    peaks: List<Float>,
    progress: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Playback position",
    enabled: Boolean = true,
) {
    val position = normalizedFraction(progress)
    val state = remember { SliderState(position) }
    SideEffect {
        if (state.value != position) {
            state.value = position
        }
    }
    val colors = MaterialTheme.colorScheme
    val playedColor = if (enabled) colors.primary else colors.onSurface.copy(alpha = 0.38f)
    val unplayedColor = if (enabled) colors.outlineVariant else colors.outlineVariant.copy(alpha = 0.38f)
    val playheadColor = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.38f)
    Slider(
        state = state,
        onValueChange = onSeek,
        modifier = modifier.semantics { contentDescription = label },
        enabled = enabled,
        colors = SliderDefaults.colors(thumbColor = colors.primary),
        thumb = { Spacer(Modifier.height(48.dp)) },
        track = { sliderState ->
            Canvas(Modifier.fillMaxWidth().height(48.dp)) {
                val fractionPosition = sliderState.coercedValueAsFraction
                val bars = (size.width / 5.dp.toPx()).toInt().coerceIn(1, 128)
                val pitch = size.width / bars
                val rtl = layoutDirection == LayoutDirection.Rtl
                repeat(bars) { i ->
                    val fraction = (i + 0.5f) / bars
                    val x = size.width * if (rtl) 1 - fraction else fraction
                    val peak = peaks.getOrNull((fraction * peaks.size).toInt()) ?: 0f
                    val h = 1.dp.toPx() + normalizedFraction(peak) * size.height * 0.37f
                    drawLine(
                        color = if (fraction <= fractionPosition) playedColor else unplayedColor,
                        start = Offset(x, center.y - h),
                        end = Offset(x, center.y + h),
                        strokeWidth = minOf(3.dp.toPx(), pitch * 0.7f),
                        cap = StrokeCap.Round,
                    )
                }
                val x = size.width * if (rtl) 1 - fractionPosition else fractionPosition
                drawLine(playheadColor, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
            }
        },
    )
}
