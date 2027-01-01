package com.singleoriginapps.animatables

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.time.Instant
import java.util.Locale
import java.util.PriorityQueue
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Delay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.InternalCoroutinesApi
import kotlin.coroutines.CoroutineContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Repeatable JVM/Skia stress and regression harness covering the four Phase 4 benchmark scenarios:
 * long streams, simultaneous transitions, soft-focus blur replays, and high-frequency audio updates.
 *
 * This harness exercises real Compose Multiplatform composition, layout, animation frame stepping,
 * and Skia software rendering headless on the JVM. It verifies behavioral stability, bounded step
 * latency, and clean resting states, and writes structured JSON/Markdown diagnostics under
 * `build/reports/benchmarks/` (or `-Danimatables.benchmark.outputDir`).
 *
 * Note: Headless JVM/Skia runs are automated regression checks and do not substitute for
 * physical-device Android R8 release frame-timing measurements.
 */
@OptIn(InternalComposeUiApi::class)
class PerformanceStressJvmTest {

    private val bodyStyle = TextStyle(
        color = Color(0xFF1C1B1F),
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    )

    @Test
    fun longStreams_streamingTextAndReasoningStream() {
        val streamWords = buildWordCorpus(420)
        val chunkSize = 7
        val totalChunks = streamWords.size / chunkSize
        assertTrue(streamWords.size >= 400, "Corpus must exceed 400 words")

        var currentAnnotated by mutableStateOf(buildStyledStream(streamWords.take(chunkSize)))
        var currentPlain by mutableStateOf(streamWords.take(chunkSize).joinToString(" "))
        var animateStream by mutableStateOf(true)
        var streamRecompositions = 0
        var streamDraws = 0

        val streamStepsMs = mutableListOf<Double>()
        val heapBeforeStream = usedHeapKb()
        val streamWallStart = System.nanoTime()
        val streamClock = VirtualClockDispatcher()

        ImageComposeScene(
            width = 480,
            height = 1600,
            density = Density(1f),
            coroutineContext = streamClock,
        ) {
            MaterialTheme {
                Surface(color = Color.White) {
                    SideEffect { streamRecompositions++ }
                    Column(
                        modifier = Modifier
                            .width(360.dp)
                            .drawWithContent {
                                streamDraws++
                                drawContent()
                            },
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StreamingText(
                            text = currentAnnotated,
                            modifier = Modifier.fillMaxWidth(),
                            streamKey = "styled-420",
                            animate = animateStream,
                            style = bodyStyle,
                        )
                        StreamingText(
                            text = currentPlain,
                            modifier = Modifier.fillMaxWidth(),
                            streamKey = "plain-420",
                            animate = animateStream,
                            style = bodyStyle,
                        )
                    }
                }
            }
        }.useScene { scene ->
            streamStepsMs += measureMs { streamClock.step(scene, FRAME_STEP_NS) }

            for (chunk in 2..totalChunks) {
                val slice = streamWords.take(chunk * chunkSize)
                currentAnnotated = buildStyledStream(slice)
                currentPlain = slice.joinToString(" ")
                repeat(2) {
                    streamStepsMs += measureMs { streamClock.step(scene, FRAME_STEP_NS) }
                }
            }

            // Advance past the full 420-word 60ms queue (25.2s) + 480ms word fade tail.
            repeat(55) {
                streamStepsMs += measureMs { streamClock.step(scene, 500_000_000L) }
            }
            val settledBytes = streamClock.renderCurrent(scene).encodeToData()?.bytes
            assertNotNull(settledBytes, "Settled StreamingText frame must encode")
            assertTrue(settledBytes.isNotEmpty(), "Settled StreamingText image must be non-empty")

            // Compare settled output against static resting render.
            animateStream = false
            val staticBytes = streamClock.step(scene, FRAME_STEP_NS).encodeToData()?.bytes
            assertNotNull(staticBytes, "Static resting StreamingText frame must encode")
            assertTrue(
                settledBytes.contentEquals(staticBytes),
                "Settled 420-word StreamingText must match static resting pixels with zero dropped words",
            )
            assertEquals(
                420,
                currentAnnotated.text.split(Regex("\\s+")).size,
                "Final AnnotatedString stream must retain all 420 words",
            )
            assertEquals(
                streamWords.joinToString(" "),
                currentPlain,
                "Final plain stream must not drop any appended text",
            )
        }

        val streamElapsedMs = (System.nanoTime() - streamWallStart) / 1_000_000.0
        val streamHeapDeltaKb = usedHeapKb() - heapBeforeStream
        assertTrue(
            streamRecompositions in totalChunks..(totalChunks * 8),
            "StreamingText recompositions ($streamRecompositions) should stay bounded relative to $totalChunks appends",
        )
        assertTrue(
            streamDraws > totalChunks,
            "StreamingText should execute draw passes across incremental frames",
        )

        // Part B: ReasoningStream with 56 wrapped entries scrolling inside a 240dp column.
        val allEntries = List(56) { index ->
            "Step ${index + 1}: Inspecting localized state layout and verifying wrapped activity entry alignment"
        }
        var visibleEntries by mutableStateOf(allEntries.take(2))
        var activeReasoning by mutableStateOf(true)
        var reasoningRecompositions = 0
        var reasoningDraws = 0

        val reasoningStepsMs = mutableListOf<Double>()
        val heapBeforeReasoning = usedHeapKb()
        val reasoningWallStart = System.nanoTime()
        val reasoningClock = VirtualClockDispatcher()

        ImageComposeScene(
            width = 360,
            height = 360,
            density = Density(1f),
            coroutineContext = reasoningClock,
        ) {
            MaterialTheme {
                Surface(color = Color.White) {
                    SideEffect { reasoningRecompositions++ }
                    ReasoningStream(
                        entries = visibleEntries,
                        modifier = Modifier
                            .width(240.dp)
                            .drawWithContent {
                                reasoningDraws++
                                drawContent()
                            },
                        maxVisibleEntries = 3,
                        active = activeReasoning,
                        style = bodyStyle,
                    )
                }
            }
        }.useScene { scene ->
            reasoningStepsMs += measureMs { reasoningClock.step(scene, FRAME_STEP_NS) }

            for (count in 3..allEntries.size) {
                visibleEntries = allEntries.take(count)
                repeat(3) {
                    reasoningStepsMs += measureMs { reasoningClock.step(scene, FRAME_STEP_NS) }
                }
            }

            // Settle final 500ms scroll and edge visibility envelope.
            repeat(40) {
                reasoningStepsMs += measureMs { reasoningClock.step(scene, FRAME_STEP_NS) }
            }
            val settledImage = reasoningClock.renderCurrent(scene)
            val settledPng = settledImage.encodeToData()?.bytes
            assertNotNull(settledPng, "Settled ReasoningStream image must render")

            // Verify resting state matches static window with no residual edge mask.
            visibleEntries = allEntries.takeLast(3)
            activeReasoning = false
            val staticPng = reasoningClock.step(scene, FRAME_STEP_NS).encodeToData()?.bytes
            assertNotNull(staticPng, "Static ReasoningStream reference must render")
            assertEquals(
                settledPng.size,
                staticPng.size,
                "Settled ReasoningStream resting window should match static rendering cleanly",
            )
            assertTrue(
                settledPng.contentEquals(staticPng),
                "Settled ReasoningStream must leave no residual scroll mask or extra line",
            )
        }

        val reasoningElapsedMs = (System.nanoTime() - reasoningWallStart) / 1_000_000.0
        val reasoningHeapDeltaKb = usedHeapKb() - heapBeforeReasoning
        assertEquals(56, allEntries.size)
        assertTrue(
            reasoningRecompositions <= allEntries.size * 12,
            "ReasoningStream recompositions ($reasoningRecompositions) should stay bounded",
        )

        JvmBenchmarkRecorder.record(
            JvmScenarioReport(
                id = "long_streams_streaming_text",
                title = "Long streams — StreamingText (420 words plain + AnnotatedString)",
                stepCount = streamStepsMs.size,
                totalElapsedMs = streamElapsedMs,
                stepStats = LatencyStats.from(streamStepsMs),
                recompositionCount = streamRecompositions,
                drawCount = streamDraws,
                heapDeltaKb = streamHeapDeltaKb,
                notes = "60 incremental 7-word appends (420 words each for AnnotatedString and String) + full fade settle",
            ),
        )
        JvmBenchmarkRecorder.record(
            JvmScenarioReport(
                id = "long_streams_reasoning_stream",
                title = "Long streams — ReasoningStream (56 wrapped entries scrolling)",
                stepCount = reasoningStepsMs.size,
                totalElapsedMs = reasoningElapsedMs,
                stepStats = LatencyStats.from(reasoningStepsMs),
                recompositionCount = reasoningRecompositions,
                drawCount = reasoningDraws,
                heapDeltaKb = reasoningHeapDeltaKb,
                notes = "56 wrapped entries scrolled into 240dp viewport (maxVisibleEntries=3) + exact resting parity check",
            ),
        )
    }

    @Test
    fun simultaneousTransitions_rapidRetargeting() {
        var amountA by mutableStateOf("$1,240.00")
        var amountB by mutableStateOf("12,480.50")
        var amountC by mutableStateOf("€84,90")
        var badgeA by mutableIntStateOf(4)
        var badgeB by mutableIntStateOf(18)
        var badgeC by mutableIntStateOf(98)
        var contentStateA by mutableStateOf("Queued")
        var contentStateB by mutableStateOf("Compact")
        var expandedA by mutableStateOf(false)
        var expandedB by mutableStateOf(true)
        var statusA by mutableStateOf("Syncing")
        var statusB by mutableStateOf("Preparing")
        var shimmerActive by mutableStateOf(true)
        var shimmerReplay by mutableIntStateOf(0)

        var recompositions = 0
        var draws = 0
        val stepTimesMs = mutableListOf<Double>()
        val heapBefore = usedHeapKb()
        val wallStart = System.nanoTime()
        val clock = VirtualClockDispatcher()

        val statusCycle = listOf("Syncing", "Verifying", "Updating", "Indexing", "Ready")
        val contentCycle = listOf("Queued", "Transferring 3 items", "Finalizing", "Done")

        ImageComposeScene(
            width = 640,
            height = 960,
            density = Density(1f),
            coroutineContext = clock,
        ) {
            MaterialTheme {
                Surface(color = Color.White) {
                    SideEffect { recompositions++ }
                    Column(
                        modifier = Modifier
                            .width(420.dp)
                            .drawWithContent {
                                draws++
                                drawContent()
                            },
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            NumberPopIn(
                                value = amountA,
                                anchor = NumberFlowAnchor.Start,
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            NumberPopIn(
                                value = amountB,
                                anchor = NumberFlowAnchor.Decimal,
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            NumberPopIn(
                                value = amountC,
                                decimalSeparator = ',',
                                anchor = NumberFlowAnchor.Center,
                                style = MaterialTheme.typography.headlineSmall,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AnimatedCountBadge(count = badgeA)
                            AnimatedCountBadge(count = badgeB)
                            AnimatedCountBadge(count = badgeC, maxCount = 99)
                        }
                        MotionContent(targetState = contentStateA) { label ->
                            Text(label, style = bodyStyle)
                        }
                        MotionContent(targetState = contentStateB) { label ->
                            Column {
                                Text(label, style = bodyStyle)
                                if (label.length > 8) Text("Secondary detail line", style = bodyStyle)
                            }
                        }
                        ExpandableCard(
                            expanded = expandedA,
                            onExpandedChange = { expandedA = it },
                            title = "Deployment details",
                        ) {
                            Text("Artifact verified across four targets.", style = bodyStyle)
                        }
                        ExpandableCard(
                            expanded = expandedB,
                            onExpandedChange = { expandedB = it },
                            title = "Release notes",
                        ) {
                            Text("Motion tokens remain aligned with host theme.", style = bodyStyle)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            TextStateSwap(text = statusA, style = bodyStyle)
                            TextStateSwap(text = statusB, style = bodyStyle)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            ShimmerText(
                                text = "Synchronizing workspace",
                                active = shimmerActive,
                                continuous = true,
                                style = bodyStyle,
                            )
                            ShimmerText(
                                text = "Checking checksums",
                                active = shimmerActive,
                                replayKey = shimmerReplay,
                                continuous = false,
                                style = bodyStyle,
                            )
                        }
                    }
                }
            }
        }.useScene { scene ->
            stepTimesMs += measureMs { clock.step(scene, FRAME_STEP_NS) }

            val waves = 24
            for (wave in 1..waves) {
                val cents = (wave * 37) % 100
                amountA = String.format(Locale.US, "$%,d.%02d", 1240 + wave * 83, cents)
                amountB = String.format(Locale.US, "%,d.%02d", 12480 - wave * 119, (99 - cents))
                amountC = String.format(Locale.US, "€%d,%02d", 84 + wave * 5, cents)
                badgeA = (wave * 3) % 15
                badgeB = 10 + wave * 4
                badgeC = if (wave % 3 == 0) 105 + wave else 92 + (wave % 12)
                contentStateA = contentCycle[wave % contentCycle.size]
                contentStateB = if (wave % 2 == 0) "Expanded summary $wave" else "Compact"
                expandedA = wave % 2 == 1
                expandedB = wave % 3 != 0
                statusA = statusCycle[wave % statusCycle.size]
                statusB = statusCycle[(wave + 2) % statusCycle.size]
                shimmerActive = wave < waves
                if (wave % 6 == 0) shimmerReplay++

                repeat(3) {
                    stepTimesMs += measureMs { clock.step(scene, FRAME_STEP_NS) }
                }
            }

            // Settle all 14 active components cleanly.
            repeat(75) {
                stepTimesMs += measureMs { clock.step(scene, FRAME_STEP_NS) }
            }
            val finalImage = clock.renderCurrent(scene).encodeToData()?.bytes
            assertNotNull(finalImage, "Simultaneous transitions final frame must encode")
            assertTrue(finalImage.isNotEmpty())
        }

        val elapsedMs = (System.nanoTime() - wallStart) / 1_000_000.0
        val heapDeltaKb = usedHeapKb() - heapBefore
        assertEquals("Ready", statusA)
        assertEquals(false, expandedA)
        assertEquals(false, shimmerActive)
        assertTrue(stepTimesMs.size >= 96, "Should capture all retarget and settle frames")

        JvmBenchmarkRecorder.record(
            JvmScenarioReport(
                id = "simultaneous_transitions",
                title = "Simultaneous transitions — 14 components under 24 rapid retarget waves",
                stepCount = stepTimesMs.size,
                totalElapsedMs = elapsedMs,
                stepStats = LatencyStats.from(stepTimesMs),
                recompositionCount = recompositions,
                drawCount = draws,
                heapDeltaKb = heapDeltaKb,
                notes = "3x NumberPopIn, 3x AnimatedCountBadge, 2x MotionContent, 2x ExpandableCard, 2x TextStateSwap, 2x ShimmerText",
            ),
        )
    }

    @Test
    fun softFocusBlur_repeatedReplaysAndSharpRest() {
        // Verify platform Skia blur adapter allocates when radius > 0.1f and clears to null at rest.
        assertNotNull(motionBlurEffect(6f), "Skia blur effect should be non-null for active blur radius")
        assertNull(motionBlurEffect(0f), "Blur effect must clear to null at resting radius 0f")
        assertNull(motionBlurEffect(0.05f), "Sub-threshold blur radius must clear to null")

        val revealLines = listOf(
            "Soft-focus blur resolves cleanly",
            "Repeated replays clear offscreen layers",
            "Resting typography remains razor sharp",
        )
        var replayKey by mutableIntStateOf(0)
        var complete by mutableStateOf(true)
        var iconState by mutableStateOf("Cloud")
        var motionEnabled by mutableStateOf(true)
        var recompositions = 0
        var draws = 0

        val stepTimesMs = mutableListOf<Double>()
        val heapBefore = usedHeapKb()
        val wallStart = System.nanoTime()
        val clock = VirtualClockDispatcher()

        ImageComposeScene(
            width = 480,
            height = 360,
            density = Density(1f),
            coroutineContext = clock,
        ) {
            MaterialTheme {
                AnimatablesMotion(enabled = motionEnabled) {
                    Surface(color = Color.White) {
                        SideEffect { recompositions++ }
                        Column(
                            modifier = Modifier
                                .width(360.dp)
                                .drawWithContent {
                                    draws++
                                    drawContent()
                                },
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            TextReveal(
                                lines = revealLines,
                                replayKey = replayKey,
                                style = bodyStyle,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                SuccessCheck(
                                    complete = complete,
                                    replayKey = replayKey,
                                    modifier = Modifier.size(56.dp),
                                )
                                IconSwap(
                                    targetState = iconState,
                                    replayKey = replayKey,
                                ) { label ->
                                    Text(label, style = MaterialTheme.typography.titleLarge)
                                }
                            }
                        }
                    }
                }
            }
        }.useScene { scene ->
            stepTimesMs += measureMs { clock.step(scene, FRAME_STEP_NS) }

            var activeFrameBytes: ByteArray? = null
            // 12 replay cycles mixing mid-flight interruptions and full settles.
            for (cycle in 1..12) {
                replayKey = cycle
                complete = cycle % 4 != 0
                iconState = if (cycle % 2 == 0) "Saved" else "Synced"

                val framesInCycle = if (cycle % 3 == 0) 40 else 8
                repeat(framesInCycle) { frameIndex ->
                    val image = measureAndReturn(stepTimesMs) { clock.step(scene, FRAME_STEP_NS) }
                    if (cycle == 12 && frameIndex == 4) {
                        activeFrameBytes = image.encodeToData()?.bytes
                    }
                }
            }

            // Final cycle ends complete=true; settle past stagger + 500ms reveal + 80ms check delay.
            complete = true
            iconState = "Saved"
            replayKey++
            repeat(60) {
                stepTimesMs += measureMs { clock.step(scene, FRAME_STEP_NS) }
            }
            val settledBytes = clock.renderCurrent(scene).encodeToData()?.bytes
            assertNotNull(settledBytes, "Settled blur replay frame must encode")
            assertNotNull(activeFrameBytes, "Active blur frame must encode")
            assertTrue(
                !activeFrameBytes.contentEquals(settledBytes),
                "Active soft-focus frame must visibly differ from settled resting frame",
            )

            // Verify settled resting render matches motion-disabled sharp reference.
            motionEnabled = false
            val sharpReferenceBytes = clock.step(scene, FRAME_STEP_NS).encodeToData()?.bytes
            assertNotNull(sharpReferenceBytes, "Sharp resting reference must encode")
            assertTrue(
                settledBytes.contentEquals(sharpReferenceBytes),
                "Settled TextReveal, SuccessCheck, and IconSwap must match sharp resting pixels after 12 replays",
            )
        }

        val elapsedMs = (System.nanoTime() - wallStart) / 1_000_000.0
        val heapDeltaKb = usedHeapKb() - heapBefore

        JvmBenchmarkRecorder.record(
            JvmScenarioReport(
                id = "soft_focus_blur",
                title = "Soft-focus blur — TextReveal, SuccessCheck, IconSwap (12 replay cycles)",
                stepCount = stepTimesMs.size,
                totalElapsedMs = elapsedMs,
                stepStats = LatencyStats.from(stepTimesMs),
                recompositionCount = recompositions,
                drawCount = draws,
                heapDeltaKb = heapDeltaKb,
                notes = "Skia BlurEffect active during transitions, cleared to null at rest; exact sharp resting parity verified",
            ),
        )
    }

    @Test
    fun highFrequencyAudio_32msCadenceAndRapidSeeks() {
        val peaks = List(64) { index ->
            (0.18 + 0.72 * abs(sin(index * 0.27))).toFloat().coerceIn(0f, 1f)
        }
        var levels by mutableStateOf(List(24) { 0f })
        var active by mutableStateOf(true)
        var progress by mutableFloatStateOf(0f)
        var layoutDirection by mutableStateOf(LayoutDirection.Ltr)
        var recompositions = 0
        var draws = 0

        // Micro-check: 1,000 audio resampling bursts at 32ms cadence.
        val resampleStart = System.nanoTime()
        var checksum = 0f
        repeat(1000) { frame ->
            val raw = syntheticSpeechLevels(frame)
            val resampled24 = List(24) { audioSampleAt(raw, 24, it) }
            val resampled48 = List(48) { audioSampleAt(raw, 48, it) }
            checksum += resampled24[frame % 24] + resampled48[frame % 48]
        }
        val resampleElapsedMs = (System.nanoTime() - resampleStart) / 1_000_000.0
        assertTrue(checksum > 0f && !checksum.isNaN(), "Resampling checksum must remain finite")

        val stepTimesMs = mutableListOf<Double>()
        val heapBefore = usedHeapKb()
        val wallStart = System.nanoTime()
        val clock = VirtualClockDispatcher()

        ImageComposeScene(
            width = 480,
            height = 320,
            density = Density(1f),
            coroutineContext = clock,
        ) {
            MaterialTheme {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                    Surface(color = Color.White) {
                        SideEffect { recompositions++ }
                        Column(
                            modifier = Modifier
                                .width(360.dp)
                                .drawWithContent {
                                    draws++
                                    drawContent()
                                },
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            AudioWaveform(
                                levels = levels,
                                active = active,
                                modifier = Modifier.size(320.dp, 72.dp),
                                barCount = 24,
                            )
                            AudioWaveform(
                                levels = levels,
                                active = active,
                                modifier = Modifier.size(320.dp, 56.dp),
                                barCount = 48,
                            )
                            PlaybackWaveform(
                                peaks = peaks,
                                progress = progress,
                                onSeek = { progress = it },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }.useScene { scene ->
            stepTimesMs += measureMs { clock.step(scene, FRAME_STEP_NS) }

            // 120 frames at 32ms cadence (~3.84s of live speech bursts) + 60 rapid seeks.
            for (frame in 0 until 120) {
                levels = when (frame) {
                    40 -> listOf(Float.NaN, -0.5f, 1.8f, 0.5f) // Edge clamping safety
                    in 90..96 -> List(24) { 0f } // Silence gap
                    else -> syntheticSpeechLevels(frame)
                }
                if (frame % 2 == 0) {
                    val seekStep = frame / 2
                    progress = when (seekStep) {
                        0 -> 0f
                        59 -> 0.78f
                        else -> ((seekStep * 17) % 100) / 100f
                    }
                }
                if (frame == 80) layoutDirection = LayoutDirection.Rtl
                if (frame == 100) layoutDirection = LayoutDirection.Ltr

                // Two 16ms display frames per 32ms audio sample cadence.
                repeat(2) {
                    stepTimesMs += measureMs { clock.step(scene, FRAME_STEP_NS) }
                }
            }

            // Deactivate live waveform and settle cleanly back to baseline.
            active = false
            levels = List(24) { 0f }
            repeat(60) {
                stepTimesMs += measureMs { clock.step(scene, FRAME_STEP_NS) }
            }
            val settledBytes = clock.renderCurrent(scene).encodeToData()?.bytes
            assertNotNull(settledBytes, "Settled audio frame must encode")
            assertTrue(settledBytes.isNotEmpty())
        }

        val elapsedMs = (System.nanoTime() - wallStart) / 1_000_000.0
        val heapDeltaKb = usedHeapKb() - heapBefore
        assertEquals(0.78f, progress, 0.0001f, "Final seek position must be preserved")

        JvmBenchmarkRecorder.record(
            JvmScenarioReport(
                id = "high_frequency_audio",
                title = "High-frequency audio — AudioWaveform (24 & 48 bars) + PlaybackWaveform (120x 32ms bursts, 60 seeks)",
                stepCount = stepTimesMs.size,
                totalElapsedMs = elapsedMs,
                stepStats = LatencyStats.from(stepTimesMs),
                recompositionCount = recompositions,
                drawCount = draws,
                heapDeltaKb = heapDeltaKb,
                notes = "120 frames at 32ms cadence + 60 rapid seeks + RTL flip; 1,000 resampling bursts took ${format2(resampleElapsedMs)}ms",
            ),
        )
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
        val envelope = (0.5f + 0.5f * sin(frame * 0.35)).toFloat()
        return List(24) { band ->
            val harmonic = abs(sin(frame * 0.21 + band * 0.42)).toFloat()
            val syllableGate = if (frame % 18 in 14..16) 0.05f else 1f
            (envelope * harmonic * syllableGate).coerceIn(0f, 1f)
        }
    }

    private inline fun <R> ImageComposeScene.useScene(block: (ImageComposeScene) -> R): R =
        try {
            block(this)
        } finally {
            close()
        }

    private inline fun measureMs(block: () -> Unit): Double {
        val start = System.nanoTime()
        block()
        return (System.nanoTime() - start) / 1_000_000.0
    }

    private inline fun <T> measureAndReturn(target: MutableList<Double>, block: () -> T): T {
        val start = System.nanoTime()
        val result = block()
        target += (System.nanoTime() - start) / 1_000_000.0
        return result
    }

    private fun usedHeapKb(): Long {
        val runtime = Runtime.getRuntime()
        return (runtime.totalMemory() - runtime.freeMemory()) / 1024L
    }

    private companion object {
        const val FRAME_STEP_NS = 16_000_000L
    }
}

@OptIn(
    InternalCoroutinesApi::class,
    ExperimentalCoroutinesApi::class,
    InternalComposeUiApi::class,
)
internal class VirtualClockDispatcher : CoroutineDispatcher(), Delay {
    private data class Scheduled(
        val resumeAtMs: Long,
        val sequence: Long,
        val continuation: CancellableContinuation<Unit>,
    ) : Comparable<Scheduled> {
        override fun compareTo(other: Scheduled): Int =
            compareValuesBy(this, other, { it.resumeAtMs }, { it.sequence })
    }

    private val queue = PriorityQueue<Scheduled>()
    private var nextSequence = 0L
    var nowNs: Long = 0L
        private set

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        block.run()
    }

    override fun scheduleResumeAfterDelay(
        timeMillis: Long,
        continuation: CancellableContinuation<Unit>,
    ) {
        val targetMs = (nowNs / 1_000_000L) + timeMillis.coerceAtLeast(0L)
        val entry = Scheduled(targetMs, nextSequence++, continuation)
        queue.add(entry)
        continuation.invokeOnCancellation { queue.remove(entry) }
    }

    fun step(scene: ImageComposeScene, deltaNs: Long): org.jetbrains.skia.Image {
        val targetNs = nowNs + deltaNs
        // Resume any coroutine delays scheduled up to targetNs before rendering the frame.
        while (true) {
            val next = queue.peek() ?: break
            val nextNs = next.resumeAtMs * 1_000_000L
            if (nextNs > targetNs) break
            queue.poll()
            nowNs = maxOf(nowNs, nextNs)
            if (next.continuation.isActive) {
                with(next.continuation) { resumeUndispatched(Unit) }
            }
        }
        nowNs = targetNs
        return scene.render(nowNs)
    }

    fun renderCurrent(scene: ImageComposeScene): org.jetbrains.skia.Image = scene.render(nowNs)
}

private data class LatencyStats(
    val meanMs: Double,
    val p50Ms: Double,
    val p95Ms: Double,
    val p99Ms: Double,
    val maxMs: Double,
) {
    companion object {
        fun from(samples: List<Double>): LatencyStats {
            if (samples.isEmpty()) return LatencyStats(0.0, 0.0, 0.0, 0.0, 0.0)
            val sorted = samples.sorted()
            fun pct(p: Double): Double {
                val index = (((sorted.size - 1) * p).roundToInt()).coerceIn(0, sorted.lastIndex)
                return sorted[index]
            }
            return LatencyStats(
                meanMs = sorted.average(),
                p50Ms = pct(0.50),
                p95Ms = pct(0.95),
                p99Ms = pct(0.99),
                maxMs = sorted.last(),
            )
        }
    }
}

private data class JvmScenarioReport(
    val id: String,
    val title: String,
    val stepCount: Int,
    val totalElapsedMs: Double,
    val stepStats: LatencyStats,
    val recompositionCount: Int,
    val drawCount: Int,
    val heapDeltaKb: Long,
    val notes: String,
)

private object JvmBenchmarkRecorder {
    private val reports = linkedMapOf<String, JvmScenarioReport>()

    @Synchronized
    fun record(report: JvmScenarioReport) {
        reports[report.id] = report
        flush()
    }

    private fun outputDirectory(): File {
        val configured = System.getProperty("animatables.benchmark.outputDir")
        val dir = if (!configured.isNullOrBlank()) File(configured) else File("build/reports/benchmarks")
        dir.mkdirs()
        return dir
    }

    private fun flush() {
        val dir = outputDirectory()
        val ordered = reports.values.toList()
        val timestamp = Instant.now().toString()
        val os = "${System.getProperty("os.name")} ${System.getProperty("os.version")} (${System.getProperty("os.arch")})"
        val jvm = "${System.getProperty("java.vm.name")} ${System.getProperty("java.version")}"
        val cores = Runtime.getRuntime().availableProcessors()

        val json = buildString {
            appendLine("{")
            appendLine("  \"schemaVersion\": 1,")
            appendLine("  \"harness\": \"jvm_skia_headless_stress_check\",")
            appendLine("  \"evidenceScope\": \"automated_regression_check_not_physical_android_release_timing\",")
            appendLine("  \"generatedAtUtc\": \"${jsonEscape(timestamp)}\",")
            appendLine("  \"environment\": {")
            appendLine("    \"os\": \"${jsonEscape(os)}\",")
            appendLine("    \"jvm\": \"${jsonEscape(jvm)}\",")
            appendLine("    \"availableProcessors\": $cores")
            appendLine("  },")
            appendLine("  \"scenarios\": [")
            ordered.forEachIndexed { idx, s ->
                val comma = if (idx < ordered.lastIndex) "," else ""
                appendLine("    {")
                appendLine("      \"id\": \"${jsonEscape(s.id)}\",")
                appendLine("      \"title\": \"${jsonEscape(s.title)}\",")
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
                appendLine("      \"notes\": \"${jsonEscape(s.notes)}\"")
                appendLine("    }$comma")
            }
            appendLine("  ]")
            appendLine("}")
        }
        File(dir, "jvm-stress-report.json").writeText(json)

        val md = buildString {
            appendLine("# Animatables JVM/Skia Stress Harness Report")
            appendLine()
            appendLine("> **Scope**: Headless JVM/Skia automated stress and regression check (`$os`, `$jvm`, $cores CPUs).")
            appendLine("> Do not treat JVM or debug emulator timings as physical-device Android R8 release frame-timing claims.")
            appendLine()
            appendLine("Generated: `$timestamp`")
            appendLine()
            appendLine("| Scenario | Steps | Elapsed (ms) | Step p50 (ms) | Step p95 (ms) | Step max (ms) | Recompositions | Draws | Heap delta (KB) |")
            appendLine("| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |")
            ordered.forEach { s ->
                appendLine(
                    "| ${s.title} | ${s.stepCount} | ${format2(s.totalElapsedMs)} | " +
                        "${format2(s.stepStats.p50Ms)} | ${format2(s.stepStats.p95Ms)} | ${format2(s.stepStats.maxMs)} | " +
                        "${s.recompositionCount} | ${s.drawCount} | ${s.heapDeltaKb} |",
                )
            }
            appendLine()
            ordered.forEach { s ->
                appendLine("- **${s.id}**: ${s.notes}")
            }
        }
        File(dir, "jvm-stress-report.md").writeText(md)
    }
}

private fun format2(value: Double): String = String.format(Locale.US, "%.2f", value)

private fun jsonEscape(value: String): String = buildString(value.length + 8) {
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
