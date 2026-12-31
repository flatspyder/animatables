package com.singleoriginapps.animatables.catalog.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.singleoriginapps.animatables.AnimatablesMotion
import com.singleoriginapps.animatables.catalog.CatalogTheme
import com.singleoriginapps.animatables.catalog.model.Collection
import com.singleoriginapps.animatables.catalog.model.Demo

@Composable
internal fun DemoCard(
    demo: Demo,
    onInspect: (String) -> Unit,
    modifier: Modifier = Modifier,
    motion: Boolean = true,
    step: Int = 0,
    onStep: (Int) -> Unit = {},
) {
    var showApi by rememberSaveable { mutableStateOf(false) }
    val inspect = remember { FocusRequester() }
    var returnFocus by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (returnFocus) {
            inspect.requestFocus()
            returnFocus = false
        }
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(demo.group.title, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary)
                Text(demo.title, style = MaterialTheme.typography.titleLarge)
            }
            DemoStage(demo, step, onStep, motion)
            Text(demo.note, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(
                    onClick = { returnFocus = true; onInspect(demo.id) },
                    modifier = Modifier.focusRequester(inspect),
                ) { Text("Inspect") }
                TextButton(onClick = { showApi = !showApi }) {
                    Text(if (showApi) "Hide code" else "Code")
                }
            }
            if (showApi) ExampleCode(demo.id)
        }
    }
}

@Preview(name = "Demo Card · Light", widthDp = 360, showBackground = true)
@Composable
private fun DemoCardLightPreview() {
    CatalogTheme {
        AnimatablesMotion(false) {
            Box(Modifier.padding(16.dp)) {
                DemoCard(
                    demo = Demo(
                        "async-action",
                        "Action feedback",
                        "Save, working, success and retry in one stable control.",
                        Collection.Feedback,
                        "AsyncActionButton"
                    ),
                    onInspect = {}
                )
            }
        }
    }
}

@Preview(name = "Demo Card · Dark", widthDp = 360, showBackground = true)
@Composable
private fun DemoCardDarkPreview() {
    CatalogTheme(dark = true) {
        AnimatablesMotion(false) {
            Box(Modifier.padding(16.dp)) {
                DemoCard(
                    demo = Demo(
                        "waveform",
                        "Audio waveform",
                        "Anchored energy bands respond to speech attacks and pauses.",
                        Collection.Audio,
                        "AudioWaveform"
                    ),
                    onInspect = {}
                )
            }
        }
    }
}
