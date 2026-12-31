package com.singleoriginapps.animatables.catalog.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.singleoriginapps.animatables.AnimatablesMotion
import com.singleoriginapps.animatables.catalog.CatalogTheme
import com.singleoriginapps.animatables.catalog.components.CatalogTopBarToggles
import com.singleoriginapps.animatables.catalog.components.DemoStage
import com.singleoriginapps.animatables.catalog.components.ExampleCode
import com.singleoriginapps.animatables.catalog.components.StatusBarScrollScrim
import com.singleoriginapps.animatables.catalog.components.SystemMotionLabel
import com.singleoriginapps.animatables.catalog.components.readingExamples
import com.singleoriginapps.animatables.catalog.model.Collection
import com.singleoriginapps.animatables.catalog.model.Demo
import com.singleoriginapps.animatables.catalog.rememberSystemAnimationScale
import com.singleoriginapps.animatables.samples.MaterialSymbols

@Composable
internal fun EffectInspectorScreen(
    demo: Demo,
    motion: Boolean,
    onMotionChange: (Boolean) -> Unit,
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    step: Int = 0,
    onStep: (Int) -> Unit = {},
    onClose: () -> Unit
) {
    var showGuide by rememberSaveable(demo.id) { mutableStateOf(false) }

    var spinnerWavy by rememberSaveable(demo.id) { mutableStateOf(false) }
    var spinnerDeterminate by rememberSaveable(demo.id) { mutableStateOf(true) }
    var customSuccessIcon by rememberSaveable(demo.id) { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues()
    val navigationBarPadding = WindowInsets.navigationBars.asPaddingValues()
    val horizontalSafePadding = WindowInsets.safeDrawing
        .only(WindowInsetsSides.Horizontal)
        .asPaddingValues()
    val layoutDirection = LocalLayoutDirection.current

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(
                        start = horizontalSafePadding.calculateStartPadding(layoutDirection) + 16.dp,
                        top = statusBarPadding.calculateTopPadding() + 16.dp,
                        end = horizontalSafePadding.calculateEndPadding(layoutDirection) + 16.dp,
                        bottom = navigationBarPadding.calculateBottomPadding() + 16.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f)) {
                        TextButton(onClick = onClose) {
                            Icon(
                                MaterialSymbols.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Back to collection")
                        }
                    }
                    CatalogTopBarToggles(
                        dark = dark,
                        onDarkChange = onDarkChange,
                        motion = motion,
                        onMotionChange = onMotionChange,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(demo.title, style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.semantics { heading() })
                    Text(demo.note, style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (rememberSystemAnimationScale() == 0f) SystemMotionLabel()
                    else if (!motion) Text("App motion off · Showing final states",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DemoStage(demo, step, onStep, motion, inspecting = true, guide = showGuide,
                    wavy = spinnerWavy, determinate = spinnerDeterminate, customIcon = customSuccessIcon)
                FilterChip(
                    selected = showGuide,
                    onClick = { showGuide = !showGuide },
                    label = { Text(if (demo.id in readingExamples) "Start guide" else "Centre guide") },
                )
                if (demo.id == "spinner") {
                    Text("Spinner options", style = MaterialTheme.typography.titleMedium)
                    Text("Appearance", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(!spinnerWavy, { spinnerWavy = false }, label = { Text("Standard") })
                        FilterChip(spinnerWavy, { spinnerWavy = true }, label = { Text("Wavy") })
                    }
                    Text("Progress mode", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            spinnerDeterminate,
                            { spinnerDeterminate = true },
                            label = { Text("Determinate") }
                        )
                        FilterChip(
                            !spinnerDeterminate,
                            { spinnerDeterminate = false },
                            label = { Text("Indeterminate") }
                        )
                    }
                }
                if (demo.id == "success" || demo.id == "spinner") {
                    FilterChip(
                        selected = customSuccessIcon,
                        onClick = { customSuccessIcon = !customSuccessIcon },
                        label = { Text("Use a custom success icon") },
                    )
                }
                ExampleCode(demo.id, spinnerWavy, spinnerDeterminate, customSuccessIcon)
            }
            StatusBarScrollScrim(
                scrollState = scrollState,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

@Preview(name = "Effect Inspector · Light", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
private fun EffectInspectorLightPreview() {
    CatalogTheme {
        AnimatablesMotion(false) {
            EffectInspectorScreen(
                demo = Demo(
                    "async-action",
                    "Action feedback",
                    "Save, working, success and retry in one stable control.",
                    Collection.Feedback,
                    "AsyncActionButton"
                ),
                motion = true,
                onMotionChange = {},
                dark = false,
                onDarkChange = {},
                onClose = {}
            )
        }
    }
}

@Preview(name = "Effect Inspector · Dark", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
private fun EffectInspectorDarkPreview() {
    CatalogTheme(dark = true) {
        AnimatablesMotion(false) {
            EffectInspectorScreen(
                demo = Demo(
                    "waveform",
                    "Audio waveform",
                    "Anchored energy bands respond to speech attacks and pauses.",
                    Collection.Audio,
                    "AudioWaveform"
                ),
                motion = true,
                onMotionChange = {},
                dark = true,
                onDarkChange = {},
                onClose = {}
            )
        }
    }
}
