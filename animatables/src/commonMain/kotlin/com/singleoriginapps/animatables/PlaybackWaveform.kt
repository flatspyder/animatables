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
 * Supply normalized [peaks] in playback order and a normalized [progress] fraction.
 * Update progress from [onSeek]. The caller owns playback, buffering and media access.
 */
@Composable
public fun PlaybackWaveform(
    peaks: List<Float>,
    progress: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Playback position",
) {
    val position = normalizedFraction(progress)
    val state = remember { SliderState(position) }
    state.value = position
    val colors = MaterialTheme.colorScheme
    Slider(
        state = state,
        onValueChange = onSeek,
        modifier = modifier.semantics { contentDescription = label },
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
                    drawLine(if (fraction <= fractionPosition) colors.primary else colors.outlineVariant,
                        Offset(x, center.y - h), Offset(x, center.y + h),
                        minOf(3.dp.toPx(), pitch * 0.7f), StrokeCap.Round)
                }
                val x = size.width * if (rtl) 1 - fractionPosition else fractionPosition
                drawLine(colors.onSurface, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
            }
        },
    )
}
