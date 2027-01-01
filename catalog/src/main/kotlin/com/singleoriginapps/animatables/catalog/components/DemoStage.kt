package com.singleoriginapps.animatables.catalog.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.singleoriginapps.animatables.catalog.demos.DemoContent
import com.singleoriginapps.animatables.catalog.demos.actionFor
import com.singleoriginapps.animatables.catalog.model.Collection
import com.singleoriginapps.animatables.catalog.model.Demo

internal val readingExamples = setOf("AiConversation", "AccountOverview", "RefreshInbox", "StreamSummary", "refresh", "streaming")

@Composable
internal fun DemoStage(
    demo: Demo,
    step: Int,
    onStep: (Int) -> Unit,
    motion: Boolean,
    inspecting: Boolean = false,
    guide: Boolean = false,
    wavy: Boolean = false,
    determinate: Boolean = true,
    customIcon: Boolean = false,
) {
    val recipe = demo.group == Collection.Recipes
    val reading = demo.id in readingExamples
    val colors = MaterialTheme.colorScheme
    val height = when {
        inspecting -> 260.dp
        recipe -> 224.dp
        else -> 156.dp
    }
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().heightIn(min = height)
                .background(colors.surfaceContainerLow, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center,
        ) {
            val inset = if (inspecting && maxWidth >= 320.dp) 24.dp else 16.dp
            Box(
                Modifier.padding(inset)
                    .widthIn(max = if (recipe) 360.dp else 460.dp)
                    .fillMaxWidth().heightIn(min = height - inset * 2)
                    .drawBehind {
                        if (guide) {
                            val x = when {
                                !reading -> size.width / 2
                                layoutDirection == LayoutDirection.Rtl -> size.width
                                else -> 0f
                            }
                            drawLine(colors.outline.copy(alpha = .45f), Offset(x, 0f),
                                Offset(x, size.height), 1.dp.toPx())
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                DemoContent(demo.id, step, onStep, motion, wavy, determinate, customIcon)
            }
        }
        actionFor(demo.id, step)?.let { label ->
            if (demo.id == "SaveDraft" || demo.id == "RefreshInbox") {
                OutlinedButton(onClick = { onStep(step + 1) }, modifier = Modifier.widthIn(min = 176.dp)) { Text(label) }
            } else {
                FilledTonalButton(onClick = { onStep(step + 1) }, modifier = Modifier.widthIn(min = 176.dp)) { Text(label) }
            }
        }
    }
}
