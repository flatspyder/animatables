package com.singleoriginapps.animatables

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * Draws an exclamation mark in a theme-colored circle, finishing with a rounded dot.
 *
 * Pass a localized [label] and describe any action needed nearby. Change [replayKey] to repeat
 * the entrance. Use [StatusCheck] when the same mark can change to success or failure.
 */
@Composable
public fun WarningMark(
    modifier: Modifier = Modifier,
    label: String = "Warning",
    replayKey: Any = Unit,
) {
    StatusCheck(CheckStatus.Warning, modifier, label, replayKey)
}

internal fun DrawScope.drawWarningMark(fill: Color, ink: Color, progress: Float) {
    drawCircle(fill)
    if (progress <= 0f) return
    val diameter = size.minDimension
    val width = diameter * CompletionMark.StrokeFraction
    val top = center - Offset(0f, diameter * .21f)
    val stem = (progress / .7f).coerceAtMost(1f)
    drawLine(ink, top, top + Offset(0f, diameter * .26f * stem), width, StrokeCap.Round)
    val dot = ((progress - .7f) / .3f).coerceIn(0f, 1f)
    if (dot > 0f) drawCircle(ink, width * .6f * dot, center + Offset(0f, diameter * .21f))
}
