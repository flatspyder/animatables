package com.singleoriginapps.animatables

import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.view.Choreographer
import android.view.FrameMetrics
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Repeatable Android Compose performance & stress verification harness covering all four
 * Phase 4 scenarios from ROADMAP.md:
 * 1. Long streams (`StreamingText` 420-word incremental appends + `AnnotatedString`, `ReasoningStream` 56 wrapped entries).
 * 2. Simultaneous transitions (`NumberPopIn`, `AnimatedCountBadge`, `MotionContent`, `ExpandableCard`, `TextStateSwap`, `ShimmerText`).
 * 3. Soft-focus blur (`TextReveal`, `SuccessCheck`, `IconSwap` exercising API 31+ `RenderEffect` and resting sharp clearance).
 * 4. High-frequency audio updates (`AudioWaveform` and `PlaybackWaveform` at 32ms cadence + rapid seeks).
 *
 * Captures per-step Compose timing, recomposition/draw counters, heap delta, and Android
 * `Window.OnFrameMetricsAvailableListener` + `Choreographer` frame-interval jank summaries,
 * writing structured JSON and Markdown reports into the instrumentation output directory
 * (`additionalTestOutputDir` or app external files `animatables-benchmarks/`, never tracked source).
 *
 * Verification note: Emulator and debug instrumentation runs catch regressions, recomposition
 * blowups, dropped final state, and lingering blur layers, but do not substitute for physical-device
 * R8 release frame-timing measurements.
 */
class PerformanceStressTest {
    private enum class LongStreamStage { StreamingText, ReasoningStream }

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val bodyStyle = TextStyle(
        color = Color.Black,
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    )

    @Test
    fun longStreams_streamingTextAndReasoningStream() {
        compose.mainClock.autoAdvance = false

        val words = buildWordCorpus(420)
        val chunkSize = 7
        val totalChunks = words.size / chunkSize
        assertTrue("Corpus must exceed 400 words", words.size >= 400)

        val allEntries = List(56) { index ->
            "Step ${index + 1}: Inspecting localized state layout and verifying wrapped activity entry alignment"
        }

        val stage = mutableStateOf(LongStreamStage.StreamingText)
        val annotatedState = mutableStateOf(buildStyledStream(words.take(chunkSize)))
        val plainState = mutableStateOf(words.take(chunkSize).joinToString(" "))
        val animateStream = mutableStateOf(true)
        val streamRecompositions = AtomicInteger(0)
        val streamDraws = AtomicInteger(0)

        val entriesState = mutableStateOf(allEntries.take(2))
        val activeReasoning = mutableStateOf(true)
        val reasoningRecompositions = AtomicInteger(0)
        val reasoningDraws = AtomicInteger(0)

        val streamFrameCollector = AndroidFrameMetricsCollector(compose.activity)
        val streamStepsMs = mutableListOf<Double>()
        val heapBeforeStream = usedHeapKb()
        val streamWallStart = System.nanoTime()

        compose.runOnUiThread { streamFrameCollector.start() }
        compose.setContent {
            MaterialTheme {
                Surface(color = Color.White) {
                    when (stage.value) {
                        LongStreamStage.StreamingText -> {
                            SideEffect { streamRecompositions.incrementAndGet() }
                            Column(
                                modifier = Modifier
                                    .width(340.dp)
                                    .drawWithContent {
                                        streamDraws.incrementAndGet()
                                        drawContent()
                                    },
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                StreamingText(
                                    text = annotatedState.value,
                                    modifier = Modifier.fillMaxWidth().testTag("stream-styled"),
                                    streamKey = "styled-420",
                                    animate = animateStream.value,
                                    style = bodyStyle,
                                )
                                StreamingText(
                                    text = plainState.value,
                                    modifier = Modifier.fillMaxWidth().testTag("stream-plain"),
                                    streamKey = "plain-420",
                                    animate = animateStream.value,
                                    style = bodyStyle,
                                )
                            }
                        }
                        LongStreamStage.ReasoningStream -> {
                            SideEffect { reasoningRecompositions.incrementAndGet() }
                            ReasoningStream(
                                entries = entriesState.value,
                                modifier = Modifier
                                    .width(240.dp)
                                    .testTag("reasoning-stream")
                                    .drawWithContent {
                                        reasoningDraws.incrementAndGet()
                                        drawContent()
                                    },
                                maxVisibleEntries = 3,
                                active = activeReasoning.value,
                                style = bodyStyle,
                            )
                        }
                    }
                }
            }
        }
        streamStepsMs += measureMs { compose.mainClock.advanceTimeByFrame() }

        for (chunk in 2..totalChunks) {
            val slice = words.take(chunk * chunkSize)
            val styled = buildStyledStream(slice)
            val plain = slice.joinToString(" ")
            compose.runOnIdle {
                annotatedState.value = styled
                plainState.value = plain
            }
            repeat(2) {
                streamStepsMs += measureMs { compose.mainClock.advanceTimeBy(16) }
            }
        }

        // Advance past the full 420-word 60ms queue (25.2s) + 480ms word fade tail.
        repeat(55) {
            streamStepsMs += measureMs { compose.mainClock.advanceTimeBy(500) }
        }
        compose.waitForIdle()

        val expectedFullText = words.joinToString(" ")
        compose.onNodeWithTag("stream-styled").assertTextEquals(expectedFullText)
        compose.onNodeWithTag("stream-plain").assertTextEquals(expectedFullText)

        val settledStyled = compose.onNodeWithTag("stream-styled").captureToImage()
        compose.runOnIdle { animateStream.value = false }
        compose.mainClock.advanceTimeByFrame()
        val staticStyled = compose.onNodeWithTag("stream-styled").captureToImage()
        val styledDiff = pixelDifferenceFraction(settledStyled, staticStyled)
        assertTrue(
            "Settled 420-word AnnotatedString StreamingText must match static resting pixels (diff=$styledDiff)",
            styledDiff < 0.01f,
        )

        val streamFrameSummary = stopCollector(streamFrameCollector)
        val streamElapsedMs = (System.nanoTime() - streamWallStart) / 1_000_000.0
        val streamHeapDeltaKb = usedHeapKb() - heapBeforeStream
        assertTrue(
            "StreamingText recompositions (${streamRecompositions.get()}) should remain bounded",
            streamRecompositions.get() in totalChunks..(totalChunks * 10),
        )

        AndroidBenchmarkRecorder.record(
            activity = compose.activity,
            report = AndroidScenarioReport(
                id = "long_streams_streaming_text",
                title = "Long streams — StreamingText (420 words plain + AnnotatedString)",
                stepCount = streamStepsMs.size,
                totalElapsedMs = streamElapsedMs,
                stepStats = AndroidLatencyStats.from(streamStepsMs),
                recompositionCount = streamRecompositions.get(),
                drawCount = streamDraws.get(),
                heapDeltaKb = streamHeapDeltaKb,
                frameMetrics = streamFrameSummary,
                notes = "60 incremental 7-word appends (420 words each); settled pixel diff=${format4(styledDiff)}",
            ),
        )

        // Part B: ReasoningStream with 56 wrapped entries scrolling inside a 240dp viewport.
        val reasoningCollector = AndroidFrameMetricsCollector(compose.activity)
        val reasoningStepsMs = mutableListOf<Double>()
        val heapBeforeReasoning = usedHeapKb()
        val reasoningWallStart = System.nanoTime()

        compose.runOnUiThread { reasoningCollector.start() }
        compose.runOnIdle { stage.value = LongStreamStage.ReasoningStream }
        reasoningStepsMs += measureMs { compose.mainClock.advanceTimeByFrame() }

        for (count in 3..allEntries.size) {
            val nextSlice = allEntries.take(count)
            compose.runOnIdle { entriesState.value = nextSlice }
            repeat(3) {
                reasoningStepsMs += measureMs { compose.mainClock.advanceTimeBy(16) }
            }
        }

        // Advance past the 500ms scroll and edge visibility envelope.
        repeat(40) {
            reasoningStepsMs += measureMs { compose.mainClock.advanceTimeBy(16) }
        }
        compose.waitForIdle()

        compose.onNodeWithTag("reasoning-stream").assertTextEquals(allEntries.joinToString("\n"))
        val settledReasoning = compose.onNodeWithTag("reasoning-stream").captureToImage()

        compose.runOnIdle {
            entriesState.value = allEntries.takeLast(3)
            activeReasoning.value = false
        }
        compose.mainClock.advanceTimeByFrame()
        val staticReasoning = compose.onNodeWithTag("reasoning-stream").captureToImage()
        val reasoningDiff = pixelDifferenceFraction(settledReasoning, staticReasoning)
        assertTrue(
            "Settled ReasoningStream after 56 scrolls must match static 3-entry window (diff=$reasoningDiff)",
            reasoningDiff < 0.005f,
        )

        val reasoningFrameSummary = stopCollector(reasoningCollector)
        val reasoningElapsedMs = (System.nanoTime() - reasoningWallStart) / 1_000_000.0
        val reasoningHeapDeltaKb = usedHeapKb() - heapBeforeReasoning
        assertTrue(
            "ReasoningStream recompositions (${reasoningRecompositions.get()}) should remain bounded",
            reasoningRecompositions.get() <= allEntries.size * 12,
        )

        AndroidBenchmarkRecorder.record(
            activity = compose.activity,
            report = AndroidScenarioReport(
                id = "long_streams_reasoning_stream",
                title = "Long streams — ReasoningStream (56 wrapped entries scrolling)",
                stepCount = reasoningStepsMs.size,
                totalElapsedMs = reasoningElapsedMs,
                stepStats = AndroidLatencyStats.from(reasoningStepsMs),
                recompositionCount = reasoningRecompositions.get(),
                drawCount = reasoningDraws.get(),
                heapDeltaKb = reasoningHeapDeltaKb,
                frameMetrics = reasoningFrameSummary,
                notes = "56 wrapped entries scrolled in 240dp viewport (maxVisibleEntries=3); settled pixel diff=${format4(reasoningDiff)}",
            ),
        )
    }

    @Test
    fun simultaneousTransitions_rapidRetargeting() {
        compose.mainClock.autoAdvance = false

        val amountA = mutableStateOf("$1,240.00")
        val amountB = mutableStateOf("12,480.50")
        val amountC = mutableStateOf("€84,90")
        val badgeA = mutableIntStateOf(4)
        val badgeB = mutableIntStateOf(18)
        val badgeC = mutableIntStateOf(98)
        val contentA = mutableStateOf("Queued")
        val contentB = mutableStateOf("Compact")
        val expandedA = mutableStateOf(false)
        val expandedB = mutableStateOf(true)
        val statusA = mutableStateOf("Syncing")
        val statusB = mutableStateOf("Preparing")
        val shimmerActive = mutableStateOf(true)
        val shimmerReplay = mutableIntStateOf(0)

        val recompositions = AtomicInteger(0)
        val draws = AtomicInteger(0)
        val frameCollector = AndroidFrameMetricsCollector(compose.activity)
        val stepTimesMs = mutableListOf<Double>()
        val heapBefore = usedHeapKb()
        val wallStart = System.nanoTime()

        val statusCycle = listOf("Syncing", "Verifying", "Updating", "Indexing", "Ready")
        val contentCycle = listOf("Queued", "Transferring 3 items", "Finalizing", "Done")

        compose.runOnUiThread { frameCollector.start() }
        compose.setContent {
            MaterialTheme {
                Surface(color = Color.White) {
                    SideEffect { recompositions.incrementAndGet() }
                    Column(
                        modifier = Modifier
                            .width(360.dp)
                            .drawWithContent {
                                draws.incrementAndGet()
                                drawContent()
                            },
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumberPopIn(
                                value = amountA.value,
                                anchor = NumberFlowAnchor.Start,
                                style = MaterialTheme.typography.titleLarge,
                            )
                            NumberPopIn(
                                value = amountB.value,
                                anchor = NumberFlowAnchor.Decimal,
                                style = MaterialTheme.typography.titleLarge,
                            )
                            NumberPopIn(
                                value = amountC.value,
                                decimalSeparator = ',',
                                anchor = NumberFlowAnchor.Center,
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AnimatedCountBadge(
                                count = badgeA.intValue,
                                countDescription = { "$it unread alerts" },
                            )
                            AnimatedCountBadge(
                                count = badgeB.intValue,
                                countDescription = { "$it pending jobs" },
                            )
                            AnimatedCountBadge(
                                count = badgeC.intValue,
                                maxCount = 99,
                                countDescription = { "$it total items" },
                            )
                        }
                        MotionContent(
                            targetState = contentA.value,
                            modifier = Modifier.testTag("motion-a"),
                        ) { label -> Text(label, style = bodyStyle) }
                        MotionContent(
                            targetState = contentB.value,
                            modifier = Modifier.testTag("motion-b"),
                        ) { label ->
                            Column {
                                Text(label, style = bodyStyle)
                                if (label.length > 8) Text("Detail row", style = bodyStyle)
                            }
                        }
                        ExpandableCard(
                            expanded = expandedA.value,
                            onExpandedChange = { expandedA.value = it },
                            title = "Deployment details",
                            expandedStateDescription = "Deployment expanded",
                            collapsedStateDescription = "Deployment collapsed",
                        ) {
                            Text("Artifact verified across four targets.", style = bodyStyle)
                        }
                        ExpandableCard(
                            expanded = expandedB.value,
                            onExpandedChange = { expandedB.value = it },
                            title = "Release notes",
                            expandedStateDescription = "Notes expanded",
                            collapsedStateDescription = "Notes collapsed",
                        ) {
                            Text("Motion tokens match host theme.", style = bodyStyle)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TextStateSwap(
                                text = statusA.value,
                                modifier = Modifier.testTag("swap-a"),
                                style = bodyStyle,
                            )
                            TextStateSwap(
                                text = statusB.value,
                                modifier = Modifier.testTag("swap-b"),
                                style = bodyStyle,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ShimmerText(
                                text = "Synchronizing workspace",
                                active = shimmerActive.value,
                                continuous = true,
                                style = bodyStyle,
                            )
                            ShimmerText(
                                text = "Checking checksums",
                                active = shimmerActive.value,
                                replayKey = shimmerReplay.intValue,
                                continuous = false,
                                style = bodyStyle,
                            )
                        }
                    }
                }
            }
        }
        stepTimesMs += measureMs { compose.mainClock.advanceTimeByFrame() }

        val waves = 24
        for (wave in 1..waves) {
            val cents = (wave * 37) % 100
            val nextAmountA = String.format(Locale.US, "$%,d.%02d", 1240 + wave * 83, cents)
            val nextAmountB = String.format(Locale.US, "%,d.%02d", 12480 - wave * 119, 99 - cents)
            val nextAmountC = String.format(Locale.US, "€%d,%02d", 84 + wave * 5, cents)
            val nextBadgeA = (wave * 3) % 15
            val nextBadgeB = 10 + wave * 4
            val nextBadgeC = if (wave % 3 == 0) 105 + wave else 92 + (wave % 12)
            val nextContentA = contentCycle[wave % contentCycle.size]
            val nextContentB = if (wave % 2 == 0) "Expanded summary $wave" else "Compact"
            val nextExpandedA = wave % 2 == 1
            val nextExpandedB = wave % 3 != 0
            val nextStatusA = statusCycle[wave % statusCycle.size]
            val nextStatusB = statusCycle[(wave + 2) % statusCycle.size]
            val nextShimmerActive = wave < waves
            val bumpReplay = wave % 6 == 0

            compose.runOnIdle {
                amountA.value = nextAmountA
                amountB.value = nextAmountB
                amountC.value = nextAmountC
                badgeA.intValue = nextBadgeA
                badgeB.intValue = nextBadgeB
                badgeC.intValue = nextBadgeC
                contentA.value = nextContentA
                contentB.value = nextContentB
                expandedA.value = nextExpandedA
                expandedB.value = nextExpandedB
                statusA.value = nextStatusA
                statusB.value = nextStatusB
                shimmerActive.value = nextShimmerActive
                if (bumpReplay) shimmerReplay.intValue++
            }
            repeat(3) {
                stepTimesMs += measureMs { compose.mainClock.advanceTimeBy(16) }
            }
        }

        // Settle all 14 transitions cleanly.
        repeat(75) {
            stepTimesMs += measureMs { compose.mainClock.advanceTimeBy(16) }
        }
        compose.waitForIdle()

        // Verify zero dropped final states across every simultaneously animated component.
        compose.onNodeWithContentDescription(amountA.value).assertExists()
        compose.onNodeWithContentDescription(amountB.value).assertExists()
        compose.onNodeWithContentDescription(amountC.value).assertExists()
        compose.onNodeWithContentDescription("${badgeA.intValue} unread alerts").assertExists()
        compose.onNodeWithContentDescription("${badgeB.intValue} pending jobs").assertExists()
        compose.onNodeWithContentDescription("${badgeC.intValue} total items").assertExists()
        compose.onNodeWithText(contentA.value).assertExists()
        compose.onNodeWithText(contentB.value).assertExists()
        compose.onNode(
            SemanticsMatcher.expectValue(
                SemanticsProperties.StateDescription,
                "Deployment collapsed",
            ),
        ).assertExists()
        compose.onNode(
            SemanticsMatcher.expectValue(
                SemanticsProperties.StateDescription,
                "Notes collapsed",
            ),
        ).assertExists()
        compose.onNodeWithTag("swap-a").assertTextEquals(statusA.value)
        compose.onNodeWithTag("swap-b").assertTextEquals(statusB.value)
        compose.onNodeWithText("Synchronizing workspace").assertExists()
        compose.onNodeWithText("Checking checksums").assertExists()

        val frameSummary = stopCollector(frameCollector)
        val elapsedMs = (System.nanoTime() - wallStart) / 1_000_000.0
        val heapDeltaKb = usedHeapKb() - heapBefore

        AndroidBenchmarkRecorder.record(
            activity = compose.activity,
            report = AndroidScenarioReport(
                id = "simultaneous_transitions",
                title = "Simultaneous transitions — 14 components under 24 rapid retarget waves",
                stepCount = stepTimesMs.size,
                totalElapsedMs = elapsedMs,
                stepStats = AndroidLatencyStats.from(stepTimesMs),
                recompositionCount = recompositions.get(),
                drawCount = draws.get(),
                heapDeltaKb = heapDeltaKb,
                frameMetrics = frameSummary,
                notes = "3x NumberPopIn, 3x AnimatedCountBadge, 2x MotionContent, 2x ExpandableCard, 2x TextStateSwap, 2x ShimmerText",
            ),
        )
    }

    @Test
    fun softFocusBlur_repeatedReplaysAndRestingSharpness() {
        compose.mainClock.autoAdvance = false

        // Verify Android RenderEffect blur gating by API level and resting clearance.
        val blurActiveSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        if (blurActiveSupported) {
            assertNotNull(
                "API 31+ should allocate a native RenderEffect blur when radius > 0.1px",
                motionBlurEffect(6f),
            )
        } else {
            assertNull(
                "Pre-API 31 should fall back to sharp non-blur travel/fade",
                motionBlurEffect(6f),
            )
        }
        assertNull("Resting radius 0f must clear RenderEffect to null", motionBlurEffect(0f))
        assertNull("Sub-threshold radius must clear RenderEffect to null", motionBlurEffect(0.05f))

        val lines = listOf(
            "Soft-focus blur resolves cleanly",
            "Repeated replays clear offscreen layers",
            "Resting typography remains sharp",
        )
        val replayKey = mutableIntStateOf(0)
        val complete = mutableStateOf(true)
        val iconState = mutableStateOf("Cloud")
        val motionEnabled = mutableStateOf(true)
        val recompositions = AtomicInteger(0)
        val draws = AtomicInteger(0)

        val frameCollector = AndroidFrameMetricsCollector(compose.activity)
        val stepTimesMs = mutableListOf<Double>()
        val heapBefore = usedHeapKb()
        val wallStart = System.nanoTime()

        compose.runOnUiThread { frameCollector.start() }
        compose.setContent {
            MaterialTheme {
                AnimatablesMotion(enabled = motionEnabled.value) {
                    Surface(color = Color.White) {
                        SideEffect { recompositions.incrementAndGet() }
                        Column(
                            modifier = Modifier
                                .width(340.dp)
                                .background(Color.White)
                                .testTag("blur-stage")
                                .drawWithContent {
                                    draws.incrementAndGet()
                                    drawContent()
                                },
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            TextReveal(
                                lines = lines,
                                replayKey = replayKey.intValue,
                                style = bodyStyle,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                SuccessCheck(
                                    complete = complete.value,
                                    replayKey = replayKey.intValue,
                                    modifier = Modifier.size(56.dp),
                                    label = "Check complete",
                                    pendingLabel = "Check pending",
                                )
                                IconSwap(
                                    targetState = iconState.value,
                                    replayKey = replayKey.intValue,
                                ) { label ->
                                    Text(label, style = MaterialTheme.typography.titleLarge)
                                }
                            }
                        }
                    }
                }
            }
        }
        stepTimesMs += measureMs { compose.mainClock.advanceTimeByFrame() }

        var activeImage: ImageBitmap? = null
        // 12 replay cycles mixing mid-flight interruptions and full settles.
        for (cycle in 1..12) {
            compose.runOnIdle {
                replayKey.intValue = cycle
                complete.value = cycle % 4 != 0
                iconState.value = if (cycle % 2 == 0) "Saved" else "Synced"
            }
            val framesInCycle = if (cycle % 3 == 0) 40 else 8
            repeat(framesInCycle) { frameIndex ->
                stepTimesMs += measureMs { compose.mainClock.advanceTimeBy(16) }
                if (cycle == 11 && frameIndex == 4) {
                    activeImage = compose.onNodeWithTag("blur-stage").captureToImage()
                }
            }
        }

        // Final replay ends complete=true and settles fully.
        compose.runOnIdle {
            complete.value = true
            iconState.value = "Saved"
            replayKey.intValue++
        }
        repeat(60) {
            stepTimesMs += measureMs { compose.mainClock.advanceTimeBy(16) }
        }
        compose.waitForIdle()

        val settledImage = compose.onNodeWithTag("blur-stage").captureToImage()
        val midFlight = requireNotNull(activeImage)
        val activeVsSettledDiff = pixelDifferenceFraction(midFlight, settledImage)
        assertTrue(
            "Mid-flight soft-focus frame must visibly differ from settled resting frame (diff=$activeVsSettledDiff)",
            activeVsSettledDiff > 0.002f,
        )

        // Compare settled output against motion-disabled sharp resting reference.
        compose.runOnIdle { motionEnabled.value = false }
        compose.mainClock.advanceTimeByFrame()
        val sharpReference = compose.onNodeWithTag("blur-stage").captureToImage()
        val restingDiff = pixelDifferenceFraction(settledImage, sharpReference)
        assertTrue(
            "Settled blur layers must clear completely and match sharp resting pixels (diff=$restingDiff)",
            restingDiff < 0.005f,
        )

        compose.onNodeWithContentDescription("Check complete").assertExists()

        val frameSummary = stopCollector(frameCollector)
        val elapsedMs = (System.nanoTime() - wallStart) / 1_000_000.0
        val heapDeltaKb = usedHeapKb() - heapBefore

        AndroidBenchmarkRecorder.record(
            activity = compose.activity,
            report = AndroidScenarioReport(
                id = "soft_focus_blur",
                title = "Soft-focus blur — TextReveal, SuccessCheck, IconSwap (12 replay cycles)",
                stepCount = stepTimesMs.size,
                totalElapsedMs = elapsedMs,
                stepStats = AndroidLatencyStats.from(stepTimesMs),
                recompositionCount = recompositions.get(),
                drawCount = draws.get(),
                heapDeltaKb = heapDeltaKb,
                frameMetrics = frameSummary,
                notes = "API ${Build.VERSION.SDK_INT} (${if (blurActiveSupported) "RenderEffect blur path" else "sharp pre-API-31 fallback"}); activeDiff=${format4(activeVsSettledDiff)}, restingDiff=${format4(restingDiff)}",
            ),
        )
    }

    @Test
    fun highFrequencyAudio_32msCadenceAndRapidSeeks() {
        compose.mainClock.autoAdvance = false

        val peaks = List(64) { index ->
            (0.18 + 0.72 * abs(sin(index * 0.27))).toFloat().coerceIn(0f, 1f)
        }
        val levels = mutableStateOf(List(24) { 0f })
        val active = mutableStateOf(true)
        val progress = mutableFloatStateOf(0f)
        val layoutDirection = mutableStateOf(LayoutDirection.Ltr)
        val recompositions = AtomicInteger(0)
        val draws = AtomicInteger(0)

        val frameCollector = AndroidFrameMetricsCollector(compose.activity)
        val stepTimesMs = mutableListOf<Double>()
        val heapBefore = usedHeapKb()
        val wallStart = System.nanoTime()

        compose.runOnUiThread { frameCollector.start() }
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection.value) {
                    Surface(color = Color.White) {
                        SideEffect { recompositions.incrementAndGet() }
                        Column(
                            modifier = Modifier
                                .width(340.dp)
                                .drawWithContent {
                                    draws.incrementAndGet()
                                    drawContent()
                                },
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                Modifier
                                    .background(Color.White)
                                    .testTag("wave-24"),
                            ) {
                                AudioWaveform(
                                    levels = levels.value,
                                    active = active.value,
                                    modifier = Modifier.size(300.dp, 72.dp),
                                    color = Color.Black,
                                    barCount = 24,
                                )
                            }
                            AudioWaveform(
                                levels = levels.value,
                                active = active.value,
                                modifier = Modifier.size(300.dp, 56.dp),
                                color = Color.DarkGray,
                                barCount = 48,
                            )
                            PlaybackWaveform(
                                peaks = peaks,
                                progress = progress.floatValue,
                                onSeek = { progress.floatValue = it },
                                modifier = Modifier.fillMaxWidth().testTag("playback-wave"),
                                label = "Audio playback scrubber",
                            )
                        }
                    }
                }
            }
        }
        stepTimesMs += measureMs { compose.mainClock.advanceTimeByFrame() }

        // Capture inactive resting baseline reference before high-frequency bursts.
        compose.runOnIdle { active.value = false }
        compose.mainClock.advanceTimeBy(800)
        val inactiveBaseline = compose.onNodeWithTag("wave-24").captureToImage()
        compose.runOnIdle { active.value = true }
        compose.mainClock.advanceTimeByFrame()

        // 120 frames at 32ms cadence (~3.84s of speech energy bursts) + 60 rapid seeks.
        for (frame in 0 until 120) {
            val nextLevels = when (frame) {
                40 -> listOf(Float.NaN, -0.5f, 1.8f, 0.5f)
                in 90..96 -> List(24) { 0f }
                else -> syntheticSpeechLevels(frame)
            }
            val nextProgress = if (frame % 2 == 0) {
                val seekStep = frame / 2
                when (seekStep) {
                    0 -> 0f
                    59 -> 0.78f
                    else -> ((seekStep * 17) % 100) / 100f
                }
            } else {
                null
            }
            compose.runOnIdle {
                levels.value = nextLevels
                if (nextProgress != null) progress.floatValue = nextProgress
                if (frame == 80) layoutDirection.value = LayoutDirection.Rtl
                if (frame == 100) layoutDirection.value = LayoutDirection.Ltr
            }
            // Two 16ms frames per 32ms audio sample cadence.
            repeat(2) {
                stepTimesMs += measureMs { compose.mainClock.advanceTimeBy(16) }
            }
        }

        // Deactivate and settle back to baseline.
        compose.runOnIdle {
            active.value = false
            levels.value = List(24) { 0f }
        }
        repeat(60) {
            stepTimesMs += measureMs { compose.mainClock.advanceTimeBy(16) }
        }
        compose.waitForIdle()

        val settledInactive = compose.onNodeWithTag("wave-24").captureToImage()
        val baselineDiff = pixelDifferenceFraction(inactiveBaseline, settledInactive)
        assertTrue(
            "AudioWaveform must return to its exact inactive baseline after 120 bursts (diff=$baselineDiff)",
            baselineDiff < 0.005f,
        )

        compose.onNodeWithTag("playback-wave").assert(
            SemanticsMatcher("progress near 0.78") { node ->
                val rangeInfo = node.config[SemanticsProperties.ProgressBarRangeInfo]
                abs(rangeInfo.current - 0.78f) < 0.01f
            },
        )

        val frameSummary = stopCollector(frameCollector)
        val elapsedMs = (System.nanoTime() - wallStart) / 1_000_000.0
        val heapDeltaKb = usedHeapKb() - heapBefore

        AndroidBenchmarkRecorder.record(
            activity = compose.activity,
            report = AndroidScenarioReport(
                id = "high_frequency_audio",
                title = "High-frequency audio — AudioWaveform (24 & 48 bars) + PlaybackWaveform (120x 32ms bursts, 60 seeks)",
                stepCount = stepTimesMs.size,
                totalElapsedMs = elapsedMs,
                stepStats = AndroidLatencyStats.from(stepTimesMs),
                recompositionCount = recompositions.get(),
                drawCount = draws.get(),
                heapDeltaKb = heapDeltaKb,
                frameMetrics = frameSummary,
                notes = "120 frames at 32ms cadence + 60 seeks + RTL flip; inactive baseline diff=${format4(baselineDiff)}",
            ),
        )
    }

    private fun stopCollector(collector: AndroidFrameMetricsCollector): FrameMetricsSummary {
        lateinit var summary: FrameMetricsSummary
        compose.runOnUiThread { summary = collector.stop() }
        return summary
    }

    private fun buildWordCorpus(count: Int): List<String> {
        val vocabulary = listOf(
            "motion", "preserves", "context", "across", "rapid", "streamed", "paragraphs",
            "while", "settled", "words", "remain", "steady", "without", "reflow", "or",
            "flicker", "under", "localized", "typography", "and", "accessible", "resting",
            "states", "when", "reduced", "cadence", "retargets", "smoothly", "in", "compose",
        )
        return List(count) { index ->
            val word = vocabulary[index % vocabulary.size]
            if (index % 14 == 13) "$word." else word
        }
    }

    private fun buildStyledStream(words: List<String>): AnnotatedString = buildAnnotatedString {
        words.forEachIndexed { index, word ->
            if (index > 0) append(' ')
            when (index % 9) {
                2 -> withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = Color(0xFF1B5E20))) {
                    append(word)
                }
                5 -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(word)
                }
                else -> append(word)
            }
        }
    }

    private fun syntheticSpeechLevels(frame: Int): List<Float> {
        val envelope = (0.5 + 0.5 * sin(frame * 0.35)).toFloat()
        return List(24) { band ->
            val harmonic = abs(sin(frame * 0.21 + band * 0.42)).toFloat()
            val syllableGate = if (frame % 18 in 14..16) 0.05f else 1f
            (envelope * harmonic * syllableGate).coerceIn(0f, 1f)
        }
    }

    private inline fun measureMs(block: () -> Unit): Double {
        val start = System.nanoTime()
        block()
        return (System.nanoTime() - start) / 1_000_000.0
    }

    private fun usedHeapKb(): Long {
        val runtime = Runtime.getRuntime()
        return (runtime.totalMemory() - runtime.freeMemory()) / 1024L
    }
}

private fun pixelDifferenceFraction(first: ImageBitmap, second: ImageBitmap): Float {
    assertEquals("Width mismatch between compared frames", first.width, second.width)
    assertEquals("Height mismatch between compared frames", first.height, second.height)
    val a = first.toPixelMap()
    val b = second.toPixelMap()
    var different = 0
    for (y in 0 until first.height) {
        for (x in 0 until first.width) {
            val left = a[x, y]
            val right = b[x, y]
            val delta = abs(left.red - right.red) + abs(left.green - right.green) + abs(left.blue - right.blue)
            if (delta > 0.06f) different++
        }
    }
    val total = (first.width * first.height).coerceAtLeast(1)
    return different.toFloat() / total
}

private data class AndroidLatencyStats(
    val meanMs: Double,
    val p50Ms: Double,
    val p95Ms: Double,
    val p99Ms: Double,
    val maxMs: Double,
) {
    companion object {
        fun from(samples: List<Double>): AndroidLatencyStats {
            if (samples.isEmpty()) return AndroidLatencyStats(0.0, 0.0, 0.0, 0.0, 0.0)
            val sorted = samples.sorted()
            fun pct(p: Double): Double {
                val index = (((sorted.size - 1) * p).roundToInt()).coerceIn(0, sorted.lastIndex)
                return sorted[index]
            }
            return AndroidLatencyStats(
                meanMs = sorted.average(),
                p50Ms = pct(0.50),
                p95Ms = pct(0.95),
                p99Ms = pct(0.99),
                maxMs = sorted.last(),
            )
        }
    }
}

private data class FrameMetricsSummary(
    val refreshRateHz: Float,
    val frameBudgetMs: Double,
    val capturedFrames: Int,
    val firstDrawFramesExcluded: Int,
    val jankFramesOverBudget: Int,
    val jankFramesOver16Ms: Int,
    val jankFramesOver33Ms: Int,
    val totalDurationStats: AndroidLatencyStats,
    val drawDurationStats: AndroidLatencyStats,
    val layoutMeasureStats: AndroidLatencyStats,
    val choreographerFrames: Int,
    val choreographerIntervalStats: AndroidLatencyStats,
)

/**
 * Captures real Android `FrameMetrics` (API 24+) and `Choreographer` frame intervals attached
 * to the host test `Activity` window.
 */
private class AndroidFrameMetricsCollector(private val activity: ComponentActivity) {
    private val refreshRateHz: Float = detectRefreshRateHz(activity)
    private val frameBudgetMs: Double = 1000.0 / refreshRateHz.coerceAtLeast(1f)

    private val totalDurationsMs = CopyOnWriteArrayList<Double>()
    private val drawDurationsMs = CopyOnWriteArrayList<Double>()
    private val layoutMeasureMs = CopyOnWriteArrayList<Double>()
    private val choreographerIntervalsMs = CopyOnWriteArrayList<Double>()
    private val firstDrawExcluded = AtomicInteger(0)

    private var handlerThread: HandlerThread? = null
    private var running = false
    private var lastChoreographerNs = 0L

    private val metricsListener = Window.OnFrameMetricsAvailableListener { _, frameMetrics, _ ->
        val isFirstDraw = frameMetrics.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 1L
        if (isFirstDraw) {
            firstDrawExcluded.incrementAndGet()
            return@OnFrameMetricsAvailableListener
        }
        val totalNs = frameMetrics.getMetric(FrameMetrics.TOTAL_DURATION)
        if (totalNs > 0L) totalDurationsMs += totalNs / 1_000_000.0
        val drawNs = frameMetrics.getMetric(FrameMetrics.DRAW_DURATION)
        if (drawNs >= 0L) drawDurationsMs += drawNs / 1_000_000.0
        val layoutNs = frameMetrics.getMetric(FrameMetrics.LAYOUT_MEASURE_DURATION)
        if (layoutNs >= 0L) layoutMeasureMs += layoutNs / 1_000_000.0
    }

    private val choreographerCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            if (lastChoreographerNs > 0L) {
                val deltaMs = (frameTimeNanos - lastChoreographerNs) / 1_000_000.0
                if (deltaMs > 0.0) choreographerIntervalsMs += deltaMs
            }
            lastChoreographerNs = frameTimeNanos
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    fun start() {
        if (running) return
        running = true
        lastChoreographerNs = 0L
        val thread = HandlerThread("AnimatablesFrameMetrics").apply { start() }
        handlerThread = thread
        activity.window.addOnFrameMetricsAvailableListener(metricsListener, Handler(thread.looper))
        Choreographer.getInstance().postFrameCallback(choreographerCallback)
    }

    fun stop(): FrameMetricsSummary {
        if (running) {
            running = false
            Choreographer.getInstance().removeFrameCallback(choreographerCallback)
            try {
                activity.window.removeOnFrameMetricsAvailableListener(metricsListener)
            } catch (_: IllegalArgumentException) {
                // Listener may already be detached if the window was torn down early.
            }
            handlerThread?.quitSafely()
            handlerThread = null
        }
        val totals = totalDurationsMs.toList()
        return FrameMetricsSummary(
            refreshRateHz = refreshRateHz,
            frameBudgetMs = frameBudgetMs,
            capturedFrames = totals.size,
            firstDrawFramesExcluded = firstDrawExcluded.get(),
            jankFramesOverBudget = totals.count { it > frameBudgetMs },
            jankFramesOver16Ms = totals.count { it > 16.67 },
            jankFramesOver33Ms = totals.count { it > 33.33 },
            totalDurationStats = AndroidLatencyStats.from(totals),
            drawDurationStats = AndroidLatencyStats.from(drawDurationsMs.toList()),
            layoutMeasureStats = AndroidLatencyStats.from(layoutMeasureMs.toList()),
            choreographerFrames = choreographerIntervalsMs.size,
            choreographerIntervalStats = AndroidLatencyStats.from(choreographerIntervalsMs.toList()),
        )
    }

    private fun detectRefreshRateHz(activity: ComponentActivity): Float {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display?.refreshRate?.takeIf { it > 0f }?.let { return it }
        }
        @Suppress("DEPRECATION")
        return activity.windowManager.defaultDisplay?.refreshRate?.takeIf { it > 0f } ?: 60f
    }
}

private data class AndroidScenarioReport(
    val id: String,
    val title: String,
    val stepCount: Int,
    val totalElapsedMs: Double,
    val stepStats: AndroidLatencyStats,
    val recompositionCount: Int,
    val drawCount: Int,
    val heapDeltaKb: Long,
    val frameMetrics: FrameMetricsSummary,
    val notes: String,
)

private object AndroidBenchmarkRecorder {
    private const val TAG = "AnimatablesBench"
    private val reports = linkedMapOf<String, AndroidScenarioReport>()

    @Synchronized
    fun record(activity: ComponentActivity, report: AndroidScenarioReport) {
        reports[report.id] = report
        flush(activity)
    }

    private fun isLikelyEmulator(): Boolean {
        val fingerprint = Build.FINGERPRINT.lowercase(Locale.US)
        val model = Build.MODEL.lowercase(Locale.US)
        val product = Build.PRODUCT.lowercase(Locale.US)
        val hardware = Build.HARDWARE.lowercase(Locale.US)
        return fingerprint.contains("generic") ||
            fingerprint.contains("emulator") ||
            model.contains("emulator") ||
            model.contains("sdk_gphone") ||
            product.contains("sdk") ||
            product.contains("emulator") ||
            hardware.contains("goldfish") ||
            hardware.contains("ranchu")
    }

    private fun outputDirectory(): File {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val argsDir = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
        val root = argsDir
            ?: instrumentation.targetContext.getExternalFilesDir(null)?.absolutePath
            ?: instrumentation.targetContext.filesDir.absolutePath
        return File(root, "animatables-benchmarks").apply { mkdirs() }
    }

    private fun flush(activity: ComponentActivity) {
        val dir = outputDirectory()
        val ordered = reports.values.toList()
        val emulator = isLikelyEmulator()
        val debuggable = (activity.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val classification = when {
            emulator -> "emulator_debug_stress_check"
            debuggable -> "physical_device_debug_instrumentation_check"
            else -> "physical_device_non_debug_instrumentation_check"
        }
        val utcFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val timestamp = utcFormat.format(Date())

        val json = buildString {
            appendLine("{")
            appendLine("  \"schemaVersion\": 1,")
            appendLine("  \"harness\": \"android_compose_stress_and_frame_metrics\",")
            appendLine("  \"evidenceClassification\": \"$classification\",")
            appendLine("  \"isDebuggable\": $debuggable,")
            appendLine("  \"isLikelyEmulator\": $emulator,")
            appendLine("  \"honestyNote\": \"Debug instrumentation and emulator runs verify behavioral stability, recomposition bounds, and blur clearance. Assess production frame smoothness on physical hardware using an R8 release build.\",")
            appendLine("  \"generatedAtUtc\": \"${androidJsonEscape(timestamp)}\",")
            appendLine("  \"device\": {")
            appendLine("    \"manufacturer\": \"${androidJsonEscape(Build.MANUFACTURER)}\",")
            appendLine("    \"model\": \"${androidJsonEscape(Build.MODEL)}\",")
            appendLine("    \"device\": \"${androidJsonEscape(Build.DEVICE)}\",")
            appendLine("    \"hardware\": \"${androidJsonEscape(Build.HARDWARE)}\",")
            appendLine("    \"androidVersion\": \"${androidJsonEscape(Build.VERSION.RELEASE)}\",")
            appendLine("    \"sdkInt\": ${Build.VERSION.SDK_INT},")
            appendLine("    \"renderEffectBlurSupported\": ${Build.VERSION.SDK_INT >= Build.VERSION_CODES.S}")
            appendLine("  },")
            appendLine("  \"scenarios\": [")
            ordered.forEachIndexed { idx, s ->
                val comma = if (idx < ordered.lastIndex) "," else ""
                val fm = s.frameMetrics
                appendLine("    {")
                appendLine("      \"id\": \"${androidJsonEscape(s.id)}\",")
                appendLine("      \"title\": \"${androidJsonEscape(s.title)}\",")
                appendLine("      \"stepCount\": ${s.stepCount},")
                appendLine("      \"totalElapsedMs\": ${format2(s.totalElapsedMs)},")
                appendLine("      \"stepLatencyMs\": {")
                appendLine("        \"mean\": ${format2(s.stepStats.meanMs)},")
                appendLine("        \"p50\": ${format2(s.stepStats.p50Ms)},")
                appendLine("        \"p95\": ${format2(s.stepStats.p95Ms)},")
                appendLine("        \"p99\": ${format2(s.stepStats.p99Ms)},")
                appendLine("        \"max\": ${format2(s.stepStats.maxMs)}")
                appendLine("      },")
                appendLine("      \"recompositionCount\": ${s.recompositionCount},")
                appendLine("      \"drawCount\": ${s.drawCount},")
                appendLine("      \"heapDeltaKb\": ${s.heapDeltaKb},")
                appendLine("      \"frameMetrics\": {")
                appendLine("        \"refreshRateHz\": ${format2(fm.refreshRateHz.toDouble())},")
                appendLine("        \"frameBudgetMs\": ${format2(fm.frameBudgetMs)},")
                appendLine("        \"capturedFrames\": ${fm.capturedFrames},")
                appendLine("        \"firstDrawFramesExcluded\": ${fm.firstDrawFramesExcluded},")
                appendLine("        \"jankFramesOverBudget\": ${fm.jankFramesOverBudget},")
                appendLine("        \"jankFramesOver16Ms\": ${fm.jankFramesOver16Ms},")
                appendLine("        \"jankFramesOver33Ms\": ${fm.jankFramesOver33Ms},")
                appendLine("        \"totalDurationMs\": { \"p50\": ${format2(fm.totalDurationStats.p50Ms)}, \"p95\": ${format2(fm.totalDurationStats.p95Ms)}, \"p99\": ${format2(fm.totalDurationStats.p99Ms)}, \"max\": ${format2(fm.totalDurationStats.maxMs)} },")
                appendLine("        \"drawDurationMs\": { \"p50\": ${format2(fm.drawDurationStats.p50Ms)}, \"p95\": ${format2(fm.drawDurationStats.p95Ms)}, \"max\": ${format2(fm.drawDurationStats.maxMs)} },")
                appendLine("        \"layoutMeasureMs\": { \"p50\": ${format2(fm.layoutMeasureStats.p50Ms)}, \"p95\": ${format2(fm.layoutMeasureStats.p95Ms)}, \"max\": ${format2(fm.layoutMeasureStats.maxMs)} },")
                appendLine("        \"choreographerFrames\": ${fm.choreographerFrames},")
                appendLine("        \"choreographerIntervalMs\": { \"p50\": ${format2(fm.choreographerIntervalStats.p50Ms)}, \"p95\": ${format2(fm.choreographerIntervalStats.p95Ms)}, \"max\": ${format2(fm.choreographerIntervalStats.maxMs)} }")
                appendLine("      },")
                appendLine("      \"notes\": \"${androidJsonEscape(s.notes)}\"")
                appendLine("    }$comma")
            }
            appendLine("  ]")
            appendLine("}")
        }
        val jsonFile = File(dir, "android-stress-report.json").apply { writeText(json) }

        val md = buildString {
            appendLine("# Animatables Android Stress & FrameMetrics Report")
            appendLine()
            appendLine("> **Classification**: `$classification` (${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT}, debuggable=$debuggable, likelyEmulator=$emulator).")
            appendLine("> Debug instrumentation and emulator runs catch regressions and verify resting invariants; evaluate production smoothness on a physical device with an R8 release build.")
            appendLine()
            appendLine("Generated: `$timestamp`")
            appendLine()
            appendLine("| Scenario | Steps | Elapsed (ms) | Step p50 / p95 (ms) | Recompositions | Draws | FrameMetrics frames | Frame p50 / p95 (ms) | Jank > budget | Heap delta (KB) |")
            appendLine("| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |")
            ordered.forEach { s ->
                val fm = s.frameMetrics
                appendLine(
                    "| ${s.title} | ${s.stepCount} | ${format2(s.totalElapsedMs)} | " +
                        "${format2(s.stepStats.p50Ms)} / ${format2(s.stepStats.p95Ms)} | " +
                        "${s.recompositionCount} | ${s.drawCount} | ${fm.capturedFrames} | " +
                        "${format2(fm.totalDurationStats.p50Ms)} / ${format2(fm.totalDurationStats.p95Ms)} | " +
                        "${fm.jankFramesOverBudget} | ${s.heapDeltaKb} |",
                )
            }
            appendLine()
            ordered.forEach { s ->
                appendLine("- **${s.id}**: ${s.notes}")
            }
        }
        val mdFile = File(dir, "android-stress-report.md").apply { writeText(md) }

        Log.i(TAG, "REPORT_JSON=${jsonFile.absolutePath}")
        Log.i(TAG, "REPORT_MD=${mdFile.absolutePath}")
    }
}

private fun format2(value: Double): String = String.format(Locale.US, "%.2f", value)
private fun format4(value: Float): String = String.format(Locale.US, "%.4f", value)

private fun androidJsonEscape(value: String): String = buildString(value.length + 8) {
    for (ch in value) {
        when (ch) {
            '\\' -> append("\\\\")
            '"' -> append("\\\"")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> append(ch)
        }
    }
}
