package com.singleoriginapps.animatables.catalog.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import com.singleoriginapps.animatables.catalog.CatalogTheme

private val DefaultFeatherHeight = 28.dp
private val DefaultFadeRange = 32.dp

@Composable
internal fun StatusBarScrollScrim(
    gridState: LazyGridState,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.background,
    statusBars: WindowInsets = WindowInsets.statusBars,
    featherHeight: Dp = DefaultFeatherHeight,
    fadeRange: Dp = DefaultFadeRange,
) {
    StatusBarScrollScrim(
        scrollProgress = { rampPx ->
            if (gridState.firstVisibleItemIndex > 0) {
                1f
            } else if (rampPx <= 0f) {
                if (gridState.firstVisibleItemScrollOffset > 0) 1f else 0f
            } else {
                (gridState.firstVisibleItemScrollOffset / rampPx).coerceIn(0f, 1f)
            }
        },
        modifier = modifier,
        color = color,
        statusBars = statusBars,
        featherHeight = featherHeight,
        fadeRange = fadeRange,
    )
}

@Composable
internal fun StatusBarScrollScrim(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.background,
    statusBars: WindowInsets = WindowInsets.statusBars,
    featherHeight: Dp = DefaultFeatherHeight,
    fadeRange: Dp = DefaultFadeRange,
) {
    StatusBarScrollScrim(
        scrollProgress = { rampPx ->
            if (rampPx <= 0f) {
                if (scrollState.value > 0) 1f else 0f
            } else {
                (scrollState.value / rampPx).coerceIn(0f, 1f)
            }
        },
        modifier = modifier,
        color = color,
        statusBars = statusBars,
        featherHeight = featherHeight,
        fadeRange = fadeRange,
    )
}

@Composable
internal fun StatusBarScrollScrim(
    scrollProgress: (rampPx: Float) -> Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.background,
    statusBars: WindowInsets = WindowInsets.statusBars,
    featherHeight: Dp = DefaultFeatherHeight,
    fadeRange: Dp = DefaultFadeRange,
) {
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val statusBarPx = statusBars.getTop(this)
                val targetHeight = if (statusBarPx > 0) {
                    constraints.constrainHeight(statusBarPx + featherHeight.roundToPx())
                } else {
                    constraints.constrainHeight(0)
                }
                val placeable = measurable.measure(
                    constraints.copy(minHeight = targetHeight, maxHeight = targetHeight)
                )
                layout(placeable.width, placeable.height) {
                    placeable.place(0, 0)
                }
            }
            .drawWithCache {
                val statusBarPx = statusBars.getTop(this).toFloat()
                val totalHeight = size.height
                val brush = if (statusBarPx > 0f && totalHeight > 0f) {
                    val barFraction = (statusBarPx / totalHeight).coerceIn(0f, 1f)
                    val featherFraction = 1f - barFraction
                    Brush.verticalGradient(
                        0f to color.copy(alpha = 0.92f),
                        (barFraction * 0.80f) to color.copy(alpha = 0.86f),
                        barFraction to color.copy(alpha = 0.72f),
                        (barFraction + featherFraction * 0.45f) to color.copy(alpha = 0.30f),
                        (barFraction + featherFraction * 0.78f) to color.copy(alpha = 0.07f),
                        1f to color.copy(alpha = 0f),
                        startY = 0f,
                        endY = totalHeight,
                    )
                } else {
                    null
                }
                val rampPx = fadeRange.toPx()
                onDrawBehind {
                    val gradient = brush ?: return@onDrawBehind
                    val alpha = scrollProgress(rampPx).coerceIn(0f, 1f)
                    if (alpha > 0.001f) {
                        drawRect(brush = gradient, alpha = alpha)
                    }
                }
            }
    )
}

@Preview(name = "Status Bar Scrim · Light", widthDp = 360, showBackground = true)
@Composable
private fun StatusBarScrollScrimLightPreview() {
    CatalogTheme {
        Surface {
            Box(Modifier.fillMaxWidth().height(96.dp)) {
                Text(
                    "Scrolling content behind the status bar",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.align(Alignment.CenterStart),
                )
                StatusBarScrollScrim(
                    scrollProgress = { 1f },
                    statusBars = WindowInsets(top = 36.dp),
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        }
    }
}

@Preview(name = "Status Bar Scrim · Dark", widthDp = 360, showBackground = true)
@Composable
private fun StatusBarScrollScrimDarkPreview() {
    CatalogTheme(dark = true) {
        Surface {
            Box(Modifier.fillMaxWidth().height(96.dp)) {
                Text(
                    "Scrolling content behind the status bar",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.align(Alignment.CenterStart),
                )
                StatusBarScrollScrim(
                    scrollProgress = { 1f },
                    statusBars = WindowInsets(top = 36.dp),
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        }
    }
}
