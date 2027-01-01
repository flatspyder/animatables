@file:OptIn(
    androidx.compose.ui.ExperimentalComposeUiApi::class,
    kotlin.js.ExperimentalWasmJsInterop::class
)

package com.singleoriginapps.animatables.gallery

import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeViewport
import com.singleoriginapps.animatables.AnimatablesMotion
import com.singleoriginapps.animatables.AnimatedCountBadge
import com.singleoriginapps.animatables.AnimatedCurrency
import com.singleoriginapps.animatables.AnimatedDelta
import com.singleoriginapps.animatables.AnimatedSparkline
import com.singleoriginapps.animatables.SparklineDefaults
import com.singleoriginapps.animatables.AnimatedStatusText
import com.singleoriginapps.animatables.AsyncActionButton
import com.singleoriginapps.animatables.AsyncActionState
import com.singleoriginapps.animatables.AudioActivityRing
import com.singleoriginapps.animatables.AudioLevelIcon
import com.singleoriginapps.animatables.AudioWaveform
import com.singleoriginapps.animatables.CompletionSpinner
import com.singleoriginapps.animatables.CompletionSpinnerStyle
import com.singleoriginapps.animatables.CurrencyFormat
import com.singleoriginapps.animatables.CurrencyNegativeStyle
import com.singleoriginapps.animatables.CurrencySymbolPlacement
import com.singleoriginapps.animatables.DeltaDirection
import com.singleoriginapps.animatables.ExpandableCard
import com.singleoriginapps.animatables.IconSwap
import com.singleoriginapps.animatables.LoadingContent
import com.singleoriginapps.animatables.MotionContent
import com.singleoriginapps.animatables.NumberFlowAnchor
import com.singleoriginapps.animatables.NumberPopIn
import com.singleoriginapps.animatables.ReasoningStream
import com.singleoriginapps.animatables.ShimmerText
import com.singleoriginapps.animatables.StreamingText
import com.singleoriginapps.animatables.SuccessCheck
import com.singleoriginapps.animatables.TextHighlight
import com.singleoriginapps.animatables.TextReveal
import com.singleoriginapps.animatables.TextStateSwap
import com.singleoriginapps.animatables.ThinkingStates
import com.singleoriginapps.animatables.samples.EverydaySample
import com.singleoriginapps.animatables.samples.MaterialSymbols
import com.singleoriginapps.animatables.samples.RefreshSample
import com.singleoriginapps.animatables.samples.SpeechSamples
import com.singleoriginapps.animatables.samples.SpeechWaveformSamples
import kotlinx.coroutines.delay

private object GalleryState {
    var trendMotion by mutableStateOf("spring")
    var rtl by mutableStateOf(false)
    var largeText by mutableStateOf(false)
    var numberAnchor by mutableStateOf("Center")
    var decimalComma by mutableStateOf(false)
    var count by mutableIntStateOf(5)
    var component by mutableStateOf("NumberPopIn")
    var dark by mutableStateOf(false)
    var motion by mutableStateOf(true)
    var replay by mutableStateOf(0)
    var step by mutableStateOf(0)
    var prepare by mutableStateOf(false)
    var request by mutableIntStateOf(0)
    var tone by mutableStateOf("")
    var spinnerWavy by mutableStateOf(false)
    var spinnerDeterminate by mutableStateOf(true)
    var customSuccessIcon by mutableStateOf(false)
}

private fun connect(update: (String, Boolean, Boolean, Int, Int, Boolean, Int, String, Boolean, Boolean, Boolean, Int, String, Boolean, Boolean, Boolean, String) -> Unit): Unit =
    js(
        """{
    window.addEventListener('message', event => {
        if (event.source !== window.parent || event.origin !== window.location.origin) return;
        const data = event.data;
        if (data?.type !== 'animatables-config') return;
        update(String(data.component), Boolean(data.dark), Boolean(data.motion), Number(data.replay), Number(data.step),
            Boolean(data.prepare), Number(data.request) || 0, String(data.tone || ''),
            Boolean(data.spinnerWavy), data.spinnerDeterminate !== false, Boolean(data.customSuccessIcon), Number(data.count) || 5,
            String(data.numberAnchor || 'Center'), Boolean(data.decimalComma), Boolean(data.rtl), Boolean(data.largeText),
            String(data.trendMotion || 'spring'));
    });
    window.parent.postMessage({type: 'animatables-ready'}, window.location.origin);
}"""
    )

private fun reportRendered(component: String, request: Int, prepared: Boolean): Unit = js(
    """{
    document.documentElement.setAttribute('data-rendered-component', component);
    document.documentElement.setAttribute('data-rendered-request', String(request));
    if (prepared) window.parent.postMessage({type: 'animatables-prepared', component, request}, window.location.origin);
}"""
)

private fun setSampleStep(component: String, request: Int, step: Int): Unit = js(
    """{
    window.parent.postMessage({type: 'animatables-step', component, request, step}, window.location.origin);
}"""
)

private fun reportHeight(component: String, request: Int, height: Int): Unit = js(
    """{
    window.parent.postMessage({type: 'animatables-height', component, request, height}, window.location.origin);
}"""
)

fun main() {
    connect { component, dark, motion, replay, step, prepare, request, tone, spinnerWavy, spinnerDeterminate, customSuccessIcon, count, numberAnchor, decimalComma, rtl, largeText, trendMotion ->
        GalleryState.trendMotion = trendMotion
        GalleryState.rtl = rtl
        GalleryState.largeText = largeText
        GalleryState.numberAnchor = numberAnchor
        GalleryState.decimalComma = decimalComma
        GalleryState.count = count.coerceIn(2, 8)
        GalleryState.component = component
        GalleryState.dark = dark
        GalleryState.motion = motion
        GalleryState.replay = replay
        GalleryState.step = step
        GalleryState.prepare = prepare
        GalleryState.request = request
        GalleryState.tone = tone
        GalleryState.spinnerWavy = spinnerWavy
        GalleryState.spinnerDeterminate = spinnerDeterminate
        GalleryState.customSuccessIcon = customSuccessIcon
    }
    ComposeViewport(viewportContainerId = "playground") {
        val dark = GalleryState.dark
        val previewSurface = if (dark) Color(0xFF131614) else when (GalleryState.tone) {
            "peach" -> Color(0xFFF1E2DB)
            "lilac" -> Color(0xFFE6E8E4)
            "green" -> Color(0xFFDDE7DF)
            "yellow" -> Color(0xFFF1E9CF)
            else -> Color(0xFFF8F7F4)
        }
        val light = lightColorScheme(
            primary = Color(0xFF4D6354), onPrimary = Color.White,
            primaryContainer = Color(0xFFDCE6DE), onPrimaryContainer = Color(0xFF1E2D22),
            secondary = Color(0xFF62615A), onSecondary = Color.White,
            secondaryContainer = Color(0xFFE7E5DE), onSecondaryContainer = Color(0xFF24231F),
            tertiary = Color(0xFF8D5843), onTertiary = Color.White,
            tertiaryContainer = Color(0xFFF4DFD6), onTertiaryContainer = Color(0xFF381C11),
            background = Color(0xFFF8F7F4), onBackground = Color(0xFF1E221F),
            surface = previewSurface, onSurface = Color(0xFF1E221F),
            surfaceVariant = Color(0xFFDFE1DC), onSurfaceVariant = Color(0xFF545B55),
            surfaceTint = Color(0xFF4D6354),
            surfaceBright = Color(0xFFFAF9F6), surfaceDim = Color(0xFFD4D3CC),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFEFEEEA),
            surfaceContainer = Color(0xFFE7E6E0),
            surfaceContainerHigh = Color(0xFFE1E0DA),
            surfaceContainerHighest = Color(0xFFDAD9D2),
            outline = Color(0xFF727973), outlineVariant = Color(0xFFD5D8D3),
            inverseSurface = Color(0xFF2C302D), inverseOnSurface = Color(0xFFF0EFEA),
            inversePrimary = Color(0xFFB1CBB8),
        )
        val night = darkColorScheme(
            primary = Color(0xFFB1CBB8), onPrimary = Color(0xFF1D3324),
            primaryContainer = Color(0xFF33483A), onPrimaryContainer = Color(0xFFDCE6DE),
            secondary = Color(0xFFC8C6BC), onSecondary = Color(0xFF2F2E28),
            secondaryContainer = Color(0xFF3E3D37), onSecondaryContainer = Color(0xFFE7E5DC),
            tertiary = Color(0xFFE5B4A0), onTertiary = Color(0xFF4A2516),
            tertiaryContainer = Color(0xFF543225), onTertiaryContainer = Color(0xFFF7E1D8),
            background = Color(0xFF131614), onBackground = Color(0xFFE2E6E3),
            surface = previewSurface, onSurface = Color(0xFFE2E6E3),
            surfaceVariant = Color(0xFF414842), onSurfaceVariant = Color(0xFFB6BDB7),
            surfaceTint = Color(0xFFB1CBB8),
            surfaceBright = Color(0xFF39403A), surfaceDim = Color(0xFF131614),
            surfaceContainerLowest = Color(0xFF0E110F),
            surfaceContainerLow = Color(0xFF1B1F1C),
            surfaceContainer = Color(0xFF242925),
            surfaceContainerHigh = Color(0xFF2C322D),
            surfaceContainerHighest = Color(0xFF363D37),
            outline = Color(0xFF8C938D), outlineVariant = Color(0xFF3C443E),
            inverseSurface = Color(0xFFE2E6E3), inverseOnSurface = Color(0xFF2C302D),
            inversePrimary = Color(0xFF4D6354),
        )
        MaterialExpressiveTheme(colorScheme = if (dark) night else light) {
            var shadersWarmed by remember { mutableStateOf(false) }
            var warming by remember { mutableStateOf(false) }
            var variant by remember { mutableIntStateOf(0) }
            val preparationKey =
                "${GalleryState.component}:${GalleryState.dark}:${GalleryState.tone}:" +
                        "${GalleryState.spinnerWavy}:${GalleryState.spinnerDeterminate}:${GalleryState.customSuccessIcon}"
            AnimatablesMotion(enabled = GalleryState.motion && !warming) {
                val component = GalleryState.component
                val request = GalleryState.request
                LaunchedEffect(preparationKey, request) {
                    warming = false
                    if (GalleryState.prepare && !shadersWarmed) {
                        // Warm Skia's filtered offscreen blur shader once per renderer lifetime.
                        // Keep the canvas mounted and covered by its HTML resting-state image.
                        warming = true
                        repeat(2) { state ->
                            variant = state
                            withFrameNanos { }
                            withFrameNanos { }
                        }
                        warming = false
                        shadersWarmed = true
                    }
                    withFrameNanos { }
                    withFrameNanos { }
                    reportRendered(component, request, GalleryState.prepare)
                }
                Surface(Modifier.fillMaxSize()) {
                    BoxWithConstraints(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        val baseDensity = LocalDensity.current.density
                        val padding = if (GalleryState.tone.isEmpty() || maxWidth < 380.dp) 16.dp else 24.dp
                        // Exercise Skia's filtered offscreen layer during preparation as well as
                        // text shaping. Alpha-zero/display:none content would skip useful work.
                        val warmLayer = if (warming && variant < 2) Modifier.graphicsLayer {
                            val radius = if (variant == 0) 2.dp.toPx() else 10.dp.toPx()
                            renderEffect = BlurEffect(radius, radius, TileMode.Decal)
                        } else Modifier
                        CompositionLocalProvider(
                            LocalLayoutDirection provides if (GalleryState.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
                            LocalDensity provides Density(baseDensity, if (GalleryState.largeText) 1.3f else 1f)
                        ) {
                            var lastReportedHeight by remember(component, request) { mutableIntStateOf(-1) }
                            val measure = if (warming || GalleryState.tone.isNotEmpty()) Modifier else Modifier.onSizeChanged { size ->
                                val measured = kotlin.math.ceil(size.height / baseDensity).toInt()
                                if (measured != lastReportedHeight) {
                                    lastReportedHeight = measured
                                    reportHeight(component, request, measured)
                                }
                            }
                            Box(warmLayer.wrapContentHeight(unbounded = true).then(measure).padding(padding)) {
                                key(component, if (warming) variant else -1) {
                                    Demo(
                                        component,
                                        if (warming) variant else GalleryState.step,
                                        GalleryState.replay,
                                        preparing = warming,
                                        spinnerWavy = GalleryState.spinnerWavy,
                                        spinnerDeterminate = GalleryState.spinnerDeterminate,
                                        customSuccessIcon = GalleryState.customSuccessIcon,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Demo(
    component: String,
    step: Int,
    replay: Int,
    preparing: Boolean = false,
    spinnerWavy: Boolean = false,
    spinnerDeterminate: Boolean = true,
    customSuccessIcon: Boolean = false,
) {
    val onStep = { next: Int -> setSampleStep(component, GalleryState.request, next) }
    val alternate = step % 2 != 0
    val labels = listOf("Order received", "Out for delivery", "Delivered")
    val label = labels[step % labels.size]
    val body =
        "The train leaves Kyoto at nine tomorrow. You can pick up your tickets at the station. Bring the card you used to book and your confirmation number."
    Column(
        Modifier.widthIn(max = when (component) {
            "AiConversation", "StreamSummary", "AccountOverview", "RefreshInbox" -> 360.dp
            else -> 460.dp
        }).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        when (component) {
            "FadeOverflowText" -> EverydaySample(component, step, replay, onStep = onStep)
            "AnimatedFraction" -> EverydaySample(component, step, replay, onStep = onStep)
            "WarningMark" -> EverydaySample(component, step, replay, onStep = onStep)
            "StatusCheck" -> EverydaySample(component, step, replay, onStep = onStep)
            "Shake" -> EverydaySample(component, step, replay, onStep = onStep)
            "AiConversation" -> EverydaySample(component, step, replay, onStep = onStep)
            "VoiceAssistant" -> EverydaySample(component, step, replay, onStep = onStep)
            "UploadReport" -> EverydaySample(component, step, onStep = onStep)
            "RefreshInbox" -> EverydaySample(component, step, onStep = onStep)
            "AccountOverview" -> EverydaySample(component, step, onStep = onStep)
            "VoiceNote" -> EverydaySample(component, step, onStep = onStep)
            "StreamSummary" -> EverydaySample(component, step, onStep = onStep)
            "SaveDraft" -> EverydaySample(component, step, onStep = onStep)
            "TaskTimeline" -> EverydaySample(component, step, onStep = onStep)
            "LiveCaptionText" -> EverydaySample(component, step, onStep = onStep)
            "TextHighlight" -> {
                val sentence = "Take the morning express to Kyoto and walk beside the quiet canal."
                val queries = listOf("morning express", "Kyoto", "quiet canal")
                TextHighlight(
                    text = sentence,
                    highlight = queries[step % queries.size],
                    modifier = Modifier.fillMaxWidth(),
                    replayKey = replay,
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            "AnimatedCurrency" -> {
                val amounts = listOf(124900L, 125050L, -4275L, 1000000L)
                val eurFormat = CurrencyFormat(
                    symbol = "€",
                    symbolPlacement = CurrencySymbolPlacement.Suffix,
                    symbolSeparator = "\u00A0",
                    decimalSeparator = ',',
                    groupingSeparator = '\u202F',
                    negativeStyle = CurrencyNegativeStyle.SignBeforeSymbol,
                )
                Text("EXACT MINOR UNITS", style = MaterialTheme.typography.labelMedium)
                AnimatedCurrency(
                    minorUnits = amounts[step % amounts.size],
                    modifier = Modifier.fillMaxWidth(),
                    format = if (GalleryState.decimalComma) eurFormat else CurrencyFormat(),
                    replayKey = replay,
                    style = MaterialTheme.typography.displaySmall,
                )
            }
            "AnimatedDelta" -> {
                val states = listOf(
                    Triple("4.2%", DeltaDirection.Positive, "Up 4.2 percent"),
                    Triple("1.8%", DeltaDirection.Negative, "Down 1.8 percent"),
                    Triple("0.0%", DeltaDirection.Neutral, "Unchanged at 0.0 percent"),
                    Triple("12.6%", DeltaDirection.Positive, "Up 12.6 percent"),
                )
                val (text, direction, description) = states[step % states.size]
                val prefix = when (direction) {
                    DeltaDirection.Positive -> "+"
                    DeltaDirection.Negative -> "−"
                    DeltaDirection.Neutral -> null
                }
                AnimatedDelta(
                    text = text,
                    direction = direction,
                    contentDescription = description,
                    prefix = prefix,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            "AnimatedSparkline" -> {
                val trends = listOf(
                    listOf(12f, 15f, 13f, 19f, 22f, 20f, 28f, 31f) to "7-day activity trending upward",
                    listOf(34f, 30f, 31f, 26f, 22f, 24f, 18f, 16f) to "7-day activity trending downward",
                    listOf(18f, 21f, 19f, 24f, 20f, 23f) to "Activity fluctuating",
                )
                val (samples, description) = trends[step % trends.size]
                AnimatedSparkline(
                    values = samples,
                    contentDescription = description,
                    animationSpec = when (GalleryState.trendMotion) {
                        "smooth" -> tween(650)
                        "instant" -> snap()
                        else -> SparklineDefaults.animationSpec
                    },
                    modifier = Modifier.fillMaxWidth().height(72.dp),
                    replayKey = replay,
                )
            }
            "PlaybackWaveform" -> EverydaySample(component, step, onStep = onStep)
            "AnimatedStepIndicator" -> EverydaySample(component, step, replay, GalleryState.count, onStep = onStep)
            "AnimatedPageIndicator" -> EverydaySample(component, step, replay, GalleryState.count, onStep = onStep)
            "AnimatedNumber" -> EverydaySample(component, step, replay, GalleryState.count, onStep = onStep)
            "AnimatedTimer" -> EverydaySample(component, step, replay, GalleryState.count, onStep = onStep)
            "StaggeredContent" -> EverydaySample(component, step, replay, GalleryState.count, onStep = onStep)
            "ExpandableText" -> Box(Modifier.width(280.dp), contentAlignment = Alignment.TopStart) {
                Column(Modifier.fillMaxWidth().alpha(0f).clearAndSetSemantics {}) {
                    Text(
                        "Follow the river past the old mill and cross the footbridge. " +
                            "A narrow path winds through the pines to a quiet overlook above the valley."
                    )
                    Spacer(Modifier.height(48.dp))
                }
                EverydaySample(component, step, replay, GalleryState.count, onStep = onStep)
            }
            "RotatingText" -> EverydaySample(component, step, replay, GalleryState.count, onStep = onStep)
            "SkeletonGroup" -> EverydaySample(component, step, replay, GalleryState.count, onStep = onStep)
            "Skeleton" -> EverydaySample(component, step, replay, GalleryState.count, onStep = onStep)
            "LoadingDots" -> EverydaySample(component, step, replay, GalleryState.count, onStep = onStep)
            "ErrorMark" -> EverydaySample(component, step, replay, GalleryState.count, onStep = onStep)
            "AsyncActionButton" -> {
                val state = AsyncActionState.entries[step % 4]
                AsyncActionButton(
                    state,
                    onClick = { onStep(step + 1) },
                    label = "Save changes",
                    widthPolicy = com.singleoriginapps.animatables.ActionButtonWidth.WidestLabel,
                    workingLabel = "Saving",
                    successLabel = "Changes saved",
                    errorLabel = "Retry save"
                )
                Box(contentAlignment = Alignment.TopCenter) {
                    Text(
                        "Couldn’t save. Your changes are still here.",
                        Modifier.alpha(0f).clearAndSetSemantics {},
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        if (state == AsyncActionState.Error) "Couldn’t save. Your changes are still here."
                        else "Save · working · success · retry",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            "RefreshableContent" -> RefreshSample(step)
            "AudioWaveform" -> AudioSampleDemo("waveform", step, preparing)
            "AudioLevelIcon" -> AudioSampleDemo("icon", step, preparing)
            "AudioActivityRing" -> AudioSampleDemo("ring", step, preparing)
            "NumberPopIn" -> {
                Text("TOTAL BALANCE", style = MaterialTheme.typography.labelMedium)
                val values = if (GalleryState.decimalComma) {
                    listOf("$1.249,00", "$1.250,50", "$999,99", "$10.000,00")
                } else listOf("$1,249.00", "$1,250.50", "$999.99", "$10,000.00")
                NumberPopIn(
                    values[step % values.size],
                    decimalSeparator = if (GalleryState.decimalComma) ',' else '.',
                    anchor = NumberFlowAnchor.entries.firstOrNull { it.name == GalleryState.numberAnchor } ?: NumberFlowAnchor.Center,
                    replayKey = replay,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.displaySmall
                )
                Text(
                    "Place-value reels · tabular digits",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            "TextStateSwap" -> TextStateSwap(
                label,
                modifier = Modifier.fillMaxWidth(),
                replayKey = replay,
                style = MaterialTheme.typography.headlineSmall
            )

            "IconSwap" -> IconSwap(alternate, replayKey = replay) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    SampleIcon(open = it, modifier = Modifier.padding(24.dp).size(42.dp))
                }
            }

            "SuccessCheck" -> {
                SuccessCheck(
                    complete = !alternate, replayKey = replay,
                    successIcon = if (customSuccessIcon) ({ CustomSuccessIcon() }) else null
                )
                Text(
                    if (alternate) "Unsaved changes" else "All changes saved",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            "CompletionSpinner" -> SpinnerDemo(
                step,
                spinnerWavy,
                spinnerDeterminate,
                customSuccessIcon
            )

            "TextReveal" -> TextReveal(
                listOf(
                    "Day one in Kyoto",
                    "Walk along the river.",
                    "Visit Nishiki Market."
                ),
                replayKey = replay, style = MaterialTheme.typography.headlineSmall
            )

            "ShimmerText" -> {
                var continuous by remember { mutableStateOf(true) }
                var active by remember { mutableStateOf(true) }
                ShimmerText(
                    "Finding trains…", replayKey = replay, active = active,
                    continuous = continuous, style = MaterialTheme.typography.headlineMedium
                )
                androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(continuous, { continuous = it })
                    Text("Continuous shimmer")
                    TextButton(onClick = {
                        active = !active
                    }) { Text(if (active) "Pause" else "Resume") }
                }
            }

            "ThinkingStates" -> ThinkingStates(
                listOf(
                    "Checking routes",
                    "Comparing fares",
                    "Found six trains"
                )[step % 3],
                modifier = Modifier.fillMaxWidth(),
                replayKey = replay
            )

            "StreamingText" -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopStart) {
                Text(
                    body,
                    Modifier.fillMaxWidth().alpha(0f).clearAndSetSemantics {},
                    style = MaterialTheme.typography.headlineSmall
                )
                key(replay) {
                    StreamingText(
                        body.split(" ").take(listOf(7, 15, 23, 29)[step % 4]).joinToString(" "),
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
            }

            "ReasoningStream" -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopStart) {
                Column(
                    Modifier.fillMaxWidth().alpha(0f).clearAndSetSemantics {},
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Opened the sample document", style = MaterialTheme.typography.bodyLarge)
                    Text("Found 12 matching sections", style = MaterialTheme.typography.bodyLarge)
                }
                ReasoningStream(
                    listOf(
                        "Opened the sample document",
                        "Found 12 matching sections",
                        "Grouped related topics",
                        "Prepared the summary"
                    )
                        .take((step % 4) + 1),
                    modifier = Modifier.fillMaxWidth(),
                    maxVisibleEntries = 2,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            "ExpandableCard" -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.fillMaxWidth().alpha(0f).clearAndSetSemantics {}) {
                    Box(Modifier.fillMaxWidth().sizeIn(minHeight = 64.dp).padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Text("Delivery details", style = MaterialTheme.typography.titleMedium)
                    }
                    Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
                        Text("Arriving tomorrow", fontWeight = FontWeight.Medium)
                        Text("Your order is on its way. Tracking updates appear here.")
                    }
                }
                ExpandableCard(alternate, { onStep(step + 1) }, "Delivery details") {
                    Text("Arriving tomorrow", fontWeight = FontWeight.Medium)
                    Text("Your order is on its way. Tracking updates appear here.")
                }
            }

            "MotionContent" -> {
                val details = @Composable {
                    Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Out for delivery", style = MaterialTheme.typography.titleLarge)
                        Text("Today, 2–4 pm")
                        Text("Leave at the front desk")
                    }
                }
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.fillMaxWidth().alpha(0f).clearAndSetSemantics {}) {
                        details()
                    }
                    Surface(
                        Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        MotionContent(targetState = alternate, modifier = Modifier.fillMaxWidth()) { showDetails ->
                            if (showDetails) details()
                            else Box(Modifier.fillMaxWidth().padding(20.dp)) {
                                Text("Arriving today", style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
            }

            "AnimatedStatusText" -> AnimatedStatusText(
                if (alternate) "Changes saved" else "Ready to edit",
                modifier = Modifier.fillMaxWidth()
            )
            "AnimatedCountBadge" -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Your inbox", Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleLarge)
                    AnimatedCountBadge(count = listOf(9, 10, 120, 9)[step % 4])
                }
            }

            "LoadingContent" -> LoadingContent(
                loading = alternate,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            Modifier.fillMaxWidth(0.72f).height(28.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {}
                        Text("Loading your collection…", style = MaterialTheme.typography.bodyLarge)
                    }
                }) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Your collection is ready", style = MaterialTheme.typography.titleLarge)
                    Text("Everything in its right place.", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun SampleIcon(open: Boolean, modifier: Modifier = Modifier) {
    Icon(
        if (open) MaterialSymbols.Close else MaterialSymbols.Menu,
        contentDescription = if (open) "Close" else "Menu", modifier = modifier
    )
}

/** The HTML detail page owns options and playback; the canvas only renders task state. */
@Composable
private fun SpinnerDemo(
    step: Int,
    wavy: Boolean,
    determinate: Boolean,
    customSuccessIcon: Boolean
) {
    val completed = step % 2 != 0
    val progress = if (completed) 1f else .35f
    val complete = completed && !determinate
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CompletionSpinner(
            progress = if (determinate) ({ progress }) else null,
            complete = complete,
            style = if (wavy) CompletionSpinnerStyle.Wavy else CompletionSpinnerStyle.Standard,
            successIcon = if (customSuccessIcon) ({ CustomSuccessIcon() }) else null,
        )
        Text(
            if (complete || determinate && progress >= 1f) "Task complete"
            else if (determinate) "${(progress * 100).toInt()}% complete" else "Working…",
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

/** A caller-supplied icon example; the component provides its size and content color. */
@Composable
private fun CustomSuccessIcon() {
    Icon(MaterialSymbols.Verified, contentDescription = null, modifier = Modifier.fillMaxSize())
}

/** Sample generation belongs to the demo, not the audio components. */
@Composable
private fun AudioSampleDemo(kind: String, step: Int, preparing: Boolean) {
    var playing by remember { mutableStateOf(true) }
    var active by remember { mutableStateOf(true) }
    var sample by remember { mutableIntStateOf(if (kind == "waveform") SpeechWaveformSamples.InitialFrame else SpeechSamples.InitialFrame) }
    var appliedStep by remember { mutableIntStateOf(step) }
    LaunchedEffect(step) {
        if (appliedStep != step) {
            appliedStep = step; playing = true; active = true
        }
    }
    LaunchedEffect(playing, active, preparing, GalleryState.motion) {
        while (playing && active && !preparing && GalleryState.motion) {
            delay(if (kind == "waveform") SpeechWaveformSamples.FrameMillis else SpeechSamples.FrameMillis); sample++
        }
    }
    val level = SpeechSamples.level(sample)
    val levels = SpeechWaveformSamples.levels(sample)
    val label = if (!active) "Sample muted" else if (playing) {
        if (kind == "waveform") "Speech sample" else "Simulated voice"
    } else "Sample paused"
    when (kind) {
        "waveform" -> AudioWaveform(
            levels,
            active,
            Modifier.fillMaxWidth().height(88.dp),
            label = label
        )

        "icon" -> AudioLevelIcon(
            level,
            active,
            label = label,
            color = MaterialTheme.colorScheme.primary
        )

        else -> AudioActivityRing(level, active) {
            FilledIconButton(
                onClick = { active = !active }, modifier = Modifier.size(56.dp)
                    .semantics {
                        contentDescription = if (active) "Mute sample" else "Unmute sample"
                    }) {
                Icon(
                    if (active) MaterialSymbols.Mic else MaterialSymbols.MicOff,
                    contentDescription = null, modifier = Modifier.size(24.dp)
                )
            }
        }
    }
    Text(label, style = MaterialTheme.typography.titleMedium)
    if (kind == "waveform") Text(
        "Measured speech · visual only",
        style = MaterialTheme.typography.bodySmall
    )
    androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = {
            playing = !playing
        }) { Text(if (playing) "Pause sample" else "Play sample") }
        TextButton(onClick = { active = !active }) { Text(if (active) "Mute" else "Unmute") }
    }
}
